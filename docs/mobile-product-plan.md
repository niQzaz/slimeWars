# SlimeWars — Android-first product brief and production plan

## Product direction
**Fantasy:** command a living colony of luminous slimes, grow it, and outmaneuver
an opposing colony across small hand-authored battlefields. An original,
offline-first, landscape 2D RTS for short touch sessions. Android first; iOS after
a stable vertical slice. No accounts, ads, microtransactions, live service, or
multiplayer in this slice. No copied maps, characters, sound or interface.

**Loop:** inspect the map → select a producing nest → choose 25%, 50%, 75%, or 100% →
tap a destination → read the travel path and projected conflict → capture,
reinforce, or recover → eliminate opposing forces → retry or progress.
Aim for 2–5 minute matches in the eventual tuned game; this is a design target,
not observed playtest evidence. New players should understand dispatch and
ownership in a single short encounter. Experienced players optimize expansion,
timing, reserves, and reinforcement.

**Differentiator experiment: Living Trails (implemented in 0.5.0-dev;
player comparison pending).** After an army successfully arrives, the faction leaves a
temporary gel trail on that directed base-to-base route. A subsequent army
dispatched on the same faction/route within 12 seconds travels +25% faster; the
boost does not create units or stack, and the route is refreshed only by a
successful final-wave arrival with both endpoints friendly. A capture by another faction invalidates the old connection.
The trail is visible as a fading colored strand and must communicate its
remaining lifetime independently of color. It creates a meaningful choice:
rapid successive waves on a known route versus new expansion. Test with and
without the mechanic. Verify exact tick timing, expiration, capture invalidation,
no stacking and no unfair hidden AI benefit. Tune 12 s / 25% only after observing
players; neither distinctness in the market nor balance is asserted.

## Earlier slice (Android sandbox, 0.2.0-dev)
- Existing deterministic core: fixed tick 0.05 s, no libGDX in domain code.
- One original nine-base board, equal combat rules for player and AI.
- AI: first choice at tick 80 (4 s), then one order opportunity every 40 ticks
  (2 s). Reserve 8, capture margin 2. Defend visible threatened nests first,
  target affordable neutral or hostile nests second, consolidate toward a frontline
  third. Forecast production and friendly reinforcements using arrival estimates.
  No additional troops or hidden game state. Heuristic is fallible by design.
- Session: win/lose/draw, pause, restart. App background pauses match;
  foreground remains paused until explicit resume. UI frame delta is capped
  at 0.25 s to avoid unseen catch-up after an interruption; core tick semantics
  remain unchanged.
- Single-touch source → target taps, tap release commits; drag and multitouch
  cancel the pending gesture. Same-base or empty-board taps deselect.
  Enlarged base hit radius 55 world units; geometry remains unchanged.
- Adaptive landscape viewport preserves the board and expands horizontally on
  wider phones. Controls anchor to safe edges. Phone cutout insets are read from
  libGDX; physical-device verification remains a gate.
- No save during process death yet. Offline Android debug APK; iOS deferred.

## Architecture / data flow
```
AndroidLauncher ─┐
Lwjgl3Launcher ─┴─> game (GameScreen, BattleInputController, WorldRenderer, HUD)
                     │
                     v
                    core (BattleSession → EnemyAi / SendArmyCommand
                          → GameSimulation → Production / Movement / Combat
                          → GameWorld)
```
Only the domain can mutate the world. Input emits validated commands; rendering
reads state. The AI runs on the same tick boundary as the simulation and uses
the same dispatch command. Match reset constructs a fresh world and AI.
Target Java 17, existing libGDX 1.13.1 and Gradle 8.13. Android module is optional
for desktop builds with no SDK; AGP 8.11.1, min SDK 26, compile/target 35 for
this debug build. Recheck current store policy and native library requirements
before any release; these settings are not a Play compliance declaration.

