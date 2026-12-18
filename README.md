# SlimeWars

Original minimalist 2D RTS: capture stationary bases, automatically produce slimes,
and dispatch groups of units. This initial foundation implements the headless game
model and battle simulation, not a playable graphical match.

## Build and test

Requirements: JDK 17 or newer. The project includes Gradle Wrapper 8.13 and uses
libGDX 1.13.1 (LWJGL3 desktop backend) and JUnit Jupiter 5.11.4.

```sh
./gradlew :core:compileJava :lwjgl3:compileJava :core:test
./gradlew build
```

On Windows use `gradlew.bat`. The core tests do not create an OpenGL context.

`./gradlew :lwjgl3:run` launches a blank desktop window with an empty simulation.
Map setup, input, and visual rendering are deliberately not implemented yet.

## Modules

- `core`: pure Java, no libGDX dependencies. Includes model, army command,
  production, movement, combat and simulation.
- `lwjgl3`: minimal desktop integration. Depends on core, never the reverse.

Package root: `io.github.niqzaz.slimewars`.

## Simulation and rules

One simulation tick is exactly 0.05 seconds (20 ticks/second). The simulation accumulates
elapsed time, runs only complete ticks and carries the unused remainder. Each tick
runs **production → movement → combat**. Production occurs before arrivals in the
same tick. The simulation does not cap catch-up ticks or discard elapsed time. A one-picosecond floating-point boundary tolerance
prevents small rounding errors from delaying a tick; the remainder is retained.

- An active base produces one unit/second by default. Fractional production progress
  is retained. A neutral base never produces; a zero production rate is valid.
- An army order specifies the issuing faction, source and target IDs, size and
  optional speed (default: 100 world units/second). Only PLAYER and ENEMY can issue
  orders. The source must belong to the issuer, the target must exist and differ
  from the source, and size must be positive and no greater than the current garrison.
  Invalid orders throw `IllegalArgumentException` before changing the world or
  consuming an army ID.
- World-local army IDs start at 1 and increase monotonically. An army travels on a
  straight segment at constant speed and stops at the exact target coordinates,
  even when the last step exceeds the remaining distance.
- Arrivals in the same tick resolve **in ascending army ID order**, independently of
  base insertion order. Each later army sees the ownership and garrison resulting
  from previous arrivals. Arrival at a friendly base adds the whole army to the
  garrison; otherwise, the following rules apply:

  | Attackers A vs defenders D | Result |
  | --- | --- |
  | A > D | Attacker captures the base; garrison = A − D |
  | A < D | Defender retains ownership; garrison = D − A |
  | A = D | Defender retains ownership; garrison = 0 |

  All arriving armies are removed after resolution. Captures reset fractional
  production progress; production by the new owner starts on the next tick.
  Neutral defenders use the same combat rules.

- Unit counts are nonnegative integers; at the representational limit,
  `Integer.MAX_VALUE`, additional production/reinforcements are discarded to
  prevent overflow. Base positions are immutable for this initial phase.

## Headless usage

```java
GameWorld world = new GameWorld();
world.addBase(new Base(1, new Position(0, 0), Faction.PLAYER, 20));
world.addBase(new Base(2, new Position(100, 0), Faction.NEUTRAL, 5));
GameSimulation simulation = new GameSimulation(world);
new SendArmyCommand(Faction.PLAYER, 1, 2, 10).execute(world);
simulation.update(1.0);
```

The example requires imports from the `model`, `command`, and `simulation` packages.
After one second the neutral base is captured with five surviving units.

The core is single-threaded: calls to commands and simulation updates must run on
the same thread. Deterministic replay requires the same initial world and command
sequence at the same tick boundaries. The renderer may call `update` with different
frame partitions of the same elapsed time without changing tick results. There is
no cross-platform lockstep protocol or command queue yet.

## Next phase

Create an original small test map, a `GameScreen` with a read-only world view and
simple base/army rendering, then connect source/target selection to commands.
Add victory/defeat conditions and an input/command scheduling policy before AI.
