#!/bin/bash
# Reads the record of a live that was followed on this Mac (server/follow.sh --times <file>): for each time a person
# put the wheel, what it had shown, and what it was: behind him, wrong, or his own going elsewhere. By the rule that
# was on, and by the other one (docs/specs/realtime.md, "The record of a live"). It writes nothing.
#
#   server/record.sh <file>
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd -P)"
quran="$here/../core/quran/build/generated/quran/composeResources/files/quran.db"
[[ -f "${1:-}" ]] || { echo "record.sh: give the file that server/follow.sh --times wrote" >&2; exit 1; }
[[ -f "$here/tracking/albayt-tracking.mjs" && -f "$quran" ]] || { echo "record.sh: the rules or the verse data are not built. Run: ./gradlew :server:rules:toServer :core:quran:generateQuranDatabase" >&2; exit 1; }
QURAN_DB="$quran" exec node --experimental-strip-types --disable-warning=ExperimentalWarning "$here/src/record.ts" "$1"
