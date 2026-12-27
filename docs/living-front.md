# Living Front • SlimeWars 0.22.3-dev

Open **Storm the gate** on the SlimeWars Lab home screen for Amber gates, or **All 4 front maps** for the practice menu and difficulty settings. On the regular build go to Campaign → Practice and choose one of the four lower cards. The Android test build uses `io.github.niqzaz.slimewars.lab`, versionCode 32. It has separate app data. The normal debug target keeps its existing package ID. Use `./gradlew -Pandroid=true :android:assembleLab` for the side-by-side build. Ephemeral CI debug certificates can require removing an older Lab build. Back up any wanted Lab data first. Leave the regular app installed.

| Field | Test |
|---|---|
| Amber gates | Send 1 and 3 to reinforce 5. Wait for the waves. Issue a new order from 5 to 6. After capturing 6, use it to assault 2 or 4. Eliminate all opposing bases and armies. |
| Split wings | Keep both 7 and 8 for 10 uninterrupted seconds. Losing either resets the timer, even if recaptured immediately. The upper gate connects 7 and 6. The lower gate connects 5 and 8. Choose where to send reserves. |
| Last wave | Protect the marked relay for 20 seconds. Send a small reinforcement early, then compare arrival estimates along the earned trail. |
| Contested center | Capture and hold the center. The practice layout uses the geometry of sector 2. Player towers 1 and 3 start with four fewer units each than their sector counterparts. |

Every order travels directly between two bases. Both endpoints must lie in the same territory or be opposing towers at one gate. This applies to both sides, including transfers to captured towers. No automatic forwarding takes place. A red cross and an explanation indicate a forbidden crossing. An invalid group order leaves every garrison intact. Separate commands can use different percentages. Waves pass each other without fighting en route. Pause and restart with the other trail rules to compare the same field.

A coral warning marks friendly towers under attack. While idle the footer shows time to the next enemy arrival and distinguishes a single incoming army from multiple armies attacking that target.

The display uses the first and last unresolved arrival ticks, including the launch spacing of the waves. A visible attack against a friendly target replaces the second line with the time to first enemy contact and first friendly arrival. Neither figure predicts the capture itself. A single boosted source can show time saved relative to the same route without its trail.

## AI and compatibility

Only the two hold scenarios opt into coordinated responses. After urgent defense, a bounded forecast compares single orders, then sequential pairs from up to three safe sources. The AI obeys ordinary percentages, reserves and difficulty-specific intervals. It issues only one command per decision and reevaluates the second. It sees already launched armies only. On border maps the rival uses the same legal links, staging reinforcements at a gate and supporting a captured post. The AI receives no resources during play beyond the usual rules. All route lengths and travel times derive from the same geometry as actual movement.

Front sessions have no sector identity. Their outcomes skip campaign, expedition and mastery recording. No changes to saved formats, production, unlocks, share codes, existing map seeds or Living Trail multipliers. The Lab home shortcuts are enabled only by the Lab launcher or an explicit test harness.

## Checks and limitations

- `./gradlew -Pandroid=false :core:test :game:test :lwjgl3:installDist` runs the unit checks and builds the desktop application.
- See `.github/workflows/living-front.yml` for the exact invocations of `tools/FrontSmoke.java` and `tools/FrontBalance.java`. The isolated desktop check uses the real input processor at three window sizes. The balance output contains 456 deterministic cases, with 60 s time limits. RUNNING is an unresolved outcome.
- For each difficulty and delay of 0, 2, 4, 6 or 10 seconds, try 25/50/75/100% from both starting bases. GROUP sends once, SPLIT separates the two sources by a second, BACKUP sends all remaining units after five seconds. UPGRADE buys the first tower upgrade at 1 s, skipping starts at zero. Both policies share the same practice layout.
- At 2 s the original policy loses to a single 75% or 100% group on each difficulty. The new policy retakes the objective. A later start can still win in one order. In 0.22.2 a 25% opening followed by 100% five seconds later wins all 15 tested timings and difficulties on this one map. Keep this as a counterexample when tuning. Do not extrapolate to human replayability.
- `tools/GateProbe.java` checks 324 fixed openings on the gate maps. NONE skips resupply. BOTTOM sends both rear bases to 5 (the only gate on Amber). TOP sends both to 7. SPLIT sends 1 to 7 and 3 to 5. All use one full attack from 5 at a set time. Capture and subsequent loss refer to the target of that attack. No later actions are issued, so these rows measure opening outcomes only. On normal Split wings, sending all from 5 to 8 at time zero used to win at 3.90 seconds. With the new hold the rival has time to retake a relay. Reinforcing both lanes and attacking at 6 seconds can still win. The permanent sectors keep their original objective rules.
- Device checks still required. On a fresh Lab profile verify the old app still launches with its saves. Test touch cancellation, the percentage menu, Back, pause and resume, language changes and three rematches. Ask where the player anticipated a threat, whether the route matched their intent and which field they voluntarily replayed. No analytics are collected.

## 0.22.3 — relay pressure

On the two practice hold maps, after defense and short recapture plans, the rival can wear down a player-held relay. The forecast must still favor the player by more units than twice the best timely shipment, with more than two decision intervals remaining. The rival ranks safe legal orders by size minus two units per travel second. No scripts, additional troops or changes to campaign sectors.

Compare tools/FrontBalance.java against c54243f using the same 60-second runs. Player victories in the coordinated half (76 fixed scenarios per difficulty) changed from 33/34/41 to 33/28/21 on Easy/Normal/Hard. The 25% then all-in five seconds later opening went from 5/5 each to 5/4/2 victories respectively. Normal still wins with a 75% opening at 2 s and full backup at 7 s. These are scripted checks, not human win rates. On device compare these openings, then try reinforcing from a captured flank.
