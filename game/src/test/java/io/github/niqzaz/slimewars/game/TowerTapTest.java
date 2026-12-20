package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import static io.github.niqzaz.slimewars.match.BattleSession.Action.*;
import static org.junit.jupiter.api.Assertions.*;

class TowerTapTest {
    final BattleSession s=new BattleSession(LevelFactory.createPrototype());
    Base b(int id){return s.getWorld().getBase(id);}
    BattleSession.Action tap(int id){var p=b(id).getPosition();return new DispatchGesture(s,p).release(p);}
    @Test void secondTapAfterDelayStartsAndDeselects(){
        assertEquals(SELECTED,tap(1));
        s.update(1);
        int before=b(1).getGarrison();
        assertEquals(UPGRADE_STARTED,tap(1));
        assertNull(s.getSelectedBase());
        assertEquals(before-15,b(1).getGarrison());
        assertEquals(BaseLevel.ONE,b(1).getLevel());
        assertTrue(b(1).isConstructing());
        assertEquals(SELECTED,tap(1));
        assertEquals(UPGRADE_IN_PROGRESS,tap(1));
        assertNull(s.getSelectedBase());
        assertEquals(before-15,b(1).getGarrison());
        s.update(3.5);
        assertEquals(BaseLevel.TWO,b(1).getLevel());
    }
    @Test void crossTowerTapDispatchesRatherThanUpgrading(){
        assertEquals(SELECTED,tap(1));
        assertEquals(SENT,tap(2));
        assertEquals(BaseLevel.ONE,b(1).getLevel());
        assertFalse(b(1).isConstructing());
        assertEquals(22,s.getWorld().getArmy(1).getSize());
    }
    @Test void dragAndCancellationClearSelection(){
        assertEquals(SELECTED,tap(1));
        var drag=new DispatchGesture(s,b(1).getPosition());
        drag.move(b(5).getPosition());
        assertEquals(SENT,drag.release(b(5).getPosition()));
        assertEquals(SELECTED,tap(1));
        var invalid=new DispatchGesture(s,b(1).getPosition());
        assertEquals(CANCELLED,invalid.release(new Position(30,50)));
        assertNull(s.getSelectedBase());
        assertEquals(SELECTED,tap(1));
        s.pause();s.resume();
        assertEquals(SELECTED,tap(1));
    }
    @Test void recaptureBetweenTapsCannotSpendNewOwnersGarrison(){
        assertEquals(SELECTED,tap(1));
        b(1).capture(Faction.ENEMY,20);b(1).capture(Faction.PLAYER,30);
        assertEquals(SELECTED,tap(1));
        assertEquals(30,b(1).getGarrison());
    }
    @Test void insufficientUnitsNeverSendOrSpend(){
        b(1).removeUnits(31);
        assertEquals(SELECTED,tap(1));assertEquals(UPGRADE_TOO_EXPENSIVE,tap(1));
        assertNull(s.getSelectedBase());
        assertEquals(14,b(1).getGarrison());assertTrue(s.getWorld().getArmies().isEmpty());
    }
    @Test void constructionDoesNotBlockSending(){
        assertEquals(SELECTED,tap(1));assertEquals(UPGRADE_STARTED,tap(1));
        assertEquals(SELECTED,tap(1));assertEquals(SENT,tap(2));
        assertTrue(b(1).isConstructing());
        assertEquals(15,s.getWorld().getArmy(1).getSize());
    }
}
