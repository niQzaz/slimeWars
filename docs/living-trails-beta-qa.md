# Living Trails 2.0 — 0.10.0-dev gameplay beta

Baseline: feature/visual-overhaul at 28eac9edb3e0924fda96103c90bb79f96a552e39.
Previous CI 50356113140 succeeded. Version code 9; same application and
campaign progress identifiers, no schema, dependency, map or wave cadence changes.

| Tier | Movement bonus | Lifetime (20 Hz) |
| --- | --- | --- |
| I | +25% | 240 ticks (12 s) |
| II | +40% | 320 ticks (16 s) |
| III | +55% | 400 ticks (20 s) |

Initial tuning hypotheses, not a human balance verdict. A successful order of
at least two units earns I only at the final-wave completion boundary with
friendly endpoints and unchanged source ownership. Same-direction dispatch on
an active route grants that tier's locked speed. To upgrade/refresh, dispatch
at least six units on the exact active generation and finish before it expires.
An order dispatched before an earlier order refreshed the route cannot advance
that newer generation. Parallel final arrivals use stable army ID ordering;
at most one advances the generation. At the exact expiry boundary, a
qualifying arrival earns I rather than resurrecting the expired tier. One-unit
orders are still legal but cannot create or maintain a trail; 2–5 cannot
refresh an active route. Level III never stacks beyond +55%.
Ownership revisions invalidate all incident routes immediately, even after
a same-tick capture and recapture. No automatic transfers, new currency, or
multi-hop speed stacking. Classic disables both the mechanic and junction value.

AI uses the actual dispatch speed for forecasting and defense, values active
incident links (weighted by tier, capped in scoring), prefers consolidation
that can refresh a generation before expiry, and in tactical mode keeps up
to four additional units at hubs. Consolidation requires a meaningful group
of six in Trails mode. Classic retains existing behavior.

Presentation: progressively wider strand, brighter glow, directional particles,
tier pips, real remaining lifetime and actual boost preview. A short pulse
marks new tier II/III; expiry fades and capture splits the strand. Reduced
Motion removes animated effects; quality caps moving beads per route (2/4/6).
At most 24 fading entries. Rendering reads simulation state only.

## Automated and manual verification
Existing test cases retained; old fixed-speed assertions and recorded legal
campaign orders updated for the intentional balance change. All 21 active
mission/difficulty combinations are exercised by the existing reference-player
feasibility test. New tests cover progression, concurrent completion, minimum
orders, expiry, cap, direction, hub loss, player/AI parity, Classic, and tier UI.

Local verification: compiled all core and game Java sources against libGDX
1.13.1 with the host JDK 21 compiler module targeting Java 17
(`-source 17 -target 17`, host lacks the release-17 API archive).
JUnit Platform 1.11.4: 150 tests passed, zero failed/skipped. Includes all 21
active campaign/difficulty combinations, recorded Normal wins, progress codec
regressions, and runtime art/font tests. This is not a full Gradle or Android run.
The initial wrapper download was blocked by the Java network path.

### Verified CI and APK
Run [50373085208](https://github.com/niQzaz/slimeWars/actions/runs/50373085208)
for gameplay commit `0df42b9fd07844da459a95e0eb6db3d07ee2ee01` succeeded:
JDK 17 Gradle desktop tests (111 core + 39 game, zero failures/errors/skips),
desktop distribution, actual desktop smoke and Android debug assembly.
The Android artifact ZIP SHA-256 matched Actions metadata; extracted APK
was 5,502,108 bytes, SHA-256
`6a12bc68b75b9f42e3a3bfa27ee835a3c25e18d7058e9e2d5c634a3d73b21690`.
Archive integrity, packaged DEX/assets and all three libgdx ABI libraries were
checked. ApkVerifier from apksig 8.11.1 verified both 0.9 and 0.10 APK v2
signatures; **their certificate fingerprints differ**, so the CI APK cannot
be installed over that previous CI APK without its original signing key.
The campaign codec is unchanged and regression-tested, but an in-place
Android upgrade is not verified. Do not uninstall the existing game to
test this build without preserving progress.

- [APK archive](https://github.com/niQzaz/slimeWars/actions/runs/50373085208/artifacts/17261330802)
- [Desktop evidence / JUnit XML / distribution](https://github.com/niQzaz/slimeWars/actions/runs/50373085208/artifacts/17260941642)

The first CI screenshots showed a real Level I route at 800×450. The wide
window capture was cropped to 1350×648 due to its position against the
virtual display boundary; this is not evidence of full-width HUD correctness.
The updated smoke script moves the window before resizing and captures all
three tiers; see subsequent Actions evidence. Physical-device profiling,
human balance and real Android play remain outstanding.

Manual (Skirmish, Trails):
1. Dispatch a group of 6+ between two friendly bases; wait for its tail.
2. Repeat twice while active, watching +25%, +40%, +55%, tier pips and countdown.
3. At III, repeat; confirm cap. Send one slime and confirm no refresh.
4. Let the route expire, then repeat; confirm I. Capture either endpoint and
   observe disappearance; a recapture does not restore the old route.
5. Restart Classic; repeat the same gestures: no routes or boosts.
6. Test Low/Medium/High, Reduced Motion, 16:9/20:9, pause/resume and old save
   migration with matching signing certificate. Use tools/android_beta_probe.sh
   for actual device profiling before claiming any FPS/memory/thermal gains.

Next: tune via human Trails/Classic comparisons; profile on physical Android;
then prototype base specialization and four logistics-focused missions.
