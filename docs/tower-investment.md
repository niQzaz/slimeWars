# 0.21.1-dev — tower investment / playtest

Scope: preserve 0.21.0-developer navigation, modes, map IDs, storage and dependencies. Change only investment, local battle feedback and tower art. No stable release.

| Rank | Cost (garrison) | Production multiplier | Silhouette |
| --- | --- | --- | --- |
| I | starting/capture | 1.0 | main tower |
| II | 15 | 1.5 | annex on left |
| III | 25 | 2.0 | second annex |
| IV | 40 | 2.5 | rear raised spire |

The upgrade spends units at the validated command, not at animation completion. At exactly the price a zero-garrison upgrade is allowed; that tower is vulnerable. Production fractions remain; ownership change restores level I. Reinforcements never buy levels. Upgrades are local to the battle; the previously stored campaign stars, sector medals, expedition checkpoint state, and options are unchanged. Because balance changed, old best times are retained as history, not strictly comparable to the new build.

Gesture: single tap selects, tap another tower sends (even when friendly); drag dispatch continues to work. Two distinct releases within 350 ms on the same owned tower invest once. Drag, different target, HUD, multi-touch, pause, cancellation, or ownership revision clears the pending candidate. Insufficient defenders and max rank do not spend or send. Selection and current guard count show the exact next price; an affordable tower has a small + cue. Tutorial mentions the optional upgrade.

AI may invest only when no useful dispatch exists, no visible hostile army is headed to that tower, the reserve is sufficient, and the target is not a protected objective. Uses same paid command and at most one choice per decision. No hidden production or extra units. Human balance remains a playtest hypothesis.

Original art geometry from tools/generate_tower_art.py (deterministic SVG to RGBA PNG via Inkscape). Faction-color gradient surfaces and dark readable garrison gate. Level II and III annexes, IV rear spire; approximately 4.5 world units growth per rank. On committed upgrade: 1.05 s dust and reveal, old structure fades, new structure rises; no simulation delay. Dust particle counts bounded by graphics quality; reduced motion skips dust/reveal. Capture replaces any prior effect. Existing impact/sound retained.

Manual acceptance: install on Android over original signed 0.21.0-dev; verify saves; select/double-tap, rapid three/four taps, insufficient exact cost, drag and tap-to-tap, pause/restart, all factions, max level, capture, reduced motion and a narrow phone. Ask testers unaided where to go, why to upgrade, whether they understand attack-vs-invest, and why they would replay. Do not explain controls before observing first launch.
