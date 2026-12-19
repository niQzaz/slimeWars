# Colony Mastery QA — 0.18.0-dev

- Baseline accepted 0.17.0-dev commit d746119038d35aa62f40ba7c6c4a53e3570b703d,
  tree 6d4bcd6ad8b60ccff40e5e7d88750a94070e6565; main unchanged.
- Local final JUnit: **255 tests, 0 failures, 0 errors, 0 skipped** (191 core, 64 game).
- Existing 241 regression tests remain. 720 state machine traversals of 30 seeds,
  8 branches and 3 starters (in addition to existing 800 generator-2 traversals).
  Round-trip and initial mutation slot, replacement, distinct offers, neutral
  and legacy compatibility.
- Profile tests cover zero profile, old medals, actual continuous hold and
  repeated trail dispatch, dual target capture, loss vs win, mutation discovery,
  max/min record merge, codec rejection, idempotence, failed write retry,
  future-save preservation and independent transfer.
- Supplemental reference-player legal-order probe: 18/18 sampled runs, two
  new starters × seeds 42/123/456 × three difficulties; varying legal opening
  and cadence. Does not measure human balance or retention; reference policy
  can retry different opening/cadence per battle.
- Real LWJGL3 UI smoke includes empty and unlocked catalogue, locked start tap,
  profile clipboard round-trip, specialized entry and resume, seven aspect
  ratios, and previous short/long and fixed-sector smoke. Unlocked-state
  fixture is synthetic for navigation/visual tests, separate from real
  legal-order probe.
- Reproduce: `./gradlew --no-daemon -Pandroid=false :core:test :game:test :lwjgl3:distZip :lwjgl3:installDist`;
  `./gradlew --no-daemon -Pandroid=true :android:assembleDebug`.
- Android debug only; physical device, long-term player balance and thermals
  still pending. Existing application ID, SDK and dependencies unchanged.
