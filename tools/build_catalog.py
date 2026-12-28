#!/usr/bin/env python3
"""Builds the catalog site from catalog/*.json and each app's latest GitHub release.

    build_catalog.py <catalog_dir> <site_dir> --previous-url <live index.json> --problems <file>

GITHUB_TOKEN must be able to read every listed repo's releases and contents.

Every run rebuilds the whole site. The live index is the memory between runs: it holds each
game's signer, version and release tag, so publish.py's checks (higher version, same signer)
still hold, and a game whose new release is refused stays at the version already on devices.
Problems are written to --problems rather than failing the run, so one bad game never takes
the whole catalog down.
"""
import argparse
import base64
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import urllib.error
import urllib.request
from pathlib import Path

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import publish  # noqa: E402

REPO_RE = re.compile(r"^[A-Za-z0-9-]+/[A-Za-z0-9._-]+$")
MAX_APK_BYTES = 200 << 20
MAX_RELEASE_PAGES = 50
METADATA_DIR = "fastlane/metadata/android/"
GAME_RE = re.compile(r"^[a-z][a-z0-9]*$")


def load_entries(catalog_dir):
    """Reads catalog/*.json: {"repo": "owner/name", "package": "app.id", "game": "folder"}, one file per app.

    "game" names a folder under games/ in that repo, whose releases are tagged <game>-v<version>.
    Without it, the repo holds one app and its latest release is the one to publish."""
    entries = []
    for path in sorted(Path(catalog_dir).glob("*.json")):
        entry = json.loads(path.read_text())
        repo, pkg = entry.get("repo", ""), entry.get("package", "")
        if not REPO_RE.match(repo) or not publish.PACKAGE_RE.match(pkg):
            raise publish.Refused(f"{path.name}: needs a valid \"repo\" (owner/name) and \"package\"")
        loaded = {"repo": repo, "package": pkg}
        if "game" in entry:
            if not GAME_RE.match(str(entry["game"])):
                raise publish.Refused(f"{path.name}: \"game\" must be the name of a folder under games/")
            loaded["game"] = entry["game"]
        entries.append(loaded)
    packages = [e["package"] for e in entries]
    if len(set(packages)) != len(packages):
        raise publish.Refused("a package is listed twice in the catalog")
    return entries


def release_version(game, tag):
    """(1, 104) for "scamper-v1.104", or None when [tag] isn't one of [game]'s releases."""
    m = re.fullmatch(re.escape(game) + r"-v(\d+(?:\.\d+)*)", tag)
    return tuple(int(n) for n in m.group(1).split(".")) if m else None


def newest_release(releases, game):
    """The published release of [game] with the highest version, or None."""
    ours = [(release_version(game, r["tag_name"]), r) for r in releases if not r["draft"] and not r["prerelease"]]
    return max((x for x in ours if x[0]), key=lambda x: x[0], default=(None, None))[1]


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

    def release(self, repo, tag=None, game=None):
        """The release at [tag]; without one, the newest release of [game], or of the whole repo."""
        if tag or not game:
            path = f"releases/tags/{tag}" if tag else "releases/latest"
            with self._open(f"https://api.github.com/repos/{repo}/{path}") as r:
                return json.load(r)
        releases = []
        for page in range(1, MAX_RELEASE_PAGES + 1):
            with self._open(f"https://api.github.com/repos/{repo}/releases?per_page=100&page={page}") as r:
                found = json.load(r)
            releases += found
            if len(found) < 100:
                break
        newest = newest_release(releases, game)
        if not newest:
            raise publish.Refused(f"no {game}-v* release yet")
        return newest

    def download_asset(self, repo, asset_id, dest):
        url = f"https://api.github.com/repos/{repo}/releases/assets/{asset_id}"
        with self._open(url, accept="application/octet-stream") as r:
            _copy_capped(r, dest, MAX_APK_BYTES)

    def download_metadata(self, repo, tag, dest, game=None):
        """Fetches the app's fastlane/metadata/android/ at [tag] into [dest]; returns it, or None if absent."""
        folder = f"games/{game}/{METADATA_DIR}" if game else METADATA_DIR
        out = _fetch_folder(f"https://github.com/{repo}.git", tag, folder, Path(dest) / "source", self.token)
        return out if (out / "en-US").is_dir() else None


