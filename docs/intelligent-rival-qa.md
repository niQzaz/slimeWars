# Intelligent Rival — 0.13.0-dev

## Scope
VersionCode 13, same app ID, engine, save schemas, roles, maps and star thresholds.
The new deterministic policy runs in missions 9–12 and both skirmish modes,
at all three difficulties; the first eight campaign missions keep their previous
AI settings and decision paths. The reason is to avoid invalidating the onboarding
and existing best-time balance. No new resources, UI controls or dependencies.

## Tactical policy
- At each existing decision interval, build ordered visible-wave schedules per
  colony. Predict on a detached Base snapshot using the actual fixed-step
  production routine and shared CombatSystem wave rule, including armor carry,
  level upgrades and ownership changes. An added order has a later army ID.
- Evaluate the same 25/50/75/100% shares as the player. Reject orders that
  violate reserve or lose a source to already-visible arrivals. Ignore a target
  already predicted captured with the required margin; select the smallest
  successful legal share with adequate survivors.
- Rescue threatened bases if a candidate can prevent all visible captures.
  Do not commit to a doomed rescue arriving at/after a capture (even if it
  could recapture later). Favor connected junctions and production when several
  rescues are possible. Otherwise attack, then transfer surplus forward.
- Normal/Hard value outgoing enemy orders (exposed launch points) and active
  junctions; easy is slower and lacks those attack bonuses. Cadence, reserves,
  margin and decision scoring differ, never movement, damage or production.
- Forward reinforcement favors existing active routes when the final wave can
  arrive prior to expiry; Relay value and route bonus are disabled in Classic.
- Forecast is limited to 360 ticks (18 s) and 4096 unresolved events per base;
  if an existing scheduled wave falls outside the bound, omit that colony's
  speculative orders until the schedule fits. No future player inputs predicted.
- Current Gate tutorial explicitly waits for pending waves instead of
  requesting another dispatch prematurely. Smoke waits for tier I completion.

## Balance and regression
The reference player is a feasibility
probe, not a human playtest. The original 21 active campaign/difficulty
combinations retain their exact 0.12 victory ticks. For Hard in role maps,
the old attack-only greedy reference lost on skirmish and mission 12;
a legal improved reference considers reinforcement need and counter-pressure.
All six skirmish combinations and 12 new campaign combinations then passed.
Easy/Normal use the previous reference heuristics. No game resource or enemy
difficulty parameter was adjusted to force a win.

| Mission | Easy ticks | Normal ticks | Hard ticks* |
|---|---:|---:|---:|
| Rootworks | 502 | 873 | 879 |
| Shell Pass | 1228 | 1251 | 1284 |
| Current Gate | 469 | 1239 | 1253 |
| Mycelial Siege | 1256 | 1742 | 1282 |

*Hard reference differs, so these times must not be treated as difficulty
rankings. Star thresholds retain their previous values pending human feedback.

## Validation
189 JUnit tests passed in local Java 17 run: including real production/armor
forecast parity, same-tick capture and recapture, timely rescue, unsafe source
reserve, redundant attack prevention, exposed launch point, network disruption,
tiered reinforcement, Classic, bounded horizon, exact shares/speed at all
difficulty levels and determinism. Test suites cover v1/v2/v3 save and import.
The local host CPU probe (tools/StrategicAiPerfProbe.java) measured decision P95:
0.234 ms for 24 armies of 6 units; 1.841 ms for 300 armies of 72 units. These
are host decision CPU times, not fixed-tick totals or phone frame times.

CI builds Desktop and Android, runs all old smoke paths and visual checks.
No physical device performance/battery/thermal or human playtest is claimed.
On device, test missions 9–12 and skirmish against all difficulty choices,
especially defending a connected hub, sending a large attack from a front
colony, and deliberately allowing a route to expire. Verify no automatic
player orders, compare warning/attack reaction and inspect frame diagnostics.
Backup save code before reinstalling a differently signed debug build.
