package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.campaign.CampaignProgress;
import io.github.niqzaz.slimewars.match.FrontMap;
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.ai.Difficulty;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class FrontPracticeTest {
    @Test void draggingThroughOurPostCannotTurnAnIllegalGestureIntoAnAttack() {
        var s=FrontMap.NURSERY_PASS.start(Difficulty.NORMAL,true);
        var w=s.getWorld();
        var rear=w.getBase(3).getPosition();
        var post=w.getBase(5).getPosition();
        var enemy=w.getBase(6).getPosition();
        DispatchGesture shortcut=new DispatchGesture(s,rear);
        shortcut.move(post);
        shortcut.move(enemy);
        assertEquals(2,shortcut.sendingCount());
        assertTrue(shortcut.blocked());
        assertEquals(BattleSession.Action.BLOCKED,shortcut.release(enemy));
        assertTrue(w.getArmies().isEmpty());
        assertEquals(18,w.getBase(5).getGarrison());
        assertEquals(29,w.getBase(3).getGarrison());

        DispatchGesture supply=new DispatchGesture(s,rear);
        supply.move(post);
        assertFalse(supply.blocked());
        assertEquals(BattleSession.Action.SENT,supply.release(post));
        assertEquals(5,w.getArmy(1).getTargetBaseId());
        s.update(3.9);
        DispatchGesture attack=new DispatchGesture(s,post);
        attack.move(enemy);
        assertFalse(attack.blocked());
        assertEquals(BattleSession.Action.SENT,attack.release(enemy));
        assertEquals(5,w.getArmy(2).getSourceBaseId());
        assertEquals(6,w.getArmy(2).getTargetBaseId());
    }

    @Test void fourPracticeChoicesAndLegacyCardsRemainReachable() {
        for(int width : new int[]{1100,1555}) {
            for(var map:FrontMap.values()) {
                var a=MenuLayout.front(map.ordinal());
                assertTrue(a.height()>=76);
                var hit=MenuLayout.pick(MenuLayout.Page.PRACTICE,a.centerX(),a.centerY(),new CampaignProgress(),width);
                assertEquals(MenuLayout.Action.FRONT_1.ordinal()+map.ordinal(),hit.action().ordinal());
                assertNotEquals(FrontText.name(map,UiText.EN),FrontText.name(map,UiText.RU));
            }
            assertEquals(MenuLayout.Action.PRACTICE_TRAILS,MenuLayout.pick(MenuLayout.Page.PRACTICE,280,385,new CampaignProgress(),width).action());
            assertEquals(MenuLayout.Action.PRACTICE_CLASSIC,MenuLayout.pick(MenuLayout.Page.PRACTICE,780,385,new CampaignProgress(),width).action());
        }
    }
}
