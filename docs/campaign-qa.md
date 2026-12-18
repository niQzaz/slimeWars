# Campaign — 0.6.0-dev

## Product and flow

Original Android-first, landscape, offline RTS. The campaign now teaches the
existing rules through play and rewards victory with the next mission, rather
than introducing a separate economy. No ads, accounts, backend, multiplayer or
new dependencies. The previous free battle is available via Skirmish.

Home → Start/Continue campaign or Choose level → battle → victory/defeat →
Next level / Replay / Levels. Pause offers Resume, Restart and Level select
(Home and Trails/Classic restart in Skirmish). Restart and exiting a battle
discard that battle only. No campaign progress is granted for defeat or draw.

## Mission catalog and tuning

| Mission | Nests | Initial player / rival garrisons | AI first decision / interval | Lesson |
|---|---:|---|---|---|
| First Contact | 3 | 70 / 12 | passive, rival produces 0 | Capture neutral, wait for the final wave, send on a live trail, then defeat the rival |
| Crossroads | 5 | 50 / 35 | 8 s / 3.5 s | Expand before the rival |
| Split Stream | 7 | 55+43 / 42+28 | 5 s / 2.25 s | Balance two fronts |
| Bloom Basin | 9 | 73+52 / 48+34 | 3 s / 1.5 s | Link colonies and defend multiple approaches |

All maps have stable IDs, original authored coordinates, neutral terrain and
standard production/combat except the deliberately passive training rival.
All active opponent levels use the same validated AI orders and simulation
as the original sandbox; the higher initial player garrisons compensate for
the faster AI on larger maps. The 25/50/75/100 picker, automatic base levels,
wave arrivals and Living Trails remain unchanged.

Training observes actual ownership, active directed routes and successful
boosted dispatches. Cue brackets and arrows highlight the suggested pair.
Guidance changes after a capture/arrival and recovers when the trail expires.
It is intentionally non-blocking: players can find an alternative victory,
and no special troops or forced/autoplay commands are used. Training may be
replayed or bypassed by choosing Skirmish. No required speed or timer limit.

## Progression / storage

`CampaignLevel` supplies immutable level definitions and fresh sessions.
`CampaignProgress` stores a contiguous prefix of completed missions and the
best victory tick count per level. Unlocks derive from the previous mission's
completion; no duplicate progression flags. Replays improve a personal best
only when faster. The canonical storage snapshot is one string:
`v1|first-contact:330|crossroads:775` (example). The keys are permanent IDs,
not enum ordinals. Missing saves start fresh; malformed/gapped data is rejected
as a whole; unsupported future versions and read failures preserve existing
data and make progression temporary. A write exception retains in-memory
progress, shows a warning, and retries on a later victory.

The platform adapter uses libGDX Preferences and flushes once after a new
victory/better time (not each tick). The Android and desktop preference
implementations manage the underlying persistence; this is not a guaranteed
transactional filesystem save. Active battle state is not persisted; users
restart the current mission after process death. App background freezes battle
until explicit Resume. No cloud synchronization.

## Verification

Final clean Gradle build: 52 tasks executed, success. Core: 95 tests; game:
19 tests; 114 total, zero failures, errors or skips. APK version 0.6.0-dev
(code 5), size 3,721,408 bytes, min SDK 26, target SDK 35, arm64-v8a,
armeabi-v7a and x86_64. Debug APK signature v2 and ZIP alignment verified.
SHA-256: `7ab586b53da2e6fcdf4cec101700d9f26dc6e7dd9db614e184d9763d0f52072d`.


Automated tests: original core and UI regressions plus new campaign unlock,
best time, codec round-trip, malformed/future save, write failure, read failure,
non-victory, tutorial recovery, map bounds, AI decision cadence, menu hit
targets including wide layouts, and recorded legal winning commands for all
three AI maps. The exploratory headless wins were 38.75 s, 49.50 s and 62.75 s;
these are scripted/probe times with optimal command timing, NOT human match
durations or proof of balanced difficulty.

Desktop smoke (actual LWJGL3 window, virtual display/software OpenGL):
- Fresh start home → levels → locked mission tap does not navigate → training.
- Capture, earn gel trail, send boosted order, attack passive rival and win.
- Next mission opens, pause → level select; best time and unlock visible.
- Resize from 1100×700 to 1440×648 (20:9), go home, skirmish, restart Classic.
- Exit process and relaunch with same preference directory. Verify saved
  mission and next level have persisted. Resize to 660×420 for compact layout inspection.

Reproduce the build (JDK 17+ / Android SDK 35):

```sh
./gradlew -Pandroid=true clean :core:test :game:test :lwjgl3:installDist :android:assembleDebug
```

Actual preview screenshots: [Home](campaign-home.png), [Levels](campaign-levels.png),
[Training](campaign-training.png), [Victory](campaign-victory.png),
[Wide layout](campaign-wide.png), [Compact layout](campaign-small.png).

Still outstanding: first-time human learning, actual difficulty progression,
touch/lock/background/process death on physical Android, safe-area testing,
GPU/FPS/memory/thermal profiling, localization (English in the current slice),
sound and art polish, campaign content expansion, production signing/release.
