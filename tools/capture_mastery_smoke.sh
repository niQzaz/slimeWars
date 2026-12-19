#!/usr/bin/env bash
set -euo pipefail
mkdir -p visual-evidence
profile=$(mktemp -d)
app=lwjgl3/build/install/lwjgl3/bin/lwjgl3
pid=
trap 'if [[ -n "$pid" ]]; then kill "$pid" 2>/dev/null || true; fi; rm -rf "$profile"' EXIT
launch(){
 JAVA_OPTS="-Duser.home=$profile -Dslimewars.frameProbe=true" "$app" >>visual-evidence/mastery-desktop.log 2>&1 &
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
capture(){ kill -0 "$pid"; import -window "$window" "visual-evidence/mastery-$1.png"; }
enter_route(){ click 800 648; click 926 516; }
mkdir -p "$profile/.slimewars"
launch; capture home; click 795 299; capture empty
click 429 140; capture unknown-mutations; click 678 140; capture unknown-biomes; click 919 140; capture empty-records
click 150 628; enter_route; click 455 628; capture locked-starters
click 550 370; capture locked-tap
test ! -e "$profile/.slimewars/route-v1"
click 150 628; stop
javac --release 17 -cp core/build/classes/java/main -d "$profile" tools/MasterySmokeFixture.java
java -cp "$profile:core/build/classes/java/main" MasterySmokeFixture "$profile/.slimewars/mastery-v1"
launch; click 795 299; capture achievements
for size in '1280 720' '1440 720' '1560 720' '1440 648' '1024 768' '800 450' '1600 686'; do
 read -r w h <<<"$size"
 xdotool windowmove "$window" 0 0; xdotool windowsize "$window" "$w" "$h"; sleep .5
 capture "achievements-${w}x${h}"
 test "$(identify -format '%wx%h' "visual-evidence/mastery-achievements-${w}x${h}.png")" = "${w}x${h}"
done
xdotool windowsize "$window" 1100 700; sleep .5
click 429 140; capture mutations
click 678 140; capture biomes
click 919 140; capture records
click 666 628
xclip -selection clipboard -o | grep -q '^SLIME-MASTERY-1:'
click 917 628; capture profile-transfer
for size in '800 450' '1600 686'; do
 read -r w h <<<"$size"
 xdotool windowmove "$window" 0 0; xdotool windowsize "$window" "$w" "$h"; sleep .5
 capture "records-${w}x${h}"
done
xdotool windowsize "$window" 1100 700; sleep .5
click 150 628; enter_route; click 455 628; capture unlocked-starters
for size in '800 450' '1600 686'; do
 read -r w h <<<"$size"
 xdotool windowmove "$window" 0 0; xdotool windowsize "$window" "$w" "$h"; sleep .5
 capture "starters-${w}x${h}"
done
xdotool windowsize "$window" 1100 700; sleep .5
click 550 370; capture chosen-starter; click 846 628
grep -q '^1|3|.*|S:network|READY|0|' "$profile/.slimewars/route-v1"
capture specialized-ready; click 846 628; capture specialized-battle; click 1020 53; capture specialized-paused
stop; launch; enter_route; capture specialized-resume; grep -q '|S:network,B|BATTLE|' "$profile/.slimewars/route-v1"
stop
