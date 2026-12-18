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
- Tap a mint round nest, then another nest to send the selected 25%, 50%, or
  100% (default 50%). On desktop click and use keys 1/2/3.
- Tap the same base or empty board to cancel. Right-click also cancels on desktop.
- Tap Pause or Back/Esc when nothing is selected. Resume or Restart in the dialog.
  App background stays paused when it returns. Restart resets match, IDs and AI.
- Coral diamonds are the active opponent; lavender hexagons are neutral.
  Numbers show current garrison and moving group size. The AI has the same
  production and rules as the player, with a four-second opening delay.
- Eliminate enemy bases and armies to win. Losing all player bases and armies
  is defeat. A travelling army keeps its faction alive.

![Current mobile HUD, 20:9 desktop preview](docs/mobile-preview.png)

[Pause dialog preview](docs/mobile-pause.png) · [Validation report](docs/mobile-qa.md)

## Architecture
`android` and `lwjgl3` → `game` (libGDX screen, renderer, touch input, HUD) →
`core` (headless simulation, match controller, AI, level, rules and commands).

`GameSimulation` runs fixed 0.05 s ticks: AI command hook → production → movement
→ combat. Combat resolves simultaneous arrivals by army ID. Friendly arrivals
reinforce; larger attacking army captures with survivors, smaller is defeated,
equal forces keep the defender's ownership and leave zero garrison. Neutral
bases never produce. Invalid dispatches cannot mutate the world. Captures reset
production progress. The match freezes on the decisive tick. A fractional
dispatch rounds down, but a nonempty base can always send at least one.
The presentation caps long frame deltas at 0.25 s and discards background time.

The first Android sandbox has deterministic AI, a responsive mobile HUD and
original procedural graphics. Sprite art, sound, tutorial/campaign, the
experimental Living Trails mechanic, process-death saves, multiplayer, iOS,
store release and physical-device profiling remain separate future work.

See [mobile product and production plan](docs/mobile-product-plan.md) for
concept, differentiator, art and audio direction, architecture, milestone gates,
performance budgets, and the device QA plan.
