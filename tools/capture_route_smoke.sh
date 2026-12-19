#!/usr/bin/env bash
set -euo pipefail
mkdir -p visual-evidence
profile=$(mktemp -d)
app=lwjgl3/build/install/lwjgl3/bin/lwjgl3
pid=
trap 'if [[ -n "$pid" ]]; then kill "$pid" 2>/dev/null || true; fi; rm -rf "$profile"' EXIT
launch() {
 JAVA_OPTS="-Duser.home=$profile -Dslimewars.frameProbe=true" "$app" >>visual-evidence/route-desktop.log 2>&1 &
 pid=$!
 window=""
 for _ in $(seq 1 40); do
  window=$(xdotool search --onlyvisible --name '^SlimeWars$' 2>/dev/null | head -1 || true)
  [[ -n "$window" ]] && break
  kill -0 "$pid"; sleep .5
 done
 test -n "$window"; sleep 1.5
}
stop(){ kill "$pid"; wait "$pid" || true; pid=; sleep .4; }
click(){ xdotool mousemove --window "$window" "$1" "$2" click 1; sleep .45; }
capture(){ kill -0 "$pid"; import -window "$window" "visual-evidence/route-$1.png"; }
enter(){ click 800 648; click 926 516; }
check_phase(){ grep -q "|$1|" "$profile/.slimewars/route-v1"; }
launch; enter; capture entry; click 665 83; click 846 628; check_phase READY; grep -q "^1|4|" "$profile/.slimewars/route-v1"; capture ready
click 846 628; check_phase BATTLE; capture battle-1
click 1020 53; capture paused
stop; launch; enter; check_phase BATTLE; capture resume; click 846 628; capture resumed; stop
javac --release 17 -cp core/build/classes/java/main -d "$profile" tools/RouteSmokeFixture.java
fixture(){ java -cp "$profile:core/build/classes/java/main" RouteSmokeFixture "$profile/.slimewars/route-v1" "$1"; }
fixture reward; launch; enter; check_phase REWARD; capture reward; click 210 390; check_phase ROUTE; capture branch
click 815 390; check_phase READY; grep -q 'E|' "$profile/.slimewars/route-v1"; capture elite-ready
click 846 628; check_phase BATTLE; capture elite-battle; stop
fixture elite-reward; launch; enter; check_phase REWARD; capture elite-reward
for size in '1280 720' '1440 720' '1560 720' '1440 648' '1024 768' '800 450' '1600 686'; do
 read -r w h <<<"$size"
 xdotool windowmove "$window" 0 0; xdotool windowsize "$window" "$w" "$h"; sleep .5
 capture "elite-reward-${w}x${h}"
 test "$(identify -format '%wx%h' "visual-evidence/route-elite-reward-${w}x${h}.png")" = "${w}x${h}"
done
xdotool windowsize "$window" 1100 700; sleep .5; click 846 628; check_phase ROUTE; stop
fixture replacement; launch; enter; check_phase REWARD; capture replacement; click 212 390; check_phase EVENT; capture event
click 545 390; check_phase ROUTE; capture post-event; stop
fixture complete; launch; enter; check_phase COMPLETE; capture complete; stop
fixture failed; launch; enter; check_phase FAILED; capture failed; stop
# New generator: both tactical previews and real dual-relay battle markers.
fixture dual-branch; launch; enter; check_phase ROUTE; capture dual-branch
for size in '800 450' '1600 686'; do
 read -r w h <<<"$size"
 xdotool windowmove "$window" 0 0; xdotool windowsize "$window" "$w" "$h"; sleep .5
 capture "dual-branch-${w}x${h}"
done
xdotool windowsize "$window" 1100 700; sleep .5
click 210 390; check_phase READY; capture dual-ready; click 846 628; check_phase BATTLE; capture dual-battle
click 1020 53; capture dual-paused; click 425 386
for size in '1280 720' '1440 720' '1560 720' '1440 648' '1024 768' '800 450'; do
 read -r w h <<<"$size"
 xdotool windowmove "$window" 0 0; xdotool windowsize "$window" "$w" "$h"; sleep .5
 capture "dual-battle-${w}x${h}"
 test "$(identify -format '%wx%h' "visual-evidence/route-dual-battle-${w}x${h}.png")" = "${w}x${h}"
done
stop
# Restart for the widest view: the idle dual-relay race can end in 11 seconds.
fixture dual-ready; launch; enter; check_phase READY; click 846 628; check_phase BATTLE
xdotool windowmove "$window" 0 0; xdotool windowsize "$window" 1600 686; sleep .5
capture dual-battle-1600x686
test "$(identify -format '%wx%h' visual-evidence/route-dual-battle-1600x686.png)" = "1600x686"
stop
fixture forest-ready; launch; enter; capture forest-ready; click 846 628; check_phase BATTLE; capture forest-battle; stop
fixture ice-ready; launch; enter; capture ice-ready; click 846 628; check_phase BATTLE; capture ice-battle
xdotool mousemove --window "$window" 158 330 mousedown 1 mousemove --window "$window" 392 190; sleep .5; capture ice-dispatch; xdotool mouseup 1; stop
fixture legacy-ready; launch; enter; capture legacy-ready; click 846 628; check_phase BATTLE
grep -q "^1|1|" "$profile/.slimewars/route-v1"; capture legacy-battle; stop
