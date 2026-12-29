#!/bin/bash
# Makes the small app file with which Google is shown that the app's id, app.albayt, is ours: it holds the words the
# console gives, and is signed with the key that signs the app on GitHub (docs/guides/google-play.md, "The id and its key").
#
#   tooling/store/proof.sh <a file that holds the console's words> <proof.apk>
#
# The release key is named through the environment, as for a release. The file has no code, and is for the console alone.
set -euo pipefail
words="${1:?a file that holds the words the console gave}" out="${2:?where the proof goes}"
: "${ALBAYT_KEYSTORE:?the release key}" "${ALBAYT_KEYSTORE_PASSWORD:?its password}" "${ALBAYT_KEY_ALIAS:?its name}"
[[ -s "$words" ]] || { echo "$words is empty" >&2; exit 2; }
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
tools="$(ls -d "$sdk"/build-tools/*/ | grep -v -- '-rc' | sort -V | tail -1)"
platform="$(ls -d "$sdk"/platforms/android-[0-9]*/ | sort -V | tail -1)android.jar"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
mkdir "$work/assets"
cp "$words" "$work/assets/adi-registration.properties"
cat > "$work/AndroidManifest.xml" <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="app.albayt"
    android:versionCode="1" android:versionName="0.0.1">
    <application android:hasCode="false" android:label="albayt" />
</manifest>
XML
"${tools}aapt2" link -o "$work/bare.apk" -I "$platform" --manifest "$work/AndroidManifest.xml" -A "$work/assets" \
    --min-sdk-version 26 --target-sdk-version 37
"${tools}zipalign" -f 4 "$work/bare.apk" "$work/even.apk"
passwords=(--ks-pass env:ALBAYT_KEYSTORE_PASSWORD)
[[ -z "${ALBAYT_KEY_PASSWORD:-}" ]] || passwords+=(--key-pass env:ALBAYT_KEY_PASSWORD)
"${tools}apksigner" sign --ks "$ALBAYT_KEYSTORE" --ks-key-alias "$ALBAYT_KEY_ALIAS" "${passwords[@]}" \
    --out "$out" "$work/even.apk"
rm -f "$out.idsig"
# What it holds is what was given, to the letter, and the key is the app's.
unzip -p "$out" assets/adi-registration.properties | cmp - "$words"
"$(dirname "$0")/../release/signer.sh" "$out"
echo "$out"
