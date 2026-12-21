package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.CampaignController;
import io.github.niqzaz.slimewars.model.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class FrontMapTest {
    @Test void allCrossingsUseTheirGateInBothDirections() {
        for (var map : List.of(FrontMap.WINGS, FrontMap.NURSERY_PASS)) {
            GameWorld w = map.start(Difficulty.NORMAL,true).getWorld();
            for (Base a : w.getBases()) for (Base b : w.getBases()) if (a!=b) {
                var path = w.route(a,b);
                assertSame(path,w.route(a,b));
                assertEquals(w.route(b,a).length(),path.length(),1e-8);
                assertTrue(path.length()+1e-7 >= a.getPosition().distanceTo(b.getPosition()));
                for (var ridge : w.ridges()) {
                    int crossings = 0;
                    for (int i=0; i<path.legs(); i++) {
                        Position p=path.point(i), q=path.point(i+1);
                        if ((p.x()-ridge.x())*(q.x()-ridge.x()) < 0) {
                            crossings++;
                            assertEquals(ridge.gateY(),p.y(),0);
                            assertEquals(ridge.gateY(),q.y(),0);
                        }
                    }
                    assertEquals((a.getPosition().x()-ridge.x())*(b.getPosition().x()-ridge.x())<0 ? 1:0,crossings);
                }
            }
        }
    }

    @Test void groupPreviewMatchesRealWaveTicksThroughAmberGates() {
        var w = FrontMap.NURSERY_PASS.start(Difficulty.NORMAL,true).getWorld();
        var s = new BattleSession(w);
        var timing = MarchTiming.forOrder(s,List.of(w.getBase(1),w.getBase(3)),w.getBase(4));
        assertTrue(timing.gates());
        assertEquals(39,timing.units());
        assertEquals(BattleSession.Action.GROUP_SENT,s.dispatchGroup(List.of(1,3),4));
        long first=0;
        while (!w.getArmies().isEmpty() && s.getTick()<400) {
            s.update(.05);
            int remaining=0;
            for (Army a : w.getArmies()) {
                remaining+=a.getSize();
                for (var ridge:w.ridges()) if (Math.abs(a.getPosition().x()-ridge.x())<=20)
                    assertEquals(ridge.gateY(),a.getPosition().y(),1e-6);
            }
            if (first==0 && remaining<timing.units()) first=s.getTick();
        }
        assertEquals(timing.first(),first);
        assertEquals(timing.last(),s.getTick());
    }

    private BattleSession central(Difficulty d,boolean smart,DispatchShare share,boolean reinforce) {
        var s=FrontMap.CENTER.start(d,true,smart);
        s.update(2);
        s.setShare(share);
        s.dispatchGroup(List.of(1,3),11);
        if (reinforce) {
            s.update(5);
            s.setShare(DispatchShare.ALL);
            s.dispatchGroup(List.of(1,3),11);
        }
        s.update(60);
        return s;
    }

    @Test void enemyCanInterruptOneDumpAtSecondTwoWithoutBonuses() {
        for(var d:Difficulty.values()) for(var share:List.of(DispatchShare.THREE_QUARTERS,DispatchShare.ALL)) {
            assertEquals(MatchState.VICTORY,central(d,false,share,false).getState());
            assertEquals(MatchState.DEFEAT,central(d,true,share,false).getState());
        }
        assertEquals(MatchState.VICTORY,central(Difficulty.NORMAL,true,DispatchShare.THREE_QUARTERS,true).getState());
    }

    @Test void oneLegalOrderPerDecisionAndNoBlindFollowUp() {
        var s=FrontMap.CENTER.start(Difficulty.NORMAL,true);
        s.update(2);
        s.setShare(DispatchShare.THREE_QUARTERS);
        s.dispatchGroup(List.of(1,3),11);
        s.update(2);
        GameWorld w=s.getWorld();
        assertNull(w.getArmy(3));
        int count=w.getBase(2).getGarrison();
        s.update(.05);
        assertEquals(11,w.getArmy(3).getTargetBaseId());
        assertEquals(DispatchShare.THREE_QUARTERS.unitsFrom(count),w.getArmy(3).getInitialSize());
        assertTrue(w.getBase(2).getGarrison()>=8);
        s.update(1.95);
        assertNull(w.getArmy(4));
        w.getBase(4).removeUnits(w.getBase(4).getGarrison()-3);
        s.update(.05);
        assertTrue(w.getArmy(4)==null || w.getArmy(4).getSourceBaseId()!=4);
    }

    @Test void trailChangesWhetherTheRelayStaysOurs() {
        for(boolean trails:List.of(true,false)) {
            var s=FrontMap.LAST_WAVE.start(Difficulty.NORMAL,trails);
            s.update(1);
            s.setShare(DispatchShare.QUARTER);
            s.dispatchFrom(3,8);
            s.update(7.5);
            s.setShare(DispatchShare.THREE_QUARTERS);
            GameWorld w=s.getWorld();
            var timing=MarchTiming.forOrder(s,List.of(w.getBase(3)),w.getBase(8));
            assertEquals(trails,timing.saved()>0);
            assertTrue(timing.danger()<Long.MAX_VALUE);
            s.dispatchFrom(3,8);
            s.update(22);
            assertEquals(trails,s.getState()==MatchState.VICTORY);
        }
    }

    @Test void routedTrailSavesTimeWithoutCrossingStoneEvenWhenPaused() {
        var s=new BattleSession(FrontMap.WINGS.start(Difficulty.NORMAL,true).getWorld());
        var w=s.getWorld();
        Base source=w.getBase(1), destination=w.getBase(7);
        s.dispatchFrom(1,7);
        s.update(5);
        assertEquals(Faction.PLAYER,destination.getOwner());
        assertTrue(w.hasTrail(Faction.PLAYER,1,7));
        var timing=MarchTiming.forOrder(s,List.of(source),destination);
        assertTrue(timing.gates() && timing.saved()>0);
        assertEquals(BattleSession.Action.SENT_BOOSTED,s.dispatchFrom(1,7));
        Army march=w.getArmy(2);
        assertSame(w.route(source,destination),march.route());
        s.pause();
        s.update(4);
        assertEquals(0,march.getElapsedSeconds());
        s.resume();
        s.update((timing.first()-1)*.05);
        assertEquals(0,march.getResolvedWaves());
        s.update(.05);
        assertEquals(1,march.getResolvedWaves());
    }

    @Test void noSectorIdentityOrRecordWritesEvenAfterWinOrLoss() {
        var controller = new CampaignController(new CampaignController.Storage() {
            public String read(){return "";}
            public void write(String value){fail("Practice must never save campaign progress");}
        });
        for(boolean coordinated:List.of(true,false)) {
            var s=central(Difficulty.NORMAL,coordinated,DispatchShare.THREE_QUARTERS,false);
            assertNull(s.expedition());
            assertEquals(0,new Expedition(2).medals(s));
            controller.recordExpedition(Difficulty.NORMAL,s);
        }
        for(int i=1;i<=Expedition.COUNT;i++) {
            var s=new Expedition(i).newSession(Difficulty.NORMAL);
            assertNull(s.front());
            assertTrue(s.getWorld().ridges().isEmpty());
        }
    }
}
