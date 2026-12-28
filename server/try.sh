#!/bin/bash
# The proofs of the service's orders (ADR 0059, "Confirmation"): starts this Mac's voice server for itself alone,
# with the trial's own key, runs the orders' tests in the Firebase emulator suite with the program between the two,
# and stops the voice server. Nothing real is reached (firebase/emulator.sh says how that is held).
#
#   server/try.sh              tooling/voice-trial/orders.test.ts, and again.test.ts: a voice server that is really
#                              stopped and started, which is a second one, at the port twenty above
#   server/try.sh <command>    another command in its place, run from firebase/functions
set -euo pipefail
cd "$(dirname "$0")/.."
[[ -d server/node_modules ]] || (cd server && npm ci)
[[ -d tooling/voice-trial/node_modules ]] || (cd tooling/voice-trial && npm ci)
# Another voice server on this Mac (the owner's own, for his lives) is left alone: VOICE_PORT gives this one its own.
export VOICE_PORT="${VOICE_PORT:-7880}"
if lsof -nP -iTCP:"$VOICE_PORT" -sTCP:LISTEN > /dev/null 2>&1; then
    echo "Something listens on port $VOICE_PORT of this Mac already. Give another: VOICE_PORT=17880 server/try.sh" >&2
    exit 1
fi
mkdir -p build/voice-trial
tooling/voice-trial/server.sh --alone > build/voice-trial/server.log 2>&1 &
voice=$!
trap 'kill "$voice" 2> /dev/null || true' EXIT
for _ in $(seq 50); do curl -s -o /dev/null "http://127.0.0.1:$VOICE_PORT" && break; sleep 0.2; done
VOICE_KEYS="$PWD/build/voice-trial/keys.env" firebase/emulator.sh \
    "${*:-node --experimental-strip-types --test --test-concurrency=1 ../../tooling/voice-trial/orders.test.ts ../../tooling/voice-trial/again.test.ts}"
