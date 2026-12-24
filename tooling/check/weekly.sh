#!/bin/bash
# The weekly look at the iPhone app (docs/guides/working-rhythm.md): nobody has it yet, so it is checked once a week
# instead of with every change, and what it finds is fixed that week.
#   tooling/check/weekly.sh
# Anything after it is handed to Gradle. It needs a Mac with Xcode. When a screen's look changed during the week, the iPhone screenshots differ and the
# tests say so: record them again (./gradlew recordRoborazziIosSimulatorArm64), look at each change, and commit.
set -uo pipefail
cd "$(dirname "$0")/../.."
failed=0

echo "== iPhone tests (unit, screens, screenshots)"
./gradlew iosSimulatorArm64Test --continue --console=plain "$@" || failed=1

echo "== iPhone app build"
mkdir -p build
xcodebuild -project iosApp/iosApp.xcodeproj -target iosApp -configuration Debug \
    -sdk iphonesimulator -arch arm64 CODE_SIGNING_ALLOWED=NO build > build/weekly-xcodebuild.log 2>&1 \
    && echo "** BUILD SUCCEEDED **" || { echo "** BUILD FAILED ** (build/weekly-xcodebuild.log)"; failed=1; }

# The results themselves are read, as change.sh does and for the same reason.
"$(dirname "$0")/failed-tests.sh" || failed=1
exit $failed
