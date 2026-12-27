#!/bin/bash
# The voice server of the second trial, on this Mac, with one command (docs/research/voice-server.md).
#
#   tooling/voice-trial/server.sh            for the phones on this Wi-Fi (and the emulator)
#   tooling/voice-trial/server.sh --alone    for this Mac and its Android emulator: signalling on 127.0.0.1 only
#   VOICE_PORT=17880 …                       at another port than 7880, with the two after it for the sound, so that a
#                                            trial never touches a server that runs already
#
# It needs `brew install livekit` (the server, 1.14.1 when this was written). It makes the trial's own key on its
# first run, in the build folder, which git ignores; the key is never printed. Stop it with Ctrl-C.
#
# The first run for the Wi-Fi makes macOS ask: «Do you want the application "livekit-server" to accept incoming
# network connections?» Press «Allow». Without it the phones cannot reach the Mac; this Mac's own programs can.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
# Where its key and the settings it is started from are kept. `server/start.sh` keeps the real ones outside the
# repository; the trial's own are in the build folder.
kept="${VOICE_KEPT:-$here/../../build/voice-trial}"
mkdir -p "$kept"

command -v livekit-server > /dev/null || { echo "The voice server is not installed. Run: brew install livekit" >&2; exit 1; }

# The trial's key. Two forms of the same pair: one the server reads, one the tests and the functions' emulator read.
if [[ ! -f "$kept/keys.env" ]]; then
    umask 077
    name="trial$(openssl rand -hex 6)"
    secret="$(openssl rand -hex 32)"
    printf 'LIVEKIT_API_KEY=%s\nLIVEKIT_API_SECRET=%s\n' "$name" "$secret" > "$kept/keys.env"
    printf '%s: %s\n' "$name" "$secret" > "$kept/keys.yaml"
    umask 022
fi
chmod 600 "$kept/keys.env" "$kept/keys.yaml"

port="${VOICE_PORT:-7880}"
settings="$kept/settings.yaml"
if [[ "${1:-}" == "--alone" ]]; then
    # Sound on the loopback interface alone, under two names: 127.0.0.1 for this Mac's own programs, and 10.0.2.2,
    # which is this Mac as its Android emulator sees it. The settings are the same file with those lines added.
    address=10.0.2.2
    sed 's/^rtc:$/rtc:\
  interfaces:\
    includes: [lo0]\
  enable_loopback_candidate: true\
  advertise_internal_ip: true/' "$here/livekit.yaml" > "$settings.new"
    bind=(--bind 127.0.0.1)
else
    address="$(ipconfig getifaddr en0 || true)"
    [[ -n "$address" ]] || { echo "This Mac has no address on its Wi-Fi (en0). Join the Wi-Fi, or run with --alone." >&2; exit 1; }
    cp "$here/livekit.yaml" "$settings.new"
    bind=()
fi
sed -e "s/THIS_MAC/$address/" -e "s/7880/$port/" -e "s/7881/$((port + 1))/" -e "s/7882/$((port + 2))/" \
    "$settings.new" > "$settings" && rm "$settings.new"
echo "The voice server: ws://$address:$port (signalling, TCP), sound on UDP $((port + 2)), or TCP $((port + 1)) when UDP is closed." >&2

# An empty environment: the server reads its settings from the file and from nowhere else.
exec env -i PATH="$PATH" HOME="$HOME" livekit-server \
    --config "$settings" --key-file "$kept/keys.yaml" --node-ip "$address" ${bind[@]+"${bind[@]}"}
