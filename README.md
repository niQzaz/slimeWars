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

## Apex Colonies (0.19.0-dev)
New long routes end with Symbiont or Pulsar. Break the shield by taking
feeding relays or building an earned tier II trail linked to a captured
feeder, maintain the condition through a two-second warning, then capture
the core. New arena, visible phase and fair counterplay; old route versions
and fixed sectors unchanged. See [design](docs/apex-colonies-design.md)
and [QA](docs/apex-colonies-qa.md).

## Colony Mastery (0.18.0-dev)
Home → Colony profile: six tactical achievements, collections of discovered
mutations and eight biomes, best run progress and fastest battle per difficulty.
Unlock Network and Vanguard starting colonies for new long routes via tactical
accomplishments; each uses a normal mutation slot and brings a trade-off.
The independent profile transfer code merges discoveries and records without
changing previous campaign/sector codes. See [design](docs/colony-mastery-design.md)
and [QA](docs/colony-mastery-qa.md).

## Living Biomes & Objectives (0.17.0-dev)
New five-battle routes use deterministic symmetric forest, ice and crystal
rules, plus a dual-relay capture race. Existing generator-1 checkpoints,
short Evolution, sectors and campaign preserve original rules. See
[design](docs/living-biomes-design.md) and [QA](docs/living-biomes-qa.md).

## Evolving Expeditions (0.16.0-dev)
Expeditions → Route: five seeded battles, three standard/elite junctions,
mutation replacement and a recovery event. Independent local checkpoint,
same battle/sector mechanics, no permanent stat boosts. See
[design](docs/evolving-expeditions-design.md) and [QA](docs/evolving-expeditions-qa.md).

## Evolution (0.15.0-dev)
Expeditions → Evolution: a seeded three-battle run with two mutation choices and six distinct trade-offs, using the existing original maps and Living Trails. A run can be continued from its separate local checkpoint; leaving a battle restarts the same stage. No changes to campaign/sector records and no persistent combat power. See [design](docs/evolution-design.md) and [QA](docs/evolution-qa.md).

## Continuous battlefield (0.14.2-dev)

Full-window biome art extends behind the HUD and safe-area margins; soft edge gradients replace the framed board/header/footer. Base coordinates, simulation and interactions are unchanged.

## Premium visual polish (0.14.1-dev)

Original gel-garden art, unified rounded UI surfaces and input states, calmer controls and HUD. See [research](docs/design-research.md) and [design system](docs/design-system.md). Visual acceptance and device QA tracked separately.

## Expeditions (0.14.0-dev)
- Separate replayable mode: 24 reproducible sectors across three layout families
  and eight biomes. Conquest or a symmetric 20-second central Relay objective.
- Each victory unlocks the next sector. Optional speed and route mastery medals
  provide goals without stat buffs or deadlines. Records are separate by
  difficulty. Campaign progress is preserved and save transfer includes sectors.
- Select Expeditions from the home screen. See [rules and QA](docs/expeditions-qa.md).

## Intelligent Rival (0.13.0-dev)
- Missions 9–12 and skirmish use a visible-wave forecast with the shared combat,
  production and armor rules. The rival avoids redundant attacks, saves hubs
  only when reinforcements can reach them, and punishes exposed launch points.
- AI orders in the new policy use exactly the player's 25/50/75/100% choices.
  No hidden resources, movement bonuses or additional orders per decision.
- Previous eight missions retain their established behavior and records.
  Relay tutorial waits for the last wave before prompting another upgrade.
- See [Intelligent Rival QA](docs/intelligent-rival-qa.md).

## Logistics campaign (0.12.0-dev)
- Twelve missions in three pages: Rootworks (Nursery), Shell Pass (Fortress),
  Current Gate (Relay tiers), Mycelial Siege (network disruption and defense).
- New maps use real shared combat and trail rules, role badges and reactive
  RU/EN tips, with no compulsory side objectives or new controls.
- Existing eight mission IDs, maps and records are unchanged. Completing #8
  unlocks #9; old v1/v2 saves and transfer codes load. Records for #9–12 use
  v3 to guard against accidental overwrite on downgrade.
- See [logistics campaign and QA](docs/logistics-campaign-qa.md).

## Base specialization (0.11.0-dev)
- The skirmish offers Standard, Nursery (+35% production), Fortress (blocks every
  third hostile unit, -15% production), and Relay (+4 s outgoing trails).
