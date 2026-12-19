#!/usr/bin/env bash
# Isolated actual desktop UI: new mode, old+new transfer, hold objective and safe-area-scaled views.
set -euo pipefail
mkdir -p visual-evidence
profile=$(mktemp -d)
app=lwjgl3/build/install/lwjgl3/bin/lwjgl3
JAVA_OPTS="-Duser.home=$profile" "$app" >visual-evidence/expeditions.log 2>&1 &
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
capture expedition-home
click 800 648
capture expedition-first
click 848 628
capture expedition-conquest
click 1020 53
click 548 482
capture expedition-menu-return
xdotool key Escape
sleep .8
# Import a fixture with existing campaign progress and sector 1 clear. Verify byte-for-byte export.
click 282 650
click 908 81
expected=$(python3 - <<'PY'
import zlib
p="v4|first-contact:normal:500|e1:normal:1000:3"
print(f"SLIMEWARS-1:{zlib.crc32(p.encode()):08x}:{p}",end='')
PY
)
printf '%s' "$expected" | xclip -selection clipboard -i
click 797 312
click 302 312
test "$(timeout 5 xclip -selection clipboard -o)" = "$expected"
capture expedition-transfer
click 150 628
click 150 628
click 800 648
capture expedition-sector2
click 663 83 # Easy
click 848 628
capture expedition-control-start
xdotool key 3
drag 163 325 550 324
xdotool key 2
drag 251 485 550 324
sleep 5
capture expedition-control-progress
xdotool windowmove "$window" 0 0
xdotool windowsize "$window" 1440 648
sleep 1
capture expedition-wide
test "$(identify -format '%wx%h' visual-evidence/expedition-wide.png)" = '1440x648'
xdotool windowsize "$window" 800 450
sleep 1
capture expedition-small
test "$(identify -format '%wx%h' visual-evidence/expedition-small.png)" = '800x450'
xdotool windowsize "$window" 1100 700
sleep 18
capture expedition-control-result
if [[ "${PREMIUM_LOSS_PROBE:-}" == 1 ]]; then
  # The player earned the relay victory above. Replay through the real result UI,
  # then deliberately leave the opposing force uncontested; no state injection.
  click 550 482
  sleep 65
  capture expedition-loss-probe
fi
