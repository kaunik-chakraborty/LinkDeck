import copy
import json
import tempfile
import unittest
import zipfile
from pathlib import Path

from check_release_optimization import check_bundle


class ReleaseOptimizationTest(unittest.TestCase):
    def setUp(self):
        self.metadata = {
            "options": {
                "isObfuscationEnabled": True,
                "isOptimizationsEnabled": True,
                "isShrinkingEnabled": True,
                "isDebugModeEnabled": False,
            },
            "stats": {
                "noObfuscationPercentage": 10,
                "noOptimizationPercentage": 15,
                "noShrinkingPercentage": 20,
            },
        }

    def check(self, metadata, mapping=b"Example -> a:\n"):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "release.aab"
            with zipfile.ZipFile(path, "w") as archive:
                if metadata is not None:
                    archive.writestr("BUNDLE-METADATA/com.android.tools/r8.json", json.dumps(metadata))
                if mapping is not None:
                    archive.writestr("BUNDLE-METADATA/com.android.tools.build.obfuscation/proguard.map", mapping)
            return check_bundle(path)

    def test_reports_complement_of_retained_percentages(self):
        self.assertEqual(self.check(self.metadata), {"Obfuscation": 90, "Optimization": 85, "Shrinking": 80})

    def test_rejects_unoptimized_bundle_without_metadata(self):
        with self.assertRaises(KeyError):
            self.check(None)

    def test_rejects_disabled_optimization_and_debug_mode(self):
        for key, value in self.metadata["options"].items():
            metadata = copy.deepcopy(self.metadata)
            metadata["options"][key] = not value
            with self.subTest(key=key), self.assertRaises(ValueError):
                self.check(metadata)

    def test_rejects_scores_below_threshold_and_invalid_statistics(self):
        for key in self.metadata["stats"]:
            for value in (76, -1, 101, float("nan"), float("inf"), True, "10"):
                metadata = copy.deepcopy(self.metadata)
                metadata["stats"][key] = value
                with self.subTest(key=key, value=value), self.assertRaises(ValueError):
                    self.check(metadata)

    def test_requires_nonempty_retrace_mapping(self):
        for mapping in (None, b""):
            with self.subTest(mapping=mapping), self.assertRaises((KeyError, ValueError)):
                self.check(self.metadata, mapping)
