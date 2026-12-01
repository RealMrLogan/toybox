#!/usr/bin/env python3
"""Builds the catalog site from catalog/*.json and each game's latest GitHub release.

    build_catalog.py <catalog_dir> <site_dir> --previous-url <live index.json> --problems <file>

GITHUB_TOKEN must be able to read every listed repo's releases and contents.

Every run rebuilds the whole site. The live index is the memory between runs: it holds each
game's signer, version and release tag, so publish.py's checks (higher version, same signer)
still hold, and a game whose new release is refused stays at the version already on devices.
Problems are written to --problems rather than failing the run, so one bad game never takes
the whole catalog down.
"""
import argparse
import json
import os
import re
import shutil
import sys
import tarfile
import tempfile
import urllib.error
import urllib.request
from pathlib import Path

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import publish  # noqa: E402

REPO_RE = re.compile(r"^[A-Za-z0-9-]+/[A-Za-z0-9._-]+$")
MAX_APK_BYTES = 200 << 20
MAX_TARBALL_BYTES = 200 << 20
METADATA_DIR = "fastlane/metadata/android/"


def load_entries(catalog_dir):
    """Reads catalog/*.json: {"repo": "owner/name", "package": "app.id"}, one file per game."""
    entries = []
    for path in sorted(Path(catalog_dir).glob("*.json")):
        entry = json.loads(path.read_text())
        repo, pkg = entry.get("repo", ""), entry.get("package", "")
        if not REPO_RE.match(repo) or not publish.PACKAGE_RE.match(pkg):
            raise publish.Refused(f"{path.name}: needs a valid \"repo\" (owner/name) and \"package\"")
        entries.append({"repo": repo, "package": pkg})
    packages = [e["package"] for e in entries]
    if len(set(packages)) != len(packages):
        raise publish.Refused("a package is listed twice in the catalog")
    return entries


class _NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


class GitHub:
    """The few GitHub REST calls the builder needs. Redirects to download hosts are followed without
    the token, which those hosts reject and must never see."""

    def __init__(self, token):
        self.token = token
        self.opener = urllib.request.build_opener(_NoRedirect)

    def _open(self, url, accept="application/vnd.github+json"):
        headers = {"Accept": accept, "X-GitHub-Api-Version": "2022-11-28", "User-Agent": "toybox-catalog"}
        if self.token:
            headers["Authorization"] = f"Bearer {self.token}"
        try:
            return self.opener.open(urllib.request.Request(url, headers=headers), timeout=60)
        except urllib.error.HTTPError as e:
            if e.code in (301, 302, 307, 308):
                return urllib.request.urlopen(e.headers["Location"], timeout=60)
            if e.code == 404:
                raise publish.Refused(f"not found (or no access): {url}") from None
            raise

    def release(self, repo, tag=None):
        path = f"releases/tags/{tag}" if tag else "releases/latest"
        with self._open(f"https://api.github.com/repos/{repo}/{path}") as r:
            return json.load(r)

    def download_asset(self, repo, asset_id, dest):
        url = f"https://api.github.com/repos/{repo}/releases/assets/{asset_id}"
        with self._open(url, accept="application/octet-stream") as r:
            _copy_capped(r, dest, MAX_APK_BYTES)

    def download_metadata(self, repo, tag, dest):
        """Extracts the repo's fastlane/metadata/android/ at [tag] into [dest]; returns it, or None if absent."""
        tarball = Path(dest) / "source.tar.gz"
        with self._open(f"https://api.github.com/repos/{repo}/tarball/{tag}") as r:
            _copy_capped(r, tarball, MAX_TARBALL_BYTES)
        out = Path(dest) / "metadata"
        with tarfile.open(tarball) as tar:
            members = []
            for m in tar.getmembers():
                _, _, inner = m.name.partition("/")  # drop GitHub's "owner-repo-sha/" prefix
                if inner.startswith(METADATA_DIR) and (m.isfile() or m.isdir()):
                    m.name = inner[len(METADATA_DIR):]
                    if m.name:
                        members.append(m)
            tar.extractall(out, members=members, filter="data")
        return out if (out / "en-US").is_dir() else None


