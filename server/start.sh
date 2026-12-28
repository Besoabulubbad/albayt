#!/bin/bash
# The voice of a live, on this Mac, with one command: the voice server, and beside it the program that carries out
# the service's orders (ADR 0059; docs/specs/realtime.md, "The program on the Mac"). Stop both with Ctrl-C.
#
#   server/start.sh --setup <google-services.json>   once: makes the server's key and the program's word, and says
#                                                    what to do with them. Neither is printed
#   server/start.sh                                  both, for the phones on this Wi-Fi
#   server/start.sh --alone                          both, for this Mac's own programs and its Android emulator
#
# What it keeps is outside the repository, in ~/albayt-voice (or $ALBAYT_VOICE_HOME), readable by its owner alone:
#   keys.env, keys.yaml   the voice server's key
#   program.env           the program's word, and the project's id and public number for apps
#   orders-done.txt       the numbers of the last hour's orders, with their answers
#   refused.txt           whom the voice server refuses, for eleven minutes, by the names the pass gives a room and a
#                         person in it: it forgets them when it is stopped, and is told them again when it is started
# When either of the two ends, the other is stopped: a voice server nobody can order is no voice.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
repo="$here/.."
kept="${ALBAYT_VOICE_HOME:-$HOME/albayt-voice}"

die() { echo "start.sh: $*" >&2; exit 1; }

mkdir -p "$kept"
chmod 700 "$kept"
case "$(cd "$kept" && pwd -P)/" in "$(cd "$repo" && pwd -P)"/*) [[ "${VOICE_EMULATORS:-}" == yes ]] || die "refused: $kept is inside the repository" ;; esac

if [[ "${1:-}" == "--setup" ]]; then
    settings="${2:-}"
    [[ -f "$settings" ]] || die "give the app's settings file: server/start.sh --setup <google-services.json>"
    [[ ! -f "$kept/program.env" ]] || die "it is set up already ($kept/program.env). To change the word, move that file away and run this again; then set the secret again"
    project="$(plutil -extract project_info.project_id raw -o - "$settings")" || die "no project in $settings"
    number="$(plutil -extract client.0.api_key.0.current_key raw -o - "$settings")" || die "no number for apps in $settings"
    umask 077
    if [[ ! -f "$kept/keys.env" ]]; then
        name="albayt$(openssl rand -hex 6)"
        secret="$(openssl rand -hex 32)"
        printf 'LIVEKIT_API_KEY=%s\nLIVEKIT_API_SECRET=%s\n' "$name" "$secret" > "$kept/keys.env"
        printf '%s: %s\n' "$name" "$secret" > "$kept/keys.yaml"
    fi
    printf 'FIREBASE_PROJECT=%s\nFIREBASE_API_KEY=%s\nVOICE_PROGRAM_WORD=%s\n' "$project" "$number" "$(openssl rand -hex 32)" > "$kept/program.env"
    echo "Made in $kept: the voice server's key and the program's word. Nothing was sent anywhere."
    echo "Next, on the owner's yes, the three secrets in Firebase's store (docs/research/voice-server.md, \"The real project\")."
    exit 0
fi

[[ -f "$kept/program.env" ]] || die "not set up yet. Run once: server/start.sh --setup <google-services.json>"
command -v node > /dev/null || die "Node is not installed (22 or later)"
[[ -d "$here/node_modules" ]] || die "the program's packages are not there. Run: cd server && npm ci"
[[ -f "$repo/firebase/functions/rules/albayt-rules.mjs" ]] || die "the live's rules are not built. Run: ./gradlew :firebase:rules:toFunctions"

VOICE_KEPT="$kept" "$repo/tooling/voice-trial/server.sh" "$@" &
voice=$!
program=""
awake=""
stop() {
    trap - EXIT INT TERM
    kill "$voice" ${program:+"$program"} ${awake:+"$awake"} 2> /dev/null || true
    wait "$voice" ${program:+"$program"} 2> /dev/null || true
}
trap stop EXIT
trap 'stop; exit 0' INT TERM

# A Mac that falls asleep stops a live: it is held awake while this runs, and no longer.
caffeinate -i -w $$ &
awake=$!

set -a
# shellcheck disable=SC1091
source "$kept/keys.env"
# shellcheck disable=SC1091
source "$kept/program.env"
set +a
VOICE_KEPT="$kept" node --experimental-strip-types --disable-warning=ExperimentalWarning "$here/src/main.ts" &
program=$!

while kill -0 "$voice" 2> /dev/null && kill -0 "$program" 2> /dev/null; do sleep 1; done
kill -0 "$voice" 2> /dev/null || echo "The voice server ended, so the program is stopped too." >&2
kill -0 "$program" 2> /dev/null || echo "The program ended, so the voice server is stopped too." >&2
stop
exit 1
