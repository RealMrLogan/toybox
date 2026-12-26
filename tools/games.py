#!/usr/bin/env python3
"""Decides what CI has to work on, from what changed in git.

    games.py release [game]        JSON list of games to release: listed in catalog/ and changed since their last release.
                                   Naming a game releases it even if nothing changed; "all" does that for every listed game.
    games.py last <game>           the tag of its last release, or nothing
    games.py check <base commit>   JSON list of Gradle modules changed since then; all of them when shared files changed
"""
import json
import os
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_catalog  # noqa: E402

# A change here can break any game, so it checks them all.
SHARED = ("gamekit/", "bench/", "buildSrc/", "gradle/", "gradle.properties", "gradlew", "settings.gradle.kts", "build.gradle.kts",
          ".github/")


def git(root, *args):
    return subprocess.run(["git", *args], cwd=root, check=True, capture_output=True, text=True).stdout.splitlines()


def games(root):
    return sorted(p.parent.parent.name for p in Path(root).glob("games/*/app/build.gradle.kts"))


def last_release(root, game):
    """The tag of [game]'s newest release, or None."""
    tags = git(root, "tag", "--list", f"{game}-v*")
    return max((t for t in tags if build_catalog.release_version(game, t)),
               key=lambda t: build_catalog.release_version(game, t), default=None)


def changed_since_release(root, game):
    """Compares with the last release rather than the last push, so a failed or skipped run is caught up by the next."""
    tag = last_release(root, game)
    return not tag or bool(git(root, "diff", "--name-only", tag, "HEAD", "--", f"games/{game}", ":!*.md"))


def to_release(root, only=None):
    listed = {e["game"] for e in build_catalog.load_entries(Path(root) / "catalog") if "game" in e}
    everything = only == "all"
    if everything:
        only = None
    missing = (listed | ({only} if only else set())) - set(games(root))
    if missing:
        raise SystemExit(f"no such game: {', '.join(sorted(missing))}")
    if only:
        if only not in listed:
            raise SystemExit(f"{only} isn't in the store yet; add catalog/{only}.json first")
        return [only]
    return [g for g in sorted(listed) if everything or changed_since_release(root, g)]


def to_check(root, base):
    changed = git(root, "diff", "--name-only", f"{base}...HEAD")
    modules = ["app", "gamekit", *games(root)]
    if any(f.startswith(SHARED) for f in changed):
        return modules
    return [m for m in modules if any(f.startswith("app/" if m == "app" else f"games/{m}/") for f in changed)]


def main(args):
    if args[:1] == ["release"] and len(args) <= 2:
        print(json.dumps(to_release(".", args[1] if len(args) == 2 and args[1] else None)))
    elif args[:1] == ["last"] and len(args) == 2:
        print(last_release(".", args[1]) or "")
    elif args[:1] == ["check"] and len(args) == 2:
        print(json.dumps(to_check(".", args[1])))
    else:
        raise SystemExit(__doc__)


if __name__ == "__main__":
    main(sys.argv[1:])
