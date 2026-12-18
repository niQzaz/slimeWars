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
            new Order(590, 1, 5, DispatchShare.ALL));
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
        play(CampaignLevel.BLOOM_BASIN, 1255,
            new Order(0, 1, 3, DispatchShare.QUARTER),
            new Order(0, 2, 6, DispatchShare.HALF),
            new Order(10, 2, 5, DispatchShare.ALL),
            new Order(10, 1, 4, DispatchShare.HALF),
            new Order(20, 1, 7, DispatchShare.HALF),
            new Order(110, 1, 9, DispatchShare.ALL),
            new Order(130, 3, 6, DispatchShare.ALL),
            new Order(160, 2, 5, DispatchShare.ALL),
            new Order(360, 1, 3, DispatchShare.HALF),
            new Order(520, 5, 4, DispatchShare.ALL),
            new Order(560, 2, 7, DispatchShare.ALL),
            new Order(580, 1, 3, DispatchShare.HALF),
            new Order(580, 6, 8, DispatchShare.ALL),
            new Order(610, 1, 5, DispatchShare.ALL),
            new Order(710, 4, 5, DispatchShare.ALL),
            new Order(800, 2, 7, DispatchShare.ALL),
            new Order(940, 5, 7, DispatchShare.ALL),
            new Order(970, 6, 8, DispatchShare.ALL),
            new Order(1020, 4, 7, DispatchShare.THREE_QUARTERS),
            new Order(1030, 3, 9, DispatchShare.ALL),
            new Order(1080, 2, 6, DispatchShare.HALF),
            new Order(1080, 1, 8, DispatchShare.THREE_QUARTERS));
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
