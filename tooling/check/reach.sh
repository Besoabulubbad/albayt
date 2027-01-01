#!/bin/bash
# Checks a change as far as it reaches (docs/guides/working-rhythm.md, "As far as the change reaches"; owner,
# 25 December 2026: "if we changed small thing it should run on smaller test not full test").
#
#   tooling/check/reach.sh           say what the change reaches, then run that
#   tooling/check/reach.sh --plan    only say it
#   tooling/check/reach.sh --since <commit>   compare with that commit, not with where the branch left main
#   tooling/check/reach.sh --plan --since <a> --to <b>   what a past change, from a to b, would have run
# Anything after that is handed to Gradle. QPC_WOFF_DIR, when set, lets the page-font tests read the real fonts.
#
# The change is every file that differs from main, committed or not. From it:
#   only documents            nothing is built.
#   a foundation or the build the whole check (change.sh): everything stands on these.
#   anything else             the whole check of each changed module and of each module that names it, the journeys
#                             in the real app, the architecture rules, and the app built. The search proofs and the
#                             whole-Mushaf page check are added when the change touches what they prove.
# The whole check still runs once on the commit a version is tagged on, so what this leaves out is seen there.
set -euo pipefail
cd "$(dirname "$0")/../.."

plan=false
since=""
to=""
while [[ $# -gt 0 ]]; do
    case "$1" in
        --plan) plan=true; shift ;;
        --since) since="${2:?--since needs a commit}"; shift 2 ;;
        --to) to="${2:?--to needs a commit}"; plan=true; shift 2 ;;
        *) break ;;
    esac
done

if [[ -z "$since" ]]; then
    since="$(git merge-base HEAD origin/main 2> /dev/null || git rev-parse HEAD)"
fi
if [[ -n "$to" ]]; then
    changed="$(git diff --name-only "$since" "$to" | sort -u)"
else
    changed="$( { git diff --name-only "$since"; git ls-files --others --exclude-standard; } | sort -u)"
fi
if [[ -z "$changed" ]]; then
    echo "Nothing differs from $since."
    exit 0
fi

# Every module, as Gradle names it, and its folder.
modules="$(sed -n 's/.*"\(:[a-z:-]*\)".*/\1/p' settings.gradle.kts | sort -u)"
folder() { local m="${1#:}"; echo "${m//://}"; }

# The modules everything stands on. A change to one of them can move any screen, so it takes the whole check.
foundations=":core:designsystem :core:ui :core:common :core:model :core:testing :core:navigation :core:localization :tooling:konsist :tooling:detekt-rules"

whole=""        # why the whole check is needed, when it is
touched=""      # the changed modules
proofs=false    # the whole-Quran search proofs
pages=false     # the whole-Mushaf page check
play=false      # the store build
health=false    # the dependency rules (buildHealth)
other=""        # things outside Gradle that changed

add() { case " $touched " in *" $1 "*) ;; *) touched="$touched $1" ;; esac; }

while IFS= read -r file; do
    # The module that holds the file: the longest folder that matches.
    owner=""
    for m in $modules; do
        f="$(folder "$m")"
        if [[ "$file" == "$f/"* ]] && (( ${#f} > ${#owner} )); then owner="$f"; mod="$m"; fi
    done
    if [[ -n "$owner" ]]; then
        add "$mod"
        [[ "$file" == */build.gradle.kts ]] && health=true
        continue
    fi
    case "$file" in
        # Files a module's tests read from outside its folder (each is declared as an input in that module's build).
        docs/analytics/tracking-plan.md) add :core:analytics ;;
        docs/specs/search-rules.md) add :core:quran; proofs=true ;;
        firebase/functions/src/timings/*) add :core:audio; other="$other firebase" ;;
        design/data/*) add :core:quran; proofs=true; pages=true ;;
        design/v10/tokens.json) whole="${whole:-the tokens of the design changed}" ;;
        design/v10/brand/avatars/*) whole="${whole:-the profile pictures of the design changed}" ;;
        # The build itself.
        build-logic/* | gradle/* | settings.gradle.kts | build.gradle.kts | gradle.properties | config/* | gradlew*)
            whole="${whole:-the build changed ($file)}" ;;
        firebase/*) other="$other firebase" ;;
        server/*.md) ;;
        server/* | tooling/voice-trial/*) other="$other voice" ;;
        tooling/flows/*) other="$other flows" ;;
        # Documents, the design's own files, scripts and GitHub's settings build nothing.
        *.md | docs/* | design/* | tooling/* | .github/* | .claude/* | LICENSE | .gitignore | .mcp.json | iosApp/*) ;;
        *) whole="${whole:-$file belongs to no module this script knows}" ;;
    esac
done <<< "$changed"

for m in $touched; do
    case " $foundations " in *" $m "*) whole="${whole:-$m is a foundation: everything stands on it}" ;; esac
    case "$m" in
        :core:quran | :core:database) proofs=true; pages=true ;;
        :feature:mushaf) pages=true ;;
        :app:android | :core:update) play=true ;;
    esac
done
if grep -qE '^(app/shared/src/androidHostTest/.*/pagecheck/|core/designsystem/.*/(mushaf|page)/)' <<< "$changed"; then
    pages=true
