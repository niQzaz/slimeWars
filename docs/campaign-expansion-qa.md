# SlimeWars: Campaign expansion (0.8.0-dev)

## Player promise and scope

Continue the original offline Gel Garden RTS. Capture and reinforce colonies,
earn timed Living Trails, and expand on multiple fronts. A second page of four
original maps extends the campaign; difficulty and mission stars give replay
value without adding an economy, hero system, monetization, accounts or network
services. Existing combat, wave size, dispatch percentages, automatic upgrades,
trail speed and fixed-step rules are unchanged. Dependencies are unchanged.

## Mission and rating design

Each mission uses its own immutable map and time thresholds. One star is awarded
for any victory; two if active simulation ticks <= silver seconds × 20, and
three if ticks <= gold seconds × 20. The exact decisive tick determines rating;
pausing does not count. Results show centiseconds and cards show the selected
difficulty's record. Time goals are initial tunables, not human playtest data.

| Mission | Bases (P / N / E) | Gold (s) | Silver (s) | Design |
|---|---:|---:|---:|---|
| First Contact | 1 / 1 / 1 | 18 | 32 | Passive training |
| Crossroads | 1 / 3 / 1 | 35 | 60 | Center and expansion |
| Split Stream | 2 / 3 / 2 | 45 | 75 | Two fronts |
| Bloom Basin | 2 / 5 / 2 | 55 | 90 | Trail routes |
| Lantern Ridge | 2 / 4 / 2 | 35 | 65 | Diagonal flank and ridge |
| Twin Delta | 2 / 5 / 2 | 24 | 55 | Split wings and core |
| Spore Ring | 3 / 5 / 3 | 42 | 75 | Ring, defend rear |
| Heart of Gel | 3 / 5 / 3 | 55 | 95 | Multi-front finale |

Any victory, regardless of rating or difficulty, unlocks the next contiguous
mission. No grind or difficulty gating. Original four normal maps retain their
prior initial state and AI policy; training always uses passive opposition.

## Difficulty and AI

Normal uses each map's established settings. Easy adds 40 ticks initial delay,
multiplies the interval by 1.6 (rounded up), adds 4 reserve and 1 capture margin,
and uses the basic policy. Hard halves initial delay, multiplies the interval
by .65 (rounded up, at least 12 ticks), decreases reserve by 2 (at least 3),
adds 2 capture margin, and enables the tactical policy. New maps and normal
skirmish use tactical mode. Nothing changes initial troops, production, movement,
damage, wave schedule or the player's capabilities. No hidden information.

Tactical AI may reinforce an insufficient ongoing attack from available colonies.
It credits only friendly waves predicted to arrive within the new dispatch's
horizon and accounts for public defender garrison, production and reinforcements.
It favors high-output targets and affordable focused attacks; stable base ID
iteration resolves ties. Defensive reserve, existing reinforcement and fallback
consolidation remain. This is a conservative heuristic, not a perfect combat
forecast. Tactical mode deliberately does not alter the old Normal replay tests.

## State and UI

- Two pages of four cards share drawing/hit areas. Previous/next page and difficulty
  selectors are mutually exclusive tap regions. Locked cards have no action.
- Difficulty is chosen in the campaign browser, remembered, and locked when a
  battle starts (including after restart). Training ignores difficulty and has
  one shared Normal record. Skirmish uses the choice but never writes campaign.
- Campaign codec v2: `v2|first-contact:normal:331|crossroads:easy:800`.
  Legacy v1 records map to Normal, preserve all original mission IDs, unlock
  mission 5 if the four original maps cleared. Migration writes only at the
  next improved/new victory; v1 remains valid until then. Future-format saves
  stay read-only; invalid/noncontiguous records cannot unlock missions.
- Settings codec v2: `v2|110|RU|HARD`. Existing v1 audio/motion toggles are
  retained; locale defaults Russian, difficulty Normal. English is one tap
  away in Settings. No simulation strings or persistent IDs are translated.
- Extended bundled DejaVu Sans bitmap atlas to 512×1024, adds full Russian
  alphabet, stars and comparison glyph. License retained, no runtime font
  generator or dependency. Additional RGBA atlas capacity ~1 MiB.

## Executed QA

