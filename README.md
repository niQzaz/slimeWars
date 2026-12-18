# SlimeWars

Original offline 2D RTS: grow slime colonies, dispatch groups, capture bases and
eliminate the opposing colony. Android-first sandbox, shared Java/libGDX game
layer, desktop still supported.

## Android debug build

Install JDK 17+ and Android SDK Platform 35 + Build Tools 35.0.0. Set
`ANDROID_HOME` (or configure untracked `local.properties` with `sdk.dir`).

```sh
./gradlew -Pandroid=true :android:assembleDebug
```

Debug APK: `android/build/outputs/apk/debug/android-debug.apk`. Install on a
connected test device using `adb install -r android/build/outputs/apk/debug/android-debug.apk`.
The app has an offline landscape Activity, no accounts or online service, ARM
64/32-bit and x86_64 native libraries, minimum API 26, target API 35. This is a
debug build, not a Play-ready release. Release credentials are never committed.

Desktop (no Android SDK needed):

```sh
./gradlew -Pandroid=false :lwjgl3:run
./gradlew -Pandroid=false :core:test build
```

On Windows use `gradlew.bat`. Versions: Java 17, Gradle 8.13, libGDX 1.13.1,
JUnit 5.11.4, Android Gradle Plugin 8.11.1. Android module is automatically
available with an SDK and can be explicitly enabled/disabled via `-Pandroid`.

## Play
- Hold a mint round nest, drag to any other nest and release. A route preview
  marks the destination before an army is created. By default, half the
  garrison is sent, rounded down (at least one if the garrison is nonempty).
- Alternatively, tap your base to select it, adjust the contextual **Send**
  slider to a chosen unit count, and tap or drag to a target. The exact amount
  is scoped to the selection, stays fixed as production grows and cannot exceed
  the remaining garrison. Desktop shortcuts 1/2/3 are optional.
- Release off a destination, drag from an enemy/neutral nest, or return to the
  source to cancel. A second touch cancels the gesture until all fingers lift.
- Owned bases upgrade automatically when their garrison reaches 50, 100 or
  180 units. No troops are consumed. Production multipliers are 1x, 1.5x, 2x,
  and 2.5x. The level remains after sending troops or defending an attack.
  Capture recalculates the level from surviving attackers. Neutral bases do
  not upgrade or produce. See the [rules and QA](docs/gesture-upgrade-qa.md).
- Tap Pause or Back/Esc when nothing is selected. Resume or Restart in the dialog.
  App background stays paused when it returns. Restart resets match, IDs and AI.
- Coral diamonds are the active opponent; lavender hexagons are neutral.
  Numbers show current garrison and moving group size. P/E labels show the
  current base level; successive outlines and pips provide visual cues.
- Eliminate enemy bases and armies to win. Losing all player bases and armies
  is defeat. A travelling army keeps its faction alive.

![Current gesture preview (desktop, 1100x700)](docs/gesture-preview.png)

[Base level 2](docs/base-level-preview.png) · [Wide 20:9 preview](docs/gesture-wide-preview.png)

## Architecture
`android` and `lwjgl3` → `game` (libGDX screen, renderer, touch input, HUD) →
`core` (headless simulation, match controller, AI, level, rules and commands).

`GameSimulation` runs fixed 0.05 s ticks: AI command hook → production → movement
→ combat. Combat resolves simultaneous arrivals by army ID. Friendly arrivals
reinforce; larger attacking army captures with survivors, smaller is defeated,
equal forces keep the defender's ownership and leave zero garrison. Neutral
bases never produce. Invalid dispatches cannot mutate the world. Captures reset
production progress. The match freezes on the decisive tick. An automatic base upgrade is applied immediately when complete production or
reinforcement reaches a threshold, and the next tick uses the increased rate.
Fractional production carries across upgrades; capture resets it.
The presentation caps long frame deltas at 0.25 s and discards background time.

The first Android sandbox has deterministic AI, a responsive mobile HUD and
original procedural graphics. Sprite art, sound, tutorial/campaign, the
experimental Living Trails mechanic, process-death saves, multiplayer, iOS,
store release and physical-device profiling remain separate future work.

See [mobile product and production plan](docs/mobile-product-plan.md) for
concept, differentiator, art and audio direction, architecture, milestone gates,
performance budgets, and the device QA plan.
