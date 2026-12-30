package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import io.github.niqzaz.slimewars.match.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RematchAdviceTest {
    @Test void stalledRushGetsOneReachableTargetWithoutChangingOrders() {
        var battle = Rematch.start(CampaignLevel.CROSSROADS, Difficulty.NORMAL);
        battle.setShare(DispatchShare.HALF);
        for (int turn = 0; turn < 24; turn++) {
            assertNull(RematchAdvice.target(battle));
            if (battle.getWorld().getBase(1).getGarrison() >= 5) battle.dispatchFrom(1, 5);
            battle.update(1.5);
        }
        int armies = battle.getWorld().getArmies().size();
        assertEquals(2, RematchAdvice.target(battle).getId());
        assertTrue(RematchAdvice.hint(battle, UiText.RU, "").contains("10+"));
        assertTrue(RematchAdvice.hint(battle, UiText.EN, "").contains("next 4"));
        assertEquals(armies, battle.getWorld().getArmies().size());
        assertEquals(720, battle.getTick());
        assertEquals(DispatchShare.HALF, battle.getShare());
        assertTrue(RematchAdvice.hint(battle,UiText.RU,"").contains("3 из 10+"));
        battle.setShare(DispatchShare.ALL);
        assertTrue(RematchAdvice.hint(battle,UiText.EN,"").contains("6 of 10+"));
        battle.update(7);
        assertEquals("countdown", RematchAdvice.hint(battle, UiText.EN, "countdown"));
        assertNull(RematchAdvice.target(Rematch.start(CampaignLevel.CROSSROADS, Difficulty.NORMAL)));
    }
}
