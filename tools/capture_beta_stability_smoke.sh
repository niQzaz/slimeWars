#!/usr/bin/env bash
# Actual desktop clipboard, settings and frame diagnostic smoke in a temporary profile.
set -euo pipefail
mkdir -p visual-evidence
profile=$(mktemp -d)
app=lwjgl3/build/install/lwjgl3/bin/lwjgl3
JAVA_OPTS="-Duser.home=$profile" "$app" >visual-evidence/beta-tools.log 2>&1 &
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
click(){ xdotool mousemove --window "$window" "$1" "$2" click 1; sleep .8; }
capture(){ kill -0 "$pid"; import -window "$window" "visual-evidence/$1.png"; }
click 282 650
click 908 81
capture beta-tools
click 302 312
initial=$(timeout 5 xclip -selection clipboard -o)
expected=$(python3 -c 'import zlib; p="v2"; print(f"SLIMEWARS-1:{zlib.crc32(p.encode()):08x}:{p}")')
test "$initial" = "$expected"
expected=$(python3 -c 'import zlib; p="v2|first-contact:normal:1234"; print(f"SLIMEWARS-1:{zlib.crc32(p.encode()):08x}:{p}")')
printf '%s' "$expected" | xclip -selection clipboard -i
click 797 312
capture beta-imported
click 302 312
test "$(timeout 5 xclip -selection clipboard -o)" = "$expected"
printf '%s' "${expected}broken" | xclip -selection clipboard -i
click 797 312
capture beta-invalid
click 302 312
test "$(timeout 5 xclip -selection clipboard -o)" = "$expected"
click 550 507
capture beta-diagnostics-on
click 150 628
click 150 628
click 280 456
click 165 350
sleep 7
capture beta-frame-hud
grep -F 'GameScreen 120 frames:' visual-evidence/beta-tools.log
