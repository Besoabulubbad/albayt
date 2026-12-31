#!/bin/bash
# Runs the scripted flows (docs/testing/README.md, "How the device tests are run") against the phone or emulator that adb sees.
# The app must be installed first: ./gradlew :app:android:installDirectDebug
# With more than one device connected, set ANDROID_SERIAL.
#   tooling/flows/run.sh            every flow that a published build can run
#   tooling/flows/run.sh smoke      one flow
# A flow tagged `developer` needs a developer's build that its own head names (account.yaml: the stand-in for the
# service). It is left out of "every flow" and is run by its name.
set -euo pipefail
cd "$(dirname "$0")"
maestro=$(command -v maestro || echo "$HOME/.maestro/bin/maestro")
[ -x "$maestro" ] || { echo "Maestro is not installed: https://maestro.mobile.dev" >&2; exit 1; }
device=()
[ -n "${ANDROID_SERIAL:-}" ] && device=(--device "$ANDROID_SERIAL")
# Nothing sounds in the room and nothing listens to it: an emulator is made silent first, or nothing runs.
serial=${ANDROID_SERIAL:-$(adb get-serialno 2> /dev/null || true)}
[ -n "$serial" ] && ./quiet.sh "$serial"
# An empty list is spelled this way: the Mac's own bash (3.2) calls a plain "${device[@]}" unset and stops.
if [ $# -gt 0 ]; then exec "$maestro" ${device[@]+"${device[@]}"} test "$1.yaml"; fi
exec "$maestro" ${device[@]+"${device[@]}"} test --exclude-tags developer .
