#!/usr/bin/env bash
set -euo pipefail
mkdir -p visual-evidence
profile=$(mktemp -d)
app=lwjgl3/build/install/lwjgl3/bin/lwjgl3
pid=
trap 'if [[ -n "$pid" ]]; then kill "$pid" 2>/dev/null || true; fi; rm -rf "$profile"' EXIT
launch(){
 JAVA_OPTS="-Duser.home=$profile -Dslimewars.frameProbe=true" "$app" >>visual-evidence/journey-desktop.log 2>&1 &
 pid=$!; window=""
 for _ in $(seq 1 60); do
  window=$(xdotool search --onlyvisible --name '^SlimeWars$' 2>/dev/null | head -1 || true)
  [[ -n "$window" ]] && break
  kill -0 "$pid"; sleep .5
 done
 test -n "$window"; xdotool windowfocus "$window"; sleep 1.5
}
stop(){ kill "$pid"; wait "$pid" || true; pid=; sleep .4; }
click(){ xdotool mousemove --window "$window" "$1" "$((700-$2))" click 1; sleep .45; }
capture(){ kill -0 "$pid"; import -window "$window" "visual-evidence/journey-$1.png"; }
size(){
 xdotool windowsize "$window" "$1" "$2"; sleep .7
 capture "$3"
 test "$(identify -format '%wx%h' "visual-evidence/journey-$3.png")" = "${1}x${2}"
}
launch; capture home
size 1600 720 home-wide; size 800 450 home-small; xdotool windowsize "$window" 1100 700; sleep .6
click 780 450; capture campaign
click 300 340; capture missions; click 150 72
click 800 425; capture sectors; click 150 72
click 800 235; capture practice
click 800 315; capture practice-classic
click 1020 650; click 690 218; capture practice-confirm
click 428 313; capture practice-cancel; click 690 218; click 672 313
click 150 72; click 150 72
click 280 277; capture tutorial; click 1020 650; capture tutorial-pause
click 550 94; capture tutorial-hints-off; click 550 94
click 550 218; click 672 313; click 150 72; click 150 72
click 790 255; capture expeditions
size 1600 720 expeditions-wide; size 800 450 expeditions-small; xdotool windowsize "$window" 1100 700; sleep .6
click 280 393; capture short; click 850 72; capture short-ready
grep -q '|READY|' "$profile/.slimewars/evolution-v1"
click 150 72; click 800 393; capture long; click 850 72; capture long-ready
grep -q '|READY|' "$profile/.slimewars/route-v1"
click 150 72; click 550 180; capture calendar
click 358 72; code=$(xclip -selection clipboard -o); [[ "$code" == SW1-* && ${#code} == 26 ]]
click 850 72; capture challenge-ready; click 850 72; capture challenge-battle
grep -q '|BATTLE|' "$profile"/.slimewars/challenges-v1/*.run
click 1020 650; click 550 218; capture challenge-confirm
click 672 313; click 150 72; click 150 72; click 150 72; capture resume-home
click 280 277; capture active-runs; click 500 460; capture resumed-short
stop; launch; capture reload-home
click 280 277; capture reload-active; stop
# Real codec fixtures exercise existing checkpoint states through the new hierarchy.
javac --release 17 -cp core/build/classes/java/main -d "$profile" tools/EvolutionSmokeFixture.java tools/RouteSmokeFixture.java
fixture(){ java -cp "$profile:core/build/classes/java/main" "$1" "$2" "$3"; }
fixture EvolutionSmokeFixture "$profile/.slimewars/evolution-v1" reward
launch; click 790 255; click 280 393; capture reward; click 210 340
grep -q '|READY|' "$profile/.slimewars/evolution-v1"; stop
fixture RouteSmokeFixture "$profile/.slimewars/route-v1" branch
launch; click 790 255; click 800 393; capture route-branch; stop
