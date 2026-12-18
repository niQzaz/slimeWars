package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.match.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Recorded legal player commands from a headless exploratory playthrough.
 * No direct troop mutation, enemy disabling, or simulation bypass. */
final class CampaignPlaythroughTest {
    private record Order(long tick,int from,int to,DispatchShare share) {}
    @Test void allThreeActiveOpponentMapsHaveReproducibleWinningRoutes() {
        play(CampaignLevel.CROSSROADS, 775,
            new Order(0, 1, 2, DispatchShare.QUARTER),
            new Order(0, 1, 3, DispatchShare.HALF),
            new Order(10, 1, 4, DispatchShare.THREE_QUARTERS),
            new Order(220, 3, 4, DispatchShare.ALL),
            new Order(290, 2, 4, DispatchShare.ALL),
            new Order(380, 1, 4, DispatchShare.HALF),
            new Order(520, 3, 4, DispatchShare.THREE_QUARTERS),
            new Order(590, 1, 5, DispatchShare.ALL),
            new Order(620, 3, 4, DispatchShare.ALL));
        play(CampaignLevel.SPLIT_STREAM, 990,
            new Order(0, 1, 3, DispatchShare.HALF),
            new Order(0, 1, 4, DispatchShare.THREE_QUARTERS),
            new Order(10, 2, 5, DispatchShare.HALF),
            new Order(150, 2, 7, DispatchShare.ALL),
            new Order(200, 3, 4, DispatchShare.HALF),
            new Order(220, 3, 5, DispatchShare.ALL),
            new Order(290, 1, 6, DispatchShare.ALL),
            new Order(360, 2, 3, DispatchShare.ALL),
            new Order(380, 5, 4, DispatchShare.ALL),
            new Order(790, 1, 7, DispatchShare.ALL));
        play(CampaignLevel.BLOOM_BASIN, 1214,
            new Order(0, 1, 3, DispatchShare.QUARTER),
            new Order(0, 2, 6, DispatchShare.HALF),
            new Order(10, 2, 5, DispatchShare.ALL),
            new Order(10, 1, 4, DispatchShare.HALF),
            new Order(20, 1, 7, DispatchShare.HALF),
            new Order(110, 1, 9, DispatchShare.ALL),
            new Order(130, 3, 6, DispatchShare.ALL),
            new Order(160, 2, 5, DispatchShare.ALL),
            new Order(350, 1, 9, DispatchShare.ALL),
            new Order(360, 2, 3, DispatchShare.THREE_QUARTERS),
            new Order(440, 5, 3, DispatchShare.THREE_QUARTERS),
            new Order(460, 6, 4, DispatchShare.ALL),
            new Order(500, 2, 9, DispatchShare.ALL),
            new Order(520, 1, 3, DispatchShare.THREE_QUARTERS),
            new Order(570, 5, 6, DispatchShare.ALL),
            new Order(610, 4, 9, DispatchShare.ALL),
            new Order(640, 2, 5, DispatchShare.ALL),
            new Order(700, 1, 9, DispatchShare.ALL),
            new Order(850, 6, 9, DispatchShare.ALL),
            new Order(960, 5, 6, DispatchShare.THREE_QUARTERS),
            new Order(1000, 4, 7, DispatchShare.THREE_QUARTERS),
            new Order(1020, 2, 9, DispatchShare.HALF),
            new Order(1030, 3, 8, DispatchShare.ALL),
            new Order(1070, 6, 5, DispatchShare.ALL),
            new Order(1130, 4, 9, DispatchShare.ALL));
    }
    private void play(CampaignLevel level,long victoryTick,Order... orders){
        BattleSession session=level.newSession();
        for(Order order:orders){
            session.update((order.tick()-session.getTick())*.05);
            assertEquals(order.tick(),session.getTick(),level.id());
            session.setShare(order.share());
            BattleSession.Action action=session.dispatchFrom(order.from(),order.to());
            assertTrue(action==BattleSession.Action.SENT||action==BattleSession.Action.SENT_BOOSTED,
                level.id()+" at "+order.tick()+": "+action);
        }
        session.update(120);
        assertEquals(MatchState.VICTORY,session.getState(),level.id());
        assertEquals(victoryTick,session.getTick(),level.id());
    }
}
