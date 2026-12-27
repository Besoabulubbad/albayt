#!/bin/bash
# No test is heard in the room, and none listens to it (docs/testing/README.md, "How the device tests are run").
#   tooling/flows/quiet.sh emulator-5554
# `run.sh` and the voice's trials ask this first, and nothing runs where it says no. An emulator is best started with
# `-no-audio`: it then has neither the Mac's speaker nor its microphone. One that was not must have its volumes at
# nothing, read back, and must not hold the Mac's microphone, which macOS is asked. A phone is its owner's, and is left
# as it is.
set -euo pipefail
serial=${1:?which device}
case "$serial" in emulator-*) ;; *) exit 0 ;; esac
adb=$(command -v adb || echo "$HOME/Library/Android/sdk/platform-tools/adb")

# Whose process it is, by the port of its console.
process=$(lsof -nP -t -iTCP:"${serial#emulator-}" -sTCP:LISTEN 2> /dev/null | head -1 || true)
command=$([ -n "$process" ] && ps -o command= -p "$process" || true)
case " $command " in *" -no-audio "*) exit 0 ;; esac

"$adb" -s "$serial" emu avd hostmicoff > /dev/null
# A call, the system, ringing, media, alarms, notifications, a screen reader. Some go no lower than 1; media must be 0.
for stream in 0 1 2 3 4 5 10; do
    "$adb" -s "$serial" shell cmd media_session volume --stream "$stream" --set 0 > /dev/null 2>&1 || true
done
media=$("$adb" -s "$serial" shell cmd media_session volume --stream 3 --get 2>&1 || true)
case "$media" in
    *"volume is 0 "*) ;;
    *) echo "$serial can be heard in the room: its media volume does not go to 0. Start it with -no-audio" >&2; exit 1 ;;
esac
# `injectAudio` opens the Mac's microphone by itself where the emulator has the Mac's sound, and holds it to the end.
command -v pmset > /dev/null || exit 0
holders=$(pmset -g assertions | sed -n '/BuiltInMicrophoneDevice/,/Resources/ s/.*Created for PID: \([0-9]*\).*/\1/p')
for held in $holders; do
    if ps -o command= -p "$held" | grep 'qemu-system' > /dev/null; then
        echo "an emulator (process $held) holds this Mac's microphone: stop it, and start it with -no-audio" >&2
        exit 1
    fi
done
