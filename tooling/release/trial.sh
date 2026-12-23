#!/bin/bash
# Tries a candidate on a running emulator before it becomes the newest version (ADR 0041; docs/guides/release.md).
#
#   tooling/release/trial.sh v0.1.1          install a build one patch older that asks the candidate's small file
#   tooling/release/trial.sh v0.1.1 --early  the same, with the candidate in the earlier place only (ADR 0043): the
#                                            app is offered it once «النسخ المبكرة» is turned on in الإعدادات
#   tooling/release/trial.sh v0.1.1 --ended  after the update was done on the emulator: fail unless it ended on it
#
# It needs the signing key on this machine (ALBAYT_KEYSTORE and its three companions in the environment).
set -euo pipefail

tag="${1:?usage: trial.sh v0.1.1 [--early | --ended]}"
version="${tag#v}"
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "'$tag' is not a version tag" >&2; exit 2; }

adb="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
serial="${ANDROID_SERIAL:-$("$adb" devices | awk 'NR > 1 && $2 == "device" { print $1; exit }')}"
# The trial removes the app and everything it kept: an emulator only, never a person's phone.
[[ "$serial" == emulator-* ]] || { echo "The trial runs on an emulator only (found: '${serial:-nothing}')" >&2; exit 2; }
export ANDROID_SERIAL="$serial"

installed() { "$adb" shell dumpsys package app.albayt | sed -n 's/^ *versionName=//p' | head -1; }

if [[ "${2:-}" == "--ended" ]]; then
    now="$(installed)"
    [[ "$now" == "$version" ]] || { echo "The emulator is on '${now:-no version}', not on $version" >&2; exit 1; }
    echo "The emulator updated itself to $version."
    exit 0
fi

: "${ALBAYT_KEYSTORE:?Name the signing key: ALBAYT_KEYSTORE, ALBAYT_KEYSTORE_PASSWORD, ALBAYT_KEY_ALIAS, ALBAYT_KEY_PASSWORD}"

# One patch below the candidate, so the app on the emulator is older than it and is offered it.
IFS=. read -r major minor patch <<< "$version"
if (( patch > 0 )); then older="$major.$minor.$((patch - 1))"
elif (( minor > 0 )); then older="$major.$((minor - 1)).999"
elif (( major > 0 )); then older="$((major - 1)).999.999"
else echo "Nothing is older than $version" >&2; exit 2
fi

root="$(cd "$(dirname "$0")/../.." && pwd)"
feed="https://github.com/Besoabulubbad/albayt/releases/download/$tag/latest.json"
if [[ "${2:-}" == "--early" ]]; then
    # The place everyone asks stays the published one; the candidate is what the earlier place offers.
    place="-Palbayt.updateFeedEarly=$feed"
    how="Turn on «النسخ المبكرة» in الإعدادات, update"
else
    place="-Palbayt.updateFeed=$feed"
    how="Update"
fi
echo "Building $older, which asks $feed"
(cd "$root" && ./gradlew :app:android:assembleDirectRelease -Palbayt.version="$older" "$place" --console=plain -q)
apk="$(ls "$root"/app/android/build/outputs/apk/direct/release/*.apk | head -1)"

"$adb" uninstall app.albayt > /dev/null 2>&1 || true
"$adb" install "$apk" > /dev/null
"$adb" shell am start -n app.albayt/.MainActivity > /dev/null
echo "The emulator runs $(installed). $how it from the app, then: tooling/release/trial.sh $tag --ended"
