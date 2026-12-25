"""Run: python3 -I tools/test_games.py"""
import json
import os
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import games  # noqa: E402


class GamesTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name)
        self.git("init", "-q", "-b", "main")
        for game in ("frog", "frogger", "newt"):
            self.write(f"games/{game}/app/build.gradle.kts", game)
        for game in ("frog", "frogger"):
            self.write(f"catalog/{game}.json",
                       json.dumps({"repo": "me/store", "package": f"io.example.{game}", "game": game}))
        self.write("catalog/store.json", json.dumps({"repo": "me/store", "package": "io.example.store"}))
        self.commit()

    def tearDown(self):
        self.tmp.cleanup()

    def git(self, *args):
        subprocess.run(["git", "-c", "user.name=t", "-c", "user.email=t@example.com", "-c", "commit.gpgsign=false",
                        "-c", "tag.gpgsign=false", *args], cwd=self.root, check=True, capture_output=True)

    def write(self, path, text):
        file = self.root / path
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_text(text)

    def commit(self):
        self.git("add", "-A")
        self.git("commit", "-q", "-m", "change")

    def test_only_listed_games_release(self):
        self.assertEqual(games.to_release(self.root), ["frog", "frogger"])  # newt isn't in catalog/

    def test_all_releases_every_listed_game(self):
        self.git("tag", "frog-v1.9")
        self.git("tag", "frogger-v1.10")
        self.assertEqual(games.to_release(self.root, "all"), ["frog", "frogger"])

    def test_only_the_game_changed_since_its_last_release_releases(self):
        self.git("tag", "frog-v1.9")
        self.git("tag", "frogger-v1.10")
        self.assertEqual(games.to_release(self.root), [])
        self.write("games/frog/README.md", "words")
        self.write("app/Store.kt", "store")
        self.commit()
        self.assertEqual(games.to_release(self.root), [])
        self.write("games/frog/app/Frog.kt", "ribbit")
        self.commit()
        self.assertEqual(games.to_release(self.root), ["frog"])
        self.git("tag", "frog-v1.11")
        self.assertEqual(games.to_release(self.root), [])
        self.assertEqual(games.last_release(self.root, "frog"), "frog-v1.11")

    def test_naming_a_game_releases_it_only_if_listed(self):
        self.git("tag", "frog-v1.9")
        self.assertEqual(games.to_release(self.root, "frog"), ["frog"])
        with self.assertRaisesRegex(SystemExit, "newt.json"):
            games.to_release(self.root, "newt")

    def test_checks_what_changed_or_everything_when_shared(self):
        self.git("tag", "base")
        self.write("games/frogger/app/Frogger.kt", "hop")
        self.write("docs/words.md", "words")
        self.commit()
        self.assertEqual(games.to_check(self.root, "base"), ["frogger"])
        self.write("buildSrc/build.gradle.kts", "shared")
        self.commit()
        self.assertEqual(games.to_check(self.root, "base"), ["app", "gamekit", "frog", "frogger", "newt"])


if __name__ == "__main__":
    unittest.main()
