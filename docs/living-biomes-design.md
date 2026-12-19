# Living Biomes & Objectives — 0.17.0-dev

**Goal:** change tactical decisions rather than introduce another grind. This
milestone is limited to three deterministic symmetric environment rules and
one alternative objective, applied only to new long routes. No new currency,
boss, spore cycle, lava hazard, flooding, or multiplayer. The old maps, IDs,
short Evolution and classic sectors have exactly the old rules.

## Environment rule matrix (both factions)

| Biome | Rule | Tactics |
|---|---|---|
| Glowing forest | All earned Living Trails last +4 seconds | Preserve and upgrade transport connections. |
| Crystal caverns | Owned Relay production ×1.25 | Capturing strategic Relays becomes an economic decision. |
| Frozen lands | Outside an active owned trail, dispatch speed ×0.85 | Build directed connections; active trail I/II/III retains its original speed. |
| Other existing backgrounds | Neutral rules | Preserve recovery / pacing contrast. |

Numbers come from `BiomeRule` with the existing graphic IDs. All formulas are
deterministic and symmetric: base production × level × role × mutation ×
biome, neutral production stays zero. Detached forecast bases copy the biome
rule. Off-trail speed × mutation × biome; active-trail dispatch retains the
legacy tier (does not also receive off-trail effects). At completion a trail
gets its normal tier lifetime + Relay extension + mutation + forest extension,
minimum 1 tick. Ownership revisions and expiry retain their original meaning.
Classic disables both mutations and biome rules. AI uses the actual speed and
production forecasts, existing trail lifetime, and an explicit extra score
for crystal Relay strategic value. No combat randomness or hidden bonuses.

## New objective: dual relay capture

On battle 3 of generator 2, the two mirrored Relay nodes (IDs 7 and 8 on
Crossing or Twin fronts maps) are designated as tactical objectives. Gold
side brackets mark both, and the HUD counts controlled targets for player and
opponent. Either faction wins immediately when it owns both concurrently;
holding one, or each side holding one, is not enough. Elimination (including
in-flight armies) remains the alternative win/loss condition and has priority
on the same decisive simulation tick; no timer duplicates Relay hold.
The strategic opponent prioritizes both targets and defends them using its
ordinary legal orders, reservations and forecast. Units/positions remain the
original symmetric sector. No permanent sector medal or progression can be
awarded from a modified or run battle.

## Generator and checkpoint compatibility

New long routes use generator 2 with unchanged schema 1 and the same atomic
`route-v1` file. The saved generator selects the actual rules, maps and
objective on replay. Generator 1 is retained verbatim and its previously
saved routes continue without new biome effects or objectives. New route:
1. Crossing in forest or ice (first learning battle);
2. Crystal crossing/flanks Relay hold (avoid an early siege; visible ordinary
   or elite risk and reward);
3. Forest versus ice dual-relay junction, followed by recovery;
4. Crystal versus neutral biome alternative Relay hold;
5. Siege under the opposite environment to battle 1.

Every complete path sees all three rules and five distinct sector IDs. The
same seed, version, history and difficulty reconstruct the same route. Existing
campaign v1–v4, sector records, short Evolution and transfer codes remain
unchanged. Route checkpoints are still local and a battle resumes from its
start. Older 0.16 recognizes generator 1 only and protects unknown saves;
do not downgrade a new run expecting it to load.

## Player feedback and playtest

Actual route selection displays environment, numeric rule, objective,
enemy pace and reward count before selection, with the ready screen explicitly
stating both factions are affected. In battle the objective and rule appear
in the HUD; ice warns on the non-trail dispatch preview, pause lists the biome
alongside active mutation effects. Neutral maps are identified as such.
Design hypothesis: longer trail use, greater Relay priority, and different
off-trail routing; test whether two-relay capture creates useful splits and
counterplay rather than a single dominant opening. Human difficulty and
retention remain unmeasured. The minimum five-battle length is deliberate.
