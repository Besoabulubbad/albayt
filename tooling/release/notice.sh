#!/bin/bash
# Proves on an emulator that a version says its update is done, that this comes up over the screen, and that a tap
# on it brings the person back (docs/specs/screens/shell.md, "After the install"; docs/guides/release.md, "The
# trial").
#
#   tooling/release/notice.sh v0.15.1              the emulator is already on 0.15.1; its published file is used
#   tooling/release/notice.sh v0.15.1 albayt.apk   the same, with a file that is not published yet
#
# Android 17 opens the app again by itself when it was in front as the install ended, and nothing is said then:
# the trial's own update shows no notice. So here the app is left first, and the version's file is installed over
# itself. Android tells the app that it was replaced, as it does after the app's own update, and the app stays
# closed, as it does on a phone that never opens it again. The version must then say «اكتمل تحديث البيت» with its
# own number, over the screen, and a tap on that must open the app.
#
# The notice comes up over the screen only for an update the person asked for with «ثبّت», which the app knows by
# Android's own word that the app itself was the installer. `-i app.albayt` has Android keep that word for this
# install too. Without it, as when a developer installs over the app, the notice waits in the shade.
#
# A version from before 27 December 2026 (0.19.0 and older) has no notice that comes up, and fails here.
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

# A phone in Arabic writes some of its numbers in Arabic digits, «id=٤١٠٠ importance=٤»: they are read as 4100 and 4.
told() { "$adb" shell "$@" | perl -CSD -Mutf8 -pe 'tr/٠-٩/0-9/'; }
installed() { told dumpsys package app.albayt | sed -n 's/^ *versionName=//p' | head -1; }
# The update's one notification, as Android holds it now (its number is UpdateNotifications.ID); nothing when it is
# not there.
notice() { told dumpsys notification --noredact | grep 'NotificationRecord.*pkg=app.albayt .*id=4100 ' | head -1 || true; }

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
[[ -z "$(notice)" ]] || { echo "The update's notification is still there with the app just opened" >&2; exit 1; }

moment="$(told date +%s | tr -d '\r').000"
"$adb" install -r -i app.albayt "$file" > /dev/null
[[ "$(installed)" == "$version" ]] || { echo "The file is not $version" >&2; exit 2; }

# Where Android could open the app again by itself, the notice first gives it four seconds to.
for _ in $(seq 1 20); do
    record="$(notice)"
    [[ -n "$record" ]] && break
    sleep 1
done
[[ -n "$record" ]] || { echo "AFTER AN UPDATE THE NOTICE WAS NOT THERE ($version)" >&2; exit 1; }
# It comes up over the screen (importance 4, high), by its channel and by Android's own record of it, and without a
# sound; and the phone's own journal says that it did come up.
[[ "$record" == *"importance=4 "* && "$record" == *"channel=updates-done "* && "$record" == *"sound=null"* ]] || {
    echo "THE NOTICE DOES NOT COME UP OVER THE SCREEN, or not in silence: $record" >&2
    exit 1
}
told dumpsys notification | grep "mId='updates-done'" | grep -q 'mImportance=4' || {
    echo "THE NOTICE'S CHANNEL DOES NOT LET IT COME UP OVER THE SCREEN" >&2
    exit 1
}
sleep 2
"$adb" logcat -b events -d -v epoch -T "$moment" -s sysui_heads_up_status |
    perl -CSD -Mutf8 -pe 'tr/٠-٩/0-9/' | grep -q '|app\.albayt|4100|.*,1\]' || {
    echo "THE NOTICE DID NOT COME UP OVER THE SCREEN, though its channel lets it" >&2
    exit 1
}

# As the app writes a version: «٠٫١٥٫١».
said="$(printf '%s' "$version" | perl -CS -Mutf8 -pe 'tr/0-9./٠-٩٫/')"
"$adb" shell cmd statusbar expand-notifications
"$maestro" --device "$serial" test -e SAID="$said" "$here/notice-flow.yaml" || {
    echo "THE NOTICE DOES NOT SAY WHAT IT SHOULD, or its tap did not open the app ($version)" >&2
    exit 1
}
[[ -z "$(notice)" ]] || { echo "The notice is still there with the app open" >&2; exit 1; }
echo "$version says over the screen that its update is done, and a tap on that opens the app."
