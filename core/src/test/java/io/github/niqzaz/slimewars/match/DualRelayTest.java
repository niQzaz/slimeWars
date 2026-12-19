package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.evolution.EvolutionRules;
import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class DualRelayTest {
    private BattleSession battle(){
        Expedition e=new Expedition(1);
        return new BattleSession(e.newWorld(EvolutionRules.NONE,BiomeRule.FOREST),null,e,3,5,ExpeditionObjective.DUAL_RELAY);
    }
    @Test void captureBothByLegalDispatchWinsWithoutEliminatingRival(){
        BattleSession a=battle(),b=battle();
        for(BattleSession s:List.of(a,b)){
            assertEquals(List.of(7,8),s.objectiveTargets());
            s.setShare(DispatchShare.ALL);
            assertEquals(BattleSession.Action.SENT,s.dispatchFrom(1,7));
            assertEquals(BattleSession.Action.SENT,s.dispatchFrom(3,8));
        }
        a.update(20);
        for(int i=0;i<400;i++)b.update(.05);
        assertEquals(MatchState.VICTORY,a.getState());assertEquals(a.getTick(),b.getTick());
        assertEquals(2,a.objectiveOwned(Faction.PLAYER));
        assertTrue(a.getWorld().getBases().stream().anyMatch(x->x.getOwner()==Faction.ENEMY));
        assertEquals(0,a.expeditionHeldTicks());
    }
    @Test void enemyWinsTheSameObjectiveAndNoSingleRelayWin(){
        BattleSession s=battle();GameWorld w=s.getWorld();
        w.getBase(7).capture(Faction.PLAYER,15);w.getBase(8).capture(Faction.ENEMY,15);
        s.update(30);assertEquals(MatchState.RUNNING,s.getState());
        assertEquals(1,s.objectiveOwned(Faction.PLAYER));assertEquals(1,s.objectiveOwned(Faction.ENEMY));
        w.sendArmy(Faction.ENEMY,2,7,w.getBase(2).getGarrison(),100);s.update(20);
        assertEquals(MatchState.DEFEAT,s.getState());assertEquals(2,s.objectiveOwned(Faction.ENEMY));
    }
    @Test void legacyConquestDoesNotWinOnThoseRelays(){
        var e=new Expedition(1);var w=e.newWorld();var s=new BattleSession(w,null,e);
        w.getBase(7).capture(Faction.PLAYER,10);w.getBase(8).capture(Faction.PLAYER,10);
        s.update(30);assertEquals(MatchState.RUNNING,s.getState());
        assertEquals(ExpeditionObjective.CONQUEST,s.objective());assertTrue(s.objectiveTargets().isEmpty());
        assertThrows(IllegalArgumentException.class,()->ExpeditionObjective.DUAL_RELAY.targets(new Expedition(3)));
    }
}