fi

echo "The change: $(wc -l <<< "$changed" | tr -d ' ') files since ${since:0:8}."
[[ " $other " == *" firebase "* ]] && echo "- The functions changed: run their own tests (cd firebase/functions && npm test)."
[[ " $other " == *" voice "* ]] && echo "- The voice's programs on the Mac changed: run their tests (cd server && npm test; server/try.sh; with tooling/voice-trial/server.sh running: cd tooling/voice-trial && npm test)."
[[ " $other " == *" flows "* ]] && echo "- A scripted flow changed: run it on the emulator (tooling/flows/run.sh)."

extra=()
$proofs && extra+=(-PsearchProof=true)
$pages && extra+=(-PpageCheck=true)

if [[ -n "$whole" ]]; then
    echo "- The whole check, because $whole."
    $proofs && echo "- With the whole-Quran search proofs."
    $pages && echo "- With the whole-Mushaf page check."
    $plan && exit 0
    exec tooling/check/change.sh ${extra[@]+"${extra[@]}"} "$@"
fi

if [[ -z "$touched" ]]; then
    echo "- Only documents and scripts: nothing to build."
    exit 0
fi

# Each changed module, and each module whose build names it. The app's shell names every feature, so it is always
# here: its tests are the journeys through the real app.
reach="$touched"
for m in $touched; do
    for d in $modules; do
        if grep -q "project(\"$m\")" "$(folder "$d")/build.gradle.kts" 2> /dev/null; then
            case " $reach " in *" $d "*) ;; *) reach="$reach $d" ;; esac
        fi
    done
done
case " $reach " in *" :app:shared "*) ;; *) reach="$reach :app:shared" ;; esac

# The journeys through the Quran's screens stand on these. A change that touches none of them, nor the shell itself,
# leaves those journeys to the version's check (app/shared/build.gradle.kts, quranJourneys).
quran=false
for m in $touched; do
    case "$m" in
        :app:shared | :feature:quran | :feature:mushaf | :feature:shelf | :feature:study | :core:quran | :core:database | :core:data | :core:domain | :core:audio)
            quran=true ;;
    esac
done
$quran || extra+=(-PquranJourneys=false)

tasks=()
for m in $reach; do
    case "$m" in
        :app:android | :tooling:benchmark) ;;
        *) tasks+=("$m:check") ;;
    esac
done
tasks+=(:tooling:konsist:check :app:android:assembleDirectDebug)
$play && tasks+=(:app:android:assemblePlayDebug :app:android:check)
$health && tasks+=(buildHealth)

echo "- Changed:$touched"
echo "- Checked:$(printf ' %s' "${tasks[@]}")"
$proofs && echo "- With the whole-Quran search proofs."
$pages && echo "- With the whole-Mushaf page check."
$quran || echo "- Without the journeys through the Quran's screens: the change touches nothing they stand on."
echo "- Left for the version's check: every other module's tests and pictures."
$plan && exit 0

# The linter mends what it can in the changed modules; its own result is not read (see change.sh).
format=()
for m in $touched; do format+=("$m:detekt"); done
./gradlew "${format[@]}" --auto-correct --continue --quiet > /dev/null 2>&1 || true

built=0
./gradlew "${tasks[@]}" -x iosSimulatorArm64Test --continue --console=plain ${extra[@]+"${extra[@]}"} "$@" || built=$?

# Gradle's word is not enough (see change.sh): the results that were just written are read.
folders=()
for m in $reach :tooling:konsist; do folders+=("$(folder "$m")"); done
"$(dirname "$0")/failed-tests.sh" --not-iphone "${folders[@]}" || {
    echo
    echo "CHECK FAILED: the test results above hold failures, whatever Gradle said."
    exit 1
}
exit "$built"