Clean build using the existing Gradle 8.13, Java 17 target, libGDX 1.13.1,
AGP 8.11.1, JUnit 5.11.4:

```sh
./gradlew --offline --no-daemon -Pandroid=true clean :core:test :game:test :lwjgl3:installDist :android:assembleDebug
```

Local bundled Gradle distribution was invoked directly because the wrapper
cannot access the public download URL in this environment. SUCCESS: 52 tasks,
52 executed. 104 core and 34 game JUnit tests, 138 total, zero failures, errors
or skips. The original three recorded normal-difficulty winning playthroughs
retain their exact victory ticks. Added tests cover difficulty cadence, tactical
follow-up and duplicate protection, frame partition determinism, v1/v2/future
progress, per-mode records, thresholds, page hit areas, locale/settings migration
and glyph coverage.

### Reference-player balance probe
A deterministic test examines public state twice every half second, chooses
legal 25/50/75/100% dispatches considering travel, production, visible enemy
arrivals and risk, and never mutates troops outside legitimate commands. All
21 active-opponent combinations won within the 240-second test cap. The
Hard finale uses a more cautious expansion-first policy; the final ring's
starting garrisons were tuned after initial losses. Times below are observed,
not human skill ratings.

| Level | Easy (s) | Normal (s) | Hard (s) |
|---|---:|---:|---:|
| Crossroads | 37.65 | 38.75 | 51.70 |
| Split Stream | 38.50 | 49.50 | 25.70 |
| Bloom Basin | 40.55 | 62.75 | 47.80 |
| Lantern Ridge | 37.85 | 38.30 | 17.10 |
| Twin Delta | 41.80 | 25.15 | 29.60 |
| Spore Ring | 35.20 | 28.60 | 26.70 |
| Heart of Gel | 56.90 | 60.50 | 48.35 |

A single reference strategy can exploit aggressive AI openings, so time is not
monotonic by difficulty. Higher difficulty means more frequent/tactical AI
decisions, not a guaranteed harder outcome for every play style. Human
difficulty curve, win rates, target clear times and star thresholds need
playtesting. No unit production or combat tuning outside level start data.

### Actual graphical interaction (LWJGL3 virtual display)
Final clean distribution executed at 1100×700, 800×450 and 1440×648.
- Fresh profile: Russian home and settings, switch English and back, select Hard,
  visit second page, locked card click ignored, return to training. Legal
  capture, trail, boosted order, victory with three stars at 16.15 seconds.
  Next mission unlocked. Saved `v2|first-contact:normal:323`.
- Close/reopen same profile: Russian, Hard, saved stars and second mission
  unlocked; inspect 800×450 level chooser. Saved preferences
  `v2|110|RU|HARD`.
- Separate legacy profile: v1 four-win progress and muted audio/reduced-motion
  settings. Home shows 4/8 and next fifth mission. Page 2 shows only fifth
  playable. Resize 1440×648, enter fifth mission, dispatch toward lower neutral
  colony, observe player/enemy waves and pause. Legacy file is preserved until
  a new/improved win. Desktop virtual audio output, no listening test.
- Actual final build screenshots: [home](expansion-home.jpg),
  [new campaign](expansion-levels.jpg), [wide battle](expansion-battle.jpg),
  [victory](expansion-victory.jpg), [settings](expansion-settings.jpg),
  [small layout](expansion-small.jpg).

### APK checks
Debug version 0.8.0-dev / versionCode 7, 4,586,414 bytes; package
`io.github.niqzaz.slimewars`, min API 26, target 35, arm64-v8a, armeabi-v7a,
x86_64. APK Signature Scheme v2 verified, same signer certificate as 0.7.0-dev;
16 KiB ZIP alignment verified. Font and all ten native uncompressed OGG assets
confirmed in the APK. SHA-256:
`627686070302d4c45afe74b401ecc0e1692f5d52cd9a28775d4228007cc1b9d2`.

Outstanding: no actual Android install/emulator, device input/safe-area,
audio focus/listening, thermal/CPU/GPU/memory profile or human playtest.
Debug signed APK is not a Play release. Next milestone: internal Android beta,
device matrix and player feedback, then refine difficulty/star times and
release readiness.
