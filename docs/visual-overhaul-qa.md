# SlimeWars 0.9.0-dev — visual overhaul
## Art direction
A painterly microscopic world with dramatic but restrained illumination: cool mint player, warm coral opponent, lilac neutral, warm gold upgrades. Surface lighting uses translucent, softly shaded gel membranes, irregular roots and buds; dark reservoirs preserve garrison readability. Background decoration does not create new obstacles or change any map coordinates. Each mission keeps its original stable ID, layout, AI and rules.

| Mission | New biome | Detail |
|---|---|---|
| First Contact | Glowing forest | Moss, fern, roots, cyan fungi |
| Crossroads | Crystal caverns | Violet mineral cave walls and crystals |
| Split Stream | Mushroom valley | Amber mushroom lamps, mauve substrate |
| Bloom Basin | Flooded ruins | Turquoise water, ancient masonry and caustics |
| Lantern Ridge | Frozen lands | Frost, icy floor, rocks and snow |
| Twin Delta | Volcanic wastes | Obsidian, ember fissures and lava |
| Spore Ring | Luminous swamp | Water, lily pads, reeds and roots |
| Heart of Gel | Colony heart | Organic membrane, coral-gold cavities |

## Asset manifest
Files are original for SlimeWars, not copied from another game. The biome atlas was generated through built-in ImageGen, as one 2-column/4-row original painted terrain sheet with the eight distinct requested environments. Prompt: top-down painterly miniature RTS landscapes, quiet central playfield, dark muted terrain, organic border details, 8 equal cells, no interface, text, units or bases. Sheet was cropped cell-wise with 2px divider exclusion and packed to a 1280×1280 RGB atlas. Runtime cover-crops each cell independently. The 0.8 original Gel Garden hero is reused as a full-screen illustration. The new transparent unit, colony and effect atlases are procedurally authored in `tools/make_visual_atlas.py` (Pillow + NumPy). Existing art remains available for asset tests and historical references.

| Asset | Runtime size | Role |
|---|---:|---|
| art/biomes-v9.jpg | 1280×1280 | all 8 maps, fixed atlas cells 640×320 |
| art/colonies-v9.png | 512×512 RGBA | four tiers, three factions, 128×128 cells |
| art/swarm-v9.png | 384×192 RGBA | four silhouettes for each team, 96×96 cells |
| art/effects-v9.png | 256×128 RGBA | radial glow and energy wave, tinted by faction or biome |

## Presentation changes
- Full-screen illustrated home, darkened interface backing and animated slime sprites, page fade and press response; mission cards use individual biome previews and localized biome names.
- Battle uses atlas floor, subtle moving atmosphere, gradient HUD, soft colony illumination, reactive scale on reinforcement/impact/upgrade/capture, production buds reading fractional production, and travel-end fades.
- Swarms vary in silhouette, scale and phase, squash/stretch during marching and gain occasional trail afterimages. Existing wave and event rules are authoritative; no independent visual physics or model changes.
- Capped atlas-based radial bursts on committed arrivals/captures/upgrades, route core highlights, improved dispatch bubbles, animated capture counters.
- Result screen stars reveal in sequence, timer eases to actual result, navigation remains actionable during animation. Reduced motion keeps static cues and immediate stars/time.
- Quality persisted independently of campaign. V1 and v2 presentation settings migrate to v3 with Medium default. No change to campaign codec.

| Quality | Atmosphere motes | Primary swarm sprites | Max burst droplets / cue |
|---|---:|---:|---:|
| Low | 12 | 300 | 3 |
| Medium | 28 | 600 | 6 |
| High | 52 | 900 | 10 |

Each mote uses two quads; Medium/High boosted swarms can draw one translucent afterimage per four primary samples. Reduced motion disables motes, bounce, production buds, trails' movement and afterimages. The new atlas art is reused across screen changes and disposed by the existing game owner. The quality values are designed budgets, not measured FPS.