def _fetch_folder(url, tag, folder, checkout, token=None):
    """Checks out only [folder] of the repo at [url] as it is at [tag], and returns its path. The rest of the
    repo, which holds every game's art and sound, isn't downloaded."""
    env = {**os.environ, "GIT_TERMINAL_PROMPT": "0", "GIT_CONFIG_GLOBAL": os.devnull, "GIT_CONFIG_NOSYSTEM": "1"}
    if token:  # through the environment, so it never shows in a process list or an error message
        login = base64.b64encode(f"x-access-token:{token}".encode()).decode()
        env |= {"GIT_CONFIG_COUNT": "1", "GIT_CONFIG_KEY_0": "http.https://github.com/.extraHeader",
                "GIT_CONFIG_VALUE_0": f"Authorization: Basic {login}"}

    def git(*args):
        try:
            subprocess.run(["git", "-C", str(checkout), *args], env=env, check=True, capture_output=True, text=True,
                           timeout=300)
        except subprocess.CalledProcessError as e:
            raise publish.Refused(f"git {args[0]} of {tag} failed: {' '.join(e.stderr.split())}") from None
        except subprocess.TimeoutExpired:
            raise publish.Refused(f"git {args[0]} of {tag} took too long") from None

    checkout.mkdir()
    git("init", "--quiet")
    git("config", "core.symlinks", "false")  # a link becomes a small text file and can't point outside the folder
    git("remote", "add", "origin", url)
    git("sparse-checkout", "set", "--no-cone", f"/{folder}")
    git("fetch", "--quiet", "--depth=1", "--filter=blob:none", "origin", f"refs/tags/{tag}")
    git("checkout", "--quiet", "FETCH_HEAD")
    return checkout / folder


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
    game = entry.get("game")
    release = github.release(entry["repo"], tag, game)
    tag = release["tag_name"]
    apk = Path(work) / "app.apk"
    github.download_asset(entry["repo"], single_apk(release)["id"], apk)
    pkg = publish.inspect_apk(apk)["packageName"]
    if pkg != entry["package"]:
        raise publish.Refused(f"release APK is {pkg}, but the catalog lists {entry['package']}")
    metadata = github.download_metadata(entry["repo"], tag, work, game)
    added = publish.add(site, apk, metadata)
    added["release"] = f"{entry['repo']}@{tag}"
    index = publish.load_index(site)
    index["apps"] = [added if a["packageName"] == pkg else a for a in index["apps"]]
    publish.write_index(site, index)
    return added


def kept_source(entry, old):
    """Where the published version of [entry] came from, which is another repo just after a game moves.
    Returns (entry to fetch it with, tag), or None when nothing was published."""
    if not old or "release" not in old:
        return None
    repo, _, tag = old["release"].partition("@")
    source = {"repo": repo, "package": entry["package"]}
    if entry.get("game") and release_version(entry["game"], tag):
        source["game"] = entry["game"]
    return source, tag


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
        kept_release = kept_source(entry, old)
        for source, tag in [(entry, None)] + ([kept_release] if kept_release else []):
            with tempfile.TemporaryDirectory() as work:
                try:
                    published = publish_release(github, site, source, tag, work)
                    print(f"{entry['package']}: {published['versionName']} ({published['versionCode']})")
                    break
                except (publish.Refused, urllib.error.URLError, OSError, KeyError) as e:
                    which = "latest release" if tag is None else f"kept release {tag}"
                    problems.append(f"{entry['package']} from {source['repo']} ({which}): {e}")
        else:
            if old:  # its APK isn't in this rebuild, so the entry can't stay
                index = publish.load_index(site)
                index["apps"] = [a for a in index["apps"] if a["packageName"] != entry["package"]]
                publish.write_index(site, index)
                problems.append(f"{entry['package']}: dropped from the catalog until a release publishes")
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
