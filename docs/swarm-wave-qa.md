# SlimeWars 0.4.0-dev — marching slimes, gradual combat and percentage menu

## Game rules
An order immediately subtracts the chosen percentage of the source garrison.
The reserved troops are one Army object, not individual simulation objects.
Wave count is min(24, ceil(initial size / 3)); the units are divided as evenly
as possible, with the remainder in the earliest waves. The first wave starts
immediately; consecutive waves leave 0.15 seconds apart (maximum tail delay
3.45 seconds). All travel at the same speed. Co-located bases resolve directly
in one wave. The entire order remains committed even if the source is captured
while its tail is departing. All outstanding waves keep the faction alive.

Fixed 0.05 s ticks process production, movement and then arrivals. On a given
tick process ascending army ID, then ascending wave index. Every wave reads
the target's *current* owner and garrison: reinforce if friendly, subtract if
hostile, and capture if stronger (equal forces leave the owner with zero).
Subsequent waves can reinforce a just-captured base. Reinforcement can earn
automatic base levels; an arrival does not circumvent the existing level and
production rules. Combat never depends on sprites or animation events.
Army.getSize() is now remaining unresolved units; getInitialSize() is
the original order. AI considers actual next-wave ETA and incoming units within
a horizon; attacks estimate production through the tail's arrival. AI is a
heuristic, not a fully simulated adversarial predictor. Large attacks are
slower to complete; balance parameters require playtesting.

## Original art, visual feedback and performance budget
- units/swarm.png: 128x64 transparent RGBA atlas, two original 64x64
  jelly infantry sprites (mint and coral). Original procedural Pillow drawing,
  reproducible with tools/make_swarm_atlas.py. No external game assets.
- SwarmRenderer uses a single SpriteBatch texture, animated bounce and
  squash from simulation time plus read-only render interpolation. Each
  rendered slime has a phase and lane. Up to five across, followers staggered
  in ranks. At typical army sizes the sprite count follows units; large waves
  are sampled to at most eight sprites per wave. Frame budget is 900 sprites,
  global visual sampling reduces density without affecting simulation.
- Faint dashed route still identifies target. A short 0.32 s faction-colored
  base pulse marks resolved arrivals (without emitting damage events).
  Animation freezes with paused simulation; no global variable or per-slime
  object/physics/pathfinding. Atlas is generated at build-authoring time,
  not during a match; renderer releases the texture when disposed.
- Units are concealed near the centers of source/target nests, so they
  visually emerge and enter instead of obscuring the base garrison text.
  Very large armies are visual approximations, not literal rendered counts.

## Circular SEND picker
The HUD always shows one circle with the current share (default 50%).
A tap releases a 0.22 s eased horizontal cascade of 25/50/75/100 circular
buttons inside the footer; the selected bubble is filled mint. Selection
closes the strip in 0.17 s. No permanent percentage row, no exact-count slider.
The share persists within a match and applies to both drag and tap dispatch;
all orders use the live garrison, round down, minimum one. Keys 1/2/3/4
are the desktop equivalents. The menu captures touches until dismissed;
outside taps do not become commands. During an early overlapping animation,
options cannot be selected. Expanded 100-world-unit hit diameters provide
larger hit targets than the visible circles. Safe-area and physical dp/touch
behavior need a real device check. Pausing, background, restart and resize
clear the menu and pending gesture.

## Verification
Build environment: Linux host, JDK 21 with Java 17 compilation target,
Gradle 8.13, libGDX 1.13.1, Android SDK 35. No dependency upgrades.

```sh
./gradlew -Pandroid=true clean :core:test :game:test :lwjgl3:installDist :android:assembleDebug
```

Unit regressions cover gradual hostile/neutral/friendly arrivals, equal and
unequal combat, interleaved stable army/wave order, frame partitioning, source
capture during march, upgrades on reinforcements, victory timing, blocked
invalid sends, wave size conservation up to integer limits, ETA, pause,
four proportions, menu animation geometry, outside/early tap and visual LOD.
The 0.3 tests expecting atomic arrivals were adapted to the new actual wave
timing (not removed); superseded exact-slider tests now cover the requested
global percentage and live-garrison behavior.

### Host CPU probe
tools/CorePerfProbe.java: 6,000 fixed ticks per case after warmup; long slow
routes keep all armies travelling. Informational host JVM measurements (ms):
| Armies | Units/order | p50 | p95 | p99 | max |
|---:|---:|---:|---:|---:|---:|
| 20 | 1 | .0014 | .0027 | .0055 | 3.0148 |
| 300 | 1 | .0044 | .0048 | .0199 | 2.9952 |
| 20 | 72 | .0004 | .0004 | .0005 | .0233 |
| 300 | 72 | .0035 | .0037 | .0207 | 5.3367 |

Slow-route core probe does not benchmark GPU, actual FPS, thermals or Android
memory. The later samples benefit from JVM warmup; do not infer a speedup
from different-order samples. Mobile field performance and balance need
physical-device and longer playtest evidence.

### Final clean build and desktop smoke
The clean Gradle run executed all 52 tasks successfully. JUnit: 69 core +
12 game = 81 tests, 0 failures, 0 errors, 0 skipped. The APK includes the
swarm atlas and the three original native ABI libraries.

Actual LWJGL3 application launched twice under Xvfb/software GL; inspected
the final HUD at 1100x700 and 1440x648. Selected 100% in the expanded menu,
dragged the starting nest to the center neutral nest, watched a visible mint
formation march, observed the neutral garrison decrease from 12 to 3 while
the tail was still travelling, then the base turned mint and following waves
reinforced it. AI coral troops were rendered with the same mechanics.
Selected 75%, dispatched the second formation, expanded the menu on 20:9,
dismissed it with a board tap, then paused. Two paused screenshots were
pixel-identical. Desktop mouse interaction is not physical touchscreen QA.

- [Marching formation](swarm-march.png)
- [Expanded selector](swarm-menu.png)
- [Partial hostile arrival](swarm-arrival.png)
- [Capture and subsequent reinforcement](swarm-captured.png)
- [20:9 preview](swarm-wide-menu.png)

APK versionName 0.4.0-dev, versionCode 3, min API 26, target API 35,
ARM64/ARMv7/x86_64. Size 3,688,581 bytes; SHA-256:
372d70c1ce8b6333a019954fd6350540e7f041f29c13a9c068fdf6d5157b6edc.
Debug signature v2 verified; zipalign -c -P 16 4 passed. Not a signed
release, no real Android device or emulator test. Existing AGP native
configuration/strip and Gradle deprecation warnings remain.
