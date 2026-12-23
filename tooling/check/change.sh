#!/bin/bash
# What every change passes before it is merged (docs/guides/working-rhythm.md): the code is formatted, then every
# check that protects the app people have today. That is everything `check` runs except the iPhone tests, which run
# weekly (tooling/check/weekly.sh).
#   tooling/check/change.sh              format, then check
#   tooling/check/change.sh --no-format  check only (what a version's check runs)
# Anything after that is handed to Gradle. QPC_WOFF_DIR, when set, lets the page-font tests read the real fonts.
set -euo pipefail
cd "$(dirname "$0")/../.."

format=true
if [[ "${1:-}" == "--no-format" ]]; then
    format=false
    shift
fi

if $format; then
    # Fixes what the linter can fix by itself (wrapping, trailing commas, unused imports, spacing). It fails when it
    # found something, also when it fixed it, so its own result is not read: what is left, such as the order of
    # imports, is reported by the check below.
    ./gradlew detekt --auto-correct --continue --quiet "$@" > /dev/null 2>&1 || true
fi

./gradlew check buildHealth :app:android:assembleDirectDebug :app:android:assemblePlayDebug \
    -x iosSimulatorArm64Test --continue --console=plain "$@"
