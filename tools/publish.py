#!/usr/bin/env python3
"""Add or remove apps in a Toybox catalog site (index.json + files). See docs/catalog-format.md.

Re-adding the exact APK already published is allowed: it refreshes the files and store text.
"""
import argparse
import datetime
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

FORMAT = 1
PACKAGE_RE = re.compile(r"^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z][a-zA-Z0-9_]*)+$")
BANNED_PERMISSIONS = {
    "com.android.vending.BILLING": "in-app purchases",
    "com.google.android.gms.permission.AD_ID": "advertising ID (ads)",
}


class Refused(Exception):
    pass


def build_tools():
    sdk = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT") or str(Path.home() / "Android/Sdk")
    root = Path(sdk) / "build-tools"
    versions = sorted((p for p in root.glob("*") if (p / "aapt2").exists()),
                      key=lambda p: [int(x) if x.isdigit() else x for x in re.split(r"[.-]", p.name)])
    if not versions:
        raise Refused(f"no build-tools with aapt2 under {root}")
    return versions[-1]


def run(tool, *args):
    r = subprocess.run([str(build_tools() / tool), *args], capture_output=True, text=True)
    if r.returncode != 0:
        raise Refused(f"{tool} failed: {(r.stderr or r.stdout).strip()}")
    return r.stdout


def inspect_apk(apk):
    badging = run("aapt2", "dump", "badging", str(apk))
    m = re.search(r"^package: name='([^']+)' versionCode='(\d+)' versionName='([^']*)'", badging, re.M)
    if not m:
        raise Refused("could not read package line from aapt2 badging")
    package, version_code, version_name = m.group(1), int(m.group(2)), m.group(3)
    if not PACKAGE_RE.match(package):
        raise Refused(f"bad package name {package!r}")
    label = re.search(r"^application-label:'([^']*)'", badging, re.M)
    certs = run("apksigner", "verify", "--print-certs", str(apk))
    subjects = re.findall(r"certificate DN: (.+)", certs)
    digests = re.findall(r"certificate SHA-256 digest: ([0-9a-f]{64})", certs)
    if len(digests) != 1:
        raise Refused(f"expected exactly one signer, found {len(digests)}")
    lineage = subprocess.run([str(build_tools() / "apksigner"), "lineage", "--in", str(apk), "--print-certs"],
                             capture_output=True, text=True)  # fails when the key never changed
    past = re.findall(r"in lineage certificate SHA-256 digest: ([0-9a-f]{64})", lineage.stdout)
    return {
        "packageName": package,
        "versionCode": version_code,
        "versionName": version_name,
        "label": label.group(1) if label else package,
        "permissions": set(re.findall(r"^uses-permission: name='([^']+)'", badging, re.M)),
        "debuggable": re.search(r"^application-debuggable", badging, re.M) is not None,
        "debugCert": "CN=Android Debug" in subjects[0],
        "signer": digests[0],
        "pastSigners": set(past) if lineage.returncode == 0 else set(),
    }


def load_index(site):
    path = site / "index.json"
    if not path.exists():
        return {"format": FORMAT, "apps": []}
    index = json.loads(path.read_text())
    if index.get("format") != FORMAT:
        raise Refused(f"index.json format {index.get('format')} is not {FORMAT}")
    return index


def write_index(site, index):
    index["apps"].sort(key=lambda a: a["packageName"])
    fd, tmp = tempfile.mkstemp(dir=site, prefix=".index-", suffix=".json")
    with os.fdopen(fd, "w") as f:
        json.dump(index, f, indent=2, ensure_ascii=False)
        f.write("\n")
    os.replace(tmp, site / "index.json")


def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def read_text(path):
    return path.read_text().strip() if path.exists() else ""


