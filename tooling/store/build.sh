#!/bin/bash
# Makes the file that is uploaded to Google Play, and refuses one that should not go there (docs/guides/google-play.md).
#
#   tooling/store/build.sh 0.22.0 <where it goes>            the file to upload, from a commit of main
#   tooling/store/build.sh 0.22.0 <where it goes> --trial    from any tree, to be tried and never uploaded
#
# The upload key is named through the environment as the release key is for a release (docs/guides/release.md):
# ALBAYT_KEYSTORE, ALBAYT_KEYSTORE_PASSWORD, ALBAYT_KEY_ALIAS, ALBAYT_KEY_PASSWORD. It is not the release key: Google
# signs what phones download, and this one only shows Google that the file is ours.
set -euo pipefail
cd "$(dirname "$0")/../.."
version="${1:?usage: build.sh 0.22.0 <where it goes> [--trial]}" to="${2:?where the file goes}" trial="${3:-}"
[[ "$version" =~ ^([0-9]+)\.([0-9]+)\.([0-9]+)$ ]] || { echo "'$version' is not a version" >&2; exit 2; }
number=$((BASH_REMATCH[1] * 1000000 + BASH_REMATCH[2] * 1000 + BASH_REMATCH[3]))
[[ -z "$trial" || "$trial" == --trial ]] || { echo "'$trial' is not --trial" >&2; exit 2; }
: "${ALBAYT_KEYSTORE:?the upload key}" "${ALBAYT_KEYSTORE_PASSWORD:?its password}" "${ALBAYT_KEY_ALIAS:?its name}"
repo=Besoabulubbad/albayt
here=tooling/store
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
no() { echo "NOT FOR THE STORE: $*" >&2; exit 1; }

if [[ -z "$trial" ]]; then
    git fetch -q origin main
    [[ -z "$(git status --porcelain)" ]] || no "the tree has changes that no commit holds"
    git merge-base --is-ancestor HEAD origin/main || no "this commit is not on main"
    [[ -f app/android/google-services.json ]] || no "app/android/google-services.json is missing: the file would count nothing and report no crash"
fi

python3 -I "$here/words.py" > "$work/words" || no "the words of its page: see above"

# Between everyone's version and the early one that holds the live (ADR 0061): a phone may come from the first, and is
# never taken from the second.
code() { sed -n 's/.*"versionCode": *\([0-9][0-9]*\).*/\1/p' "$1" | head -1; }
gh release download --repo "$repo" --pattern latest.json --dir "$work/everyone"
gh release download early --repo "$repo" --pattern latest.json --dir "$work/early"
everyone="$(code "$work/everyone/latest.json")" early="$(code "$work/early/latest.json")"
(( number > everyone )) || no "$number is not above $everyone, which everyone has: nobody could move to it"
if grep -q '"earlyOnly": *true' "$work/early/latest.json" && (( number >= early )); then
    no "$number is not below $early, the early version with the live: the store would take the live from its phones"
fi

leave=()
[[ -z "$trial" ]] || leave=(-x :app:android:uploadCrashlyticsMappingFilePlayRelease)
./gradlew -q :app:android:bundlePlayRelease :app:android:assemblePlayRelease :app:android:checkPlayReleaseStoreRules \
    -Palbayt.version="$version" ${leave[@]+"${leave[@]}"}
bundle=app/android/build/outputs/bundle/playRelease/android-play-release.aab
apk=app/android/build/outputs/apk/play/release/android-play-release.apk

# What the file says of itself and asks of a phone, all of it. A new permission is a new line of permissions.txt, and a
# question in Google's forms to answer again.
aapt2="$(ls -d "${ANDROID_HOME:-$HOME/Library/Android/sdk}"/build-tools/*/ | sort -V | tail -1)aapt2"
"$aapt2" dump badging "$apk" > "$work/badging"
grep -q "^package: name='app.albayt' versionCode='$number' versionName='$version'" "$work/badging" ||
    no "it is $(head -1 "$work/badging")"
"$aapt2" dump permissions "$apk" | sed -n "s/^uses-permission: name='\(.*\)'.*/\1/p" | sort > "$work/asked"
diff <(grep -v '^#' "$here/permissions.txt" | sort) "$work/asked" > "$work/differ" ||
    no "what it asks of a phone is not what $here/permissions.txt lists:"$'\n'"$(cat "$work/differ")"

# The upload key, and no other.
ours="$(tr -d '[:space:]' < "$here/upload-certificate.sha256")"
signer="$(keytool -printcert -jarfile "$bundle" | sed -n 's/^.*SHA256: //p' | tr -d ':' | tr '[:upper:]' '[:lower:]' | sort -u)"
[[ "$signer" == "$ours" ]] || no "it is signed by ${signer:-nobody}, and the upload key is $ours"

mkdir -p "$to"
cp "$bundle" "$to/albayt-$version${trial:+-trial}.aab"
echo "$to/albayt-$version${trial:+-trial}.aab"
echo "  version $version, number $number: above $everyone (everyone), below $early (early versions)"
echo "  $(git rev-parse --short HEAD)${trial:+, with what is in the tree}, $(stat -f %z "$bundle" 2> /dev/null || stat -c %s "$bundle") bytes"
echo "  sha256 $(shasum -a 256 "$bundle" | cut -d' ' -f1)"
