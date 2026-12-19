#!/usr/bin/env bash
set -euo pipefail
mkdir -p visual-evidence
profile=$(mktemp -d)
app=lwjgl3/build/install/lwjgl3/bin/lwjgl3
pid=
trap 'if [[ -n "$pid" ]]; then kill "$pid" 2>/dev/null || true; fi; rm -rf "$profile"' EXIT
launch(){
 JAVA_OPTS="-Duser.home=$profile -Dslimewars.frameProbe=true" "$app" >>visual-evidence/apex-desktop.log 2>&1 &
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
capture(){ kill -0 "$pid"; import -window "$window" "visual-evidence/apex-ui-$1.png"; }
enter(){ click 800 648; click 926 516; }
mkdir -p "$profile/.slimewars"
javac --release 17 -cp core/build/classes/java/main -d "$profile" tools/RouteSmokeFixture.java tools/ApexSmokeFixture.java
fixture(){ java -cp "$profile:core/build/classes/java/main" ApexSmokeFixture "$profile/.slimewars/route-v1" "$1"; }
for seed in 42 43; do
 fixture "$seed"; launch; enter; capture "$seed-preview"
 grep -q '^1|4|.*|READY|4|' "$profile/.slimewars/route-v1"
 click 846 628; capture "$seed-shield"
 grep -q '|BATTLE|4|' "$profile/.slimewars/route-v1"
 click 1020 53; capture "$seed-paused"
 stop; launch; enter; capture "$seed-resume"; click 846 628
 capture "$seed-restarted"; stop
done
# Legal-order render harness covers every actual phase, with RU/EN and reduced motion.
cp="lwjgl3/build/install/lwjgl3/lib/*:core/build/classes/java/test"
javac --release 17 -cp "$cp" -d "$profile" tools/ApexBattleProbe.java tools/ApexVisualProbe.java
java -Xmx512m -cp "$profile:$cp" io.github.niqzaz.slimewars.game.ApexBattleProbe >visual-evidence/apex-legal-orders.log
timeout 180 java -Xmx512m -cp "$profile:$cp" io.github.niqzaz.slimewars.game.ApexVisualProbe >visual-evidence/apex-render.log 2>&1
for kind in symbiont pulsar; do
 for phase in shielded unsealing exposed victory; do test -s "visual-evidence/apex-$kind-$phase.png"; done
 for size in 1100x700 1280x720 1440x720 1560x720 1440x648 1024x768 800x450 1600x686; do
   test "$(identify -format '%wx%h' "visual-evidence/apex-$kind-exposed-$size.png")" = "$size"
 done
done
