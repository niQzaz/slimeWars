# Colony Mastery — 0.18.0-dev

## Player goal
Add a finite catalogue of meaningful tactical accomplishments, discoverable
rules, personal records and optional starting styles rather than XP, daily
obligations, permanent force upgrades or currency. All six achievements
are binary and earned by actions, not repetition.

| Achievement | Condition | Opens |
|---|---|---|
| First conquest | Win an expedition battle (any expedition mode) | Profile mark |
| Living network | Win after a level II trail existed in that battle | Network starting colony |
| Relay guardian | Win by completing the existing continuous 20-second Relay hold | Vanguard starting colony |
| Two fronts | Win with both designated dual-Relay nodes owned | Profile mark |
| Evolution complete | Finish three-battle short Evolution | Profile mark |
| Master colony | Finish five-battle route | Gold profile emblem (cosmetic) |

The old sector victory and trail medals prove First conquest and Living network.
We do not infer a completed Relay hold from an old conquest/hold map medal:
elimination was also a legal win. Profile collection tracks eight visual biome
IDs after a terminal expedition battle; only the three 0.17 rule biomes have
effects on long routes. Selected mutations (including a selected starter and
replacement event) are discovered permanently, not just currently equipped.
Route history reconstructs even removed mutations when restoring.

## Horizontal starting styles
- Balanced (default): exactly previous generator 2 rules.
- Network (Living network): begins with Neural Network: +4 seconds to own
  earned Living Trails, -8% production.
- Vanguard (Relay guardian): begins with Mobile Gel: +12% unboosted speed,
  -3 seconds to own earned trails.

The starting effects are existing mutation tunables, occupy one of two slots,
and are subject to ordinary oldest-first replacement and recovery. Selecting
one excludes the other. No additional units, hidden AI change, or permanent
boost. The asymmetric trade-offs are tactical alternatives; equality of
human win rates is not established. Fixed sectors and short Evolution do not
receive a starting mutation. Specialized routes use generator 3 with a single
initial S: token. Generator 1 and 2 save strings/maps/rewards remain exact,
and standard starts continue to use generator 2. The old version preserves
but cannot play generator 3 checkpoints; do not downgrade mid-specialized run.

## Profile data and transfer
Independent bounded checksummed atomic mastery-v1 file, immutable bit sets and
six records (short/long × three difficulties). A record shows maximum number
of battles won in one run and fastest individual victorious battle, not a
fabricated total expedition time. Existing campaign/sector v1–v4 codec and
SLIMEWARS-1 transfer unchanged. A separate SLIME-MASTERY-1 code merges profiles
with bitwise union, per-difficulty max wins and minimum positive battle time.
These operations are idempotent. Old run checkpoint migration preserves
known wins/discoveries but has no time. No account/network or leaderboard.
Profile I/O failure preserves existing file or retries pending progress;
a good battle result does not block ordinary progress. The two separate
codes must both be saved for permanent progress transfer; in-progress route
checkpoints remain local.

## UI
Home -> Colony profile: achievements, mutations, biomes and records.
Records has separate copy/import actions. Long route -> Starting colony
before creating a run; locked starts state their required achievement.
Gold profile flag (complete route) is cosmetic, never faction power.
All controls use existing UI typography, surfaces and focus/keyboard/touch
behaviour. Current run remains unchanged when returning to the menu.

## Playtest hypotheses
Track voluntary use of unlocked starting alternatives, whether players can
explain the cost, and whether these starts encourage more routes and different
openings rather than grinding. No retention claim or human balance guarantee.
