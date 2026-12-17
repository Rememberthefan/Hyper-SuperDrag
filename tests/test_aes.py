"""Run with: python -m unittest discover -s tests -v."""
import subprocess
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


class LongPressTests(unittest.TestCase):
    def test_scroll_cancels_hold_until_next_down(self):
        with tempfile.TemporaryDirectory(prefix="hyperportal-gesture-") as directory:
            subprocess.run([
                "javac", "-encoding", "utf-8", "--release", "11", "-d", directory,
                str(ROOT / "aes/src/dev/dragshare/catcher/LongPressGate.java"),
                str(ROOT / "tests/java/dev/dragshare/catcher/LongPressGateTest.java"),
            ], check=True, capture_output=True, text=True)
            result = subprocess.run([
                "java", "-cp", directory, "dev.dragshare.catcher.LongPressGateTest",
            ], check=True, capture_output=True, text=True)
            self.assertIn("9 regression checks passed", result.stdout)
