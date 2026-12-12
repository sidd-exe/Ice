"""Report actual Gradle outputs, including test failures, in the Actions summary."""
import json
import os
import shutil
import xml.etree.ElementTree as ET
from pathlib import Path

build = Path("app/build")
sha = os.environ["GITHUB_SHA"][:8]
print(f"## Ice · build {os.environ['GITHUB_RUN_NUMBER']} · `{sha}`\n")
suites = [ET.parse(p).getroot() for p in (build / "test-results/testDebugUnitTest").glob("TEST-*.xml")]
if suites:
    total, failures, errors, skipped = (
        sum(int(s.get(key, "0")) for s in suites)
        for key in ("tests", "failures", "errors", "skipped")
    )
    print(f"**Unit tests:** {total - failures - errors - skipped}/{total} passed, "
          f"{failures + errors} failed, {skipped} skipped.\n")
else:
    print("Unit test results unavailable.\n")

metadata = build / "outputs/apk/debug/output-metadata.json"
if metadata.exists() and os.environ.get("BUILD_APK") == "true":
    apk, = json.loads(metadata.read_text())["elements"]
    source = metadata.parent / apk["outputFile"]
    target = Path("dist") / f"Ice-{apk['versionName']}-{sha}.apk"
    target.parent.mkdir(exist_ok=True)
    shutil.copyfile(source, target)
    size = target.stat().st_size
    print(f"**Ice Dev:** `{target.name}` · {size / 2**20:.2f} MiB ({size} bytes)  ")
    baseline = os.environ.get("APK_BASELINE_BYTES", "")
    if baseline.isdigit() and int(baseline) > 0:
        print(f"Change from reference APK: {size / int(baseline) - 1:+.1%}  ")
    print(f"Android 16+ · `{os.environ['SIGNING']}`  ")
    print("Download and unzip the APK artifact below. Artifacts expire after 14 days.")
