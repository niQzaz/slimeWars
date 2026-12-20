package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static io.github.niqzaz.slimewars.match.BattleSession.Action.*;

class GroupDispatchTest {
    @Test void validatesDeduplicatesAndExcludesTarget(){
        BattleSession s=new BattleSession(LevelFactory.createPrototype());
        s.getWorld().getBase(5).capture(Faction.PLAYER,25);
        s.clickBase(1);
        assertEquals(GROUP_SENT,s.dispatchGroup(List.of(2,1,2,3,5,999),5));
        assertNull(s.getSelectedBase());
        assertEquals(2,s.getWorld().getArmies().size());
        assertEquals(2,s.getWorld().getArmy(1).getSourceBaseId());
        assertEquals(1,s.getWorld().getArmy(2).getSourceBaseId());
        assertEquals(25,s.getWorld().getBase(5).getGarrison());
        assertEquals(35,s.getWorld().getBase(3).getGarrison());
    }
    @Test void obeysPauseAndRejectsInvalidTarget(){
        BattleSession s=new BattleSession(LevelFactory.createPrototype());
        s.pause();
        assertEquals(PAUSED,s.dispatchGroup(List.of(1,2),3));
        s.resume();
        assertEquals(NO_BASE,s.dispatchGroup(List.of(1,2),999));
        assertEquals(NO_UNITS,s.dispatchGroup(List.of(3,4),5));
        assertTrue(s.getWorld().getArmies().isEmpty());
    }
    @Test void boostsOnlyTheSourceWithAnEarnedTrail(){
        GameWorld w=LevelFactory.createPrototype();
        w.getBase(5).capture(Faction.PLAYER,25);
        BattleSession s=new BattleSession(w);
        s.setShare(DispatchShare.QUARTER);
        assertEquals(SENT,s.dispatchFrom(1,5));
        for(int i=0;i<200&&!w.getArmies().isEmpty();i++)s.update(.05);
        assertTrue(w.hasTrail(Faction.PLAYER,1,5));
        assertFalse(w.hasTrail(Faction.PLAYER,2,5));
        assertEquals(GROUP_SENT_BOOSTED,s.dispatchGroup(List.of(1,2),5));
        assertEquals(2,w.getArmies().size());
        assertTrue(w.getArmy(2).isTrailBoosted());
        assertFalse(w.getArmy(3).isTrailBoosted());
    }
}
