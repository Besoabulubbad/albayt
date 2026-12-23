#!/bin/bash
# Runs the scripted flows (docs/testing/README.md, "How the device tests are run") against the phone or emulator that adb sees.
# The app must be installed first: ./gradlew :app:android:installDirectDebug
# With more than one device connected, set ANDROID_SERIAL.
#   tooling/flows/run.sh            every flow
#   tooling/flows/run.sh smoke      one flow
set -euo pipefail
cd "$(dirname "$0")"
maestro=$(command -v maestro || echo "$HOME/.maestro/bin/maestro")
[ -x "$maestro" ] || { echo "Maestro is not installed: https://maestro.mobile.dev" >&2; exit 1; }
device=()
[ -n "${ANDROID_SERIAL:-}" ] && device=(--device "$ANDROID_SERIAL")
if [ $# -gt 0 ]; then exec "$maestro" "${device[@]}" test "$1.yaml"; fi
exec "$maestro" "${device[@]}" test .
