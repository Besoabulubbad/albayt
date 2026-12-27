#!/bin/bash
# Accounts and roles on the real project, one step at a time (ADR 0054; the owner's list in
# docs/research/accounts-on-firebase-emulator.md, "The real project, step by step").
#
#   firebase/deploy-accounts.sh <step> --project <the project's id> [--plan] [more]
#
#   listing                what a deploy would hold, read from the built code. Reaches nothing.
#   database               line 6: makes the database, in Belgium. ITS PLACE CAN NEVER BE CHANGED.
#   rules                  line 7: the database's rules and its one index. Builds nothing.
#   functions              line 9: builds the live's rules with Gradle, then deploys account, house and tick BY NAME.
#   voice                  the voice (ADR 0059): when its three secrets are there, deploys voicePass and voiceProgram
#                          BY NAME, after giving the functions leave to sign and keeping their callers' addresses out
#                          of Google's log. The other three are deployed with or without it.
#   logs                   line 11: keeps the callers' addresses of account and house out of Google's log.
#   settings <path> [app]  line 12: writes the Android app's new settings file to <path>, outside the repository.
#
# Each step says what it will do and what undoes it, and does nothing until the word `yes` is typed at the terminal.
# `--plan` only says it. Every command names the project, which must be the one this repository is for
# (`.firebaserc`): a step given any other project refuses. Nothing here holds a secret or an address of anyone's.
#
# It is run by whoever holds the owner's yes for that step, one step at a time. Nothing runs it by itself.
# GRADLE names another way to run Gradle than ./gradlew (a wrapper that queues builds on this Mac, for one).
set -euo pipefail
cd "$(dirname "$0")"

PLACE="europe-west1"
FUNCTIONS="functions:account,functions:house,functions:tick"
EXCLUSION="accounts-requests"
VOICE="functions:voicePass,functions:voiceProgram"
VOICE_SECRETS=(LIVEKIT_API_KEY LIVEKIT_API_SECRET VOICE_PROGRAM_WORD)
VOICE_EXCLUSION="voice-requests"

die() { echo "deploy-accounts: $*" >&2; exit 2; }

step="${1:-}"
[[ -n "$step" ]] || die "which step? listing, database, rules, functions, voice, logs or settings (see the head of this file)"
shift
project=""
plan=false
more=()
while [[ $# -gt 0 ]]; do
    case "$1" in
        --project) project="${2:-}"; shift 2 || die "--project needs the project's id" ;;
        --plan) plan=true; shift ;;
        *) more+=("$1"); shift ;;
    esac
done

# The project is named by whoever runs the step, and it must be this repository's own.
ours="$(sed -n 's/.*"default"[^"]*"\([^"]*\)".*/\1/p' .firebaserc)"
[[ -n "$ours" ]] || die "cannot read this repository's project from .firebaserc"
[[ -n "$project" ]] || die "name the project: --project <id>"
[[ "$project" == "$ours" ]] || die "refused: this repository is for another project than '$project'. Nothing was done."
[[ "$project" != demo-* ]] || die "refused: '$project' is a made-up project; the emulators are run by emulator.sh."

# The Firebase tool as this project pins it. (The variable is there for the script's own test, which hands in a
# stand-in that only writes down what it was asked.)
read -r -a tool <<< "${DEPLOY_ACCOUNTS_TOOL:-npx --prefix functions firebase}"
read -r -a gradle <<< "${GRADLE:-./gradlew}"
# What runs this repository's own two scripts that ask Google; the script's own test hands in a stand-in here too.
node="${DEPLOY_ACCOUNTS_NODE:-node}"

say() { printf '%s\n' "$*"; }
shown() { printf '    $'; printf ' %q' "$@"; printf '\n'; }
run() { shown "$@"; "$@"; }

# Asks for the word `yes`, typed at the terminal and nowhere else: not piped, not an argument.
ask() {
    if $plan; then
        say "(--plan: nothing was asked and nothing was done.)"
        exit 0
    fi
    local answer=""
    { exec 3< /dev/tty; } 2> /dev/null || die "refused: there is no terminal to type 'yes' at. Nothing was done."
    printf '%s Type yes to go on: ' "$1" > /dev/tty
    read -r answer <&3 || true
    exec 3<&-
    [[ "$answer" == "yes" ]] || { say "Not 'yes': nothing was done."; exit 1; }
}

say "Project: $project"

