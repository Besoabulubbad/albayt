#!/bin/bash
# Tries the store's version on an emulator as the store would give it to a person (docs/guides/google-play.md).
#
#   BUNDLETOOL=<bundletool.jar> tooling/store/trial.sh <folder>/albayt-0.22.0.aab [v0.19.1]
#
# The store makes small app files out of the uploaded one, for each kind of phone, and signs them with the release key.
# Google's own tool does the same here, for the emulator at hand. The published version (the one everyone has, or the one
# named) is installed first and a person's things are made in it; the store's goes over it, and must keep them. Then the
# drives of the main page, the settings and the radio.
# The release key is named through the environment, as for a release.
set -euo pipefail
bundle="${1:?usage: trial.sh <albayt-0.22.0.aab> [v0.19.1]}" from="${2:-}"
: "${BUNDLETOOL:?the path of bundletool.jar}" "${ALBAYT_KEYSTORE:?the release key}" "${ALBAYT_KEYSTORE_PASSWORD:?}" "${ALBAYT_KEY_ALIAS:?}"
here="$(cd "$(dirname "$0")" && pwd)"
adb="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
serial="${ANDROID_SERIAL:-$("$adb" devices | awk 'NR > 1 && $2 == "device" { print $1; exit }')}"
# It removes the app and everything it kept: an emulator only, never a person's phone.
[[ "$serial" == emulator-* ]] || { echo "This runs on an emulator only (found: '${serial:-nothing}')" >&2; exit 2; }
export ANDROID_SERIAL="$serial"
version="$(basename "$bundle" .aab | sed -e 's/^albayt-//' -e 's/-trial$//')"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
(umask 077; printf %s "$ALBAYT_KEYSTORE_PASSWORD" > "$work/password")
java -jar "$BUNDLETOOL" build-apks --bundle="$bundle" --output="$work/albayt-$version.apks" --connected-device \
    --adb="$adb" --device-id="$serial" --ks="$ALBAYT_KEYSTORE" --ks-key-alias="$ALBAYT_KEY_ALIAS" \
    --ks-pass="file:$work/password" --key-pass="file:$work/password" > "$work/apks.log" 2>&1 || { cat "$work/apks.log"; exit 1; }
rm -f "$work/password"
unzip -q "$work/albayt-$version.apks" -d "$work/served"
"$here/../release/signer.sh" "$(ls "$work"/served/splits/base-master*.apk | head -1)"
echo "For this emulator the store would serve $(cat "$work"/served/splits/*.apk | wc -c | tr -d ' ') bytes in $(ls "$work"/served/splits/*.apk | wc -l | tr -d ' ') files."
"$here/../release/kept.sh" ${from:+"$from"} "$work/albayt-$version.apks"
"$adb" logcat -c
for flow in smoke settings radio; do
    "$here/../flows/run.sh" "$flow" > "$work/$flow.log" 2>&1 || { cat "$work/$flow.log"; echo "THE DRIVE $flow FAILED" >&2; exit 1; }
done
! "$adb" logcat -d -b crash | grep -q "app.albayt" || { "$adb" logcat -d -b crash | tail -40; echo "THE APP CRASHED" >&2; exit 1; }
echo "The store's $version: a person's things kept, three drives passed, no crash."