def add(site, apk, metadata=None, today=None):
    site.mkdir(parents=True, exist_ok=True)
    info = inspect_apk(apk)
    pkg = info["packageName"]
    if info["debugCert"]:
        raise Refused("signed with the Android debug key; publish a release build")
    if info["debuggable"]:
        raise Refused("APK is debuggable; publish a release build")
    banned = sorted(p for p in info["permissions"] if p in BANNED_PERMISSIONS)
    if banned:
        raise Refused("not allowed in Toybox: " + ", ".join(f"{p} ({BANNED_PERMISSIONS[p]})" for p in banned))

    index = load_index(site)
    old = next((a for a in index["apps"] if a["packageName"] == pkg), None)
    if old:
        same_apk = info["versionCode"] == old["versionCode"] and sha256(apk) == old["sha256"]
        if info["versionCode"] <= old["versionCode"] and not same_apk:
            raise Refused(f"versionCode {info['versionCode']} is not higher than published {old['versionCode']}")
        # A new key is fine when the APK carries the old key's signed proof that it handed over; Android checks the same.
        if info["signer"] != old["signer"] and old["signer"] not in info["pastSigners"]:
            raise Refused("signing key differs from the published version; devices would refuse the update")

    lang = metadata / "en-US" if metadata else None
    app_dir = site / "apps" / pkg
    staging = Path(tempfile.mkdtemp(dir=site, prefix=".stage-"))
    try:
        apk_name = f"{pkg}-{info['versionCode']}.apk"
        shutil.copyfile(apk, staging / apk_name)
        icon = None
        shots = []
        if lang:
            if (lang / "images/icon.png").exists():
                shutil.copyfile(lang / "images/icon.png", staging / "icon.png")
                icon = f"apps/{pkg}/icon.png"
            shot_src = sorted((lang / "images/phoneScreenshots").glob("*.png"))
            if shot_src:
                (staging / "screenshots").mkdir()
            for i, src in enumerate(shot_src, 1):
                shutil.copyfile(src, staging / "screenshots" / f"{i}.png")
                shots.append(f"apps/{pkg}/screenshots/{i}.png")
        entry = {
            "packageName": pkg,
            "name": (read_text(lang / "title.txt") if lang else "") or info["label"],
            "versionCode": info["versionCode"],
            "versionName": info["versionName"],
            "summary": read_text(lang / "short_description.txt") if lang else "",
            "description": read_text(lang / "full_description.txt") if lang else "",
            "icon": icon,
            "screenshots": shots,
            "apk": f"apps/{pkg}/{apk_name}",
            "sha256": sha256(staging / apk_name),
            "size": (staging / apk_name).stat().st_size,
            "added": old["added"] if old else (today or datetime.date.today().isoformat()),
            "signer": info["signer"],
        }
        # Swap the folder in, then the index; a crash between leaves files the index doesn't name yet.
        if app_dir.exists():
            shutil.rmtree(app_dir)
        app_dir.parent.mkdir(parents=True, exist_ok=True)
        os.replace(staging, app_dir)
    finally:
        shutil.rmtree(staging, ignore_errors=True)
    index["apps"] = [a for a in index["apps"] if a["packageName"] != pkg] + [entry]
    write_index(site, index)
    return entry


def remove(site, pkg):
    if not PACKAGE_RE.match(pkg):
        raise Refused(f"bad package name {pkg!r}")
    index = load_index(site)
    if not any(a["packageName"] == pkg for a in index["apps"]):
        raise Refused(f"{pkg} is not in the catalog")
    index["apps"] = [a for a in index["apps"] if a["packageName"] != pkg]
    write_index(site, index)
    shutil.rmtree(site / "apps" / pkg, ignore_errors=True)


def main(argv=None):
    p = argparse.ArgumentParser(description=__doc__)
    sub = p.add_subparsers(dest="cmd", required=True)
    a = sub.add_parser("add", help="add or update an app")
    a.add_argument("site", type=Path)
    a.add_argument("apk", type=Path)
    a.add_argument("--metadata", type=Path, help="fastlane metadata dir holding en-US/")
    r = sub.add_parser("remove", help="remove an app")
    r.add_argument("site", type=Path)
    r.add_argument("package")
    args = p.parse_args(argv)
    try:
        if args.cmd == "add":
            e = add(args.site, args.apk, args.metadata)
            print(f"published {e['packageName']} {e['versionName']} ({e['versionCode']})")
        else:
            remove(args.site, args.package)
            print(f"removed {args.package}")
    except Refused as e:
        print(f"refused: {e}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
