#!/bin/bash
# An emulator never plays or listens in somebody's room (docs/guides/helper-brief.md, "An emulator, when your task lends
# you one"). `run.sh` and the voice's trials ask this first, and nothing runs where it says no.
#   tooling/flows/quiet.sh emulator-5554
# It was started with `-no-audio`, and macOS names no emulator among those that hold the Mac's microphone or speaker. A
# phone is its owner's, and nothing is asked of it.
set -euo pipefail
serial=${1:?which device}
case "$serial" in emulator-*) ;; *) exit 0 ;; esac

# Whose process it is, by the port of its console.
process=$(lsof -nP -t -iTCP:"${serial#emulator-}" -sTCP:LISTEN 2> /dev/null | head -1 || true)
command=$([ -n "$process" ] && ps -o command= -p "$process" || true)
case " $command " in
    *" -no-audio "*) ;;
    *) echo "$serial can be heard in the room, and may listen to it: start it with -no-audio" >&2; exit 1 ;;
esac

command -v pmset > /dev/null || exit 0
holders=$(pmset -g assertions |
    sed -nE '/BuiltIn(Microphone|Speaker)Device/,/Resources/ s/.*Created for PID: ([0-9]+).*/\1/p' | sort -u)
for held in $holders; do
    if ps -o command= -p "$held" | grep 'qemu-system' > /dev/null; then
        echo "an emulator (process $held) holds this Mac's microphone or its speaker: shut it down" >&2
        exit 1
    fi
done