case "$step" in
listing)
    say "What a deploy would hold, read from the built functions. This reaches no project."
    built=(npm --prefix functions run --silent build)
    list=(node functions/scripts/deploy-listing.mjs functions/lib/index.js)
    shown "${built[@]}"; shown "${list[@]}"
    $plan && exit 0
    "${built[@]}"
    (cd functions && node scripts/deploy-listing.mjs)
    ;;

database)
    make=("${tool[@]}" firestore:databases:create "(default)" --location "$PLACE" --project "$project")
    see=("${tool[@]}" firestore:databases:get "(default)" --project "$project")
    say "Line 6. Makes the project's database (Cloud Firestore), empty and locked, in Belgium ($PLACE)."
    say "ITS PLACE CAN NEVER BE CHANGED, and it becomes the project's default place for good."
    say "Undone by: the database can be deleted (${tool[*]} firestore:databases:delete '(default)' --project $project);"
    say "its place, and the project's default place, cannot be changed."
    shown "${make[@]}"; shown "${see[@]}"
    ask "Make the database in $PLACE, for good?"
    run "${make[@]}"
    run "${see[@]}"
    ;;

rules)
    see=("${tool[@]}" firestore:databases:get "(default)" --project "$project" --json)
    dry=("${tool[@]}" deploy --only firestore --dry-run --project "$project")
    put=("${tool[@]}" deploy --only firestore --project "$project")
    say "Line 7. Puts firestore.rules and firestore.indexes.json on the database. Builds nothing."
    say "First it looks at the database: it must be there, and in $PLACE. A deploy of rules to a project with no"
    say "database would make one by itself, so this step refuses and sends you to the step 'database'."
    say "Then a dry run, then 'yes' once more, then the deploy."
    say "Undone by: deploying the earlier rules; an index is deleted in the console (Firestore, Indexes)."
    shown "${see[@]}"; shown "${dry[@]}"; shown "${put[@]}"
    ask "Look at the database and make a dry run?"
    shown "${see[@]}"
    found="$("${see[@]}")" || die "the database could not be read. Is it made (step 'database')? Nothing was deployed."
    place="$(printf '%s' "$found" | sed -n 's/.*"locationId"[^"]*"\([^"]*\)".*/\1/p' | head -1)"
    if [[ "$place" != "$PLACE" ]]; then
        printf '%s\n' "$found"
        die "refused: the database is not in $PLACE (found: '${place:-no place in the answer above}'). Nothing was deployed."
    fi
    say "The database is in $place."
    run "${dry[@]}"
    ask "Put the rules and the index on the real database?"
    run "${put[@]}"
    ;;

functions)
    build=("${gradle[@]}" :firebase:rules:toFunctions)
    dry=("${tool[@]}" deploy --only "$FUNCTIONS" --dry-run --project "$project")
    put=("${tool[@]}" deploy --only "$FUNCTIONS" --project "$project")
    say "Line 9. Builds the live's rules for the functions (Gradle), then deploys three functions by name,"
    say "in Belgium ($PLACE): account, house, and tick, which runs each minute."
    say "It makes: two addresses anyone can call (each checks who asks), one scheduled job, and, the first time,"
    say "a store for the functions' images in $PLACE; it switches on the Cloud Scheduler API if it is off."
    say "It leaves recitation, announceUpdate and forgetInstall as they are: they are not named."
    say "voicePass and voiceProgram are not named either: they need secrets, and have the step 'voice'."
    say "A dry run comes first. By the tool's own words it 'may still enable APIs on the target project'."
    say "Undone by: ${tool[*]} functions:delete account house tick --region $PLACE --project $project"
    (cd .. && shown "${build[@]}"); shown "${dry[@]}"; shown "${put[@]}"
    ask "Build the rules and make a dry run?"
    (cd .. && run "${build[@]}")
    run npm --prefix functions run --silent build
    say "What the deploy holds, read from what was just built:"
    (cd functions && node scripts/deploy-listing.mjs)
    run "${dry[@]}"
    ask "Deploy account, house and tick to the real project?"
    run "${put[@]}"
    ;;