- Static role badges and localized hints; AI respects role rules; no new
  controls or dependencies. Existing eight missions and best records unchanged.
- See [base roles and QA](docs/base-specialization-qa.md).

## Beta stability (0.10.1-dev)
- Tactical AI now forecasts individual wave arrivals, including visible friendly
  reinforcements, to defend bases without hidden bonuses.
- Settings → Beta tools: portable offline campaign code, best-record merging,
  and optional FPS / p95 frame diagnostics. Existing progress format unchanged.
- See [backup steps and beta QA](docs/beta-stability-qa.md). Preserve progress
  before changing debug signing certificates.

## Living Trails 2.0 (0.10.0-dev)
- Directed gel routes progress through I (+25%, 12 s), II (+40%, 16 s),
  and III (+55%, 20 s). A successful order of 2+ units earns a new route;
  reusing an active generation with 6+ units upgrades or refreshes it only
  after the final wave. Parallel orders cannot advance the same generation twice.
- Capturing a junction severs all its incident connections. Expired and severed
  routes start over at I; committed movement is unaffected. No new buttons,
  resources or automatic dispatches; Classic disables the entire feature.
- AI values logistics junctions and uses the same dispatch speed, with modest
  priorities for timely reinforcement and a tactical junction reserve.
- Tier-dependent width, glow, directional beads, remaining-time bar and
  gesture boost; reduced motion retains static feedback.
- See [Living Trails 2.0 beta notes](docs/living-trails-beta-qa.md).

## Visual overhaul (0.9.0-dev)

SlimeWars now has eight distinct painted microscopic biomes, organic colony and infantry atlases, tinted atmosphere, gel bursts and trail feedback, a full-screen illustrated front end, refreshed campaign previews and animated match results. Low, Medium and High graphics quality adjust visual budgets; reduced motion still turns off decorative motion. Campaign IDs, progression encoding and combat rules are unchanged. Graphics settings migrate v1/v2 to v3 without changing the campaign snapshot.

See [visual overhaul engineering and QA notes](docs/visual-overhaul-qa.md) for asset provenance, quality tiers and actual verification limits.

## Campaign expansion (0.8.0-dev)
- Eight original missions across two pages, preserving the original four maps.
  The new ridge, delta, ring and finale increase multi-front and trail play.
- Select Easy, Normal or Hard from the campaign browser; the selected mode also
  applies to skirmish. Difficulty changes AI decision cadence, reserve, capture
  margin and tactics, never production, damage, movement or starting resources.
  Training is identical in all modes.
- Up to three stars on victory according to mission time; best active time and
  stars are stored independently for each difficulty (shared training record).
  Any victory unlocks the next mission. v1 saves retain their old times as Normal
  records and migrate to v2 on the next improved/new victory.
- Russian UI by default (including upgraded settings), with English selectable
  from Settings. The offline bitmap atlas includes Cyrillic and stars. No new
  dependencies or online services.

![Expanded campaign at wide layout](docs/expansion-levels.jpg)

[Russian home](docs/expansion-home.jpg) · [Battle](docs/expansion-battle.jpg) ·
[Victory stars](docs/expansion-victory.jpg) · [Settings](docs/expansion-settings.jpg) ·
[Design, balance probe and QA](docs/campaign-expansion-qa.md)

## Gel Garden (0.7.0-dev)
- Original illustrated micro-garden home and subdued battlefield, living colony
  atlas (four levels), and animated jade/coral swarm sprites. Shape, color and
  numerical garrisons continue to distinguish factions and levels.
- Capture, impact, reinforcement and upgrade effects reflect committed simulation
  state. The original ambient loop and nine event cues are optional.
- Settings stores music, sound effects and reduced motion independently on the
  device. Reduced motion removes bounce and excess particles, and opens the share
  menu instantly; actual movement and combat are unchanged.

![Gel Garden home (actual desktop screenshot)](docs/gel-garden-home.jpg)

![Gel Garden swarm battle (actual wide-layout desktop screenshot)](docs/gel-garden-battle.jpg)

[Settings](docs/gel-garden-settings.jpg) · [Levels](docs/gel-garden-levels.jpg) ·
[Living trail](docs/gel-garden-trail.jpg) · [Art manifest and QA](docs/gel-garden-polish-qa.md)

