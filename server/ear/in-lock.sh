#!/bin/bash
# Runs a program of Node's under the lock of `lock.sb`, and nothing else: server/ear/in-lock.sh <file> [arguments].
# `server/follow.sh` starts its program by it, and the tests try the same lock by the same line. It is told:
#   EAR   the engine's folder    KEPT   where the voice server's key is    QURAN_DB   the verse data    VOICE_PORT
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd -P)"
node="$(node -p 'require("node:fs").realpathSync(process.execPath)')"
# The sound's port is two after the first, as the voice server's settings have it (tooling/voice-trial/server.sh).
exec /usr/bin/sandbox-exec -f "$here/lock.sb" -D NODE="$node" -D HOME="$(cd "$HOME" && pwd -P)" -D KEPT="$KEPT" \
    -D EAR="$EAR" -D REPO="$(cd "$here/../.." && pwd -P)" -D QURAN="$QURAN_DB" \
    -D SIGNALS="$VOICE_PORT" -D SOUND="$((VOICE_PORT + 2))" \
    "$node" --experimental-strip-types --disable-warning=ExperimentalWarning "$@"
