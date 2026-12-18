#!/usr/bin/env bash
# Automated visual smoke only. Does not claim performance or input assertions.
set -euo pipefail
mkdir -p visual-evidence
app=lwjgl3/build/install/lwjgl3/bin/lwjgl3
JAVA_OPTS="-Dslimewars.frameProbe=true ${JAVA_OPTS:-}" "$app" >visual-evidence/desktop.log 2>&1 &
pid=$!
trap 'kill "$pid" 2>/dev/null || true' EXIT
window=""
for _ in $(seq 1 40); do
  window=$(xdotool search --onlyvisible --name '^SlimeWars$' 2>/dev/null | head -1 || true)
  test -n "$window" && break
  kill -0 "$pid"
  sleep .5
done
test -n "$window"
sleep 2
capture() { kill -0 "$pid"; import -window "$window" "visual-evidence/$1.png"; }
capture home-1100x700
xdotool mousemove --window "$window" 280 456 click 1
sleep 1
capture missions-1100x700
xdotool mousemove --window "$window" 165 350 click 1
sleep 1
capture battle-1100x700
xdotool mousemove --window "$window" 270 325 mousedown 1 mousemove --window "$window" 535 325
sleep .2
xdotool mouseup 1
sleep .6
capture march-1100x700
# The tutorial starts with enough units for three meaningful transfers.
# Wait past the final wave, not merely the leading wave. Capture each tier
# and a real boosted drag preview before resizing; no simulation shortcuts.
sleep 5
capture trail-I
send_again() {
  xdotool mousemove --window "$window" 270 325 mousedown 1 mousemove --window "$window" 535 325
  sleep .3
  capture "$1-preview"
  xdotool mouseup 1
  sleep 4.5
  capture "$1"
}
send_again trail-II
send_again trail-III
xdotool windowmove "$window" 0 0
xdotool windowsize "$window" 1440 648
sleep 1
capture battle-wide
# Verify capture geometry itself so a clipped X11 screenshot cannot pass.
test "$(identify -format '%wx%h' visual-evidence/battle-wide.png)" = '1440x648'
xdotool windowsize "$window" 800 450
sleep 1
capture battle-small
sleep 4
