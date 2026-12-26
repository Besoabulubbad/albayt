#!/bin/bash
# The load of the second trial (docs/testing/live.md, layer 6): nine speakers and simulated listeners in one room of
# the voice server on this Mac, with the server's processor and memory written down as it goes.
#
#   tooling/voice-trial/load.sh [listeners] [minutes] [seconds between readings]     default: 50 60 60
#
# It needs the server running (`server.sh`, or `server.sh --alone`) and `brew install livekit-cli`. The speakers and
# listeners are the server's own load tool (`lk perf load-test`), on this same Mac, so its work is in the Mac's
# numbers too and is written beside the server's. Every reading is one line of build/voice-trial/load-<time>.tsv;
# the tool's own summary (packets and losses for each listener) is in the .log beside it.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
kept="$here/../../build/voice-trial"
listeners="${1:-50}"
minutes="${2:-60}"
every="${3:-60}"
room="load-$(date +%H%M%S)"
out="$kept/load-$(date +%Y%m%d-%H%M%S)"

set -a; . "$kept/keys.env"; set +a
# The tool is told to use the trial's key and this Mac's server, and never an account of LiveKit's own.
export LIVEKIT_URL=ws://127.0.0.1:7880 LIVEKIT_LEGACY_AUTH=1 LK_NO_SKILLS_PROMPT=1
ulimit -n 65535 2> /dev/null || true

server="$(pgrep -x livekit-server || true)"
[[ -n "$server" ]] || { echo "The voice server is not running." >&2; exit 1; }

# `--layout 3x3`: every listener takes all nine voices (the tool's default takes six).
# The settings make no room for the asking (`auto_create: false`), so the room is made first, as the service would.
lk room create --legacy-auth "$room" > /dev/null 2>&1

lk perf load-test --legacy-auth --room "$room" --audio-publishers 9 --subscribers "$listeners" \
    --layout 3x3 --duration "${minutes}m" --num-per-second 5 > "$out.log" 2>&1 &
tool=$!

printf 'time\tseconds\tserver_cpu_percent\tserver_rss_mb\ttool_cpu_percent\ttool_rss_mb\tmac_load_1m\tmac_idle_percent\tmac_free_mb\tin_room\n' > "$out.tsv"
begun=$(date +%s)
while kill -0 "$tool" 2> /dev/null; do
    sleep "$every" & wait $! || true
    kill -0 "$tool" 2> /dev/null || break
    s=($(ps -o %cpu=,rss= -p "$server"))
    t=($(ps -o %cpu=,rss= -p "$tool"))
    load="$(sysctl -n vm.loadavg | awk '{print $2}')"
    idle="$(top -l 2 -n 0 -s 1 | awk '/CPU usage/ {v=$7} END {gsub("%","",v); print v}')"
    free="$(vm_stat | awk '/Pages free|Pages inactive|Pages speculative/ {gsub("\\.","",$NF); p+=$NF} END {printf "%d", p*16384/1048576}')"
    inside="$(lk room participants list --legacy-auth "$room" 2> /dev/null | grep -c "(ACTIVE)" || true)"
    printf '%s\t%d\t%s\t%d\t%s\t%d\t%s\t%s\t%s\t%s\n' "$(date +%H:%M:%S)" "$(( $(date +%s) - begun ))" \
        "${s[0]}" "$(( s[1] / 1024 ))" "${t[0]}" "$(( t[1] / 1024 ))" "$load" "$idle" "$free" "$inside" >> "$out.tsv"
done
wait "$tool" || true
sed -i '' "s/$LIVEKIT_API_SECRET/<the secret>/g" "$out.log"
echo "$out.tsv"
