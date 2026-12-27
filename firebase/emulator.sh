#!/bin/bash
# The accounts' trial, in the Firebase emulator suite on this Mac (docs/research/accounts-on-firebase.md, part 5).
#
#   firebase/emulator.sh            builds the functions, starts the emulators, runs every test of functions/emulator
#   firebase/emulator.sh <command>  the same, with that command run in place of the tests
#
# NOTHING REAL IS TOUCHED, and the script is written so that it cannot be:
#   - the project is the made-up `demo-albayt`, named on every command; a `demo-` project has no resources at Google;
#   - the tool is given an empty folder for its settings, so it holds no sign-in, though the tool on the owner's Mac
#     is signed in as him;
#   - the secrets are made up here, in a file git ignores, so the emulator has none to look for;
#   - nothing here deploys. The emulators read `emulator.json`; the real project is reached only by
#     `deploy-accounts.sh`, which this script never calls.
set -euo pipefail
cd "$(dirname "$0")"

PROJECT=demo-albayt
TRIAL="$PWD/.trial"
rm -rf "$TRIAL"
mkdir -p "$TRIAL/home"

# No sign-in and no key of Google's can be found from here.
export XDG_CONFIG_HOME="$TRIAL/home" CLOUDSDK_CONFIG="$TRIAL/home/gcloud"
unset GOOGLE_APPLICATION_CREDENTIALS FIREBASE_TOKEN GCLOUD_PROJECT GOOGLE_CLOUD_PROJECT FIREBASE_CONFIG
export GCLOUD_PROJECT="$PROJECT"

# The emulators ask for a newer Java than this Mac's default.
JAVA_HOME="$(/usr/libexec/java_home -v 25+ 2> /dev/null || /usr/libexec/java_home)"
export JAVA_HOME PATH="$JAVA_HOME/bin:$PATH"

if [[ ! -f functions/rules/albayt-rules.mjs ]]; then
    echo "The live's rules are not built for the functions. Run: ./gradlew :firebase:rules:toFunctions" >&2
    exit 1
fi

# Whatever happens, what was made for the emulator alone is taken away again: the made-up secrets and the
# emulator's own files.
tidy() { rm -rf functions/.secret.local functions/.env.local functions/*-debug.log "$TRIAL/secrets.txt"; }
trap tidy EXIT

# The voice server's key, made up afresh for each run. Without this file the emulator would look for real secrets.
umask 077
# The recitation's two are made up as well, though nothing here calls that function. The word of the program beside
# the voice server (ADR 0059) is made up too; a test that starts that program reads it from here.
others="$(printf 'QF_CLIENT_ID=made-up\nQF_CLIENT_SECRET=made-up\nVOICE_PROGRAM_WORD=%s' "$(openssl rand -hex 32)")"
printf 'LIVEKIT_API_KEY=trial-%s\nLIVEKIT_API_SECRET=%s\n%s\n' \
    "$(openssl rand -hex 6)" "$(openssl rand -hex 32)" "$others" > functions/.secret.local
# The voice server's trial (docs/research/voice-server.md): VOICE_KEYS names the key file of the voice server running
# on this Mac, itself made up by tooling/voice-trial/server.sh, so that the pass `voicePass` makes is one that
# server takes. It is a trial's key on this Mac and no secret of the real project.
if [[ -n "${VOICE_KEYS:-}" ]]; then
    { grep -E '^LIVEKIT_API_(KEY|SECRET)=' "$VOICE_KEYS"; printf '%s\n' "$others"; } \
        > functions/.secret.local
fi
umask 022

export TRIAL_DIR="$TRIAL" TRIAL_SINK="http://127.0.0.1:9311"
(cd functions && npm run --silent build)

run="${*:-node --experimental-strip-types --test --test-concurrency=1 emulator/*.test.ts}"
code=0
(cd functions && npx firebase emulators:exec --project "$PROJECT" --config ../emulator.json \
    --only auth,firestore,functions "$run") > "$TRIAL/emulators.log" 2>&1 || code=$?
cat "$TRIAL/emulators.log"
[[ "$code" -eq 0 ]] || exit "$code"

# The functions' output, and the emulators', read for anything of a person the tests made up.
[[ $# -gt 0 ]] || (cd functions && node --experimental-strip-types emulator/read-output.ts "$TRIAL")
