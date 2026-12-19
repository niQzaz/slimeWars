# 0.11.0-dev — base specializations

Scope: playable role-map increment, not a simultaneous campaign rewrite. Existing
eight campaign missions, records, base production parameters, tutorial, trail
tiers and save transfer remain unchanged. The nine-position skirmish exposes
fixed roles using the existing gestures and same map size and garrisons. Classic
and Trails use exactly the same role layout; Classic disables the entire trail
system including Relay's extension.

## Rules and tuning hypotheses
| Role | Production relative to same level | Combat | Logistics |
|---|---:|---|---|
| Standard | 100% | unchanged | unchanged |
| Nursery | 135% | unchanged | unchanged |
| Fortress | 85% | absorbs every third hostile slime | unchanged |
| Relay | 100% | unchanged | +4 s on outgoing living trails |

Roles are assigned by the map, not the player or faction. Capture keeps role,
restarts level based on surviving attackers and resets production and armor
carry. For Fortress, the count modulo three persists across hostile waves,
orders, friendly reinforcements, and production until ownership changes. Starting
with carry 0, A hostile units deal A - floor(A/3) effective damage; in general
subtract floor((A+carry)/3). Damage subtracts defenders; strictly greater
damage captures, with effective damage minus garrison as survivors. A fully
absorbed wave cannot capture. Friendly units never receive the penalty. Splitting
orders cannot bypass armor. AI's attack and defense estimates use the same
integer function, including projected carry in ordered tactical arrivals.

Relay lifetime is 16/20/24 s for I/II/III, only when source is Relay. Incoming
ordinary routes stay at 12/16/20 s. Speed remains +25/+40/+55%; existing thresholds,
generation rules, expiry and capture invalidation remain. No automatic transfer,
extra buttons or hidden difficulty modifiers. A Relay is Standard in Classic.

## Playable test map and visual design
Starting west/east lower bases and two upper neutral colonies are Nurseries;
center is Fortress; two lower neutral bases are Relays; remaining bases Standard.
Original faction sprites and level silhouettes stay intact. Static badge shapes
(buds, shield, linked nodes) and localized role labels distinguish nonstandard
bases independent of faction color and graphics quality. Footer describes roles,
including dragged targets, without changing input; the role legend is visible
before dispatch. One additional batched shape pass on the role map only. No
new textures, allocation-heavy per-slime effects or dependencies.

## QA plan
- Production, capture reset, armor carry and reverse estimate, identical player
  and enemy rules, splitting, friendly reinforcement, Relay direction/tier/lifetime,
  expiry, capture and Classic, AI fortress sizing, old campaign invariants,
  deterministic role battle and localized UI.
- Legal-command feasibility for all three difficulties in both specialized modes
  (not human difficulty evidence). The old 21 active campaign combinations remain.
- Xvfb desktop: actual role map, fortress preview, Relay capture and trail preview,
  wide and compact layouts, Classic restart; prior campaign/trail and clipboard
  smokes remain. Run CI Android and desktop builds.
- On device: play both modes, check Fortress damage and Relay extension, capture
  and recapture, switch language and reduced motion, check frame diagnostics.
  No claims of physical-device frame rate or balance until observed.

VersionCode 11, application ID unchanged; debug signer may differ. Back up
progress via Settings → Beta tools before reinstalling. The next increment
adds four tutorial maps only after this role-map beta is verified.
