# Evolving Expeditions — 0.16.0-dev

The original three-battle Evolution, its generator and checkpoint, 24 sectors,
campaign and skirmish remain separate. The new Expeditions → Route mode takes
five battles with three branching junctions. A player can choose the preferred
risk at each junction; the preview states map/sector, objective, enemy pace and
reward count before committing. Objective order is conquest, relay, conquest,
relay, siege conquest. Final siege uses a Fortress. Each selected map is distinct.

- Standard: normal enemy pacing for the selected difficulty, two distinct offers
  after victory. Elite: base AI delay 50 instead of 80 ticks, decision interval
  28 instead of 40 ticks, before ordinary difficulty tuning; three offers.
  Starting units, production, movement and combat rules are identical to the
  selected sector. Difficulty is locked for the run.
- Mutations use the six established trade-offs and remain player-only. Reward
  choices exclude active mutations. At two active mutations, selecting another
  replaces the oldest; skip retains both. The UI states the replacement.
- After battle three and its reward, the Recovery Chamber offers keeping the
  current build, replacing the oldest with the explicitly previewed deterministic
  alternate, or removing the oldest and both its benefit and cost. Empty builds
  may adopt one mutation; purge is unavailable when empty. This is a non-combat
  event, not a currency or permanent stat upgrade.
- Victory at the final siege, or defeat/draw at any stage, ends the run.
  The route has a summary, no transfer into permanent campaign/sector records,
  and no resource carry-over. Exiting a battle restarts that battle only.

## Persistence and generation

Generator and schema version 1, separate local file `route-v1`, using CRC32,
forced content, same-directory atomic replace, and fail-closed invalid/future
checkpoint behavior. The saved seed, difficulty, legal action history, selected
sectors, mutation acquisition order, phase and win count are checked by replay.
Generation uses stable ordered sector IDs and Java Random seeded by run seed,
stage and previous choices. Version 1 must remain stable; future generators need
explicit migration/versioning. There is no network or real-time deadline.
The existing campaign transfer format does not include either Evolution run;
older versions leave the separate file alone. Mid-battle state is not saved.

## Scope

Five is the minimum approved 5–7 battle length. Long and short runs can be
paused/resumed independently. Biome effects/objective expansion belong to
0.17.0-dev, mastery to 0.18, boss content to 0.19 and sharing to 0.20. No new
dependencies or original assets are required. No claim of measured retention or
human balance; these require actual player sessions.
