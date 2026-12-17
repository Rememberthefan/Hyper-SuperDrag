"""Checks for the standalone public source tree."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / "bridge/src/main"


class PublicBuildTests(unittest.TestCase):
    def test_no_vendor_packages(self):
        self.assertFalse((ROOT / "aes/base").exists())
        self.assertFalse((ROOT / "aes/smali_project").exists())
        self.assertFalse(any(MAIN.rglob("*.apk")))

    def test_drawables_are_source(self):
        self.assertFalse(any(MAIN.rglob("*.webp")))
        self.assertFalse(any(MAIN.rglob("*.png")))
        self.assertTrue((MAIN / "res/drawable/boom_cancel.xml").exists())

    def test_notice_files(self):
        for f in ("LICENSE", "LICENSES/Apache-2.0.txt", "LICENSES/cppjieba-MIT.txt", "LICENSES/jieba-MIT.txt"):
            self.assertTrue((ROOT / f).is_file())

    def test_signing_is_opt_out_and_has_no_debug_fallback(self):
        gradle = (ROOT / "bridge/build.gradle.kts").read_text(encoding="utf-8")
        self.assertIn('providers.gradleProperty("hyperportal.unsigned")', gradle)
        self.assertIn('if (!unsignedBuild) create("release")', gradle)
        self.assertNotIn('signingConfigs.getByName("debug")', gradle)

    def test_standalone_input(self):
        gradle = (ROOT / "bridge/build.gradle.kts").read_text(encoding="utf-8")
        self.assertIn('java.srcDir("../aes/src")', gradle)
        self.assertIn('java.srcDir("../shared/src/main/java")', gradle)
        self.assertNotIn('smali_project', gradle)
