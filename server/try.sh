#!/bin/bash
# The proofs of the service's orders (ADR 0059, "Confirmation"): starts this Mac's voice server for itself alone,
# with the trial's own key, runs the orders' tests in the Firebase emulator suite with the program between the two,
# and stops the voice server. Nothing real is reached (firebase/emulator.sh says how that is held).
#
#   server/try.sh              tooling/voice-trial/orders.test.ts
#   server/try.sh <command>    another command in its place, run from firebase/functions
set -euo pipefail
cd "$(dirname "$0")/.."
[[ -d server/node_modules ]] || (cd server && npm ci)
[[ -d tooling/voice-trial/node_modules ]] || (cd tooling/voice-trial && npm ci)
if pgrep -x livekit-server > /dev/null; then echo "A voice server runs on this Mac already: stop it first." >&2; exit 1; fi
mkdir -p build/voice-trial
tooling/voice-trial/server.sh --alone > build/voice-trial/server.log 2>&1 &
voice=$!
trap 'kill "$voice" 2> /dev/null || true' EXIT
for _ in $(seq 50); do curl -s -o /dev/null http://127.0.0.1:7880 && break; sleep 0.2; done
VOICE_KEYS="$PWD/build/voice-trial/keys.env" firebase/emulator.sh \
    "${*:-node --experimental-strip-types --test --test-concurrency=1 ../../tooling/voice-trial/orders.test.ts}"
