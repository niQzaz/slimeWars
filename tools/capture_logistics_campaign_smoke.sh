#!/usr/bin/env bash
# Isolated test profile: import a previous version's progress, then exercise chapter 3.
set -euo pipefail
mkdir -p visual-evidence
profile=$(mktemp -d)
app=lwjgl3/build/install/lwjgl3/bin/lwjgl3
JAVA_OPTS="-Duser.home=$profile" "$app" >visual-evidence/logistics-campaign.log 2>&1 &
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
capture(){ kill -0 "$pid"; import -window "$window" "visual-evidence/$1.png"; }
drag(){ xdotool mousemove --window "$window" "$1" "$2" mousedown 1 mousemove --window "$window" "$3" "$4"; sleep .3; xdotool mouseup 1; }
code(){ python3 - "$1" <<'PY'
import sys,zlib
ids="first-contact crossroads split-stream bloom-basin lantern-ridge twin-delta spore-ring heart-of-gel rootworks shell-pass current-gate mycelial-siege".split()
n=int(sys.argv[1])
p=("v2" if n<=8 else "v3")+''.join('|'+k+':normal:1000' for k in ids[:n])
print(f"SLIMEWARS-1:{zlib.crc32(p.encode()):08x}:{p}",end='')
PY
}
import_progress(){
  click 282 650
  click 908 81
  expected=$(code "$1")
  printf '%s' "$expected" | xclip -selection clipboard -i
  click 797 312
  click 302 312
  test "$(timeout 5 xclip -selection clipboard -o)" = "$expected"
  click 150 628
  click 150 628
}
import_progress 8
capture logistics-home-8of12
click 280 456
capture logistics-unlock-nine
# Mission 9: first card
click 165 490
capture logistics-rootworks
drag 145 335 350 365
sleep 3
capture logistics-nursery-capture
# Battle pause -> level select.
click 1020 53
click 640 482
sleep 1
# Return to home; seed 9/12 through the documented transfer UI.
xdotool key Escape
sleep .8
import_progress 9
click 280 456
click 418 490
capture logistics-shell-pass
xdotool mousemove --window "$window" 145 350 mousedown 1 mousemove --window "$window" 550 335
sleep .3
capture logistics-fortress-preview
xdotool mousemove --window "$window" 145 350 mouseup 1
click 1020 53
click 640 482
xdotool key Escape
sleep .8
import_progress 10
click 280 456
capture logistics-unlock-eleven
click 671 490
capture logistics-current-gate
drag 155 350 365 350
sleep 5
capture logistics-relay-I
drag 155 350 365 350
sleep 4
capture logistics-relay-II
drag 155 350 365 350
sleep 4
capture logistics-relay-III
xdotool windowmove "$window" 0 0
xdotool windowsize "$window" 1440 648
sleep 1
capture logistics-wide
test "$(identify -format '%wx%h' visual-evidence/logistics-wide.png)" = '1440x648'
xdotool windowsize "$window" 800 450
sleep 1
capture logistics-small
test "$(identify -format '%wx%h' visual-evidence/logistics-small.png)" = '800x450'

xdotool windowsize "$window" 1100 700
sleep 1
click 1020 53
click 640 482
xdotool key Escape
sleep .8
import_progress 11
click 280 456
click 930 490
capture logistics-final-network
sleep 6
capture logistics-final-active
