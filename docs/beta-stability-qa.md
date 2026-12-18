# 0.10.1-dev — balance and stability

The owner confirmed the 0.10.0-dev APK runs on their device. This increment
keeps the eight missions, all base production/combat parameters, trail rules
and existing physics unchanged. It focuses on tactical defense, offline progress
migration and opt-in frame diagnostics before introducing base roles.

## Tactical AI
- Hard and maps with tactical Normal AI forecast individual unresolved waves
  in 20 Hz tick order (tick, army ID, wave number). Existing visible friendly
  arrivals offset hostile pressure only when they precede it. A new order
  receives a later army ID, so same-tick friendly waves cannot be counted
  against an existing hostile deadline.
- First projected reserve deficit determines the reinforcement deadline, rather
  than assuming the whole hostile column arrives immediately. Current production
  rate and production progress are included; future upgrades are deliberately
  not predicted. This is a heuristic, not omniscient simulation.
- Same dispatch costs, travel rules, trail levels and junction reserve remain.
  No new attack or production modifiers; Easy/basic AI stays unchanged.

## Offline progress transfer
Settings → Beta tools → Copy save code. Store the code in a note or file
outside the app; on the new installation copy it to the clipboard and choose
Import from clipboard. Import merges the best time for every mission/difficulty,
preserves unlocks and never lowers stars. Invalid, truncated and future codes
do not replace progress. If a storage write fails, the previous in-memory
snapshot remains and import can be retried.
The existing campaign snapshot stays v2 (v1 migrates as before); the transfer
envelope uses CRC32 for accidental corruption detection, not authentication,
encryption or anti-cheat. Settings migrate v1-v3 to v4 with diagnostics off.
The application ID is unchanged; debug versionCode 10, versionName 0.10.1-dev.

A debug APK from a different CI runner may have a different signing certificate.
Android will reject in-place installation with a different signer. **Do not
uninstall before preserving and checking the old progress.** On a Linux
computer with authorized USB debugging, the 0.10.0 debug build can be read
without modifying the device:

```sh
adb devices
python3 tools/android_export_campaign.py > slimewars-progress.txt
cat slimewars-progress.txt
```

Confirm the command succeeded and produced a nonempty SLIMEWARS-1 code.
If it fails, keep the installed app; no root or production key is required.
If the install is rejected, only after a successful backup consider reinstall
and import. Settings (graphics/sound/language) are not included in this code.

## Diagnostics and verification
Settings → Beta tools → Frame diagnostics. During active battle the HUD
shows FPS and p95 frame spacing, over 120 valid frames. Log tag FrameProbe
also includes p50/p95/p99 spacing and CPU render submission duration, not GPU
execution time. It resets across screens, pauses and restart; disabled by
default. Capture Android logs with `adb logcat -s FrameProbe`, or use
`tools/android_beta_probe.sh` for the longer battery/memory check.
Desktop Xvfb verifies actual clipboard import/export, invalid code retention,
and the opt-in diagnostics HUD. It is not a handheld performance measurement.
JUnit covers wave timing, exact same-tick order, limit of timely reinforcements,
save migration, merge, checksum and write failures, settings migration and
wide-layout hit targets along with all prior simulation/campaign tests.

Remaining gates: human A/B balance on all maps, device frame pacing/temperature/
memory and signing continuity. Base roles and four additional maps are the
next content milestone, not part of this stability build.
