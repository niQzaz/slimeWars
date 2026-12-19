#!/usr/bin/env bash
# Real window captures; isolated progress/settings. No injected simulation state.
set -euo pipefail
mkdir -p visual-evidence
profile=$(mktemp -d)
app=lwjgl3/build/install/lwjgl3/bin/lwjgl3
JAVA_OPTS="-Duser.home=$profile -Dslimewars.frameProbe=true" "$app" >visual-evidence/premium.log 2>&1 &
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
click(){ xdotool mousemove --window "$window" "$1" "$2" click 1; sleep .65; }
capture(){ kill -0 "$pid"; import -window "$window" "visual-evidence/premium-$1.png"; }
resize(){ xdotool windowmove "$window" 0 0; xdotool windowsize "$window" "$1" "$2"; sleep .7; }
capture home-ru
xdotool mousemove --window "$window" 280 351; sleep .25; capture hover
xdotool mousedown 1; sleep .25; capture pressed; xdotool mousemove --window "$window" 20 20; xdotool mouseup 1; sleep .3
xdotool key Tab; sleep .25; capture focus
xdotool key Tab; xdotool key Return; sleep .65; capture campaign-ru
for size in 1680x720 1024x768 800x450; do
  resize "${size%x*}" "${size#*x}"; capture "campaign-$size"
  test "$(identify -format '%wx%h' "visual-evidence/premium-campaign-$size.png")" = "$size"
done
resize 1100 700
click 679 82; capture campaign-difficulty
click 165 350; capture tutorial
click 1030 50; capture pause-tutorial
xdotool key Tab; sleep .25; capture pause-focus
xdotool key Return; sleep .4
click 1030 643; capture army-share
click 925 643; sleep .4
xdotool key Escape; sleep .4; capture pause-tutorial-again
click 550 482; sleep .4
xdotool key Escape; sleep .4
click 280 650; capture settings-ru
for size in 1680x720 1024x768 800x450; do
  resize "${size%x*}" "${size#*x}"; capture "settings-$size"
  test "$(identify -format '%wx%h' "visual-evidence/premium-settings-$size.png")" = "$size"
done
resize 1100 700
click 905 81; capture tools-ru
click 150 628; click 900 488; capture settings-en
click 900 386; capture reduced-motion
click 150 628; capture home-en
click 280 456; capture campaign-en
xdotool key Escape; sleep .4
click 800 648; capture expeditions-en
for size in 1680x720 1024x768 800x450; do
  resize "${size%x*}" "${size#*x}"; capture "expeditions-$size"
  test "$(identify -format '%wx%h' "visual-evidence/premium-expeditions-$size.png")" = "$size"
done
resize 1100 700
xdotool key Escape; sleep .4
click 280 555; capture skirmish
click 1030 50; capture pause-skirmish
for size in 1280x720 1440x720 1560x720 1600x720 1680x720 1024x768 800x450 660x420; do
  w=${size%x*}; h=${size#*x}
  resize "$w" "$h"; capture "pause-$size"
  test "$(identify -format '%wx%h' "visual-evidence/premium-pause-$size.png")" = "$size"
done
resize 1100 700
click 427 387; sleep .4
for size in 1280x720 1440x720 1560x720 1600x720 1680x720 1024x768 800x450; do
  w=${size%x*}; h=${size#*x}
  resize "$w" "$h"; capture "battle-$size"
  test "$(identify -format '%wx%h' "visual-evidence/premium-battle-$size.png")" = "$size"
done
resize 1100 700
xdotool key Escape; sleep .4
click 694 482; sleep .4
for size in 1280x720 1440x720 1560x720 1600x720 1680x720 1024x768 800x450; do
  w=${size%x*}; h=${size#*x}
  resize "$w" "$h"; capture "home-$size"
  test "$(identify -format '%wx%h' "visual-evidence/premium-home-$size.png")" = "$size"
done
