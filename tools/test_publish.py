"""Run: python3 -I tools/test_publish.py

APK inspection (aapt2/apksigner) is faked, so these run anywhere; CI exercises the real tools
when it publishes Toybox's own release.
"""
import json
import os
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import publish  # noqa: E402

PKG = "io.example.game"
SIGNER = "a" * 64


def apk_info(**overrides):
    info = {
        "packageName": PKG, "versionCode": 1, "versionName": "1.0", "label": "Label",
        "permissions": set(), "debuggable": False, "debugCert": False, "signer": SIGNER,
    }
    return {**info, **overrides}


class PublishTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        root = Path(self.tmp.name)
        self.site = root / "site"
        self.apk = root / "game.apk"
        self.apk.write_bytes(b"apk v1")
        meta = root / "meta"
        (meta / "en-US/images/phoneScreenshots").mkdir(parents=True)
        (meta / "en-US/title.txt").write_text("Game Title\n")
        (meta / "en-US/short_description.txt").write_text("Fly!\n")
        (meta / "en-US/images/icon.png").write_bytes(b"icon")
        for name in ("b.png", "a.png"):
            (meta / "en-US/images/phoneScreenshots" / name).write_bytes(name.encode())
        self.meta = meta

    def tearDown(self):
        self.tmp.cleanup()

    def add(self, info=None, **kwargs):
        with mock.patch.object(publish, "inspect_apk", return_value=info or apk_info()):
            return publish.add(self.site, self.apk, **kwargs)

    def index(self):
        return json.loads((self.site / "index.json").read_text())

    def test_add_writes_entry_and_files(self):
        e = self.add(today="2026-01-02")
        self.assertEqual((e["packageName"], e["name"], e["added"]), (PKG, "Label", "2026-01-02"))
        self.assertEqual(e["sha256"], publish.sha256(self.apk))
        self.assertEqual(self.index(), {"format": 1, "apps": [e]})
        self.assertEqual((self.site / e["apk"]).read_bytes(), b"apk v1")

    def test_metadata_copied_and_screenshots_sorted(self):
        e = self.add(metadata=self.meta)
        self.assertEqual((e["name"], e["summary"], e["description"]), ("Game Title", "Fly!", ""))
        self.assertRegex(e["icon"], rf"^apps/{PKG}/icon-[0-9a-f]{{12}}\.png$")
        self.assertEqual((self.site / e["icon"]).read_bytes(), b"icon")
        for i, shot in enumerate(e["screenshots"], 1):
            self.assertRegex(shot, rf"^apps/{PKG}/screenshots/{i}-[0-9a-f]{{12}}\.png$")
        self.assertEqual(len(e["screenshots"]), 2)
        self.assertEqual((self.site / e["screenshots"][0]).read_bytes(), b"a.png")

    def test_identical_apk_can_be_republished(self):
        first = self.add(today="2026-01-02")
        again = self.add(today="2027-01-01")
        self.assertEqual(again, first)

    def test_same_version_with_different_bytes_refused(self):
        self.add()
        before = (self.site / "index.json").read_text()
        self.apk.write_bytes(b"apk v1, rebuilt")
        with self.assertRaisesRegex(publish.Refused, "not higher"):
            self.add()
        self.assertEqual((self.site / "index.json").read_text(), before)

    def test_update_keeps_added_and_drops_old_apk(self):
        self.add(today="2026-01-02")
        self.apk.write_bytes(b"apk v2")
        e = self.add(apk_info(versionCode=2), today="2027-05-05")
        self.assertEqual(e["added"], "2026-01-02")
        self.assertFalse((self.site / f"apps/{PKG}/{PKG}-1.apk").exists())
        self.assertTrue((self.site / f"apps/{PKG}/{PKG}-2.apk").exists())

    def test_remove(self):
        self.add()
        publish.remove(self.site, PKG)
        self.assertEqual(self.index()["apps"], [])
        self.assertFalse((self.site / "apps" / PKG).exists())
        with self.assertRaises(publish.Refused):
            publish.remove(self.site, "../evil")

    def test_debug_builds_refused(self):
        for bad, reason in ((apk_info(debugCert=True), "debug key"), (apk_info(debuggable=True), "debuggable")):
            with self.assertRaisesRegex(publish.Refused, reason):
                self.add(bad)
        self.assertFalse((self.site / "index.json").exists())

    def test_purchases_and_ads_refused(self):
        with self.assertRaisesRegex(publish.Refused, "in-app purchases"):
            self.add(apk_info(permissions={"com.android.vending.BILLING"}))
        with self.assertRaisesRegex(publish.Refused, "advertising"):
            self.add(apk_info(permissions={"com.google.android.gms.permission.AD_ID"}))

    def test_only_toybox_may_use_the_internet(self):
        internet = {"android.permission.INTERNET"}
        with self.assertRaisesRegex(publish.Refused, "offline"):
            self.add(apk_info(permissions=internet))
        self.add(apk_info(packageName=publish.TOYBOX, permissions=internet))

    def test_signer_change_refused(self):
        self.add()
        self.apk.write_bytes(b"apk v2")
        with self.assertRaisesRegex(publish.Refused, "signing key differs"):
            self.add(apk_info(versionCode=2, signer="0" * 64))


if __name__ == "__main__":
    unittest.main()
