"""Regression checks for per-version release notes and version stamping."""
import copy
import importlib.util
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[2]
SPEC = importlib.util.spec_from_file_location("release_notes", ROOT / ".github/scripts/generate_release_notes.py")
NOTES = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(NOTES)


class ReleaseNotesTest(unittest.TestCase):
    def setUp(self):
        self.history = json.loads(NOTES.SOURCE.read_text())

    def test_only_current_changes_are_published(self):
        data = copy.deepcopy(self.history)
        data["entries"][0]["changes"] = ["Current-only change."]
        data["entries"][1]["changes"] = ["Historical-only change."]
        result = NOTES.release_notes(data, "3.3.0-dev.1")
        self.assertIn("Current-only change.", result)
        self.assertNotIn("Historical-only change.", result)
        self.assertIn("compare/v3.2.0...v3.3.0-dev.1", result)
        self.assertEqual(result.count(NOTES.FOOTER_LABEL), 1)
        self.assertEqual(result.count(data["instructions"]), 1)

    def test_preview_has_five_newest_versions_and_one_footer(self):
        text = NOTES.history_preview(self.history)
        headings = [line for line in text.splitlines() if line.startswith("## ")]
        self.assertEqual(len(headings), 5)
        self.assertIn("v3.3.0-dev.1 (preview)", headings[0])
        self.assertEqual(headings[-1], "## v3.2.0-dev.4")
        self.assertEqual(text.count(NOTES.FOOTER_LABEL), 1)

    def test_invalid_history_is_rejected_before_publication(self):
        cases = []
        data = copy.deepcopy(self.history); data["entries"][1]["version"] = data["entries"][0]["version"]; cases.append(data)
        data = copy.deepcopy(self.history); data["entries"][0]["previousVersion"] = "1.0.0"; cases.append(data)
        data = copy.deepcopy(self.history); data["entries"][1]["pending"] = True; cases.append(data)
        data = copy.deepcopy(self.history); data["entries"].append(copy.deepcopy(data["entries"][-1])); cases.append(data)
        data = copy.deepcopy(self.history); data["entries"][0]["changes"] = []; cases.append(data)
        data = copy.deepcopy(self.history); data["entries"][0]["changes"] = ["bad\nline"]; cases.append(data)
        for index, data in enumerate(cases):
            with self.subTest(case=index), self.assertRaises(ValueError):
                NOTES.release_notes(data, "3.3.0-dev.1")

    def test_stamp_changes_only_current_version_metadata_and_is_idempotent(self):
        data = copy.deepcopy(self.history)
        older = copy.deepcopy(data["entries"][1:])
        current_changes = copy.deepcopy(data["entries"][0]["changes"])
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "history.json"
            NOTES.stamp_history(data, "3.3.0-dev.2", path)
            first = path.read_bytes()
            NOTES.stamp_history(data, "3.3.0-dev.2", path)
            self.assertEqual(path.read_bytes(), first)
            stored = json.loads(path.read_text())
        self.assertFalse(stored["entries"][0]["pending"])
        self.assertEqual(stored["entries"][0]["version"], "3.3.0-dev.2")
        self.assertEqual(stored["entries"][0]["changes"], current_changes)
        self.assertEqual(stored["entries"][1:], older)
        with self.assertRaises(ValueError):
            NOTES.release_notes(stored, "3.3.0-dev.3")

    def test_stable_promotion_compares_with_previous_dev(self):
        data = copy.deepcopy(self.history)
        data["entries"][0]["version"] = "3.3.0"
        data["entries"][0]["previousVersion"] = "3.3.0-dev.2"
        data["entries"][0]["changes"] = ["Stable release of 3.3.0-dev.2."]
        data["entries"][1]["version"] = "3.3.0-dev.2"
        text = NOTES.release_notes(data, "3.3.0")
        self.assertIn("compare/v3.3.0-dev.2...v3.3.0", text)
        self.assertNotIn("Added support for Letterboxd", text)

    def test_actual_prepare_command_stamps_before_gradle_builds(self):
        config = json.loads((ROOT / ".releaserc").read_text())
        plugins = config["plugins"]
        prepare = next(item[1]["prepareCmd"] for item in plugins
                       if isinstance(item, list) and "prepareCmd" in item[1])
        assets = next(item[1]["assets"] for item in plugins
                      if isinstance(item, list) and item[0] == "@semantic-release/git")
        relative = Path("patches/src/main/resources/morphe/whats-new.json")
        self.assertIn(str(relative), assets)
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / relative).parent.mkdir(parents=True)
            (root / relative).write_text(json.dumps(self.history))
            scripts = root / ".github/scripts"; scripts.mkdir(parents=True)
            (scripts / "generate_release_notes.py").write_text((ROOT / ".github/scripts/generate_release_notes.py").read_text())
            (scripts / "generate_patches_readme.py").write_text("from pathlib import Path\nPath('readme-ran').touch()\n")
            gradle = root / "gradlew"
            gradle.write_text("#!/bin/sh\npython3 - <<'CHECK'\nimport json\nfrom pathlib import Path\np=Path('patches/src/main/resources/morphe/whats-new.json')\ne=json.loads(p.read_text())['entries'][0]\nassert e['version']=='3.3.0-dev.1' and not e['pending']\nPath('patches-list.json').write_text('{}')\nPath('gradle-ran').touch()\nCHECK\n")
            gradle.chmod(0o755)
            command = prepare.replace("${nextRelease.version}", "3.3.0-dev.1")
            env = dict(os.environ, GITHUB_REPOSITORY="mvaishak/letterboxd-morphe-patches", GITHUB_REF_NAME="dev", PYTHONDONTWRITEBYTECODE="1")
            subprocess.run(["/bin/sh", "-ec", command], cwd=root, env=env, check=True, capture_output=True)
            self.assertTrue((root / "gradle-ran").exists())
            self.assertTrue((root / "readme-ran").exists())


if __name__ == "__main__":
    unittest.main()
