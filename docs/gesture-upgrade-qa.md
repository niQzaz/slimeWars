# SlimeWars 0.3.0-dev — gesture dispatch and automatic levels

## Rules and tuning

Single-finger pull from an owned base to another base; release to commit one
validated dispatch. Render a route and target highlight while dragging.
Dragging from empty ground or hostile territory, dropping outside a target,
or returning to the origin never sends units. Tap source then tap target is
also supported. A second finger cancels the pending gesture until all fingers
lift; pause, application backgrounding, resize, and restart clear input state.
A contextual slider is shown only when a base is selected. The default count
is half the current garrison (round down, minimum one for a nonempty source).
Slider overrides specify the actual count and apply only to that selected
source. A drag from a different base uses the default fraction, never the
previous selection. Losses clamp the selected count to the remaining garrison.
The slider has finite screen resolution; selecting every integer for extremely
large garrisons may not be practical.

| Level | Current garrison needed | Production multiplier |
|---|---:|---:|
| 1 | 0 | 1.0x |
| 2 | 50 | 1.5x |
| 3 | 100 | 2.0x |
| 4 | 180 | 2.5x |

The threshold values and multipliers in BaseLevel are initial balance
parameters, not observed playtest results. Promotion is automatic and free,
from production, reinforcement, or the initial/captured garrison. A large
reinforcement can cross multiple thresholds at once. Neutral bases remain
level 1 with no production. Both player and AI use the same rules.
The current owner keeps the highest earned level through dispatch and defense.
A new owner starts at the level earned by the surviving attacking army;
previous-owner production fraction is reset. Ordinary upgrades preserve the
fraction. The production rate used for a fixed tick is the rate before that
tick's newly produced units arrive; the upgraded rate applies from the next
tick. Combat strength still depends entirely on army/garrison counts, not
levels. The AI forecasts with the current effective production rate; its
heuristic does not simulate future promotion thresholds or later reinforcements
when predicting future production. No hidden production advantages.

## Architecture

BaseLevel owns tuning; Base owns its progression invariant. All existing
world mutations (capture/production/reinforcement) route through Base.
BattleSession explicitly validates the actual gesture source and selected count.
DispatchGesture is a pure world-space gesture helper, with BattleInputController
handling pointer lifecycle and viewport coordinates. HUD and controller share
slider hit bounds and mapping. Renderer reads level, selected count, gesture
preview and rate; it never modifies the world.

## Verification

Executed:
```sh
./gradlew -Pandroid=true :core:test :game:test :lwjgl3:installDist :android:assembleDebug
```
Gradle 8.13, Java 17 compilation target, host JDK 21, existing libGDX 1.13.1,
Android SDK 35.0.0. Build successful. 62 core + 8 game tests passed,
zero failures, zero errors, zero skipped (17 new tests). Tests include exact
thresholds, multi-level promotion, neutral, capture, retained level, fractional
production, parity, frame partitions, overflow; drag/preview/drop, exact count,
source validation, slider boundaries, and tap fallback.

## Desktop visual smoke

Actual LWJGL3 application launched with virtual X11 display and software GL.
Inspected at 1100x700 and 1440x648. At 00:05 the initially 45-unit player base
reached 50 and displayed L2 / +1.5/s / next threshold 100; selecting the slider
chose 15 units. The drag showed the source-to-target arrow and highlighted
destination, releasing produced a single 15-unit army, then it captured the
neutral base. Source retained L2 at below 50 units. Invalid drop to empty
space dispatched no army. At 20:9 the HUD and playfield remained readable;
paused screenshots were pixel-identical. Desktop mouse interaction is not
physical Android touch validation.

- [Level 2 selected](base-level-preview.png)
- [Gesture preview](gesture-preview.png)
- [Wide battlefield](gesture-wide-preview.png)

Outstanding: physical phone tests for touch/multitouch, notches, orientation,
and frame rate; longer balance playtests for snowballing. No new dependencies
except existing JUnit test configuration in game. No changes to combat formula,
map, backend, or store-release signing.

Debug APK signature scheme v2 verified; `zipalign -c -P 16 4` passed.
Package io.github.niqzaz.slimewars, versionCode 2, versionName 0.3.0-dev,
minimum API 26, target API 35, ARM64/ARMv7/x86_64.
Size 3,678,454 bytes; SHA-256:
`0841a84ef3c298c62d9275c2eb4268a0b7c284a611b1474dd901c5dfcfe860b4`.
This APK is debug signed, not a Play-ready release.
