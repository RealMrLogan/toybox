"""Run: python3 -I tools/test_build_catalog.py"""
import json
import os
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_catalog  # noqa: E402
import publish  # noqa: E402

GAME = {"repo": "someone/game", "package": "io.example.game"}


def fake_inspect(apk):
    """Fake APKs are text: "<package> <versionCode> <signer letter>"."""
    pkg, version, signer = Path(apk).read_text().split()
    return {"packageName": pkg, "versionCode": int(version), "versionName": f"1.{version}", "label": pkg,
            "permissions": set(), "debuggable": False, "debugCert": False, "signer": signer * 64}


class FakeGitHub:
    """Releases per repo, newest last: {"repo": [(tag, apk_text)]}."""

    def __init__(self, releases):
        self.releases = releases

    def release(self, repo, tag=None, game=None):
        tags = self.releases.get(repo, [])
        if game and not tag:
            found = build_catalog.newest_release(
                [{"tag_name": t[0], "draft": False, "prerelease": False} for t in tags], game)
            tag = found["tag_name"] if found else "none"
        if not tags:
            raise publish.Refused("not found")
        found = tags[-1] if tag is None else next((t for t in tags if t[0] == tag), None)
        if not found:
            raise publish.Refused("not found")
        return {"tag_name": found[0], "assets": [{"name": "game.apk", "id": found[0]}]}

    def download_asset(self, repo, asset_id, dest):
        Path(dest).write_text(dict(self.releases[repo])[asset_id])

    def download_metadata(self, repo, tag, dest, game=None):
        meta = Path(dest) / "metadata"
        (meta / "en-US").mkdir(parents=True)
        (meta / "en-US/title.txt").write_text(f"{game or 'Game'} at {tag}")
        return meta


@mock.patch.object(publish, "inspect_apk", side_effect=fake_inspect)
class BuildCatalogTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name)
        self.runs = 0

    def tearDown(self):
        self.tmp.cleanup()

    def run_build(self, releases, previous, entries=(GAME,)):
        self.runs += 1
        site = self.root / f"site{self.runs}"
        problems = build_catalog.build(list(entries), site, previous, FakeGitHub(releases))
        return json.loads((site / "index.json").read_text()), problems, site

    def test_publishes_latest_release_with_its_store_text(self, _):
        index, problems, site = self.run_build({"someone/game": [("v1", "io.example.game 1 a")]}, {"apps": []})
        app = index["apps"][0]
        self.assertEqual((app["versionCode"], app["name"], app["release"]), (1, "Game at v1", "someone/game@v1"))
        self.assertTrue((site / app["apk"]).exists())
        self.assertEqual(problems, [])

    def test_unchanged_release_is_republished_each_run(self, _):
        releases = {"someone/game": [("v1", "io.example.game 1 a")]}
        first, _, _ = self.run_build(releases, {"apps": []})
        second, problems, site = self.run_build(releases, first)
        self.assertEqual(second, first)
        self.assertTrue((site / second["apps"][0]["apk"]).exists())
        self.assertEqual(problems, [])

    def test_refused_release_keeps_the_published_version(self, _):
        first, _, _ = self.run_build({"someone/game": [("v1", "io.example.game 1 a")]}, {"apps": []})
        new_key = {"someone/game": [("v1", "io.example.game 1 a"), ("v2", "io.example.game 2 b")]}
        index, problems, _ = self.run_build(new_key, first)
        self.assertEqual(index["apps"][0]["release"], "someone/game@v1")
        self.assertEqual(len(problems), 1)
        self.assertIn("signing key differs", problems[0])

    def test_wrong_package_refused(self, _):
        index, problems, _ = self.run_build({"someone/game": [("v1", "io.other.app 1 a")]}, {"apps": []})
        self.assertEqual(index["apps"], [])
        self.assertIn("catalog lists io.example.game", problems[0])

    def test_game_removed_from_catalog_leaves_the_index(self, _):
        first, _, _ = self.run_build({"someone/game": [("v1", "io.example.game 1 a")]}, {"apps": []})
        index, problems, _ = self.run_build({}, first, entries=())
        self.assertEqual((index["apps"], problems), ([], []))

    def test_game_without_releases_is_reported_not_fatal(self, _):
        other = {"repo": "someone/other", "package": "io.example.other"}
        index, problems, _ = self.run_build({"someone/other": [("v3", "io.example.other 3 c")]}, {"apps": []},
                                            entries=(GAME, other))
        self.assertEqual([a["packageName"] for a in index["apps"]], ["io.example.other"])
        self.assertEqual(len(problems), 1)

    def test_games_sharing_a_repo_each_get_their_own_newest_release(self, _):
        store = {"repo": "me/store", "package": "io.example.store"}
        frog = {"repo": "me/store", "package": "io.example.frog", "game": "frog"}
        frogger = {"repo": "me/store", "package": "io.example.frogger", "game": "frogger"}
        releases = {"me/store": [("frog-v1.9", "io.example.frog 9 a"), ("frog-v1.10", "io.example.frog 10 a"),
                                 ("frogger-v1.11", "io.example.frogger 11 a"), ("v1.3", "io.example.store 3 a")]}
        index, problems, _ = self.run_build(releases, {"apps": []}, entries=(store, frog, frogger))
        self.assertEqual({a["packageName"]: a["name"] for a in index["apps"]}, {
            "io.example.store": "Game at v1.3", "io.example.frog": "frog at frog-v1.10",
            "io.example.frogger": "frogger at frogger-v1.11"})
        self.assertEqual(problems, [])

    def test_moved_game_keeps_its_old_repos_release_until_the_new_one_publishes(self, _):
        first, _, _ = self.run_build({"someone/game": [("v1", "io.example.game 1 a")]}, {"apps": []})
        moved = {"repo": "me/store", "package": "io.example.game", "game": "game"}
        old = {"someone/game": [("v1", "io.example.game 1 a")], "me/store": [("v7", "io.example.store 7 a")]}
        index, problems, _ = self.run_build(old, first, entries=(moved,))
        self.assertEqual(index["apps"][0]["release"], "someone/game@v1")
        self.assertEqual(len(problems), 1)
        new = {**old, "me/store": old["me/store"] + [("game-v2", "io.example.game 2 a")]}
        index, problems, _ = self.run_build(new, index, entries=(moved,))
        self.assertEqual((index["apps"][0]["release"], problems), ("me/store@game-v2", []))


class FetchFolderTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.repo = Path(self.tmp.name) / "repo"
        self.repo.mkdir()
        self.git("init", "--quiet")
        self.git("config", "uploadpack.allowFilter", "true")
        self.write("games/bounce/fastlane/metadata/android/en-US/title.txt", "Bounce")
        self.write("games/bounce/art.webp", "big")
        self.write("games/other/fastlane/metadata/android/en-US/title.txt", "Other")
        (self.repo / "games/bounce/fastlane/metadata/android/en-US/link").symlink_to("/etc/passwd")
        self.commit("bounce-v1.1")
        self.write("games/bounce/fastlane/metadata/android/en-US/title.txt", "Bounce 2")
        self.commit("bounce-v1.2")

    def git(self, *args):
        subprocess.run(["git", "-C", str(self.repo), "-c", "user.name=t", "-c", "user.email=t@example.com",
                        "-c", "commit.gpgsign=false", *args], check=True, capture_output=True)

    def write(self, path, text):
        (self.repo / path).parent.mkdir(parents=True, exist_ok=True)
        (self.repo / path).write_text(text)

    def commit(self, tag):
        self.git("add", ".")
        self.git("commit", "--quiet", "-m", tag)
        self.git("tag", tag)

    def fetch(self, tag, folder="games/bounce/fastlane/metadata/android/"):
        return build_catalog._fetch_folder(self.repo.as_uri(), tag, folder, Path(self.tmp.name) / "out")

    def test_fetches_only_the_folder_as_it_was_at_the_tag(self):
        out = self.fetch("bounce-v1.1")
        self.assertEqual((out / "en-US/title.txt").read_text(), "Bounce")
        root = Path(self.tmp.name) / "out"
        self.assertEqual([p.name for p in (root / "games").iterdir()], ["bounce"])
        self.assertFalse((root / "games/bounce/art.webp").exists())

    def test_a_link_is_not_followed(self):
        link = self.fetch("bounce-v1.1") / "en-US/link"
        self.assertFalse(link.is_symlink())
        self.assertEqual(link.read_text(), "/etc/passwd")

    def test_missing_folder_is_absent_and_missing_tag_is_refused(self):
        self.assertFalse((self.fetch("bounce-v1.1", "games/none/") / "en-US").exists())
        with tempfile.TemporaryDirectory() as other, self.assertRaises(publish.Refused):
            build_catalog._fetch_folder(self.repo.as_uri(), "bounce-v9", "games/", Path(other) / "out")


class LoadEntriesTest(unittest.TestCase):
    def test_rejects_bad_and_duplicate_entries(self):
        with tempfile.TemporaryDirectory() as d:
            (Path(d) / "a.json").write_text(json.dumps(GAME))
            self.assertEqual(build_catalog.load_entries(d), [GAME])
            (Path(d) / "b.json").write_text(json.dumps(GAME))
            with self.assertRaisesRegex(publish.Refused, "twice"):
                build_catalog.load_entries(d)
            (Path(d) / "b.json").write_text(json.dumps({"repo": "../x", "package": "io.x.y"}))
            with self.assertRaisesRegex(publish.Refused, "valid"):
                build_catalog.load_entries(d)
            (Path(d) / "b.json").write_text(json.dumps({"repo": "me/store", "package": "io.x.y", "game": "../app"}))
            with self.assertRaisesRegex(publish.Refused, "folder"):
                build_catalog.load_entries(d)


if __name__ == "__main__":
    unittest.main()
