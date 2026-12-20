#!/usr/bin/env bash
set -euo pipefail
mkdir -p visual-evidence
profile=$(mktemp -d)
app=lwjgl3/build/install/lwjgl3/bin/lwjgl3
pid=
trap 'if [[ -n "$pid" ]]; then kill "$pid" 2>/dev/null || true; fi; rm -rf "$profile"' EXIT
JAVA_OPTS="-Duser.home=$profile" "$app" >visual-evidence/tower-desktop.log 2>&1 &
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
capture(){ kill -0 "$pid"; import -window "$window" "visual-evidence/tower-$1.png"; }
move(){ xdotool mousemove --window "$window" "$1" "$((700-$2))"; }
move 280 277; xdotool click 1; sleep .7
capture level-one
move 270 375; xdotool click 1
sleep .7; capture selected
xdotool click 1
sleep .2; capture build-two
sleep 1.5; capture mid-two
sleep 2.1; capture level-two
xdotool click --repeat 2 --delay 85 1
sleep .2; capture build-three
sleep 1.5; capture mid-three
sleep 2.1; capture level-three
sleep 8
xdotool click --repeat 2 --delay 85 1
sleep .2; capture build-four
sleep 1.5; capture mid-four
sleep 2.1; capture level-four
