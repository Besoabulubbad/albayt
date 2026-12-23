#!/bin/bash
# Fails unless an app file is signed by our key and by no other (ADR 0010). A phone refuses anything else, and so do
# we. The key's public fingerprint is in signing-certificate.sha256, beside this script.
#   tooling/release/signer.sh app/android/build/release/albayt.apk
set -euo pipefail
apk="${1:?usage: signer.sh <app file>}"
here="$(cd "$(dirname "$0")" && pwd)"
tools="${ANDROID_HOME:-$HOME/Library/Android/sdk}/build-tools"
apksigner="$(ls -d "$tools"/*/ | sort -V | tail -1)apksigner"
ours="$(tr -d '[:space:]' < "$here/signing-certificate.sha256")"
report="$("$apksigner" verify --verbose --print-certs "$apk")"
signers="$(sed -n 's/^Number of signers: //p' <<< "$report")"
found="$(grep -o 'certificate SHA-256 digest: [0-9a-f]*' <<< "$report" | sed 's/.*: //' | sort -u)"
[[ "$signers" == 1 && "$found" == "$ours" ]] || {
    echo "Not signed by our key alone. Signers: ${signers:-none}. Found: ${found:-nothing}. Ours: $ours" >&2
    exit 1
}
echo "Signed by our key: $ours"
