# Living Trails — 0.5.0-dev

## Design and rules

The original SlimeWars experiment rewards reinforcing a connection rather than
blindly opening new fronts. A successful order completes after its last scheduled
wave is processed. At that boundary the destination and original source must
belong to the army faction, and the source must have had uninterrupted ownership
since dispatch. Friendly reinforcements and successful captures can establish
the route. A failed attack cannot. A zero-length connection cannot earn a trail.

- Direction matters: A → B does not accelerate B → A.
- The trail lasts exactly 240 simulation ticks (12 seconds at 20 Hz) from
  completion. Timer pauses with the match and does not depend on rendering.
- A new send on an active route locks a 1.25× movement-speed multiplier for
  its entire order, including scheduled later waves. Expiry or any capture
  during travel does not change the already committed speed.
- The wave launch interval, troop count, automatic progression and combat
  resolution stay unchanged. Speed does not stack or consume a charge.
- Only a qualifying final-wave arrival refreshes the lifetime, not a dispatch.
- Ownership revisions invalidate a route even if a base is recaptured before
  the next tick. Arrival order is existing army ID, then wave index.
- Both factions use identical commands, movement and route rules. The enemy
  forecasting system uses the same dispatch-speed query.
- Classic mode disables route generation and boosts entirely; choosing the
  opposite mode starts a fresh match. The default is Trails.

The 12-second and +25% values are initial design parameters, not a measured
balance optimum. No extra per-slime simulation or gameplay assets are added.

## Interface

The thin colored strand has directional arrows and beads, a diminishing bar
and a rounded-up seconds label. A selection/drag on the route highlights it;
the footer shows the boost before release and confirms a boosted dispatch.
The header identifies Trails or Classic. Crowded labels are suppressed rather
than placed over garrisons. Very short/coincident paths may omit the strand
(the rules still apply for noncoincident paths). Visual animation cannot affect
simulation. On each rendered frame, at most one visual per active directed
base pair is prepared; expiry prunes obsolete entries.

- [Boosted gesture, actual running desktop game](living-trail-preview.png)
- [Wide 20:9 layout](living-trails-wide.png)
- [Pause menu / classic comparison](living-trails-pause.png)

## Validation and comparison

Tests extend the existing headless regression suite. They cover final-wave
qualification, directed boost and refresh, expiry boundary, capture/recapture
at either endpoint, source ownership during travel, invalid and equal attacks,
simultaneous arrivals, player/AI parity, pause/feedback, classic mode and
frame-partition determinism. The geometry tests cover separate reverse paths,
short paths and label collision against bases and other labels.

Desktop smoke (actual LWJGL3 window, virtual display, software OpenGL):
drag P1 → P2 at 50%, watch final arrival create the trail; repeat and inspect
the +25% preview and dispatch feedback; verify wide layout, pause and restart
in Classic. Send P1 → P2 in Classic and verify no trail after arrival.

Reproduce build and tests with an installed JDK 17+ and Android SDK 35:

```sh
./gradlew -Pandroid=true clean :core:test :game:test :lwjgl3:installDist :android:assembleDebug
```

For player A/B comparison, try two matches in Trails and two in Classic on
the same board, alternating modes via pause. Observe whether route use changes
reinforcement and expansion decisions, whether the countdown is understandable,
whether comeback is too difficult, and whether players naturally exploit or
ignore the mechanic. Note match lengths, win/loss, and subjective clarity.
Try an actual device, including rotate, pause/background/resume, safe area
and repeated battles. These are outstanding checks, not completed human tests.