voice)
    build=("${gradle[@]}" :firebase:rules:toFunctions)
    leave=("$node" functions/scripts/sign-leave.mjs "$project")
    keep=("$node" functions/scripts/log-exclusion.mjs "$project")
    dry=("${tool[@]}" deploy --only "$VOICE" --dry-run --project "$project")
    put=("${tool[@]}" deploy --only "$VOICE" --project "$project")
    say "The voice (ADR 0059). Deploys two functions by name, in Belgium ($PLACE): voicePass, which gives a person"
    say "the pass into a room's sound, and voiceProgram, which the program beside the voice server asks."
    say "Before it: the three secrets must be in Firebase's store (${VOICE_SECRETS[*]})."
    say "This step looks that each is there, by its versions and never its value, and stops if one is not. Then it"
    say "gives the functions' own account leave to sign as itself, which the program's sign-in needs, and adds the"
    say "exclusion '$VOICE_EXCLUSION' to the project's logging, before anyone has called either function."
    say "The step 'rules' and the step 'functions' come first: they hold the rule and the orders of the same change."
    say "Undone by: ${tool[*]} functions:delete voicePass voiceProgram --region $PLACE --project $project"
    say "           node functions/scripts/sign-leave.mjs $project take"
    say "           node functions/scripts/log-exclusion.mjs $project delete $VOICE_EXCLUSION"
    for each in "${VOICE_SECRETS[@]}"; do shown "${tool[@]}" functions:secrets:get "$each" --project "$project"; done
    shown "${leave[@]}" show; shown "${keep[@]}" show "$VOICE_EXCLUSION"
    shown "${leave[@]}" give; shown "${keep[@]}" create "$VOICE_EXCLUSION"
    (cd .. && shown "${build[@]}"); shown "${dry[@]}"; shown "${put[@]}"
    ask "Look at the three secrets, the leave and the exclusions?"
    for each in "${VOICE_SECRETS[@]}"; do
        run "${tool[@]}" functions:secrets:get "$each" --project "$project" \
            || die "the secret $each is not there. Set the three first. Nothing was changed."
    done
    run "${leave[@]}" show
    run "${keep[@]}" show "$VOICE_EXCLUSION"
    ask "Give the leave to sign, add the exclusion, build the rules and make a dry run?"
    run "${leave[@]}" give
    run "${keep[@]}" create "$VOICE_EXCLUSION"
    (cd .. && run "${build[@]}")
    run npm --prefix functions run --silent build
    run "${dry[@]}"
    ask "Deploy voicePass and voiceProgram to the real project?"
    run "${put[@]}"
    ;;

logs)
    see=(node functions/scripts/log-exclusion.mjs "$project" show "$EXCLUSION")
    put=(node functions/scripts/log-exclusion.mjs "$project" create "$EXCLUSION")
    say "Line 11. Google's log keeps, for each request to a function, the address it came from, for 30 days."
    say "This adds an exclusion to the project's logging, '$EXCLUSION', for the requests to account and house,"
    say "as 'forget-install-requests' does for forgetInstall (ADR 0048). The functions' own lines are kept."
    say "The price: a flood of calls is then seen in the counts, and not in a list of addresses."
    say "Undone by: node functions/scripts/log-exclusion.mjs $project delete $EXCLUSION"
    shown "${see[@]}"; shown "${put[@]}"
    ask "Read the project's exclusions?"
    run "${see[@]}"
    ask "Add the exclusion '$EXCLUSION'?"
    run "${put[@]}"
    ;;

settings)
    out="${more[0]:-}"
    app="${more[1]:-}"
    [[ -n "$out" ]] || die "where to? settings <a path outside the repository> [the Android app's id]"
    [[ "$out" == /* ]] || die "refused: give the whole path, from /"
    repo="$(cd .. && pwd -P)"
    folder="$(cd "$(dirname "$out")" 2> /dev/null && pwd -P)" || die "refused: the folder of '$out' is not there"
    [[ "$folder/" != "$repo/"* ]] || die "refused: '$out' is inside the repository. The settings file is never kept there."
    [[ ! -e "$out" ]] || die "refused: '$out' is already there. Move it away first, so that the old file is kept."
    list=("${tool[@]}" apps:list ANDROID --project "$project")
    get=("${tool[@]}" apps:sdkconfig ANDROID)
    [[ -z "$app" ]] || get+=("$app")
    get+=(--out "$out" --project "$project")
    say "Line 12. Reads the Android app's settings file from the project and writes it to $out."
    say "It changes nothing in the project. After Google's sign-in is switched on, the file also names the"
    say "sign-in's clients. With several Android apps and no id given, the tool asks which."
    say "Undone by: deleting the file."
    shown "${list[@]}"; shown "${get[@]}"
    ask "Read the settings file?"
    run "${list[@]}"
    run "${get[@]}"
    say "Written: $out"
    ;;

*)
    die "no such step: $step"
    ;;
esac
