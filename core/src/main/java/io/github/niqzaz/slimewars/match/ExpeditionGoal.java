package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.model.*;

/** Observes the authoritative post-combat state once per complete simulation tick. */
final class ExpeditionGoal {
    final Expedition expedition;
    private Faction holder=Faction.NEUTRAL;
    private int held;
    private long revision=-1;
    private boolean mastered;
    ExpeditionGoal(Expedition expedition){this.expedition=expedition;}
    void tick(GameWorld world){
        if(!mastered)mastered=world.hasTrailAtLevel(Faction.PLAYER,2);
        if(!expedition.control())return;
        Base target=world.getBase(expedition.targetId());
        Faction next=target.getOwner();
        if(next!=holder||revision!=target.getOwnershipRevision()){holder=next;revision=target.getOwnershipRevision();held=0;return;}
        if(holder!=Faction.NEUTRAL&&held<Expedition.HOLD_TICKS)held++;
    }
    MatchState state(GameWorld world){
        MatchState elimination=MatchState.evaluate(world);
        if(elimination!=MatchState.RUNNING)return elimination;
        if(held<Expedition.HOLD_TICKS)return MatchState.RUNNING;
        return holder==Faction.PLAYER?MatchState.VICTORY:MatchState.DEFEAT;
    }
    Faction holder(){return holder;}
    int held(){return held;}
    boolean mastered(){return mastered;}
}
