#!/bin/bash
# Seals a copy of the key that signs the app, for Google alone to open, so that the store signs what phones download
# with the same key as the file on GitHub (ADR 0061; docs/guides/google-play.md, "The id and its key").
#
#   PEPK=<pepk.jar> tooling/store/seal-key.sh <encryption_public_key.pem> <sealed.zip>
#
# Google's own tool does the sealing (pepk.jar) with the public key the console gives; both are fetched from the
# console's page. The release key is named through the environment, as for a release. The key itself is written nowhere,
# and its password is given to the tool as a person would type it: it stands on no command line.
# **Only on the owner's word: this gives Google the key.**
set -euo pipefail
export SEAL_WITH="${1:?the public key the console gave}" SEALED="${2:?where the sealed copy goes}"
: "${PEPK:?the path of pepk.jar}" "${ALBAYT_KEYSTORE:?the release key}" "${ALBAYT_KEYSTORE_PASSWORD:?its password}" "${ALBAYT_KEY_ALIAS:?its name}"
[[ -f "$PEPK" && -f "$SEAL_WITH" && -f "$ALBAYT_KEYSTORE" ]] || { echo "one of the three files is not there" >&2; exit 2; }
[[ ! -e "$SEALED" ]] || { echo "$SEALED is there already" >&2; exit 2; }
export PEPK ALBAYT_KEYSTORE ALBAYT_KEYSTORE_PASSWORD ALBAYT_KEY_ALIAS
umask 077
expect -f - <<'E2'
log_user 0
set timeout 60
spawn java -jar $env(PEPK) --keystore $env(ALBAYT_KEYSTORE) --alias $env(ALBAYT_KEY_ALIAS) --output=$env(SEALED) \
    --include-cert --rsa-aes-encryption --encryption-key-path=$env(SEAL_WITH)
expect {
    -nocase "password" { send -- "$env(ALBAYT_KEYSTORE_PASSWORD)\r"; exp_continue }
    eof {}
    timeout { puts stderr "the tool did not end"; exit 1 }
}
exit [lindex [wait] 3]
E2
[[ -s "$SEALED" ]] || { echo "nothing was sealed" >&2; exit 1; }
unzip -l "$SEALED" | awk 'NR > 3 && $4 { print "  " $4, $1 }'
echo "$SEALED"
