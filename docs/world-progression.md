# 0.23.0 — World & Progression

The campaign hub becomes a four-region world map. From home, choose World map. Each region opens its original four missions; locked missions remain non-actionable. The old level arrows, sector navigation, practice, expeditions and colony profile remain accessible. The new region sector button opens the furthest unlocked sector in that range.

| Region | Missions | Sectors | Focus |
| --- | --- | --- | --- |
| Verdant lands | 1–4 | 1–6 | Expansion and trails |
| Wild highlands | 5–8 | 7–12 | Multiple fronts |
| Mycelial network | 9–12 | 13–18 | Specialized nests |
| Borderlands | 13–16 | 19–24 | Gate assaults |

Conquering a region means finishing its four missions on any difficulty. This unlocks the following region by the established campaign rule. Mastery seals are optional long-term distinctions: earn three stars on each mission and all three medals on each of its six sectors. For each map the best count on any single difficulty is used; difficulties are never summed. The Colony profile and world map show conquest and mastery counts. There are no power grants, new currencies or new persistent flags. Sector unlocks remain sequential and independent of campaign completion. Expeditions are the existing repeatable mutation routes; their bosses and existing profile achievements remain independent.

CampaignRegion is a read-only projection of the existing CampaignProgress, including the v1–v5 migration path. No stage, challenge, mutation, route, sector ID, reward probability or battle rule changed. The region mapping is stable and explicit. Region names and cosmetic mastery targets are provisional design choices. Playtest whether players can identify the next mission, purpose of sectors, how to earn a seal, and distinguish a campaign region from an expedition. Test on a phone; no retention result is implied by passing automation.
