#!/bin/bash
# Proves on an emulator that a version says its update is done, and that a tap on that brings the person back
# (docs/specs/screens/shell.md, "After the install"; docs/guides/release.md, "The trial").
#
#   tooling/release/notice.sh v0.15.1              the emulator is already on 0.15.1; its published file is used
#   tooling/release/notice.sh v0.15.1 albayt.apk   the same, with a file that is not published yet
#
# Android 17 opens the app again by itself when it was on screen as the install ended, and nothing is said then:
# the trial's own update shows no notice. So here the app is left first, and the version's file is installed over
# itself. Android tells the app that it was replaced, as it does after the app's own update, and the app stays
# closed, as it does on a phone that never opens it again. The version must then say «اكتمل تحديث البيت» with its
# own number, and a tap on that must open the app.
#
# tooling/release/trial.sh runs this after the update. It builds nothing and needs no key.
set -euo pipefail

usage="usage: notice.sh v0.15.1 [albayt.apk]"
tag="${1:?$usage}"
file="${2:-}"
version="${tag#v}"
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "'$tag' is not a version tag" >&2; exit 2; }

adb="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
serial="${ANDROID_SERIAL:-$("$adb" devices | awk 'NR > 1 && $2 == "device" { print $1; exit }')}"
# It installs over the app and presses the phone's keys: an emulator only, never a person's phone.
[[ "$serial" == emulator-* ]] || { echo "This runs on an emulator only (found: '${serial:-nothing}')" >&2; exit 2; }
export ANDROID_SERIAL="$serial"

installed() { "$adb" shell dumpsys package app.albayt | sed -n 's/^ *versionName=//p' | head -1; }
notices() { "$adb" shell dumpsys notification --noredact | grep -c 'NotificationRecord.*pkg=app.albayt .*channel=updates' || true; }

now="$(installed)"
[[ "$now" == "$version" ]] || { echo "The emulator is on '${now:-no version}', not on $version" >&2; exit 2; }
maestro="$(command -v maestro || echo "$HOME/.maestro/bin/maestro")"
[[ -x "$maestro" ]] || { echo "Maestro is not installed (https://maestro.mobile.dev)" >&2; exit 1; }

here="$(cd "$(dirname "$0")" && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
if [[ -z "$file" ]]; then
    gh release download "$tag" --repo Besoabulubbad/albayt --pattern albayt.apk --dir "$work"
    file="$work/albayt.apk"
fi

# A person who lets the app notify, has it open, and leaves it. Opening it takes away what the notification said.
"$adb" shell pm grant app.albayt android.permission.POST_NOTIFICATIONS
"$adb" shell am start -n app.albayt/.MainActivity > /dev/null 2>&1
sleep 5
"$adb" shell input keyevent KEYCODE_HOME
sleep 3
[[ "$(notices)" == 0 ]] || { echo "The update's notification is still there with the app just opened" >&2; exit 1; }

"$adb" install -r "$file" > /dev/null
[[ "$(installed)" == "$version" ]] || { echo "The file is not $version" >&2; exit 2; }

# As the app writes a version: «٠٫١٥٫١».
said="$(printf '%s' "$version" | perl -CS -Mutf8 -pe 'tr/0-9./٠-٩٫/')"
"$adb" shell cmd statusbar expand-notifications
"$maestro" --device "$serial" test -e SAID="$said" "$here/notice-flow.yaml" || {
    echo "AFTER AN UPDATE THE NOTICE WAS NOT THERE, or its tap did not open the app ($version)" >&2
    exit 1
}
[[ "$(notices)" == 0 ]] || { echo "The notice is still there with the app open" >&2; exit 1; }
echo "$version says that its update is done, and a tap on that opens the app."