def _copy_capped(src, dest, cap):
    total = 0
    with open(dest, "wb") as f:
        while chunk := src.read(1 << 20):
            total += len(chunk)
            if total > cap:
                raise publish.Refused(f"download is over {cap} bytes")
            f.write(chunk)


def single_apk(release):
    apks = [a for a in release.get("assets", []) if a["name"].endswith(".apk")]
    if len(apks) != 1:
        raise publish.Refused(f"release {release.get('tag_name')} must have exactly one .apk asset, has {len(apks)}")
    return apks[0]


def publish_release(github, site, entry, tag, work):
    """Downloads one release of one game and adds it to [site]; returns the index entry."""
    release = github.release(entry["repo"], tag)
    tag = release["tag_name"]
    apk = Path(work) / "app.apk"
    github.download_asset(entry["repo"], single_apk(release)["id"], apk)
    pkg = publish.inspect_apk(apk)["packageName"]
    if pkg != entry["package"]:
        raise publish.Refused(f"release APK is {pkg}, but the catalog lists {entry['package']}")
    metadata = github.download_metadata(entry["repo"], tag, work)
    added = publish.add(site, apk, metadata)
    added["release"] = f"{entry['repo']}@{tag}"
    index = publish.load_index(site)
    index["apps"] = [added if a["packageName"] == pkg else a for a in index["apps"]]
    publish.write_index(site, index)
    return added


def build(entries, site, previous, github):
    """Rebuilds [site] from [entries], starting from the [previous] live index. Returns problem messages."""
    site = Path(site)
    site.mkdir(parents=True, exist_ok=True)
    listed = {e["package"] for e in entries}
    kept = [a for a in previous.get("apps", []) if a["packageName"] in listed]
    publish.write_index(site, {"format": publish.FORMAT, "apps": kept})
    before = {a["packageName"]: a for a in kept}
    problems = []

    for entry in entries:
        old = before.get(entry["package"])
        old_tag = old["release"].partition("@")[2] if old and "release" in old else None
        for tag in [None] + ([old_tag] if old_tag else []):
            with tempfile.TemporaryDirectory() as work:
                try:
                    published = publish_release(github, site, entry, tag, work)
                    print(f"{entry['package']}: {published['versionName']} ({published['versionCode']})")
                    break
                except (publish.Refused, urllib.error.URLError, OSError, tarfile.TarError, KeyError) as e:
                    which = "latest release" if tag is None else f"kept release {tag}"
                    problems.append(f"{entry['repo']} ({which}): {e}")
        else:
            if old:  # its APK isn't in this rebuild, so the entry can't stay
                index = publish.load_index(site)
                index["apps"] = [a for a in index["apps"] if a["packageName"] != entry["package"]]
                publish.write_index(site, index)
                problems.append(f"{entry['repo']}: dropped from the catalog until a release publishes")
    return problems


def fetch_previous(url):
    try:
        with urllib.request.urlopen(url, timeout=60) as r:
            return json.load(r)
    except urllib.error.HTTPError as e:
        if e.code == 404:  # first deploy
            return {"format": publish.FORMAT, "apps": []}
        raise


def main(argv=None):
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("catalog", type=Path)
    p.add_argument("site", type=Path)
    p.add_argument("--previous-url", required=True)
    p.add_argument("--problems", type=Path, required=True)
    args = p.parse_args(argv)
    if args.site.exists():
        shutil.rmtree(args.site)
    problems = build(load_entries(args.catalog), args.site, fetch_previous(args.previous_url),
                     GitHub(os.environ.get("GITHUB_TOKEN")))
    args.problems.write_text("".join(f"{m}\n" for m in problems))
    for m in problems:
        print(f"::error::{m}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
