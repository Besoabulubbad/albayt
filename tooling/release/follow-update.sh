#!/bin/bash
# Follows one phone through an update that a person does by hand, and says what became of the app after it
# (docs/specs/screens/shell.md, "After the install"; docs/guides/release.md, "Following a phone").
#
#   tooling/release/follow-update.sh <serial> [minutes]     follow that phone, for 30 minutes at most
#
# Start it, then update البيت on the phone as always: «حدّث», «ثبّت», Android's own question. It may be started at any
# moment before Android's question is answered. When the update is over it waits twenty seconds more, to see what
# the phone does by itself, so nothing is to be touched until its last line.
#
# It installs nothing, presses nothing and changes nothing: it only reads, so it may be run on a person's own phone.
# What it reads is filtered on the phone itself: the lines that name البيت, and the ones that name Android's own
# installer. Nothing of any other app leaves the phone.
#
# What cannot be seen from outside: a download started inside the app runs in the app and has no service of its own;
# only the one started from the update's notification has. Play Protect's scan is not read, so a long wait between
# the installer's screen and the end of the process may be that scan.
set -uo pipefail

usage="usage: follow-update.sh <serial> [minutes]"
serial="${1:?$usage}"
minutes="${2:-30}"
[[ "$minutes" =~ ^[0-9]+$ ]] || { echo "$usage" >&2; exit 2; }

adb="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
app=app.albayt
notice=4100     # the update's one notification (UpdateNotifications.ID)
settle=20       # how long after the update the phone is watched
# A phone in Arabic writes some of its numbers in Arabic digits, «id=٤١٠٠ importance=٤»: they are read as 4100 and 4.
digits() { perl -CSD -Mutf8 -pe 'BEGIN { $| = 1 } tr/٠-٩/0-9/'; }
phone() { "$adb" -s "$serial" shell "$@" < /dev/null 2> /dev/null | tr -d '\r' | digits; }

[[ "$("$adb" -s "$serial" get-state 2> /dev/null)" == device ]] || { echo "No phone answers as '$serial'" >&2; exit 2; }
installed() { phone dumpsys package $app | sed -n 's/^ *versionName=//p' | head -1; }
before="$(installed)"
[[ -n "$before" ]] || { echo "البيت is not on this phone" >&2; exit 2; }

sdk="$(phone getprop ro.build.version.sdk)"
echo "$(phone getprop ro.product.model), Android $(phone getprop ro.build.version.release) (API $sdk). البيت is $before."

# What the person allows: the phone's own list of the app's notification settings, and of nothing else.
settings="$(phone "dumpsys notification | awk '/AppSettings: /{ mine = index(\$0, \"AppSettings: $app \") > 0 } mine'")"
allowed=true
grep -q "AppSettings: $app .*importance=NONE" <<< "$settings" && allowed=false
phone dumpsys package $app | grep -q 'POST_NOTIFICATIONS: granted=false' && allowed=false
for channel in updates updates-done; do
    if grep "mId='$channel'" <<< "$settings" | grep -Eq "mImportance=(0|NONE)\b"; then allowed=false; fi
done

# The rule the app itself goes by (WayBack in core:update), so that the end can be held against it.
if (( sdk >= 37 )); then
    # Android 17 may take the screen back that it has just opened (shell.md): then the notice is the way back.
    expected=opens
    echo "On this Android it should be open again by itself, if it is in front as the install ends, or its notice should come up."
elif (( sdk <= 28 )); then
    expected=opens
    echo "On this Android the new version should open itself again."
elif $allowed; then
    expected=notice
    echo "On this Android it should stay closed, and its notice should come up over the screen."
else
    expected=closed
    echo "On this Android it should stay closed, and it may not notify: nothing should come up."
fi

work="$(mktemp -d)"
reader=""
trap '[[ -n "$reader" ]] && kill "$reader" 2> /dev/null; rm -rf "$work"' EXIT
mkfifo "$work/events"

