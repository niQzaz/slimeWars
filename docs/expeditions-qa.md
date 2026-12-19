# Expeditions (0.14.0-dev) — repeatable tactical challenges

## Player promise
A new reason to return after beating a campaign mission: clear another sector,
change strategy, earn permanent personal mastery medals, then replay on another
difficulty. No account, daily lockout, premium currency, ads, streak penalty or
combat power unlocked via grinding. Campaign and original skirmish remain intact.

## Rules and tuning hypotheses
- 24 fixed seeded sectors, 3 original layout families (Crossing, Twin fronts,
  Shell siege), 8 existing biomes, symmetric starting garrisons and role pairs.
  Sector ID deterministically fixes the map; don't renumber or silently change
  the generator once public records exist. A later pack can append new IDs.
- Odd sectors: win by normal elimination. Even sectors: own the marked central
  Relay for 400 uninterrupted fixed ticks (20 s after the capture tick). Both
  sides can win; any ownership revision, including capture and recapture in the
  same tick, resets the timer. Elimination remains a valid decisive outcome.
  Enemies prioritize this goal using visible information and legal dispatches.
- A win earns a medal and opens the next sector; any difficulty unlocks it.
  Optional medals: win within 120 s (conquest) / 80 s (hold), and create any
  genuine level-II player trail during the battle and win. Earned badges persist
  independently per sector/difficulty, even if a later victory is slower.
  Loss, draw, restart and pause never grant medals. Difficulty has no hidden
  multiplier. No army buffs from medals. 72 medals per difficulty, 216 in total.
- No active time limit: missing a speed medal never ends the match. All sectors
  available from Home -> Expeditions, the first sector initially unlocked.
- v4 save adds compact sector records to the existing campaign snapshot and
  explicit CRC transfer. v1/v2/v3 saves remain readable, merge retains all best
  times and medals, future version protected, no Android package changes.
  Older builds won't understand v4; before downgrading keep a pre-update code.
- Hold timer updates exclusively after authoritative combat ticks, not rendering;
  paused time doesn't count. UI shows gold brackets and a progress bar on the
  objective plus owner and seconds in header; no animation required.

## QA / gates
JUnit: mirrored distinct maps and hit-target spacing; exact reset including
same-tick recapture; both factions can hold; conquest unchanged; pause;
partition determinism; mastery after actual upgraded route; legal-command reference
playthrough for every sector and difficulty (may use different legal openings
and decision cadences); old/new records, transfer bounds, corrupted/future
snapshots, duplicate medals, locked UI actions and localization.
Desktop smoke: new home button, preview, conquest screen, pause return, old+new
save code import/export, hold screen, narrow and wide layouts, and result.
Android build via CI; real handset install, FPS and human playtest still pending.

## Playtest hypothesis & follow-up
Measure voluntary replay/next-sector choice after a win or loss, return after
one/several days (optional interviews, no automatic tracking), and why players
choose alternate maps. Ask whether holding a relay feels different to conquest,
whether the optional path medal changes tactics, whether all objectives are
legible, and where difficulty causes frustration. Don't equate seed count or
reference AI wins with fun. Tune after observing actual matches; next increment
could add shareable seeds, custom rule modifiers or an offline rotating contract
with an unrestricted archive rather than daily FOMO. Campaign expansion is not
the sole retention mechanism.
