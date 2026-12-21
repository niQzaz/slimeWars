package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.campaign.CampaignProgress;
import io.github.niqzaz.slimewars.match.FrontMap;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class FrontPracticeTest {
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