# The phone's clock against this machine's: every time below is the phone's.
offset=$(( $(phone date +%s) - $(date +%s) ))
now() { echo $(( $(date +%s) + offset )); }
exactly() { perl -MTime::HiRes=time -e 'printf "%.3f", time + shift' -- "$offset"; }
start="$(now)"
last="$start.000"

again="taken up again"

# Android's own journal of events, from now on. The words to keep are matched on the phone (`-e`). Should the cable
# move, it is taken up again from the last line that was read.
read_events() {
    trap 'kill $child 2> /dev/null; exit 0' TERM
    while true; do
        "$adb" -s "$serial" logcat -b events -v epoch -T "$(cat "$work/last")" \
            -e 'app\.albayt|packageinstaller' < /dev/null 2> /dev/null &
        child=$!
        wait $child
        sleep 2
        echo "$again"
    done
}
echo "$last" > "$work/last"
read_events > "$work/events" &
reader=$!
exec 3< "$work/events"

clock() { local s="${1%.*}"; date -r "$s" +%H:%M:%S 2> /dev/null || date -d "@$s" +%H:%M:%S; }
later() { awk -v a="$1" -v b="$2" 'BEGIN { exit !(a > b) }'; }
since() { awk -v a="$1" -v b="$2" 'BEGIN { printf "%.1f", b - a }'; }
ended=""        # when Android ended the app for its update
say() {
    local at="$1" gap=""
    shift
    [[ -n "$ended" ]] && gap="$(printf '%+6.1f s  ' "$(since "$ended" "$at")")"
    local part="${at#*.}"
    printf '%s.%s  %s%s\n' "$(clock "$at")" "${part:0:1}" "$gap" "$*"
}
after() { since "$ended" "$1"; }

front=unknown   # what was last seen in front: the app, Android's installer, or neither
left=unknown    # the same, as Android ended the app
service=false; told=false; pressed=false; by_icon=false
stopped=""; opened=""; posted=""; over=""; channel=""; new=""

