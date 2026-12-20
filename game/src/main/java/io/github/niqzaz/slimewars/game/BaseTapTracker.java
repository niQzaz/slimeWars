package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.Faction;

/** Two distinct, consecutive short taps on the same owned tower. A drag or HUD
 * action clears the candidate; ownership revisions guard capture between taps. */
final class BaseTapTracker {
    static final long DOUBLE_TAP_MS = 350;
    private int id = -1;
    private long revision, time;

    void reset() { id = -1; }

    BattleSession.Action tap(BattleSession session, Base target, long now) {
        if (target != null && target.getOwner()==Faction.PLAYER &&
            id==target.getId() && revision==target.getOwnershipRevision() &&
            now>=time && now-time<=DOUBLE_TAP_MS) {
            reset();
            return session.upgradeBase(target.getId());
        }
        reset();
        BattleSession.Action action=target==null
            ? session.clickBase(-1) : session.clickBase(target.getId());
        if (target!=null && target.getOwner()==Faction.PLAYER &&
            (action==BattleSession.Action.SELECTED || action==BattleSession.Action.CANCELLED)) {
            id=target.getId();revision=target.getOwnershipRevision();time=now;
        }
        return action;
    }
}
