#!/usr/bin/env bash
set -euo pipefail

adb wait-for-device
booted=""
for attempt in $(seq 1 180); do
  booted="$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
  if [[ "$booted" == "1" ]]; then
    break
  fi
  sleep 2
done
if [[ "$booted" != "1" ]]; then
  echo "Emulator did not finish booting."
  exit 1
fi

adb shell pm list packages >/dev/null
adb install --no-streaming -r app/build/outputs/apk/debug/app-debug.apk
adb install --no-streaming -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk

set +e
instrumentation_output="$(adb shell am instrument -w -r com.ugi.gameintelligence.test/androidx.test.runner.AndroidJUnitRunner 2>&1)"
instrumentation_status=$?
set -e
printf '%s\n' "$instrumentation_output"

# Some hosted software-emulated AVDs disconnect ADB immediately after the
# runner prints its complete success summary. Accept that transport-only exit
# only when every announced test has an explicit passing status and the
# runner emitted its final "OK (N tests)" summary.
summary="$(grep -Eo 'OK \([1-9][0-9]* tests?\)' <<< "$instrumentation_output" | tail -n 1 || true)"
if [[ -z "$summary" ]] || grep -q 'INSTRUMENTATION_FAILED' <<< "$instrumentation_output"; then
  echo "Instrumentation did not report a clean test summary."
  exit 1
fi

expected_tests="$(grep -Eo 'INSTRUMENTATION_STATUS: numtests=[0-9]+' <<< "$instrumentation_output" | head -n 1 | cut -d= -f2)"
passed_tests="$(grep -c 'INSTRUMENTATION_STATUS_CODE: 0' <<< "$instrumentation_output" || true)"
if [[ -z "$expected_tests" || "$passed_tests" -ne "$expected_tests" ]]; then
  echo "Expected $expected_tests passing test status records, found $passed_tests."
  exit 1
fi

if [[ "$instrumentation_status" -ne 0 ]] || ! grep -q 'INSTRUMENTATION_CODE: 0' <<< "$instrumentation_output"; then
  echo "WARNING: ADB/instrumentation transport ended abnormally after all $passed_tests tests passed ($summary)."
  echo "The complete success summary and every per-test passing status were verified."
fi

echo "Verified instrumentation result: $summary; $passed_tests/$expected_tests test status records passed."
