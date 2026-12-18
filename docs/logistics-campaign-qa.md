# Logistics campaign — 0.12.0-dev
## Scope and design
The third chapter teaches one rule, combines roles, then asks players to balance
a network. It uses the existing 20 Hz simulation, gestures, difficulty policies,
visual budgets and original eight painted biomes. No new dependencies, textures,
economy, forced side objectives or AI cheats. All maps have active opponents and
ordinary elimination victory; guidance is optional and reactive. The first eight
maps and their star thresholds are unchanged. This branch is stacked on the
0.11.0 specialization branch rather than an older main.

| Mission | Learning goal | Map | Gold/silver (seconds) |
|---|---|---|---|
| 9 Rootworks | Capture a Nursery, use its +35% output at equal level | 7 bases, two neutral nurseries | 40/75 |
| 10 Shell Pass | Use larger armies against Fortress armor; fortify a front | 7 bases, three fortresses | 50/90 |
| 11 Current Gate | Reinforce the nearby friendly colony from a Relay, repeat with 6+ slimes, reach tier III | 7 bases; friendly relay and forward relay | 55/95 |
| 12 Mycelial Siege | Defend a connected friendly hub and cut visible enemy routes | 9 bases, all four roles | 65/110 |

Mission 11 uses existing Relay lifetime 16/20/24 s and +25/40/55% movement.
Hints reflect current route tier and react to captured bases/visible networks.
No victory is gated on following a hint. Mission 12 observes visible hostile
armies and active network importance; it never creates or refreshes a trail.

## Compatibility
VersionName 0.12.0-dev, versionCode 12; application ID and Android settings
unchanged. The original eight IDs and all records retain their meaning. v1/v2
load unchanged; once a new mission is cleared, encode v3, so older versions
recognize a future save and do not overwrite it. Old records alone still encode
v2. Offline transfer remains CRC-checked and merges best times. Export externally
before switching debug signing certificates; importing on 0.12 retains old wins.
A downgraded version cannot use v3 progress; reinstall a compatible newer version.

## Automated balance evidence
Reference player issued only ordinary 25/50/75/100% share and dispatch commands.
This establishes feasibility, not human difficulty or expected completion time.
Fixed-tick victory times from the local Java test run:

| Mission | Easy ticks | Normal ticks | Hard ticks |
|---|---:|---:|---:|
| Rootworks | 440 | 536 | 563 |
| Shell Pass | 1095 | 649 | 1827 |
| Current Gate | 463 | 433 | 926 |
| Mycelial Siege | 1455 | 976 | 1480 |

All 21 existing active campaign combinations retain previous victory ticks.
All six specialized skirmish difficulty/mode combinations retain prior results.
Easy can be slower than Normal due to different AI decisions, not resource buffs.
Gold/silver goals are initial playtest hypotheses. In particular Shell Pass and
Mycelial Siege warrant human balance review.

## QA
- Test old complete 8/8 save -> 8/12 (ninth unlocked), v3 round trip, independent
  difficulty records, full maximum-size transfer, future-save protection, page 3
  hit testing and localization. Use ordinary commands to exercise Nursery capture,
  Fortress armor, and tier I/II/III Relay route during campaign missions.
- Desktop smoke: import prior-8/8 progress into isolated profile, check chapter
  unlock and map UI, capture role tooltip and Relay tiers, wide/compact windows,
  plus new final mission; retain prior campaign, diagnostic and skirmish smokes.
- On handheld: export code before reinstall, import, verify all eight records;
  play 9–12 in Russian and English, compare varied difficulty, check retry, pause,
  next mission and progress restoration after process death. Verify compact
  labels, Reduced Motion and frame diagnostics in final match.
- No physical Android performance, battery or human playtest measurements yet.
  No store release and no production signing key created.
