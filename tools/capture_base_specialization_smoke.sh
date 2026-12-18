#!/usr/bin/env bash
# Real desktop play path: roles, fortress hover, relay capture and outgoing trail.
set -euo pipefail
mkdir -p visual-evidence
profile=$(mktemp -d)
app=lwjgl3/build/install/lwjgl3/bin/lwjgl3
JAVA_OPTS="-Duser.home=$profile" "$app" >visual-evidence/base-roles.log 2>&1 &
pid=$!
trap 'kill "$pid" 2>/dev/null || true; rm -rf "$profile"' EXIT
window=""
for _ in $(seq 1 40); do
  window=$(xdotool search --onlyvisible --name '^SlimeWars$' 2>/dev/null | head -1 || true)
  test -n "$window" && break
  kill -0 "$pid"
  sleep .5
done
test -n "$window"
sleep 2
click(){ xdotool mousemove --window "$window" "$1" "$2" click 1; sleep .6; }
capture(){ kill -0 "$pid"; import -window "$window" "visual-evidence/$1.png"; }
drag(){ xdotool mousemove --window "$window" "$1" "$2" mousedown 1 mousemove --window "$window" "$3" "$4"; sleep .3; xdotool mouseup 1; }
click 280 560
capture roles-skirmish
xdotool mousemove --window "$window" 150 322 mousedown 1 mousemove --window "$window" 550 323
sleep .3
capture roles-fortress-preview
xdotool mousemove --window "$window" 150 322 mouseup 1
drag 255 493 415 467
sleep 3
capture roles-relay-captured
click 415 467
capture roles-relay-selected
click 255 493
sleep 3
xdotool mousemove --window "$window" 415 467 mousedown 1 mousemove --window "$window" 255 493
sleep .3
capture roles-relay-trail-preview
xdotool mousemove --window "$window" 415 467 mouseup 1
xdotool windowmove "$window" 0 0
xdotool windowsize "$window" 1440 648
sleep 1
capture roles-wide
test "$(identify -format '%wx%h' visual-evidence/roles-wide.png)" = '1440x648'
xdotool windowsize "$window" 800 450
sleep 1
capture roles-small
test "$(identify -format '%wx%h' visual-evidence/roles-small.png)" = '800x450'
xdotool windowsize "$window" 1100 700
sleep 1
click 1020 53
click 458 482
sleep 1
capture roles-classic
