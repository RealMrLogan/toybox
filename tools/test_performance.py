import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import performance  # noqa: E402


def scene(**numbers):
    return {"scene": "x", "screens": 1, "paths": 1, "slow": 0, "calls": 10, "ms": 1, "draws": 0, "triangles": 0, "garbage": 0, "from": []} | numbers


class Scoreboard(unittest.TestCase):
    def test_worst_scene_counts_and_other_rows_stay(self):
        with tempfile.TemporaryDirectory() as root:
            for game, scenes in {"beta": [scene(screens=2.04, calls=50), scene(screens=1, calls=1200, garbage=2048)],
                                 "alpha": [scene(draws=30, triangles=54321)], "gone": None}.items():
                listing = Path(root, "games", game, "fastlane/metadata/android/en-US")
                listing.mkdir(parents=True)
                (listing / "title.txt").write_text(game.title() + "\n")
                if scenes:
                    Path(root, "games", game, "app/build").mkdir(parents=True)
                    Path(root, "games", game, "app/build/bench.json").write_text(json.dumps(scenes))
            Path(root, "docs").mkdir()
            doc = Path(root, "docs/performance.md")
            doc.write_text(f"Intro\n{performance.START}\n{performance.HEAD}\n| Gone | 9.9 | 1 | 1 | – | – | 0 B |\n| Beta | 7.0 | 1 | 1 | – | – | 0 B |\n{performance.END}\nMore\n")
            performance.main(root)
            self.assertEqual(doc.read_text(), f"""Intro
{performance.START}
{performance.HEAD}
| Alpha | 1.0 | 10 | 1 | 30 | 54k | 0 B |
| Beta | 2.0 | 1k | 1 | – | – | 2 KB |
| Gone | 9.9 | 1 | 1 | – | – | 0 B |
{performance.END}
More
""")


if __name__ == "__main__":
    unittest.main()
