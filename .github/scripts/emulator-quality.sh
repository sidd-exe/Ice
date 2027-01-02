#!/usr/bin/env bash
set -euo pipefail

./gradlew connectedGithubDebugAndroidTest
./gradlew installGithubDebug

for i in 1 2 3; do
  adb shell am start -S -W -n com.savagetomato.ice.debug/com.savagetomato.ice.MainActivity |
    tr -d '\r' | awk '/^TotalTime:/ {print $2}' >> starts.txt
done

test "$(grep -Ec '^[0-9]+$' starts.txt)" -eq 3
median=$(sort -n starts.txt | sed -n '2p')
echo "API 36 emulator · median cold process start (3 samples): $median ms" >> "$GITHUB_STEP_SUMMARY"
if [[ "${LIMIT_MS:-}" =~ ^[0-9]+$ ]] && (( median > LIMIT_MS )); then
  echo "::error::Median startup exceeded $LIMIT_MS ms"
  exit 1
fi
