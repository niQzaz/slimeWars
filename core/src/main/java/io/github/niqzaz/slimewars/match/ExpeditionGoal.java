package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.model.*;
import java.util.List;

/** Observes the authoritative post-combat state once per complete simulation tick. */
final class ExpeditionGoal {
    final Expedition expedition;
    final ExpeditionObjective objective;
    final List<Integer> targets;
    private Faction holder=Faction.NEUTRAL;
    private int held;
    private long revision=-1, secondRevision=-1;
    private final int dualHoldTicks;
    private boolean mastered;
    ExpeditionGoal(Expedition expedition,ExpeditionObjective objective){
        this.expedition=expedition;this.objective=objective;targets=objective.targets(expedition);
        dualHoldTicks=0;
    }
    ExpeditionGoal(ExpeditionObjective objective, FrontMap front) {
        this.expedition = null; // Practice objectives have no sector identity or records.
        this.objective = objective;
        this.targets = front.targets();
        dualHoldTicks = front==FrontMap.WINGS ? 200 : 0;
    }
    int owned(GameWorld world,Faction faction){
        int count=0;for(int id:targets)if(world.getBase(id).getOwner()==faction)count++;return count;
    }
    int requiredTicks() { return objective==ExpeditionObjective.RELAY_HOLD ? Expedition.HOLD_TICKS : dualHoldTicks; }

    void tick(GameWorld world){
        if(!mastered)mastered=world.hasTrailAtLevel(Faction.PLAYER,2);
        if(requiredTicks()==0)return;
        Base target=world.getBase(targets.get(0));
        Faction next=target.getOwner();
        boolean changed=revision!=target.getOwnershipRevision();
        revision=target.getOwnershipRevision();
        if (dualHoldTicks>0) {
            Base second=world.getBase(targets.get(1));
            if (next!=second.getOwner()) next=Faction.NEUTRAL;
            // A loss and recapture within one simulation step still breaks the hold.
            changed |= secondRevision!=second.getOwnershipRevision();
            secondRevision=second.getOwnershipRevision();
        }
        if(next!=holder||changed){holder=next;held=0;return;}
        if(holder!=Faction.NEUTRAL&&held<requiredTicks())held++;
    }
    MatchState state(GameWorld world){
        if(objective.apex()&&world.apex().phase()==ApexColony.Phase.DEFEATED)return MatchState.VICTORY;
        MatchState elimination=MatchState.evaluate(world);
        if(elimination!=MatchState.RUNNING)return elimination;
        if(objective==ExpeditionObjective.DUAL_RELAY && dualHoldTicks==0){
            if(owned(world,Faction.PLAYER)==targets.size())return MatchState.VICTORY;
            if(owned(world,Faction.ENEMY)==targets.size())return MatchState.DEFEAT;
            return MatchState.RUNNING;
        }
        if(requiredTicks()==0 || held<requiredTicks())return MatchState.RUNNING;
        return holder==Faction.PLAYER?MatchState.VICTORY:MatchState.DEFEAT;
    }
    Faction holder(){return holder;}
    int held(){return held;}
    boolean mastered(){return mastered;}
}
