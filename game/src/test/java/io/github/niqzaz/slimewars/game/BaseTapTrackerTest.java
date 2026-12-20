package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import static io.github.niqzaz.slimewars.match.BattleSession.Action.*;
import static org.junit.jupiter.api.Assertions.*;

class BaseTapTrackerTest {
    final BattleSession s=new BattleSession(LevelFactory.createPrototype());
    final BaseTapTracker taps=new BaseTapTracker();
    Base b(int id){return s.getWorld().getBase(id);}
    BattleSession.Action tap(int id,long ms){var p=b(id).getPosition();return new DispatchGesture(s,p).release(p,taps,ms);}
    @Test void twoQuickTapsSpendExactlyOnceAndThirdDoesNotBuyAgain(){
        assertEquals(SELECTED,tap(1,100));
        assertEquals(UPGRADED,tap(1,300));
        assertEquals(30,b(1).getGarrison());assertEquals(BaseLevel.TWO,b(1).getLevel());
        assertEquals(CANCELLED,tap(1,320));assertEquals(30,b(1).getGarrison());
        assertEquals(UPGRADED,tap(1,600));assertEquals(5,b(1).getGarrison());
    }
    @Test void slowTapsAndCrossTowerTapsDoNotUpgrade(){
        assertEquals(SELECTED,tap(1,100));
        assertEquals(CANCELLED,tap(1,500));
        assertEquals(BaseLevel.ONE,b(1).getLevel());
        taps.reset();
        assertEquals(SELECTED,tap(1,700));
        assertEquals(SENT,tap(2,780));
        assertEquals(BaseLevel.ONE,b(1).getLevel());
        assertEquals(BaseLevel.ONE,b(2).getLevel());
        assertEquals(22,s.getWorld().getArmy(1).getSize());
    }
    @Test void dragAndCancellationClearFirstTap(){
        assertEquals(SELECTED,tap(1,100));
        var drag=new DispatchGesture(s,b(1).getPosition());
        drag.move(b(5).getPosition());
        assertEquals(SENT,drag.release(b(5).getPosition(),taps,200));
        assertEquals(SELECTED,tap(1,250));
        assertEquals(BaseLevel.ONE,b(1).getLevel());
        taps.reset();s.pause();s.resume();
        assertEquals(SELECTED,tap(1,300));
        assertEquals(BaseLevel.ONE,b(1).getLevel());
    }
    @Test void recaptureBetweenTapsCannotSpendNewOwnersGarrison(){
        assertEquals(SELECTED,tap(1,100));
        b(1).capture(Faction.ENEMY,20);b(1).capture(Faction.PLAYER,30);
        assertNotEquals(UPGRADED,tap(1,200));
        assertEquals(30,b(1).getGarrison());
    }
    @Test void insufficientUnitsNeverSendOrSpend(){
        b(1).removeUnits(31);
        assertEquals(SELECTED,tap(1,100));assertEquals(UPGRADE_TOO_EXPENSIVE,tap(1,200));
        assertEquals(14,b(1).getGarrison());assertTrue(s.getWorld().getArmies().isEmpty());
    }
}
