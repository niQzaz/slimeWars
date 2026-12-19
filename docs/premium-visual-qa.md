# Premium visual QA
Version target 0.14.1-dev; baseline 0.14.0-dev. No device performance claims.

## Baseline
- Original branch `feature/expeditions` at e95d92f46af4f9240e9576e500545ec57bf79c43.
- [Baseline CI 50447950513](https://github.com/niQzaz/slimeWars/actions/runs/50447950513): build/JUnit, actual Xvfb desktop captures, Android build complete.
- Baseline screenshots reviewed: home, campaign (including locked cards), settings (RU/EN and Reduced Motion), tools, tutorial, army-share picker, pause, skirmish, expedition preview, relay control, victory, compact and wide. The original top-strip and internal rectangle defects are unequivocal in enlarged home buttons; HUD panels display equivalent straight-edged gradients. Defeat not yet verified.
- Local environment has Java runtime but no Gradle/Android SDK or available X server; Xorg cannot create its lock file. Actual screenshots are CI output, not reconstructed mockups.
- The smoke script exercises real inputs and captures responsive window sizes; dimensions are asserted. It is not a pixel-golden or exhaustive human interaction test.

## Iteration 1
Shared vertex-gradient surface, role tokens, non-color selection/lock cues, iconography, keyboard focus, menu hierarchy, consistent HUD and dialogs. No gameplay or save model change. Results pending.

## Release gates
- Inspect actual screenshots and compare each iteration with baseline.
- Physical Android: landscape safe inset/cutout, touch dp, 30/60 FPS and memory/thermal, debug install/update signature, suspend/resume and save restoration.
- Human playtest and remaining localization/collisions. A build artifact is not a production release.

### Iteration 1 observed
- [Actions run 50448452072](https://github.com/niQzaz/slimeWars/actions/runs/50448452072), desktop JUnit/build/captures and Android completed successfully.
- Actual home normal, hover, pressed, keyboard focus, locked cards, RU/EN settings/tools, expedition selector, pause and result screenshots inspected; the previous hard rectangle edges and floating top stripes are absent. Large home CTA and subdued expedition action now establish a clearer hierarchy.
- Remaining: contour raster stair-step at 2×, empty progress track too subdued against dark surface, Russian Normal check mark close to label, headings visually too similar to regular text, trail-label square shape. Iteration 2 responds with an analytic one-unit alpha fringe, a brighter track, a separate check line, licensed same-family bold headings, and rounded trail label/progress.