## Original campaign slice (0.6.0-dev)
- The home screen offers Start/Continue, Choose level and Skirmish. Four original
  sequential missions teach capture, reinforcement, Living Trails, expansion and
  multi-front strategy. Training has a passive rival; the three subsequent maps
  use increasingly frequent deterministic AI decisions.
- Victory unlocks the next level. Each mission can be replayed and its fastest
  active simulation time is saved locally, offline. Defeat, draw, restart and
  skirmish do not change campaign progress.
- Training uses non-blocking contextual guidance. Skirmish preserves the previous
  nine-base prototype and Trails/Classic comparison. Pause or results can return
  to mission selection/home; only completed progress is saved, not an active match.

[Campaign home](docs/campaign-home.png) · [Level select](docs/campaign-levels.png) ·
[Training](docs/campaign-training.png) · [Campaign rules and QA](docs/campaign-qa.md)

## Play
- Hold a mint round nest, drag to any other nest and release. A route preview
  marks the destination before an army is created. Tap source then target is
  also supported.
- The circular **SEND** control always shows the current share (50% by default).
  Tap it to unfold 25%, 50%, 75% and 100% in the footer; choose shares freely
  while it stays open. The original circle becomes Back to collapse it.
  The selected share persists within the match. The source's
  current garrison determines the count, rounded down, minimum one for a
  nonempty nest. Desktop shortcuts 1/2/3/4 select the same four shares.
- Release off a destination, drag from an enemy/neutral nest, or return to the
  source to cancel. A second touch cancels a pending gesture until all fingers
  lift. The expanded picker does not block board taps or drags; it remains
  open across pause/resume.
- Each order reserves its units immediately and sends marching waves 0.15 s
  apart. Actual arrivals subtract defenders or reinforce the current owner
  wave by wave. Original animated mint/coral slime sprites depict the march.
  Large armies use visual sampling, with 900 sprites maximum per frame.
- Tap your selected tower again to invest 15, 25 or 40 defenders
  in levels II, III or IV. Production multipliers are 1x, 1.5x, 2x and 2.5x.
  A single tap selects; tap another tower or drag to send troops. All bases
  start at level I; capture resets the level. Neutral bases cannot upgrade.
  Selection clears on purchase. Construction lasts 3.5 active seconds; the old production rate continues until completion. A gold chevron and subtle glow indicate affordability; a progress track shows the active build.
- **Living Trails:** after the last wave of a successful order arrives, a temporary
  directional gel trail connects two friendly nests if at least two units
  were dispatched. Send again along it for a locked +25%, +40% or +55% bonus.
  A completed 6+ unit reuse progresses the current generation or refreshes
  its maximum tier. Arrows, tier pips and remaining time identify the route.
  Capture breaks every connection at that base. Player and AI share the rule.
- Tap Pause or Back/Esc when nothing is selected. Resume or Restart in the dialog.
  In Skirmish choose "Restart: Classic" or "Restart: Trails" to compare.
  Switching mode resets the match; campaign missions always use trails.
  App background stays paused when it returns. Restart resets match, IDs and AI.
- Coral diamonds are the active opponent; lavender hexagons are neutral.
  Numbers show current base garrisons. P/E labels show the current base level;
  successive outlines and pips provide visual cues.
- Eliminate enemy bases and armies to win. Losing all player bases and armies
  is defeat. A travelling or committed army keeps its faction alive.

![Living trail and boosted dispatch (actual desktop preview)](docs/living-trail-preview.png)

[Wide layout](docs/living-trails-wide.png) · [Classic comparison](docs/living-trails-pause.png) · [Living Trails rules and QA](docs/living-trails-qa.md)

[Marching slimes](docs/swarm-march.png)

[Expandable percent menu](docs/swarm-menu.png) · [Wave combat](docs/swarm-arrival.png)
· [Rules and QA](docs/swarm-wave-qa.md)

## Architecture
`android` and `lwjgl3` → `game` (libGDX screen, renderer, touch input, HUD) →
`core` (headless simulation, match controller, AI, level, rules and commands).

