#!/usr/bin/env bash
set -euo pipefail
mkdir -p visual-evidence
profile=$(mktemp -d)
app=lwjgl3/build/install/lwjgl3/bin/lwjgl3
pid=
trap 'if [[ -n "$pid" ]]; then kill "$pid" 2>/dev/null || true; fi; rm -rf "$profile"' EXIT
launch(){
 JAVA_OPTS="-Duser.home=$profile -Dslimewars.frameProbe=true" "$app" >>visual-evidence/challenge-desktop.log 2>&1 &
 pid=$!; window=""
 for _ in $(seq 1 60); do
  window=$(xdotool search --onlyvisible --name '^SlimeWars$' 2>/dev/null | head -1 || true)
  [[ -n "$window" ]] && break
  kill -0 "$pid"; sleep .5
 done
 test -n "$window"; xdotool windowfocus "$window"; sleep 1.5
}
stop(){ kill "$pid"; wait "$pid" || true; pid=; sleep .4; }
click(){ xdotool mousemove --window "$window" "$1" "$2" click 1; sleep .45; }
capture(){ kill -0 "$pid"; import -window "$window" "visual-evidence/challenge-$1.png"; }
enter(){ click 800 209; }
files(){ find "$profile/.slimewars/challenges-v1" -name '*.run' -type f | wc -l; }
launch; enter; capture daily
click 390 231; xdotool type "2024-02-29"; xdotool key Return; sleep .5; capture archive-jump
click 884 231
click 113 231; capture archive
click 884 231; click 358 628
code=$(xclip -selection clipboard -o)
[[ "$code" == SW1-* && ${#code} == 26 ]]
click 550 140; capture weekly
click 550 628; capture imported-daily
click 846 628; capture daily-preview
test "$(files)" -eq 1
click 846 628; capture daily-battle
grep -q '|BATTLE|' "$profile"/.slimewars/challenges-v1/*.run
click 1020 53; capture daily-pause
click 550 463; capture daily-exit
click 150 628; click 550 140; click 846 628; capture weekly-preview
test "$(files)" -eq 2
click 846 628; capture weekly-battle
click 1020 53; capture weekly-pause
stop; launch; enter; capture resume-hub
click 882 140; capture history
click 550 322; capture history-selected
click 846 628; capture resumed-preview
click 846 628; capture resumed-battle
test "$(files)" -eq 2
stop
# Verify real legal dispatches through multiple dates and both route lengths.
mkdir -p "$profile/probe"
cp="lwjgl3/build/install/lwjgl3/lib/*:core/build/classes/java/test"
javac --release 17 -cp "$cp" -d "$profile/probe" tools/ApexBattleProbe.java tools/ChallengePlaythroughProbe.java
java -Xmx768m -cp "$profile/probe:$cp" ChallengePlaythroughProbe >visual-evidence/challenge-playthrough.log
grep -q 'Challenges cleared: 8/8' visual-evidence/challenge-playthrough.log
