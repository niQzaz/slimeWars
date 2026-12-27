package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.CampaignController;
import io.github.niqzaz.slimewars.model.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class FrontMapTest {
    @Test void everyAllowedRouteIsStraightAndOnlyFacingPostsCanCross() {
        for (var map : List.of(FrontMap.WINGS, FrontMap.NURSERY_PASS)) {
            GameWorld w = map.start(Difficulty.NORMAL,true).getWorld();
            int crossings=0;
            for (Base a : w.getBases()) for (Base b : w.getBases()) if (a!=b) {
                boolean oppositeSides=(a.getPosition().x()<550)!=(b.getPosition().x()<550);
                int left=Math.min(a.getId(),b.getId()), right=Math.max(a.getId(),b.getId());
                boolean gate=map==FrontMap.WINGS ? left==5 && right==8 || left==6 && right==7 : left==5 && right==6;
                assertEquals(!oppositeSides || gate,w.canMarch(a,b));
                if (!w.canMarch(a,b)) {
                    assertThrows(IllegalArgumentException.class,()->w.route(a,b));
                    assertEquals(Double.POSITIVE_INFINITY,w.distance(a,b));
                    int before=a.getGarrison();
                    assertThrows(IllegalArgumentException.class,()->w.sendArmy(a.getOwner(),a.getId(),b.getId(),2,100));
                    assertEquals(before,a.getGarrison());
                    continue;
                }
                var path=w.route(a,b);
                assertSame(path,w.route(a,b));
                assertEquals(a.getPosition().distanceTo(b.getPosition()),path.length(),1e-8);
                if (oppositeSides) {
                    crossings++;
                    assertEquals(a.getPosition().y(),b.getPosition().y(),0);
                    assertEquals(550,path.at(path.length()*.5).x(),1e-7);
                }
            }
            assertEquals(map==FrontMap.WINGS?4:2,crossings);
            assertTrue(w.getArmies().isEmpty());
        }
    }

    @Test void evenStraightThroughAnOpeningARearTowerCannotSkipEitherPost() {
        var wall=new Border(550,List.of(new Border.Gate(5,6,350)));
        var rear=new Base(1,new Position(120,350),Faction.PLAYER,42);
        var ours=new Base(5,new Position(405,350),Faction.PLAYER,18);
        var theirs=new Base(6,new Position(695,350),Faction.ENEMY,18);
        var far=new Base(2,new Position(980,350),Faction.ENEMY,42);
        assertTrue(wall.allows(ours,theirs));
        assertFalse(wall.allows(rear,theirs));
        assertFalse(wall.allows(ours,far));
        assertFalse(wall.allows(far,rear));
        assertThrows(IllegalArgumentException.class,()->wall.validate(
            new Base(5,new Position(405,351),Faction.PLAYER,18)));
    }

    @Test void noPartialDispatchOrAutoForwardEvenIfOneSourceIsLegal() {
        var w=FrontMap.NURSERY_PASS.start(Difficulty.NORMAL,true).getWorld();
        var s=new BattleSession(w);
        assertNull(MarchTiming.forOrder(s,List.of(w.getBase(5),w.getBase(3)),w.getBase(6)));
        assertEquals(BattleSession.Action.BLOCKED,s.dispatchGroup(List.of(5,3),6));
        assertEquals(BattleSession.Action.SELECTED,s.clickAt(w.getBase(1).getPosition()));
        assertEquals(BattleSession.Action.BLOCKED,s.clickAt(w.getBase(6).getPosition()));
        assertNull(s.getSelectedBase());
        assertEquals(18,w.getBase(5).getGarrison());
        assertEquals(29,w.getBase(3).getGarrison());
        assertEquals(38,w.getBase(1).getGarrison());
        var timing=MarchTiming.forOrder(s,List.of(w.getBase(1),w.getBase(3)),w.getBase(5));
        assertFalse(timing.gates());
        assertEquals(33,timing.units());
        assertEquals(BattleSession.Action.GROUP_SENT,s.dispatchGroup(List.of(1,3),5));
        assertEquals(5,w.getArmy(1).getTargetBaseId());
        assertEquals(5,w.getArmy(2).getTargetBaseId());
        long first=0;
        while (!w.getArmies().isEmpty() && s.getTick()<400) {
            s.update(.05);
            int remaining=0;
            for (Army a : w.getArmies()) remaining+=a.getSize();
            if (first==0 && remaining<timing.units()) first=s.getTick();
        }
        assertEquals(timing.first(),first);
        assertEquals(timing.last(),s.getTick());
        s.update(5);
        assertTrue(w.getArmies().isEmpty());
        assertTrue(w.getBase(5).getGarrison()>=51);
        assertEquals(Faction.ENEMY,w.getBase(6).getOwner());
    }

    @Test void idleOpponentIsDefeatedByLegalSupplyAndGateOrdersOnEveryDifficulty() {
        for (FrontMap map:List.of(FrontMap.WINGS,FrontMap.NURSERY_PASS)) for (var d:Difficulty.values()) {
            var s=map.start(d,true);
            var w=s.getWorld();
            boolean supply=false, assault=false;
            for(int i=0;i<2400 && s.getState()==MatchState.RUNNING;i++){
                s.update(.05);
                for (var a:w.getArmies()) {
                    Base from=w.getBase(a.getSourceBaseId()),to=w.getBase(a.getTargetBaseId());
                    assertTrue(w.canMarch(from,to));
                    if(w.border().separates(from,to)){
                        assertTrue(supply);
                        assertEquals(from.getPosition().y(),a.getPosition().y(),1e-7);
                        assault=true;
                    } else if (w.border().opposite(to.getId())!=0 && w.border().opposite(from.getId())==0)
                        supply=true;
                }
            }
            assertTrue(assault);
            assertEquals(MatchState.DEFEAT,s.getState());
        }
    }

    @Test void splitWingsRequiresTenContinuousSecondsAndEvenAnImmediateRecaptureResetsIt() {
        var w=FrontMap.WINGS.start(Difficulty.NORMAL,true).getWorld();
        var s=new BattleSession(w,null,null,0,0,ExpeditionObjective.DUAL_RELAY,FrontMap.WINGS);
        assertEquals(200,s.requiredHoldTicks());
        w.getBase(8).capture(Faction.PLAYER,8);
        s.update(10);
        assertEquals(199,s.expeditionHeldTicks());
        assertEquals(MatchState.RUNNING,s.getState());
        w.getBase(8).capture(Faction.ENEMY,1);
        w.getBase(8).capture(Faction.PLAYER,1);
        s.update(.05);
        assertEquals(0,s.expeditionHeldTicks());
        s.update(2);
        w.getBase(7).capture(Faction.ENEMY,1);
        s.update(.05);
        assertEquals(Faction.NEUTRAL,s.expeditionHolder());
        assertEquals(0,s.expeditionHeldTicks());
        w.getBase(7).capture(Faction.PLAYER,1);
        s.update(10.05);
        assertEquals(MatchState.VICTORY,s.getState());
    }

    @Test void oneTapRushCanBeCounteredAndAPlayableSplitDefenseCanWin() {
        var rush=FrontMap.WINGS.start(Difficulty.NORMAL,true);
        rush.setShare(DispatchShare.ALL);
        rush.dispatchFrom(5,8);
        rush.update(4);
        assertEquals(Faction.PLAYER,rush.expeditionHolder());
        assertEquals(MatchState.RUNNING,rush.getState());
        rush.update(25);
        assertEquals(MatchState.DEFEAT,rush.getState());

        var split=FrontMap.WINGS.start(Difficulty.NORMAL,true);
        split.setShare(DispatchShare.ALL);
        split.dispatchFrom(1,7);
        split.dispatchFrom(3,5);
        split.update(6);
        split.dispatchFrom(5,8);
        split.update(20);
        assertEquals(MatchState.VICTORY,split.getState());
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

    @Test void aSmallFeintAndFullBackupCanBeCounteredWithoutRemovingTheEasyOpening() {
        assertEquals(MatchState.VICTORY,central(Difficulty.EASY,true,DispatchShare.QUARTER,true).getState());
        for (Difficulty d : List.of(Difficulty.NORMAL,Difficulty.HARD))
            assertEquals(MatchState.DEFEAT,central(d,true,DispatchShare.QUARTER,true).getState());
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

    @Test void afterCaptureOnlyTheGateStillConnectsTheTwoSidesAndItsTrailWorks() {
        var s=new BattleSession(FrontMap.NURSERY_PASS.start(Difficulty.NORMAL,true).getWorld());
        var w=s.getWorld();
        Base source=w.getBase(5), destination=w.getBase(6);
        source.addUnits(60);
        s.dispatchFrom(5,6);
        s.update(5.5);
        assertEquals(Faction.PLAYER,destination.getOwner());
        assertTrue(w.hasTrail(Faction.PLAYER,5,6));
        assertEquals(BattleSession.Action.BLOCKED,s.dispatchFrom(1,6));
        assertEquals(BattleSession.Action.BLOCKED,s.dispatchFrom(5,4));
        assertTrue(w.canMarch(destination,w.getBase(4)));
        var timing=MarchTiming.forOrder(s,List.of(source),destination);
        assertTrue(timing.gates() && timing.saved()>0);
        assertEquals(BattleSession.Action.SENT_BOOSTED,s.dispatchFrom(5,6));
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
            assertTrue(s.getWorld().border().gates().isEmpty());
        }
    }
}