`GameSimulation` runs fixed 0.05 s ticks: AI command hook → production → movement
→ combat → expiry/tick advance. Every army is one bounded schedule of up to 24 nonempty waves.
Combat resolves simultaneous arrivals by army ID, then wave index. Friendly
waves reinforce; stronger hostile waves capture with survivors, weaker ones
are defeated, equal forces keep the defender's owner with zero garrison.
Ownership and count are read again for each wave; a later wave may reinforce
a newly captured base. Invalid dispatches cannot mutate the world. The match
freezes on the decisive tick.
A paid base upgrade is an explicit, validated command. The fee comes from the
current garrison and the next tick uses the increased rate. Production and
reinforcement never auto-upgrade; fractional production carries across upgrades.
Capture resets level and fractional production. The AI uses the same prices.
Living trails are keyed by directed base pair and endpoint ownership revisions,
with expiry measured in completed simulation ticks. The command locks the speed
when dispatched; an already travelling army retains that speed. The AI forecasts
using exactly the same dispatch-speed query.
The presentation caps long frame deltas at 0.25 s and discards background time.

`core/campaign` adds immutable level data, reactive tutorial hints, versioned
progress, and a storage port. `game` owns screen transitions, menu hit testing,
and a libGDX Preferences adapter. Only victories update campaign progress;
the best time is stored in ticks. Replacing a screen disposes its graphics
resources and removes its input processor. The combat model remains headless.

The Android sandbox has deterministic AI, a responsive mobile HUD,
original Gel Garden bases, animated slime infantry and original audio. Further
human difficulty/balance evaluation, Living Trails playtest, in-progress match saves, multiplayer, iOS,
store release and physical-device profiling remain separate future work.

See [mobile product and production plan](docs/mobile-product-plan.md) for
concept, differentiator, art and audio direction, architecture, milestone gates,
performance budgets, and the device QA plan.

### 0.20.0-dev — Challenges & Sharing

The home screen now includes offline daily (3 battles) and weekly (5 battles,
Apex finale) challenges, free past dates, local best records and a played-code
history. Copy a short challenge code to share the same generator, seed and
starting rules; paste it into Challenges to play independently. Active attempts
and records are isolated per code, and ordinary progression stays untouched.
See [design and save semantics](docs/challenges-sharing-design.md).

### 0.21.0-dev — Player Journey UX
- Two primary destinations: Campaign (missions, sectors, practice) and Expeditions (3/5 battles, calendar and codes). Colony and Settings are utilities, not modes.
- One home recommendation: next mission, one active run, a picker for multiple independent active runs, or a short expedition after completing the campaign.
- Actual phase and source are shown when resuming; existing challenge codes, generators, mission/sector IDs, mastery and checkpoint file formats are unchanged.
- Practice lets players choose Trails or Classic before battle. Tutorial hints may be hidden or restored from the first mission's pause menu. Destructive battle actions require confirmation.
- Development APK only. No stable release or merge until owner playtest and acceptance.

### 0.21.3-dev — Persistent share picker

Four percentage controls remain open during battle; the original circle becomes Back. The picker does not intercept board gestures.

### 0.21.2-dev — Timed tower construction

See [manual upgrade and construction QA](docs/tower-investment.md). Navigation is unchanged from 0.21.0-dev, intentionally.

### 0.21.4-dev — Living Citadel artwork

Four approved SVG levels, recolored enemy and neutral variants, and the existing construction/selection effects. See [asset pipeline](docs/citadel-art.md).

### 0.21.5-dev — Tactical Controls
- Drag from an owned tower through other owned towers to enroll them; release on an enemy or neutral tower to attack, or another owned tower to reinforce.
- Each source sends the selected percentage of its current garrison, as a separate route in the same simulation tick. The target never sends to itself; invalidated sources are omitted, dropping on the origin or on empty ground cancels. No changes to unit movement, trail rules or saves.
- Garrison numerals use a dedicated outlined DejaVu Serif Bold digit atlas instead of a background plate.

### 0.22.0-dev — Living Front (practice experiment)

Four opt-in battles under Campaign → Practice. Compare timed relay responses, reinforcement estimates and two maps with mandatory gate crossings. The separate SlimeWars Lab Android target can coexist with the primary game. See [playtest notes, controls and limits](docs/living-front.md).

### 0.22.1-dev — Gate towers

Open **Storm the gate** from the Lab home screen. Supply the near tower, then issue a separate straight assault through the gate. Only paired towers can cross, even after capture. **All 4 front maps** opens practice. Campaign rules and saves are unchanged. See [field guide](docs/living-front.md).
