#!/bin/bash
# Hears a live's reciter on this Mac and says which ayah he is at, in the window it runs in and nowhere else
# (docs/specs/realtime.md, "The program that hears the reciter"). A trial, for the owner's own house: the engine is
# not taken into the app or the service (ADR 0060 is proposed). Stop it with Ctrl-C.
#
#   server/follow.sh --setup          once: fetches the engine and the voice client, by number and SHA-256
#   server/follow.sh                  beside server/start.sh, in another window; then begin a live as always
#   server/follow.sh --wheel          the same, and the wheel of every phone in the live follows him
#   server/follow.sh --times <file>   the same, and writes down the places and their times, and nothing else;
#                                     server/record.sh <file> reads it
#   server/follow.sh --run            follows also where no word is sure but they read on. It did not pass
#                                     (docs/research/verse-tracking.md, "A run of words"), so it is off without this
#
# What it keeps is outside the repository, in ear/ of ~/albayt-voice (or $ALBAYT_VOICE_HOME): the engine, its two
# models and the voice client. Nothing of a voice is written there or anywhere: the whole program runs under
# the system's own lock (server/ear/lock.sb), which refuses it every file, and it hears nobody without it.
# server/start.sh does not start this, and a live does not wait for it.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd -P)"
repo="$(cd "$here/.." && pwd -P)"
kept="${ALBAYT_VOICE_HOME:-$HOME/albayt-voice}"
quran="$repo/core/quran/build/generated/quran/composeResources/files/quran.db"

die() { echo "follow.sh: $*" >&2; exit 1; }

[[ -x /usr/bin/sandbox-exec ]] || die "this Mac has no lock for a program (sandbox-exec), and without it nobody is heard"
command -v node > /dev/null || die "Node is not installed (22)"
[[ -f "$kept/keys.env" ]] || die "the voice server is not set up yet. Run first: server/start.sh --setup <google-services.json>"
kept="$(cd "$kept" && pwd -P)"
case "$kept/" in "$repo"/*) die "refused: $kept is inside the repository" ;; esac
ear="$kept/ear"

# The three files that decide what is heard, against the numbers in the repository.
whole() { (cd "$ear" 2> /dev/null && shasum -a 256 --check --status "$here/ear/files.sha256" 2> /dev/null); }

if [[ "${1:-}" == "--setup" ]]; then
    mkdir -p "$ear/model"
    cp "$here/ear/package.json" "$here/ear/package-lock.json" "$ear/"
    echo "Fetching the engine and the voice client from npm…"
    # By the lockfile's numbers and hashes. No package runs a script of its own.
    (cd "$ear" && npm ci --ignore-scripts --no-audit --no-fund --loglevel=error > /dev/null)
    # The library under the engine comes for every system; this Mac's is enough.
    rm -rf "$ear"/node_modules/onnxruntime-node/bin/napi-v*/{linux,win32}
    from=https://github.com/yazinsai/tilawa/releases/download/models-v6
    fetch() {
        [[ -f "$ear/model/$1" ]] && return
        echo "Fetching $1 from the engine's own release…"
        curl --fail --silent --show-error --location --proto '=https' --output "$ear/model/$1.part" "$from/$2"
        mv "$ear/model/$1.part" "$ear/model/$1"
    }
    fetch model.onnx tilawa-v6-lite-int8-2.onnx
    fetch verifier.onnx tilawa-v6-verifier-int8-2.onnx
    if ! whole; then
        rm -f "$ear"/model/*.onnx
        die "what was fetched is not what was tried: its SHA-256 differs from server/ear/files.sha256. It is deleted"
    fi
    # How the models are read, as the engine's own list has it.
    node -e '
      const { readFileSync, writeFileSync } = require("node:fs");
      const [ear] = process.argv.slice(1);
      const list = JSON.parse(readFileSync(`${ear}/node_modules/@tilawa/core/dist/models-v6.json`, "utf8"));
      const write = (file, what) => writeFileSync(`${ear}/model/${file}`, JSON.stringify(what));
      write("manifest.json", list.tiers.find((one) => one.tier === "lite").manifest);
      write("verifier-manifest.json", list.verifier.manifest);
      write("gate.json", list.gate);' "$ear"
    echo "Building the rules and the verse data…"
    (cd "$repo" && ./gradlew -q :server:rules:toServer :core:quran:generateQuranDatabase)
    echo "Ready, in $ear ($(du -sh "$ear" | cut -f1 | tr -d ' ')). Start it beside the voice server: server/follow.sh"
    exit 0
fi

[[ -d "$ear/node_modules" ]] || die "not set up yet. Run once: server/follow.sh --setup"
whole || die "the engine's files are not the ones that were tried. Run again: server/follow.sh --setup"
[[ -f "$here/tracking/albayt-tracking.mjs" && -f "$quran" ]] || die "the rules or the verse data are not built. Run: ./gradlew :server:rules:toServer :core:quran:generateQuranDatabase"

# Should it ever fall, the system writes nothing of its memory down.
ulimit -c 0
set -a
# shellcheck disable=SC1091
source "$kept/keys.env"
set +a
times=no
wheel=no
run=no
while (($# > 0)); do
    case "$1" in
        --wheel) wheel=yes ;;
        --run) run=yes ;;
        --times)
            [[ -n "${2:-}" && ! -e "$2" ]] || die "give a file that is not there yet: server/follow.sh --times <file>"
            # Opened here, before the lock, and handed on: the program itself may open no file for writing.
            umask 077
            exec 3> "$2"
            times=yes
            shift
            ;;
        *) die "not one of its words: $1 (--setup, --wheel, --run, --times <file>)" ;;
    esac
    shift
done
export EAR="$ear" KEPT="$kept" QURAN_DB="$quran" VOICE_PORT="${VOICE_PORT:-7880}" TIMES="$times" WHEEL="$wheel" RUN="$run"
# The voice comes before the hearing of it: this gives way to the voice server whenever the Mac is busy.
exec /usr/bin/nice -n 10 "$here/ear/in-lock.sh" "$here/src/follow.ts"
