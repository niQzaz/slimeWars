# Apex Colonies QA — 0.19.0-dev

- Local offline Gradle Java 17 / libGDX 1.13.1 build; dependencies, application
  ID and Android min/target unchanged. VersionCode 21.
- 267 JUnit tests (202 core, 65 game): no failures, errors or skips. Includes
  shielded wave absorption/friendly reinforcement, exact phase boundary,
  disruption/reseal, earned level II/expiration, either-direction one-feeder
  Pulsar, unrelated trails rejected, pause and victory with other enemy
  holdings, invalid arena, legacy map isolation, 480 seed/starter/path
  transitions and new checkpoint round-trip.
- Reproducible `tools/ApexBattleProbe.java`: 36/36 battle wins (2 boss types ×
  2 biomes × 3 difficulties × 3 mutation sets), all at first tested cadence
  using ordinary legal orders. Sampled durations 25.95–76.90 seconds;
  these are reference-agent victories, not human difficulty/retention data.
- `tools/capture_apex_smoke.sh` real desktop checkpoint navigation,
  preview, initial boss, pause and process restart. Fixture only fills
  previous four results; no synthetic phase on the boss. The separate
  `ApexVisualProbe` uses real GL renderer + legal-order battle session to
  capture shielded/unsealing/exposed/resealed/victory at seven representative
  aspect ratios plus 1100x700, Russian/English and reduced motion.
- Exact build commands:
  `./gradlew --no-daemon -Pandroid=false :core:test :game:test :lwjgl3:distZip :lwjgl3:installDist`
  and `./gradlew --no-daemon -Pandroid=true :android:assembleDebug`.
- Physical Android install/interaction, safe insets, mobile FPS, long
  thermal test and human balance remain owner tests. APK is debug, not
  a release or public store build.
