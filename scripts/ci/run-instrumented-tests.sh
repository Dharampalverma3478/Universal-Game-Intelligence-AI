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

if [[ "$instrumentation_status" -ne 0 ]] || ! grep -q 'INSTRUMENTATION_CODE: 0' <<< "$instrumentation_output"; then
  echo "Instrumentation tests did not finish successfully."
  exit 1
fi
if ! grep -Eq 'OK \([1-9][0-9]* tests?\)' <<< "$instrumentation_output"; then
  echo "No executed instrumentation tests were reported."
  exit 1
fi
