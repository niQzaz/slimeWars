package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.*;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import static org.junit.jupiter.api.Assertions.*;

/** Record and replay only public legal dispatch/paid-upgrade commands, with the same
 * actual normal opponent. Old automatic-level recordings are not valid in 0.21.1. */
final class CampaignPlaythroughTest {
    @Test void threeActiveOpponentMapsReplayIdenticallyWithPaidLevels(){
        for(CampaignLevel level:new CampaignLevel[]{CampaignLevel.CROSSROADS,CampaignLevel.SPLIT_STREAM,CampaignLevel.BLOOM_BASIN}){
            var trace=new ArrayList<CampaignDifficultyPlaythroughTest.Move>();
            BattleSession winner=CampaignDifficultyPlaythroughTest.winningRoute(level,Difficulty.NORMAL,trace);
            assertNotNull(winner,level.id());assertFalse(trace.isEmpty());
            BattleSession replay=level.newSession(Difficulty.NORMAL);
            for(var move:trace){
                replay.update((move.tick()-replay.getTick())*.05);
                assertEquals(move.tick(),replay.getTick());
                if(move.to()==0)assertEquals(BattleSession.Action.UPGRADE_STARTED,replay.upgradeBase(move.from()));
                else{
                    replay.setShare(move.share());
                    var action=replay.dispatchFrom(move.from(),move.to());
                    assertTrue(action==BattleSession.Action.SENT||action==BattleSession.Action.SENT_BOOSTED,level.id()+": "+action);
                }
            }
            replay.update((winner.getTick()-replay.getTick())*.05);
            assertEquals(MatchState.VICTORY,replay.getState(),level.id());
            assertEquals(winner.getTick(),replay.getTick(),level.id());
            assertEquals(winner.getWorld().getBases().stream().map(b->b.getGarrison()).toList(),
                replay.getWorld().getBases().stream().map(b->b.getGarrison()).toList());
        }
    }
}