skip="$last"    # the journal is read from here: what is not after it was read before
handle() {
    local line="$1" at tag body
    if [[ "$line" == "$again" ]]; then
        skip="$last"
        return 0
    fi
    read -r at _ _ _ tag body <<< "$line"
    [[ "$at" =~ ^[0-9]+\.[0-9]+$ ]] || return 0
    # Not "after the line before it": two processes write at once, and their lines may come out of order.
    later "$at" "$skip" || return 0
    # "am_kill : [" has a space of its own before the colon.
    tag="${tag%:}"
    body="${body#: }"
    case "$tag" in
        am_create_service | am_foreground_service_start)
            if [[ "$body" == *UpdateDownloadService* ]] && ! $service; then
                service=true
                say "$at" "The download's service runs (started from the update's notification)."
            fi ;;
        am_destroy_service | am_foreground_service_stop)
            if [[ "$body" == *UpdateDownloadService* ]] && $service; then
                service=false
                say "$at" "The download's service ended."
            fi ;;
        wm_set_resumed_activity | am_set_resumed_activity)
            if [[ "$body" == *packageinstaller* ]]; then
                [[ $front == installer ]] || say "$at" "Android's installer is on screen."
                front=installer
            elif [[ "$body" == *"$app/"* ]]; then
                came "$at"
                front=app
            fi ;;
        wm_create_activity | am_create_activity)
            # An app's icon starts it with FLAG_ACTIVITY_RESET_TASK_IF_NEEDED; nothing else here does. The flags are
            # the eighth thing the line says. Up to Android 16 they are its last; Android 17 says after them who
            # started it, and read as the last they were no number: an app opened by hand was called open by itself.
            if [[ "$body" == *"$app/"* ]]; then
                local flags
                flags="$(cut -d, -f8 <<< "$body" | tr -cd '0-9')"
                by_icon=false
                [[ -n "$flags" ]] && (( flags & 0x200000 )) && by_icon=true
            fi ;;
        wm_pause_activity | am_pause_activity)
            # The person leaves it, or another screen comes over it. Android's own pause, a moment before it ends
            # the app, is not that.
            [[ "$body" == *"$app/"*userLeaving=true* && $front == app ]] && front=other ;;
        am_kill | am_proc_died)
            if [[ -z "$ended" && "$body" == *"$app"* ]]; then
                local why
                why="$(sed -E 's/^\[[0-9]+,[0-9]+,[^,]*,-?[0-9]+,//; s/,[0-9]+\]$//; s/\]$//' <<< "$body")"
                if [[ "$why" == *nstall* || "$why" == *pdate* || "$why" == *eplac* ]]; then
                    local where
                    case $front in
                        app) where="it was in front" ;;
                        installer) where="Android's installer was in front of it" ;;
                        other) where="the person had left it" ;;
                        *) where="whether it was in front was not seen" ;;
                    esac
                    left=$front
                    say "$at" "Android ended البيت for its update; $where. Android's reason: \"$why\"."
                    ended="$at"
                    front=other
                else
                    # Up to Android 9 the reason names no update: what follows says whether it was one.
                    say "$at" "The process of البيت ended: \"$why\"."
                    stopped="$at"
                    left=$front
                fi
            fi ;;
        am_proc_start)
            if [[ "$body" == *UpdatedReceiver* ]] && ! $told; then
                told=true
                [[ -n "$ended" ]] || ended="${stopped:-$at}"
                front=other
                say "$at" "Android told the new version that it replaced the old one."
            fi ;;
        notification_enqueue)
            if [[ "$body" == *",$app,$notice,"* ]]; then
                local on
                on="$(sed -nE 's/.*channel=([^ ]+).*/\1/p' <<< "$body")"
                if [[ -n "$ended" && "$channel" != "$on" ]]; then
                    posted="$at"
                    channel="$on"
                    say "$at" "The notice of the finished update was posted, on the channel '$on'."
                fi
            fi ;;
        sysui_heads_up_status)
            if [[ -n "$posted" && "$body" == *"|$app|$notice|"* ]]; then
                if [[ "$body" == *,1] && -z "$over" ]]; then
                    over="$at"
                    say "$at" "The notice came up over the screen."
                elif [[ "$body" == *,0] ]]; then
                    say "$at" "The notice went from over the screen; it waits among the notifications."
                fi
            fi ;;
        notification_clicked)
            if [[ "$body" == *"|$app|$notice|"* ]]; then
                pressed=true
                say "$at" "The notice was pressed."
            fi ;;
    esac
    if later "$at" "$last"; then
        last="$at"
        echo "$last" > "$work/last"
    fi
}

# البيت came to the front.
came() {
    [[ -n "$ended" && -z "$opened" ]] || return 0
    if $pressed; then
        opened=notice
        say "$1" "البيت is on screen, opened by a press on the notice."
    elif $by_icon; then
        opened=icon
        say "$1" "البيت is on screen, opened from its icon."
    else
        opened="$1"
        say "$1" "البيت is on screen again by itself."
    fi
}

echo "Following it. Update البيت on the phone now. (Ctrl-C stops this; the phone does not notice.)"
until_=$(( start + minutes * 60 ))
looked=0
quiet=0
while true; do
    got=false
    if IFS= read -r -t 1 line <&3; then
        got=true
        handle "$line"
    fi
    t="$(now)"
    # The lines that wait are read first, so that what they say is said in its order; but never for long.
    $got && (( t - quiet < 3 )) && continue
    quiet=$t
    # The version is asked for every second once the app was ended, and every ten before, should the end be missed.
    if [[ -z "$new" ]] && { [[ -n "$ended" ]] || (( t - looked >= 10 )); }; then
        looked=$t
        v="$(installed)"
        if [[ -n "$v" && "$v" != "$before" ]]; then
            new="$v"
            seen="$(exactly)"
            [[ -n "$ended" ]] || ended="${stopped:-$seen}"
            by="$(phone dumpsys package $app | sed -nE 's/^ *installerPackageName=//p' | head -1)"
            if [[ "$by" == "$app" ]]; then by="البيت itself"; else by="'$by', not by البيت itself"; fi
            say "$seen" "البيت is $new now, installed by $by."
        fi
    fi
    if [[ -n "$ended" ]] && (( t - ${ended%.*} >= settle )); then break; fi
    if [[ -z "$ended" ]] && (( t >= until_ )); then
        echo "Nothing was installed in $minutes minutes: البيت is still $before."
        exit 1
    fi
