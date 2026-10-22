"""Check the R8 metadata that Google Play reads from a release app bundle."""

import argparse
import json
import math
import zipfile
from pathlib import Path


def check_bundle(bundle: Path) -> dict[str, float]:
    with zipfile.ZipFile(bundle) as archive:
        metadata = json.loads(archive.read("BUNDLE-METADATA/com.android.tools/r8.json"))
        mapping = archive.getinfo("BUNDLE-METADATA/com.android.tools.build.obfuscation/proguard.map")
        if mapping.file_size == 0:
            raise ValueError("The release bundle has no retrace mapping")

    options = metadata["options"]
    for name in ("isObfuscationEnabled", "isOptimizationsEnabled", "isShrinkingEnabled"):
        if options.get(name) is not True:
            raise ValueError(f"R8 option is disabled: {name}")
    if options.get("isDebugModeEnabled") is not False:
        raise ValueError("R8 compiled the bundle in debug mode")

    scores = {}
    for label, key in (
        ("Obfuscation", "noObfuscationPercentage"),
        ("Optimization", "noOptimizationPercentage"),
        ("Shrinking", "noShrinkingPercentage"),
    ):
        retained = metadata["stats"][key]
        if isinstance(retained, bool) or not isinstance(retained, (int, float)):
            raise ValueError(f"Invalid R8 statistic: {key}")
        if not math.isfinite(retained) or not 0 <= retained <= 100:
            raise ValueError(f"Invalid R8 percentage: {key}")
        score = 100 - retained
        if score < 25:
            raise ValueError(f"{label} is below 25%: {score:.2f}%")
        scores[label] = score
    return scores


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("bundle", type=Path)
    args = parser.parse_args()
    for name, value in check_bundle(args.bundle).items():
        print(f"{name}: {value:.2f}%")
