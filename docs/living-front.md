# Living Front • SlimeWars 0.22.0-dev

This is an opt-in practice experiment. Open Campaign → Practice and choose any of the four lower cards. Existing progression and sector rules are unchanged. The Android test build is **SlimeWars Lab** (`io.github.niqzaz.slimewars.lab`, versionCode 29). It has separate app data. The normal debug target keeps its existing package ID. Use `./gradlew -Pandroid=true :android:assembleLab` for the side-by-side build. The CI runner uses its temporary debug certificate. Future runs do not guarantee an in-place upgrade of Lab.

| Field | Test |
|---|---|
| Last wave | Protect the marked relay for 20 seconds. Send a small reinforcement early, then compare arrival estimates along the earned trail. |
| Contested center | Capture and hold the center. The practice layout uses the geometry of sector 2. Player towers 1 and 3 start with four fewer units each than their sector counterparts. No AI resources are added during play. |
| Split wings | Control both marked relays before the rival. The moss-covered walls have staggered passages. |
| Amber gates | Eliminate all opposing bases and armies. Long approaches funnel upper-flank reinforcements through the lower gates. |

Aim at a target to preview the full path. Each source has its own route, share, trail and departure. A route visits the entrance and exit of each intervening pass in order. A gate is always open. It cannot be captured or destroyed. Waves can pass one another without fighting on the road. On the same side, direct paths remain legal. A group still uses one gesture. Pause and restart with the other trail rules to compare the same field. This resets only the practice battle.

The display uses the first and last unresolved arrival ticks, including the launch spacing of the waves. A visible attack against a friendly target replaces the second line with the time to first enemy contact and first friendly arrival. Neither figure predicts the capture itself. A single boosted source can show time saved relative to the same route without its trail.

## AI and compatibility

Only the two hold scenarios opt into coordinated responses. After urgent defense, a bounded forecast compares single orders, then sequential pairs from up to three safe sources. The AI obeys ordinary percentages, reserves and difficulty-specific intervals. It issues only one command per decision and reevaluates the second. It sees already launched armies only. Other maps keep their standard decision policy. All route lengths and travel times derive from the same geometry as actual movement.

Front sessions have no sector identity. Their outcomes skip campaign, expedition and mastery recording. No changes to saved formats, production, unlocks, share codes, existing map seeds or Living Trail multipliers. Remove the four practice entries to hide the experiment.

## Checks and limitations

- `./gradlew -Pandroid=false :core:test :game:test :lwjgl3:installDist` runs the unit checks and builds the desktop application.
- See `.github/workflows/living-front.yml` for the exact invocations of `tools/FrontSmoke.java` and `tools/FrontBalance.java`. The isolated desktop check uses the real input processor at three window sizes. The balance output contains 456 deterministic cases, with 60 s time limits. RUNNING is an unresolved outcome.
- For each difficulty and delay of 0, 2, 4, 6 or 10 seconds, try 25/50/75/100% from both starting bases. GROUP sends once, SPLIT separates the two sources by a second, BACKUP sends all remaining units after five seconds. UPGRADE buys the first tower upgrade at 1 s, skipping starts at zero. Both policies share the same practice layout.
- At 2 s the original policy loses to a single 75% or 100% group on each difficulty. The new policy retakes the objective. A later start can still win in one order. A 25% opening followed by 100% five seconds later wins all 15 tested timings and difficulties on this one map. Keep this as a counterexample when tuning. Do not extrapolate to human replayability.
- Device checks still required. On a fresh Lab profile verify the old app still launches with its saves. Test touch cancellation, the percentage menu, Back, pause and resume, language changes and three rematches. Ask where the player anticipated a threat, whether the route matched their intent and which field they voluntarily replayed. No analytics are collected.
