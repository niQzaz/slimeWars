# Premium visual QA
Version target 0.14.1-dev; baseline 0.14.0-dev. No device performance claims.

## Baseline
- Original branch `feature/expeditions` at e95d92f46af4f9240e9576e500545ec57bf79c43.
- [Baseline CI 50447950513](https://github.com/niQzaz/slimeWars/actions/runs/50447950513): build/JUnit, actual Xvfb desktop captures, Android build complete.
- Baseline screenshots reviewed: home, campaign (including locked cards), settings (RU/EN and Reduced Motion), tools, tutorial, army-share picker, pause, skirmish, expedition preview, relay control, victory, compact and wide. The original top-strip and internal rectangle defects are unequivocal in enlarged home buttons; HUD panels display equivalent straight-edged gradients. Defeat not yet verified.
- Local environment has Java runtime but no Gradle/Android SDK or available X server; Xorg cannot create its lock file. Actual screenshots are CI output, not reconstructed mockups.
- The smoke script exercises real inputs and captures responsive window sizes; dimensions are asserted. It is not a pixel-golden or exhaustive human interaction test.

## Iteration 1
Shared vertex-gradient surface, role tokens, non-color selection/lock cues, iconography, keyboard focus, menu hierarchy, consistent HUD and dialogs. No gameplay or save model change. See observed results below.

## Release gates
- Inspect actual screenshots and compare each iteration with baseline.
- Physical Android: landscape safe inset/cutout, touch dp, 30/60 FPS and memory/thermal, debug install/update signature, suspend/resume and save restoration.
- Human playtest and remaining localization/collisions. A build artifact is not a production release.

### Iteration 1 observed
- [Actions run 50448452072](https://github.com/niQzaz/slimeWars/actions/runs/50448452072), desktop JUnit/build/captures and Android completed successfully.
- Actual home normal, hover, pressed, keyboard focus, locked cards, RU/EN settings/tools, expedition selector, pause and result screenshots inspected; the previous hard rectangle edges and floating top stripes are absent. Large home CTA and subdued expedition action now establish a clearer hierarchy.
- Remaining: contour raster stair-step at 2×, empty progress track too subdued against dark surface, Russian Normal check mark close to label, headings visually too similar to regular text, trail-label square shape. Iteration 2 responds with an analytic one-unit alpha fringe, a brighter track, a separate check line, licensed same-family bold headings, and rounded trail label/progress.

### Iteration 2 observed
- [Actions run 50448985537](https://github.com/niQzaz/slimeWars/actions/runs/50448985537): actual desktop build and captures, Android debug APK.
- Reviewed Russian/English menu typography, buttons at enlarged scale, campaign, settings, tools, tutorial, skirmish, expedition preview, active relay, actual victory and unattended defeat, and all three Living Trails tiers (+25%, +40%, +55%). The contrast and glyph weights improve hierarchy; the rounded track is readable and the check cue no longer obscures the difficulty label.
- Pixel probes in the four home button states (normal, hover, pressed, keyboard focus): max adjacent RGB channel jump on the two interior horizontal strips is 0, and a vertical secondary strip is 1. Baseline corresponding values 89, 33 and 64 (top-strip edge). This tests sampled interiors, not every pixel or the anti-aliased contour.
- Further critique: pause control touches the header border; relay brackets approach the base identifier; gear and compass need clearer silhouettes; share bubbles need press feedback and compact/tablet page-specific checks.
 
### Iteration 3 changes
Inset pause in HUD; separate relay brackets from text, clearer icons, share selection feedback without changing input semantics, short reduced-motion-aware screen/overlay/preview transitions. Matrix extends campaign/settings/expeditions to 21:9, 4:3 and compact desktop. Keyboard navigation is exercised through real inputs. Pixel regression runs with CI. Test font coverage and pause hit area on supported widths.

## Desktop frame probe (CI only)
120-frame windows sampled at mixed resolutions; table reports the median of each window's p95. Spacing includes vsync and scheduling, submit is CPU wall time for render submission, not measured GPU time. Virtual Xvfb/Mesa is not an Android emulator or a phone; do not infer thermal, memory or FPS guarantees.

| Revision | Core JUnit | Game JUnit | Menu spacing / render-submit p95 (ms) | Battle spacing / render-submit p95 (ms) |
| --- | ---: | ---: | ---: | ---: |
| Baseline | 156 | 46 | 16.67 / 0.43 | 16.67 / 0.80 |
| Iteration 1 | 156 | 48 | 16.68 / 0.83 | 16.69 / 1.23 |
| Iteration 2 | 156 | 48 | 16.67 / 0.61 | 16.67 / 0.81 |
| Iteration 3 | 156 | 50 | 16.67 / 0.75 | 16.68 / 1.10 |

No failures, errors or skips in any of the four runs. Actual frame probe sample counts differ (menu 14/16/13/23 windows, battle 16/17/15/16); this is not a controlled benchmark.

Text contrast examples calculated from opaque token values: ink/primary endpoints 9.07:1–12.30:1, white/surface top 10.57:1, muted/surface top 6.79:1. State-specific endpoint checks are in JUnit. Actual scene backgrounds and physical accessibility remain separate checks.

## Android debug
Final APK from Actions run 50449654571 (code commit 0d08b5610df0e664313c48389efa86c4504961d2): 5,604,068 bytes, versionName 0.14.1-dev, versionCode 15, unchanged io.github.niqzaz.slimewars. apksigner verify and ZIP integrity succeeded. SHA-256 fe197d3dee321a94bdc981d6d6caec29fec4806fbb2c29d1dcff6e1ed31176da. Certificate differs from this branch's baseline CI debug APK. Export progress before uninstalling any incompatible previous debug build; user installation and import on a physical phone are not verified.


## Iteration 3 observed — 2026-12-19
[Actions run 50449654571](https://github.com/niQzaz/slimeWars/actions/runs/50449654571) — both jobs completed successfully. [Desktop evidence artifact (74 original PNGs, JUnit XML, distribution)](https://github.com/niQzaz/slimeWars/actions/runs/50449654571/artifacts/17294252078); [debug APK artifact](https://github.com/niQzaz/slimeWars/actions/runs/50449654571/artifacts/17294211770). 206 tests: 156 core + 50 game; zero failures/errors/skips. All twelve real-image pixel probes pass (maximum 0 or 1 levels, threshold 4).

Reviewed home, campaign and difficulty, locked/available cards, RU/EN settings and beta tools, reduced-motion toggle, tutorial, share selector, skirmish, keyboard-focused pause, expeditions/map preview, relay objective, victory and defeat, Living Trails I/II/III. Verified the campaign opened from keyboard Tab/Enter, the pause focus and resume route worked (following screenshots show gameplay), and expedition import/export fixture round-tripped exactly. The final control victory and unattended defeat were rendered by ordinary gameplay, not simulated overlays.

Viewport review: 1280×720 (16:9), 1440×720 (18:9), 1560×720 (19.5:9), 1600×720 (20:9), 1680×720 (21:9), 1024×768 (4:3, intentional letterboxing), 800×450, 660×420 pause. Home/battle/pause across widths; campaign/settings/expeditions also tested at 21:9, 4:3 and 800×450. No significant unintended overlap/clipping in reviewed screenshots; some low map-edge base role labels have tight margin at the compact window. This is not exhaustive map-state or physical safe-inset QA.

### Design critique (subjective expert rubric, not a usability study)
| Criterion | Weight | Before / 100 | Final / 100 |
| --- | ---: | ---: | ---: |
| Meaning/task | 12 | 83 | 88 |
| Composition | 10 | 74 | 83 |
| Hierarchy | 10 | 68 | 86 |
| Contrast | 8 | 77 | 86 |
| Typography | 12 | 73 | 84 |
| Spacing/alignment | 8 | 70 | 86 |
| Consistency | 7 | 65 | 88 |
| Originality | 6 | 85 | 85 |
| Accessibility (physical) | 9 | N/T | N/T |
| Craft | 7 | 48 | 87 |
| Technical execution | 6 | 85 | 87 |
| Release readiness (device) | 5 | N/T | N/T |

Weighted normalized subjective score for the 86 scored weight points: ~73/100 → ~86/100. Original artwork retained; significant improvement is consistency/craft, not replacement of visual identity. Baseline 51 PNGs, iteration 1 52, iteration 2 64, final 74. Baseline did not include a defeat capture; final defeat is documented but no invented Before image. Physical Android, emulator, accessibility audit, complete campaign/expedition playthrough and stress/thermal/memory tests are not performed. Keep PR draft until owner/device review; no merge or publication.
