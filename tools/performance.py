#!/usr/bin/env python3
"""Puts what the games' BenchTests measured into the scoreboard in docs/performance.md.

    ./gradlew testDebugUnitTest --tests '*BenchTest*' --continue     measures; the numbers land in games/<game>/app/build/bench.json
    performance.py [root]                                            rewrites the table; a game that wasn't measured keeps its row

Each number is the game's worst scene in its busiest second. The targets themselves are in bench/.../Bench.kt.
"""
import json
import re
import sys
from pathlib import Path

START, END = "<!-- scoreboard -->", "<!-- /scoreboard -->"
HEAD = "| Game | Screens painted | Things drawn | Shapes | 3D draws | Triangles | Garbage |\n|---|--:|--:|--:|--:|--:|--:|"


def size(count):
    return f"{count / 1000:.0f}k" if count >= 1000 else f"{count:.0f}"


def garbage(count):
    return f"{count / 1024:.0f} KB" if count >= 1024 else f"{count:.0f} B"


def row(title, scenes):
    def most(key):
        return max(s[key] for s in scenes)
    in_3d = most("draws") > 0
    cells = [title, f"{most('screens'):.1f}", size(most("calls")), size(most("paths")),
             size(most("draws")) if in_3d else "–", size(most("triangles")) if in_3d else "–", garbage(most("garbage"))]
    return "| " + " | ".join(cells) + " |"


def scoreboard(root, old):
    """[old] is the table as it stands: a game's row is its first cell and the rest."""
    rows = {m[1]: m[0] for m in re.finditer(r"^\| (?!Game \|)([^|]+?) \|.*\|$", old, re.M)}
    for game in sorted(p for p in (Path(root) / "games").iterdir() if p.is_dir()):
        measured = game / "app/build/bench.json"
        if measured.exists():
            title = (game / "fastlane/metadata/android/en-US/title.txt").read_text().strip()
            rows[title] = row(title, json.loads(measured.read_text()))
    return "\n".join([HEAD, *(rows[t] for t in sorted(rows, key=str.lower))])


def main(root="."):
    doc = Path(root) / "docs/performance.md"
    before, rest = doc.read_text().split(START)
    old, after = rest.split(END)
    doc.write_text(f"{before}{START}\n{scoreboard(root, old)}\n{END}{after}")


if __name__ == "__main__":
    main(*sys.argv[1:])
