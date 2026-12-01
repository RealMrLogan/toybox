"""Run: python3 -I tools/test_publish.py"""
import json
import os
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import publish  # noqa: E402

HOPPER = Path.home() / "Projects/hopper/app/build/outputs/apk/release/app-release.apk"
TOYBOX_DEBUG = Path.home() / "Projects/toybox/app/build/outputs/apk/debug/app-debug.apk"
HOPPER_PKG = "io.github.realmrlogan.hopper"

try:
    publish.build_tools()
    HAVE_SDK = True
except publish.Refused:
    HAVE_SDK = False


@unittest.skipUnless(HAVE_SDK and HOPPER.exists(), "needs Android build-tools and Hopper's release APK")
class PublishTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.site = Path(self.tmp.name) / "site"
        meta = Path(self.tmp.name) / "meta"
        (meta / "en-US/images/phoneScreenshots").mkdir(parents=True)
        (meta / "en-US/title.txt").write_text("Hopper Title\n")
        (meta / "en-US/short_description.txt").write_text("Fly!\n")
        (meta / "en-US/images/icon.png").write_bytes(b"icon")
        for name in ("b.png", "a.png"):
            (meta / "en-US/images/phoneScreenshots" / name).write_bytes(name.encode())
        self.meta = meta

    def tearDown(self):
        self.tmp.cleanup()

    def index(self):
        return json.loads((self.site / "index.json").read_text())

    def test_add_writes_entry_and_files(self):
        e = publish.add(self.site, HOPPER, today="2026-01-02")
        self.assertEqual(e["packageName"], HOPPER_PKG)
        self.assertEqual(e["name"], "Hopper")  # label fallback
        self.assertEqual(e["added"], "2026-01-02")
        self.assertEqual(len(e["sha256"]), 64)
        self.assertEqual(self.index(), {"format": 1, "apps": [e]})
        self.assertEqual((self.site / e["apk"]).stat().st_size, e["size"])

    def test_metadata_copied(self):
        e = publish.add(self.site, HOPPER, self.meta)
        self.assertEqual((e["name"], e["summary"], e["description"]), ("Hopper Title", "Fly!", ""))
        self.assertEqual(e["icon"], f"apps/{HOPPER_PKG}/icon.png")
        self.assertEqual(e["screenshots"], [f"apps/{HOPPER_PKG}/screenshots/{i}.png" for i in (1, 2)])
        self.assertEqual((self.site / e["screenshots"][0]).read_bytes(), b"a.png")  # sorted

    def test_same_version_refused(self):
        publish.add(self.site, HOPPER)
        before = (self.site / "index.json").read_text()
        with self.assertRaisesRegex(publish.Refused, "not higher"):
            publish.add(self.site, HOPPER)
        self.assertEqual((self.site / "index.json").read_text(), before)

    def test_update_keeps_added_and_drops_old_apk(self):
        publish.add(self.site, HOPPER, today="2026-01-02")
        index = self.index()
        index["apps"][0]["versionCode"] = 0  # pretend the published one is older
        (self.site / "index.json").write_text(json.dumps(index))
        old_apk = self.site / f"apps/{HOPPER_PKG}/{HOPPER_PKG}-0.apk"
        old_apk.write_bytes(b"old")
        e = publish.add(self.site, HOPPER, today="2027-05-05")
        self.assertEqual(e["added"], "2026-01-02")
        self.assertFalse(old_apk.exists())

    def test_remove(self):
        publish.add(self.site, HOPPER)
        publish.remove(self.site, HOPPER_PKG)
        self.assertEqual(self.index()["apps"], [])
        self.assertFalse((self.site / "apps" / HOPPER_PKG).exists())
        with self.assertRaises(publish.Refused):
            publish.remove(self.site, "../evil")

    @unittest.skipUnless(TOYBOX_DEBUG.exists(), "needs Toybox debug APK")
    def test_debug_build_refused(self):
        with self.assertRaisesRegex(publish.Refused, "debug"):
            publish.add(self.site, TOYBOX_DEBUG)
        self.assertFalse((self.site / "index.json").exists())

    def test_banned_permission_and_signer_change_refused(self):
        real = publish.inspect_apk(HOPPER)
        with mock.patch.object(publish, "inspect_apk", return_value={**real, "permissions": {"com.android.vending.BILLING"}}):
            with self.assertRaisesRegex(publish.Refused, "in-app purchases"):
                publish.add(self.site, HOPPER)
        publish.add(self.site, HOPPER)
        with mock.patch.object(publish, "inspect_apk", return_value={**real, "versionCode": 9, "signer": "0" * 64}):
            with self.assertRaisesRegex(publish.Refused, "signing key differs"):
                publish.add(self.site, HOPPER)


if __name__ == "__main__":
    unittest.main()
