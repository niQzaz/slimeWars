# SlimeWars

Original minimalist 2D RTS: capture stationary bases, automatically produce slimes,
and dispatch groups of units. This version includes the first playable desktop
prototype on an original nine-base map and a headless deterministic game core.

![Running SlimeWars desktop prototype with two armies in flight](docs/prototype.png)

[Victory screen from the desktop smoke test](docs/victory.png).

## Build and play

Requirements: JDK 17 or newer. Gradle Wrapper 8.13 is included. The project uses
libGDX 1.13.1 (LWJGL3 desktop backend) and JUnit Jupiter 5.11.4.

```sh
./gradlew build
./gradlew :lwjgl3:run
```

On Windows use `gradlew.bat`. The desktop window requires a functioning OpenGL
context; the core tests do not create one.

```sh
./gradlew :core:test
```

## Prototype controls

| Input | Effect |
| --- | --- |
| Left-click your green base | Select an army source |
| Left-click another base | Send the selected share of the source garrison, including to a friendly base |
| Left-click the selected base / empty map | Cancel source selection |
| Right-click / Esc | Cancel selection |
| 1 / 2 / 3 or HUD buttons | Choose 25% / 50% / 100% of the garrison |
| R or Restart | Start a fresh match |

The default share is 50%. Fractions round down to whole units, but a nonempty
garrison can always send at least one unit. Selecting an empty base is permitted,
but sending from it is rejected until production creates a unit.

Green bases and armies belong to the player, red bases and armies to the enemy,
and gray bases are neutral. Numbers on bases are their current garrison; the
smaller moving markers show army size and dashed lines show their destination.
The timer records simulation time rather than frame count. The fitted viewport
keeps the original level proportions when resizing the window.

Victory requires eliminating all enemy bases and armies, not all neutral bases.
Defeat occurs when the player has neither a base nor an army. An army in flight
keeps its faction alive; if both factions are eliminated the result is a draw.
The match freezes on the decisive simulation tick, independent of render
frequency. Restart constructs a new world and resets IDs, time, and input.

**Prototype limitation:** the enemy produces units and defends its bases but does
not issue army orders yet. Enemy AI, multiplayer, final art/audio, abilities,
level progression, saves, and economy are deliberately deferred.

## Modules

- `core`: pure Java, no libGDX dependencies. Model, commands, production, movement,
  combat, simulation, level creation, match conditions, selection and dispatch logic.
- `game`: platform-neutral libGDX application, `GameScreen`, fit viewport,
  `WorldRenderer`, shared HUD bounds, and `BattleInputController`.
- `lwjgl3`: desktop-only backend and launcher, dependent on `game`.

The dependency direction is `lwjgl3 → game → core`; the core never depends on
presentation or graphics. All visual assets in this prototype are original
procedurally drawn geometry, with the libGDX default bitmap font.

Package root: `io.github.niqzaz.slimewars`.

## Simulation and rules

One simulation tick is exactly 0.05 seconds (20 ticks/second). The simulation accumulates
elapsed time, runs only complete ticks and carries the unused remainder. Each tick
runs **production → movement → combat**. Production occurs before arrivals in the
same tick. The simulation does not cap catch-up ticks or discard elapsed time
during a running match. A one-picosecond floating-point boundary tolerance
prevents small rounding errors from delaying a tick; the remainder is retained.
When a match ends, unprocessed frame time is discarded so the game state freezes
at that tick.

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

Add a small deterministic enemy AI that uses the same validated commands as the
player, then tune the original map and game balance through playtesting.