done

if (( sdk >= 30 )); then
    # Android keeps the last ends of the app's processes, the newest first; the update's own is not always that one.
    records="$(phone dumpsys activity exit-info $app | awk '
        / reason=/ { why = $0; sub(/.* process=[^ ]* reason=/, "", why); sub(/\).*/, ")", why) }
        / description=/ { sub(/.* description=/, ""); sub(/ state=.*/, ""); print why ", \"" $0 "\"" }')"
    record="$(grep -E 'nstall|pdate|eplac' <<< "$records" | head -1)"
    echo "Android's own record of the end: ${record:-none that names an update}."
fi
if [[ -n "$channel" ]]; then
    kept="$(phone "dumpsys notification --noredact | grep 'NotificationRecord.*pkg=$app .*id=$notice ' | head -1")"
    if [[ -n "$kept" ]]; then
        echo "The notice is still there, with importance $(sed -nE 's/.*importance=([^ ]+).*/\1/p' <<< "$kept") (4 comes up over the screen, 2 does not)."
    else
        echo "The notice is no longer there."
    fi
fi

# Samsung may show a notice in a way of its own, a small one at the top («edge lighting»), and Android's journal then
# says nothing of it. The phone's own log does, in a line that names the app.
if [[ -n "$posted" && -z "$over" ]]; then
    lit="$(phone "logcat -d -v epoch -T $posted -e 'EdgeLightingManager.*showForNotification.*packageName = $app'" | grep -m1 'isHeadUp=true')"
    if [[ -n "$lit" ]]; then
        over="$(awk '{ print $1 }' <<< "$lit")"
        say "$over" "The notice came up at the top of the screen, in Samsung's own small way."
    fi
fi

# The verdict, in one sentence.
if [[ -z "$new" ]]; then
    echo "VERDICT: the update did not go through: Android ended البيت, and it is still $before."
    exit 1
fi
found=closed
case "$opened" in
    "" | notice | icon)
        if [[ -n "$over" ]]; then
            found=notice
            what="البيت stayed closed, and its notice came up over the screen $(after "$over") s after Android ended it"
        elif [[ -n "$posted" ]]; then
            found=shade
            what="البيت stayed closed, and its notice waited among the notifications without coming up"
        else
            what="البيت stayed closed, and nothing said so"
        fi
        [[ "$opened" == notice ]] && what="$what; a press on it opened the app"
        [[ "$opened" == icon ]] && what="$what; it was opened from its icon" ;;
    *)
        found=opens
        what="البيت was open again by itself $(after "$opened") s after Android ended it"
        [[ -n "$over" ]] && what="$what, though its notice had come up first" ;;
esac
# Android 17 opens again only an app that was in front; one the person had left stays closed, and says so.
if (( sdk >= 37 )) && [[ $left == other ]]; then
    if $allowed; then expected=notice; else expected=closed; fi
fi
# And one it had opened again and then taken back has its notice.
if (( sdk >= 37 )) && [[ $found == notice ]] && $allowed; then expected=notice; fi
if [[ $found == "$expected" ]]; then judged="as this phone should"; else judged="NOT as this phone should"; fi
echo "VERDICT, from $before to $new: $what, $judged."
