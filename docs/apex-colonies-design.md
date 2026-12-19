# Apex Colonies — 0.19.0-dev

A new long route finishes with an original Apex encounter rather than a
conventional siege. The first four fights, branches, event, mutation slots and
starter trade-offs are unchanged. Fixed sectors, campaign and short Evolution
do not acquire an Apex rule. A new generator 4 seed chooses the finale:
even seeds Symbiont, odd seeds Pulsar (including negative seeds). Its name
is visible in the route timeline. Both arena variants use the final sector's
existing Forest/Ice rule and art; the new map is explicitly asymmetric.

| Rule | Symbiont | Pulsar |
| --- | --- | --- |
| Disrupt shield | Own both marked feeders (IDs 7,8) | Own at least one feeder with an active own tier II or III Living Trail incident to it, either direction |
| Warning | Keep condition for 40 completed ticks (2 seconds) | Same |
| Vulnerable | As long as condition holds | As long as condition holds |
| Win | Capture core (ID 9); other enemy bases/armies may remain | Same |

Shielded and unsealing core absorbs all hostile waves (units are spent, no
damage, no reflected damage); friendly reinforcements remain legal. Opening
is not a timer that can be bypassed with a bigger attack. Losing the
condition clears the 40-tick countdown and restores the shield. Phase
updates after all ordered waves and trail expiration at the completed tick;
the new shield applies from the next tick. Neither a trail on unrelated
bases nor a level I trail breaks Pulsar's shield. Capturing the core ends
the encounter; losing all own bases and armies is still defeat. Shielded
core uses the existing Base damage/forecast rules with a visible shield
flag, not a hidden HP or production multiplier. AI uses the normal
strategic policy with the two feeders and core as its priority targets;
its detached forecast assumes the current shield snapshot, not future
decisions/ownership changes across other bases.

Arena values: own standard 68, nursery 48; neutral nursery 10 and fortress
14; enemy feeders 20/22, reserve base 25 and core 44 at base production
0.65 units/sec (normal level multipliers). Difficulty still tunes AI cadence
and reserve only. Actual capital and shield state are visually distinct:
gold dashed feed links, a segmented shield meter, exposed brackets and a
larger core. Clear phase text near the core and in the HUD, route preview
and feeder markers; no motion dependence, no new control or permanent
combat unlock. Existing colony art and UI tokens reused.

Versioned route checkpoints: generator 1/2/3 decode and replay identically.
Generator 4 always contains its starter token, including S:balanced; the
same seed/history fixes the same boss, map and mutations. Exiting/restart
replays the same boss from its initial phase. Prior app versions cannot play
generator 4, but preserve its file. Existing campaign and Mastery transfer
codes remain independent and unchanged. No new reward currency or profile
schema. Existing route completion unlock remains the cosmetic gold mark.

Human playtest hypotheses: players should learn why massing units into
the shield fails, choose feeder pressure or logistics, and understand how
to recover when a feeder is recaptured. The two variants should not require
excessively long waiting. Automated wins demonstrate feasibility only.
