# Player Journey UX — 0.21.0-dev

Owner approved architecture B from the 0.21 UX audit: two primary destinations, not a flat list of modes. Base: 0.20.0-dev head a706337204541ed6a21fb488144fcc1350a4c1de.

## Information architecture
- Home: recommended action first (next mission, one resumable run, saved-run chooser if multiple, or short expedition after completed campaign). Two destination cards. Colony and Settings remain separate utilities.
- Campaign: 12 permanent missions, 24 independently progressing sectors with medals, practice with Trails or Classic. Do not present the sectors as extra campaign missions.
- Expeditions: short 3-battle and long 5-battle run share one destination while their save slots and mechanics remain independent. Calendar and codes are a subordinate entry with independent per-code records. No new unlock gates.
- Existing achievements, mutation and biome collections, starter styles, records, import/export, settings and diagnostics remain available.
- Back navigation follows the hierarchy; battle exit goes to the specific level page, sector, practice setup or run/checkpoint. Existing active battles restart from their initial map; canceling the confirmation leaves the current paused session intact.
- First mission uses its contextual guide, with a hide/restore control in pause. Recommendations and hints do not alter game rules or require a tutorial flag.

## Data contract
No model or codec changes. All campaign, sector, ordinary run, mastery, challenge and preference storage formats remain v0.20-compatible. Listing saved runs is read-only. New debug versionCode 23, app ID unmodified. No dependency upgrades.

## Acceptance
- Fresh launch and the first mission without searching the menu.
- Campaign mission replay, sectors, practice and separate progress; expedition settings, route/short checkpoints, mutation and calendar paths; independent code and ordinary records.
- Multiple active runs survive restart and can be resumed individually.
- Confirm/cancel exit/restart during a paused battle; no hidden loss of checkpoint.
- UI readable at 1100x700, 800x450 and 1600x720, RU and EN.
- Existing JUnit suites, actual desktop and Android debug builds, and owner test on a real device. Headless visual capture can verify actual rendering and input but not Android OEM behavior or audio output.
- 1.0.0 remains blocked until owner acceptance.
