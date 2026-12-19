# Challenges & Sharing — 0.20.0-dev

## Player flow
Home → Challenges → Day / Week / History. Daily is the existing three-battle
Evolution generator 1; weekly uses the five-battle Apex generator 4. Both use
Normal difficulty and Balanced starter, fixed per code and independent of settings.
Calendar periods are UTC days and Monday-start weeks. Device clock only; no server,
no claim of authoritative time. Arrows and direct ISO date input expose all past
dates from 1970-01-01 (first week begins 1969-12-29). No expiry/penalty or unlock
requirement. History is a pageable list of played codes, including imported routes.

Copy/paste a 26-character SW1- code. Encodes type, generator, difficulty, starter,
and signed 64-bit period or seed; CRC32 detects accidental corruption, not fraud.
Explicit wire IDs, fixed calendar seed mixing, exact canonical validation.
Ordinary short and long runs also export a fresh-start challenge code, including
legacy route generators 1–4; no battle state, progress or records are shared.
Recipients can play the specified starting style inside that challenge only.
Branch and mutation choices remain player-controlled; a shared code reproduces
the initial conditions and deterministic offers for the same decisions, not
other players' decisions. No leaderboards, accounts, or backend.

## Persistence and score
Per-code checksummed atomic snapshots in challenges-v1; filenames are canonical
lowercase hex of the code, safe on case-insensitive file systems. The checkpoint
and record commit together. Each code can independently resume, even after
midnight or after opening another challenge. Leaving an unfinished battle starts
that battle again. A repeat begins only after a terminal result and retains best.
Score is most won battles then lowest total simulation ticks of won battles.
Attempts increment at run creation, not when resuming/restarting a single battle.
A win updates the personal best immediately. Failed battles and idle/menu time do
not count toward the time. No score authenticity claim (offline local data).
Malformed snapshots are isolated and never overwritten. Campaign, ordinary
evolution, route, profile and settings remain separate; no mastery unlocks or
medals granted by challenge mode, allowing equal start rules and avoiding farming.

## Acceptance
JUnit validates UTC/year/week boundaries, 1,098 daily codes and weekly subset,
wire errors, extreme seeds, legacy generator round-trips, score/replay invariants,
all eight weekly branch paths, independent saves, corruption and failed writes.
Legal-reference smoke probe completes four daily and four weekly challenges and
verifies both Apex finale types; deterministic simulation only, not human balance.
Desktop smoke captures archive, clipboard, both battle previews, pause/restart,
history and resumed battle. APK uses same package and debug signing as prior
local builds. Physical Android/device keyboard and human retention not verified.