## Performed verification (local workspace, 2026-12-18)
- Verified source HEAD of the unmerged stacked PR #9: 944ddbd4de1782022e7ee7a01b612a10447ce7f5.
- Inspected previous home, mission and battle screenshots and new original atlas artwork, verified decoded runtime texture dimensions, transparent corners, and file rights.
- Gradle wrapper attempted `:core:test :game:test :lwjgl3:distZip -Pandroid=true :android:assembleDebug`; failed before compilation because Gradle 8.13 distribution download returned Network is unreachable. The current environment lacks the SDK and dependency cache. JUnit suite, libGDX compilation, actual Desktop and Android rendering, save-through-restart smoke and signed APK are not locally verified.
- System JDK 21 compiler module with `-source 17 -target 17` compiled the entire core and pure presentation code (Biome, GraphicsQuality, UiText, PresentationSettings, HudLayout, MenuLayout, VisualMotion, SwarmLayout, ShareMenu, SoundCue and BattleFx). The local VisualProbe passed 67 assertions covering mapping/localization, v1/v2/v3 settings, graphics budget, easing, hit targets, and image decoding. This is not a Gradle/JUnit run or a full Java 17 API check.
- Existing CorePerfProbe actually ran on the host JDK 21: simulation only, p50/p95/p99 in ms, 6000 ticks each:

| Armies × troops | p50 | p95 | p99 |
|---|---:|---:|---:|
| 20 × 1 | .0016 | .0022 | .0036 |
| 300 × 1 | .0035 | .0098 | .0354 |
| 20 × 72 | .0002 | .0003 | .0004 |
| 300 × 72 | .0046 | .0049 | .0063 |

No graphics profiler, virtual display or Android device was available locally. No 60 FPS claim. This stress probe measures unchanged core simulation only, not GPU frame cost. Validate on a low-end and modern Android device for draw calls, 16.7ms frame budget, asset load, temperature, touch, low/medium/high and reduced motion, victory/retry, and 0.8 progress surviving in-place update with the same signing key. Previous baseline screenshots are in docs/expansion-*.jpg; do not treat an art atlas as a rendered screenshot.

## Build and reproduction
```sh
./gradlew --no-daemon :core:test :game:test :lwjgl3:distZip
./gradlew --no-daemon -Pandroid=true :android:assembleDebug
```
Android APK: android/build/outputs/apk/debug/android-debug.apk. A debug APK signed with a different key cannot update the prior install; preserve the original dev key to test migration in place. The CI smoke helper is `tools/capture_visual_smoke.sh`. 

### GitHub Actions attempt 1
Workflow run 50326548790 reached Gradle on a JDK 17 runner but dependency resolution for the Android Gradle Plugin failed with Maven Central HTTP 429 (Too Many Requests) before any test/compile task. The workflow now separates Desktop and Android into independent jobs and backs off only on explicit 429 errors. The Desktop smoke enables an opt-in frame probe to record host frame spacing and render-submit times (no device-GPU claims).

### GitHub Actions attempt 2 — verified CI baseline
Run [50327360827](https://github.com/niQzaz/slimeWars/actions/runs/50327360827) completed successfully for commit `232e6de6811a036e143985279e3d60dde7a95119`. Both Android and Desktop jobs succeeded, including Desktop build/JUnit, desktop window capture, Android debug APK assembly and artifact upload. This supersedes the earlier CI dependency-resolution blocker, not the physical-device QA limitations.

- [Android debug artifact](https://github.com/niQzaz/slimeWars/actions/runs/50327360827/artifacts/17240965752)
- [Desktop evidence artifact](https://github.com/niQzaz/slimeWars/actions/runs/50327360827/artifacts/17240766418)

### Stability gate (proposed 0.9.1)
Before changing visual budgets, record baseline frame timing, memory and thermal behavior on real Android hardware. Verify all eight missions, each quality tier, reduced motion, touch/cutout layout, pause/resume, and campaign progress migration with the same signing key. Record device model, Android version, build SHA, reproduction steps and observed results. Keep the existing combat rules and dependency versions unless a reproducible defect requires a change. Do not mark the device gate complete from CI alone.
