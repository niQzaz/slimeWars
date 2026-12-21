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
    private long revision=-1;
    private boolean mastered;
    ExpeditionGoal(Expedition expedition,ExpeditionObjective objective){
        this.expedition=expedition;this.objective=objective;targets=objective.targets(expedition);
    }
    ExpeditionGoal(ExpeditionObjective objective, List<Integer> targets) {
        this.expedition = null; // Practice objectives have no sector identity or records.
        this.objective = objective;
        this.targets = List.copyOf(targets);
    }
    int owned(GameWorld world,Faction faction){
        int count=0;for(int id:targets)if(world.getBase(id).getOwner()==faction)count++;return count;
    }
    void tick(GameWorld world){
        if(!mastered)mastered=world.hasTrailAtLevel(Faction.PLAYER,2);
        if(objective!=ExpeditionObjective.RELAY_HOLD)return;
        Base target=world.getBase(targets.get(0));
        Faction next=target.getOwner();
        if(next!=holder||revision!=target.getOwnershipRevision()){holder=next;revision=target.getOwnershipRevision();held=0;return;}
        if(holder!=Faction.NEUTRAL&&held<Expedition.HOLD_TICKS)held++;
    }
    MatchState state(GameWorld world){
        if(objective.apex()&&world.apex().phase()==ApexColony.Phase.DEFEATED)return MatchState.VICTORY;
        MatchState elimination=MatchState.evaluate(world);
        if(elimination!=MatchState.RUNNING)return elimination;
        if(objective==ExpeditionObjective.DUAL_RELAY){
            if(owned(world,Faction.PLAYER)==targets.size())return MatchState.VICTORY;
            if(owned(world,Faction.ENEMY)==targets.size())return MatchState.DEFEAT;
            return MatchState.RUNNING;
        }
        if(held<Expedition.HOLD_TICKS)return MatchState.RUNNING;
        return holder==Faction.PLAYER?MatchState.VICTORY:MatchState.DEFEAT;
    }
    Faction holder(){return holder;}
    int held(){return held;}
    boolean mastered(){return mastered;}
}
