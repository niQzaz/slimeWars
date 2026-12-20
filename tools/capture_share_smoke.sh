#!/usr/bin/env bash
set -euo pipefail
mkdir -p visual-evidence
profile=$(mktemp -d)
app=lwjgl3/build/install/lwjgl3/bin/lwjgl3
pid=
trap 'if [[ -n "$pid" ]]; then kill "$pid" 2>/dev/null || true; fi; rm -rf "$profile"' EXIT
JAVA_OPTS="-Duser.home=$profile" "$app" >visual-evidence/share-desktop.log 2>&1 &
pid=$!
window=""
for _ in $(seq 1 60); do
  window=$(xdotool search --onlyvisible --name '^SlimeWars$' 2>/dev/null | head -1 || true)
  [[ -n "$window" ]] && break
  kill -0 "$pid"; sleep .5
done
test -n "$window"
xdotool windowfocus "$window"
xdotool windowsize "$window" 1100 700
sleep 1.5
capture(){ kill -0 "$pid"; import -window "$window" "visual-evidence/share-$1.png"; }
click(){ xdotool mousemove --window "$window" "$1" "$((700-$2))" click 1; }
click 280 277; sleep .6
capture collapsed
click 1030 57; sleep .3
capture expanded
click 270 375; click 610 57; capture selected-25
click 715 57; capture selected-50
click 820 57; capture selected-75
click 925 57; capture selected-100
click 610 57; click 535 375; sleep .3
capture dispatch-expanded
click 820 57; click 1020 650; sleep .3
capture paused
click 425 313; sleep .3
capture resumed
click 1030 57; sleep .3
capture collapsed-75
