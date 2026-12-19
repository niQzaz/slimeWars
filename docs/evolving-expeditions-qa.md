# Evolving Expeditions QA
- Local JUnit: 228 tests, 0 failures/errors/skips (169 core, 59 game).
- 100 deterministic seeds × 8 branch choices = 800 full synthetic result
  state-machine traversals. Verify all five unique sectors, final siege, reward
  size, no duplicate active mutation, replacement, event options, restore, failure.
- A legal-command reference-player run on EASY seed 42 cleared sectors
  19, 12, 11 (elite), 20 and 9 at ticks 1032, 755, 1794, 493 and 1443;
  no forced captures in this reference-player test. Synthetic results used
  separately in generator/codec tests are not evidence of player balance.
- RouteStore exercises independent legacy checkpoint, resume and corruption
  preservation. All previous unit regression tests remain active.
- `tools/capture_route_smoke.sh`: native LWJGL3 navigation and save/relaunch,
  normal/elite selection, replacement, recovery, result states, seven sizes.
  Its result fixtures only exercise the UI/lifecycle; they are not human wins.
  Existing evolution and expedition smoke scripts also execute in CI.
- Android debug APK built with the pinned toolchain. Actual physical Android
  device play and multi-player human playtests remain required for acceptance.
