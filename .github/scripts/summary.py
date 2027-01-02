"""Report actual Gradle outputs, including test failures, in the Actions summary."""
import os
import xml.etree.ElementTree as ET
from pathlib import Path

build = Path("app/build")
sha = os.environ["GITHUB_SHA"][:8]
print(f"## Ice · build {os.environ['GITHUB_RUN_NUMBER']} · `{sha}`\n")
suites = [
    ET.parse(p).getroot()
    for flavor in ("Github", "Fdroid")
    for p in (build / f"test-results/test{flavor}DebugUnitTest").glob("TEST-*.xml")
]
if suites:
    total, failures, errors, skipped = (
        sum(int(s.get(key, "0")) for s in suites)
        for key in ("tests", "failures", "errors", "skipped")
    )
    print(f"**Unit tests:** {total - failures - errors - skipped}/{total} passed, "
          f"{failures + errors} failed, {skipped} skipped.\n")
else:
    print("Unit test results unavailable.\n")