## Visual identity: Gel Garden
Original low-clutter, luminous gel forms against navy. Friendly nests rounded
and mint; foe nests diamond and coral; neutral nests hexagonal and lavender.
Owner prefixes P/E/N reinforce color. White count inside base, dark moving
markers with faction fill, dashed route, bright selection ring. The board
remains primary; header only ownership counters, timer, pause, bottom bar only
command feedback and send share. No decorative badges or permanent extra panels.
UI is English in this slice; Russian localization and expansion testing are
planned. Palette: #101A27 navy, #142331 board, #1C2A3A panel,
#73E9BA player, #FF9588 enemy, #B8B8D3 neutral, #F3F7F9 text.
Use a high-resolution single bitmap-font atlas, linear filtering for text.
Touch controls target at least 48 dp on common landscape phone sizes; actual
safe-area-adjusted dp targets and contrast require device measurements.

### Asset manifest
| ID / source | Role | Format / size | Rights / import |
|---|---|---|---|
| Procedural base/army/routes | Gameplay readability | ShapeRenderer geometry; world coordinates | Original project code, no external sprites |
| ui/slime-ui | HUD and counts | 512×512 RGBA atlas + BMFont .fnt, ASCII | DejaVu Sans, license retained beside atlas; linear filter |
| ic_launcher | Debug app icon | 192×192 PNG, drawable-nodpi | Original procedural drawing; generator in tools |
| UI transitions | Next polish pass | Selection pulse 120 ms, arrival ripple ~240 ms, capture flash <=350 ms | Presentation-only; no damage or gameplay on animation events |
| SFX/music | Next polish pass | Short mono OGG/WAV cues, optional looping music | Original/cleared audio only; none shipped in current slice |

Audio map for later: tap/select, dispatch (short plop), reinforcement (soft
chime), capture (rising chord), defeat of army (muted pop), win/loss. Limit
concurrency, separate effects/music/master, respect audio focus and background.
No audio dependency/service or live recordings are added in this slice.

## Gesture and progression update (0.3.0-dev)

See [gesture and automatic base upgrade rules](gesture-upgrade-qa.md). This
update replaces persistent troop-share buttons with drag-to-target and a
selection-only exact-count slider, and adds four automatically earned levels.
The earlier interface description above documents the 0.2.0-dev baseline.

## Marching army and share picker update (0.4.0-dev)

See [wave combat, original slime sprites, percentage menu and validation](swarm-wave-qa.md).
Orders now move as schedules of up to 24 waves; each wave is processed separately
at the fixed simulation tick. The actual field shows gel infantry with locomotion
and impact feedback, with a bounded visual LOD. The four percentage modes are
available through a single expanding circular HUD control. This supersedes the
0.3.0-dev selection-only slider.

## Living Trails update (0.5.0-dev)

See [mechanic, tests and comparison protocol](living-trails-qa.md). New matches
start with the mechanic enabled. A single pause-menu action restarts with the
opposite mode; compare both modes on the same board. The rule creates a directed
channel only after the final wave arrives with friendly endpoints and unchanged
source ownership; the destination may have been captured by this order. A boost
is locked at dispatch and never changes the wave launch interval or damage.
 
## Campaign vertical slice (0.6.0-dev)

See [campaign design, save schema and QA](campaign-qa.md). Main menu, level
selection, contextual tutorial and four hand-authored maps provide the first
offline progression loop. Progress persists through app restarts, fastest
simulation time is recorded, and previously cleared missions can be replayed.
Skirmish retains the experimental comparison mode. The ability to resume a
partially played battle after process death is still deferred.

## Gel Garden polish (0.7.0-dev)

See [art, sound, resource budgets and QA](gel-garden-polish-qa.md). Original
art and sound assets are integrated; audio and reduced motion settings persist.
The desktop visual and audio initialization smoke and APK build are verified.
Actual device frame timing, memory, audio focus, thermal testing, and localization
remain outstanding.

## Campaign expansion (0.8.0-dev)

See [campaign expansion, difficulty, grading, localization and QA](campaign-expansion-qa.md).
Four new maps extend the original campaign to eight. All difficulty choices use
the same combat simulation. Best times are stored per difficulty; v1 progress
migrates to Normal. Russian and English use the same local bitmap font. The
reference player can win all 21 active-opponent map/difficulty combinations
with ordinary dispatch commands; human difficulty evaluation is still pending.

