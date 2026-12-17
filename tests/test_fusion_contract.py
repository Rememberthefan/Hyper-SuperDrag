"""Keep the full Portal rule table and verify the public entry points of the fusion APK."""
import hashlib
import json
import re
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path
from collections import Counter

ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / "bridge/src/main"
XPOSED = MAIN / "resources/META-INF/xposed"


class FusionContractTests(unittest.TestCase):
    def test_standalone_identity_and_visible_labels(self):
        android = "{http://schemas.android.com/apk/res/android}"
        config = (ROOT / "bridge/build.gradle.kts").read_text(encoding="utf-8")
        self.assertIn('applicationId = "dev.dragshare.fusion"', config)
        app = ET.parse(MAIN / "AndroidManifest.xml").find("application")
        strings = {item.get("name"): item.text for item in
                   ET.parse(MAIN / "res/values/strings.xml").findall("string")}
        self.assertEqual("@string/app_name", app.get(android+"label"))
        self.assertEqual("Hyper SuperDrag", strings["app_name"])
        self.assertEqual("Hyper SuperDrag · 文本分词", strings["process_text_label"])
        text = next(a for a in app.findall("activity")
                    if a.get(android+"name").endswith(".TextSegmentationActivity"))
        self.assertEqual("@string/process_text_label", text.get(android+"label"))
        self.assertEqual("@string/process_text_label", text.find("intent-filter").get(android+"label"))
        description = next(d for d in app.findall("meta-data") if d.get(android+"name") == "xposeddescription")
        self.assertTrue(description.get(android+"value").startswith(strings["app_name"] + " · "))
        ui = MAIN / "java/com/github/leaf/hyperportal/ui"
        self.assertIn("title = stringResource(R.string.app_name)", (ui / "HomePage.kt").read_text(encoding="utf-8"))

    def test_all_original_app_and_text_rules_are_identical(self):
        src = (ROOT / "aes/src/dev/dragshare/catcher/DragRules.java").read_text(encoding="utf-8")
        rows = re.findall(r'^\s*"([^"]+\|[^"]+)"', src, re.M)
        self.assertEqual(hashlib.sha256("\n".join(rows).encode()).hexdigest(),
                         "7b7bd89313ffa49df440faa0e75a9e0aef9acc6c966310957a439b4f033c4d95")
        self.assertEqual(Counter(r.split("|")[2] for r in rows),
                         dict(text=999, image=1026, file=22, video=13, web=36, compose=8, none=3))
        apps = {r.split("|")[0] for r in rows}
        self.assertEqual(len(apps), 149)
        scope = set((XPOSED / "scope.list").read_text(encoding="utf-8").splitlines())
        self.assertFalse(apps - scope)
        self.assertTrue({"system", "com.android.systemui", "com.xiaomi.aicr", "org.telegram.messenger",
                         "com.coolapk.market", "com.tencent.mm", "com.tencent.mobileqq", "com.sina.weibo",
                         "com.ss.android.ugc.aweme", "com.xingin.xhs", "com.netease.cloudmusic",
                         "tv.danmaku.bili", "com.zhihu.android"} <= scope)
        self.assertIn("staticScope=false", (XPOSED / "module.prop").read_text(encoding="utf-8"))

    def test_halo_search_and_conditional_apps_are_in_scope(self):
        router = (MAIN / "java/com/hyperhalo/core/IntentRouter.kt").read_text(encoding="utf-8")
        packages = set(re.findall(r'packageName = "([\w.]+)"', router))
        packages.update(re.findall(r'(?:ExpressAppSpec|CloudDriveAppSpec)\("[^"]+", "[^"]+", "([\w.]+)"', router))
        scope = (XPOSED / "scope.list").read_text(encoding="utf-8").splitlines()
        self.assertEqual(len(packages), 48)
        self.assertEqual(len(scope), len(set(scope)))
        self.assertFalse(packages - set(scope))
        self.assertIn("HaloTextTargets.forPayload(", (MAIN / "java/com/github/leaf/hyperportal/system/PortalSystemUiModule.java").read_text(encoding="utf-8"))

    def test_menu_keeps_dock_douyin_and_original_text_targets(self):
        rules = json.loads((MAIN / "assets/target_rules.json").read_text(encoding="utf-8"))
        keys = set(rules["defaultPinned"])
        self.assertTrue({"builtin:transfer_dock", "builtin:copy", "builtin:segment", "builtin:search",
                         "builtin:save", "builtin:share"} <= keys)
        self.assertIn("com.ss.android.ugc.aweme/com.ss.android.ugc.aweme.share.ui.SystemShareNewActivity", keys)
        self.assertTrue(any(r.get("package") == "com.ss.android.ugc.aweme" and not r.get("activityContains")
                            for r in rules["rules"]))
        android = "{http://schemas.android.com/apk/res/android}"
        manifest = ET.parse(MAIN / "AndroidManifest.xml")
        actions = [e.get(android+"name") for e in manifest.findall(".//activity/intent-filter/action")]
        self.assertIn("android.intent.action.PROCESS_TEXT", actions)
        self.assertEqual(manifest.find(".//provider").get(android+"authorities"), "dev.dragshare.fusion.files")

    def test_douyin_relay_receives_only_a_granted_stream(self):
        android = "{http://schemas.android.com/apk/res/android}"
        manifest = ET.parse(MAIN / "AndroidManifest.xml")
        relay = next(a for a in manifest.findall(".//activity") if a.get(android+"name").endswith(".MediaRelayActivity"))
        self.assertEqual("android.permission.STATUS_BAR_SERVICE", relay.get(android+"permission"))
        provider = next(p for p in manifest.findall(".//provider") if p.get(android+"name").endswith(".OutgoingFileProvider"))
        self.assertEqual("false", provider.get(android+"exported"))
        self.assertEqual("true", provider.get(android+"grantUriPermissions"))
        self.assertEqual("dev.dragshare.fusion.outgoing", provider.get(android+"authorities"))
        paths = ET.parse(MAIN / "res/xml/outgoing_paths.xml").getroot()
        self.assertEqual([("cache-path", "outgoing/")], [(e.tag, e.get("path")) for e in paths])
        src = (MAIN / "java/com/github/leaf/hyperportal/share/MediaRelayActivity.kt").read_text(encoding="utf-8")
        self.assertIn("putExtra(Intent.EXTRA_STREAM, uri)", src)
        self.assertIn("ClipData.Item(uri)", src)
        self.assertIn("FLAG_GRANT_READ_URI_PERMISSION", src)
        self.assertNotIn("Intent.EXTRA_TEXT", src)
        self.assertNotIn("FLAG_ACTIVITY_CLEAR_TOP", src)