## Living Trails 2.0 — 0.10.0-dev

See [beta rules, verification and balance protocol](living-trails-beta-qa.md).
Route tiers, junction disruption, meaningful reinforcement, tier feedback and
fair AI logistics are the first gameplay beta increment; no new base types or
missions until this mechanic is tested on Android.

## Balance and stability — 0.10.1-dev

Owner confirmed 0.10.0-dev runs. Tactical wave-aware defense, offline save-code
transfer, and opt-in frame diagnostics strengthen the beta before new content.
See [beta stability QA](beta-stability-qa.md). Same-key upgrade is still a
separate signing and handheld validation gate.

## Roadmap / stage gates
| ID | Deliverable | Definition of done | Effort (conditional) |
|---|---|---|---|
| S1 | Simulation + desktop prototype | Fixed-tick tests, complete map loop | Completed before this slice |
| S2 | Android sandbox + deterministic AI + touch HUD | Debug APK, core regression; desktop mobile-layout interaction smoke; actual Android device gate outstanding | Current slice |
| S2b | Gesture input + automatic base levels | Validated drag dispatch, contextual slider, threshold rules, automated regressions, Android debug build | Current update |
| S2c | Marching slime waves and percentage control | Gradual authoritative arrivals, original sprite atlas, expandable 25/50/75/100 control, desktop smoke and Android APK | Current update |
| S3 | Original Living Trails mechanic | Headless tests + clear route feedback + player/AI parity + A/B playtest | Implementation complete, human A/B pending |
| S4 | Tutorial, short levels, difficulty | Home, four missions, original maps, local progress, retry/pause, headless winning playthroughs | Implementation complete; human difficulty test pending |
| S5 | Art, sound, performance polish | Original art/audio/FX, persisted accessibility settings, device budgets, localization | Presentation implementation complete; physical-device profiling and localization pending |
| S5b | Campaign expansion, difficulty, stars and Russian UI | Eight maps, migrated save, independent records, all 21 active combinations pass a legal-command feasibility probe | Implemented; human balance and device review pending |
| S5c | Visual overhaul | Eight biomes, quality tiers and reduced motion, desktop and APK CI | Implemented; physical-device profiling pending |
| S6a | Living Trails 2.0 gameplay beta | Tier progression and anti-spam, shared AI rules, bounded visual cues, JUnit and debug APK | First beta increment |
| S6b | Balance and handheld stability | Wave-aware AI, save transfer, diagnostics, A/B playtest on all 8 maps, signing continuity and device FPS/memory/thermal | 0.10.1-dev implementation; handheld metrics pending |
| S6c | Base specialization | Playable Standard/Nursery/Fortress/Relay skirmish, deterministic role and AI tests, unchanged campaign | 0.11.0-dev role-map beta |
| S6d | Campaign expansion | Four original missions teaching roles and network tactics, preserve all original records | 0.12.0-dev implementation; human balance and handheld QA pending |
| S6e | AI and gameplay balance | Visible-wave forecasts, equal dispatch shares, network defense and counterplay, preserve fair shared rules | 0.13.0-dev implementation; human playtest pending |
| S6f | Replayable Expeditions | 24 seeded tactical sectors, conquest/relay control, independent mastery and durable transfer | 0.14.0-dev replayability beta; human retention and device QA pending |
| S6g | Premium visual polish | Unified UI geometry and tokens, accessible states, screenshot comparisons, no additional modes | 0.14.1-dev: desktop visual iterations, JUnit and debug APK validated (PR #17); device and player checks remain release gates |
| S6g | Release preparation | Polish tutorial/HUD, stress and handheld profiling, debug-to-release signing plan, device matrix | Next stable increment |
| S6h | Optional replayability follow-up | Shareable seeds and rule modifiers, unrestricted challenge archive only if playtest supports them | Post-feedback |
| S6 | Internal Android beta | Verified APK/AAB, signed build via owner credentials, device matrix, crash/thermal evidence | 1–2 weeks |
| S7 | Release and later iOS | Recheck official SDK/store/privacy requirements, real-device QA and owner approval | Depends on accounts/devices |

## Quality / performance gates
Automated: same initial state and command tick sequence produce identical
results; valid and invalid dispatches; AI order cadence, forecast, reserve,
reinforcement, frame partitioning, pause and enlarged touch selection; no
negative counts; win/loss/restart. Benchmark informational core tick percentiles
with tools/CorePerfProbe.java; this is a host JVM CPU probe, not GPU/frame data.
Performance targets (not measurements): stable 60 FPS (16.7 ms/frame), fallback
30 FPS on low-tier phones if profiling warrants it; P95 sim-tick CPU <2 ms under
normal match conditions, no steady heap growth; aim <150 MiB process memory
after 10 minutes, app download <30 MB before content packs. Warm load <3 s on
mid-tier device. Measure CPU/GPU, frame P50/P95/P99, memory and thermal behavior
after 10-minute repeated matches. Do not equate 20-Hz simulation with FPS.
Single font texture, primitive geometry, no physics engine, backend, ad SDK,
or per-slime simulation. Reduce allocations/overdraw only after profiling.

Required handheld checks (not implied by desktop preview):
- Low-tier Android 8/9 arm64 or 32-bit ARM, modern mid-tier Android 13/14,
  Android 15/16 with camera cutout, 16:9 and 20:9 landscape, wide tablet.
- Fresh install via debug APK, source/target taps, double taps, two fingers,
  accidental drag, right/left landscape, safe insets and system gestures.
- Background/resume and screen lock; explicit pause, no background time
  advance, restart, win and loss, process death (currently fresh match).
- Airplane mode; no online service needed. Capture logs, actual screenshots,
  CPU/GPU timings, allocations/GC, memory and heating; check 16 KB native pages
  and package alignment before distribution.
- No public release/signing key, monetization or account creation without
  explicit owner approval. Establish production signing and privacy
  disclosures when store distribution is requested.

Reference docs (checked for this implementation): Android Gradle Plugin
8.11 compatibility (Gradle 8.13/JDK 17):
https://developer.android.com/build/releases/agp-8-11-0-release-notes
libGDX starter activity:
https://libgdx.com/wiki/app/starter-classes-and-configuration


## Evolution roadmap (owner-approved)
- 0.15.0-dev: three linked battles, six mutations, deterministic choices and local run checkpoint; pending owner playtest.
- 0.16.0-dev: five-battle Evolving Expeditions, branching risk/reward, recovery, independent checkpoint.
- 0.17.0-dev: three symmetric biome rules, dual-relay capture, versioned route compatibility; owner accepted.
- 0.18.0-dev: Colony Mastery, profile/collections/records and two trade-off starts; owner authorized continuation.
- 0.19.0-dev: Apex Colonies, two shield/feeder/trail finales in generator 4; legacy generators untouched. Owner authorized continuation.
- 0.20.0-dev: Challenges & Sharing implemented (UTC day/week, 3/5 battles, unrestricted archive, independent local records, versioned share codes). Owner playtest and physical-device QA pending.
- 0.21.0-dev: Player Journey UX (approved architecture B), two directions, recommended next step, contextual practice and run resumption; owner acceptance and device QA required.
- 1.0.0: stable release after actual device and player QA.
Do not start the next milestone without owner acceptance.

- **0.21.1-dev — Tower investment playtest:** manual paid level upgrades, construction silhouettes and dust, preserve current navigation and saves; collect external player feedback before map/IA redesign. [Specification](tower-investment.md).

- **0.21.2-dev — Timed tower construction:** select and tap again to invest, deselect on action, 3.5-second construction, affordance and progress; keep existing art until direction is accepted.

- **0.21.3-dev — Persistent share picker:** choose any share without collapsing; explicit Back; battle gestures and pause/resume remain available.

- **0.21.4-dev — Living Citadel artwork:** integrate owner-supplied SVG levels I–IV, preserve the three faction palettes and existing mechanics.

- **0.21.5-dev — Tactical controls:** sweep through allied towers with one finger, release on a common target, preview total allocated troops; one order per source in the same tick. Dedicated outlined serif digits replace the black garrison plates. Save models and upgrade costs remain unchanged.
