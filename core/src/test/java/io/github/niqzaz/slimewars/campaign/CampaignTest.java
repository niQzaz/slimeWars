package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import java.util.HashSet;
import static org.junit.jupiter.api.Assertions.*;

final class CampaignTest {
    private static final CampaignLevel FIRST=CampaignLevel.FIRST_CONTACT, SECOND=CampaignLevel.CROSSROADS;
    private static final class Memory implements CampaignController.Storage {
        String data="";
        int writes;
        boolean fail;
        public String read(){return data;}
        public void write(String s){writes++;if(fail)throw new IllegalStateException();data=s;}
    }
    private static BattleSession wonTutorial(){
        BattleSession session=FIRST.newSession();
        assertEquals(BattleSession.Action.SENT,session.dispatchFrom(1,3));
        session.update(20);
        assertEquals(MatchState.VICTORY,session.getState());
        return session;
    }
    @Test void newCampaignOpensOnlyTraining(){
        CampaignProgress p=new CampaignProgress();
        assertTrue(p.unlocked(FIRST));assertFalse(p.unlocked(SECOND));
        assertEquals(FIRST,p.continueLevel());assertEquals(0,p.completedCount());
        assertThrows(IllegalArgumentException.class,()->p.recordVictory(SECOND,100));
    }
    @Test void progressionKeepsBestAndUnlocksNext(){
        CampaignProgress p=new CampaignProgress().recordVictory(FIRST,500);
        assertTrue(p.cleared(FIRST));assertTrue(p.unlocked(SECOND));assertFalse(p.unlocked(CampaignLevel.SPLIT_STREAM));
        assertSame(p,p.recordVictory(FIRST,700));
        assertEquals(400L,p.recordVictory(FIRST,400).bestTicks(FIRST));
        assertEquals(SECOND,p.continueLevel());
        assertThrows(IllegalArgumentException.class,()->p.recordVictory(SECOND,0));
    }
    @Test void allMissionsClearedRemainReplayable(){
        CampaignProgress p=new CampaignProgress();
        for(CampaignLevel l:CampaignLevel.values())p=p.recordVictory(l,300);
        assertEquals(16,p.completedCount());assertEquals(CampaignLevel.CITADEL_BREACH,p.continueLevel());
        for(CampaignLevel l:CampaignLevel.values())assertTrue(p.unlocked(l));
    }
    @Test void versionedRoundTripPreservesStableIdsAndBestTimes(){
        CampaignProgress p=new CampaignProgress().recordVictory(FIRST,211).recordVictory(SECOND,530);
        String encoded=ProgressCodec.encode(p);
        assertEquals("v2|first-contact:normal:211|crossroads:normal:530",encoded);
        ProgressCodec.Load result=ProgressCodec.decode(encoded);
        assertEquals(ProgressCodec.Status.READY,result.status());
        assertEquals(encoded,ProgressCodec.encode(result.progress()));
    }
    @Test void malformedOrNonContiguousSavesDoNotGrantProgress(){
        for(String invalid:new String[]{"v1|", "v1|first-contact:-1", "v1|first-contact:0", "v1|crossroads:100",
            "v1|first-contact:5|first-contact:9", "v1|unknown:5","v1|first-contact:999999999999999999999","junk",
            "v2|first-contact:easy:100", "v2|first-contact:normal:0", "v2|crossroads:easy:100",
            "v2|first-contact:normal:100|crossroads:unknown:500", "v2|first-contact:normal:100|first-contact:normal:200"}) {
            ProgressCodec.Load load=ProgressCodec.decode(invalid);
            assertEquals(ProgressCodec.Status.CORRUPT,load.status(),invalid);
            assertEquals(0,load.progress().completedCount());
        }
    }
    @Test void futureVersionPreservedEvenAfterVictory(){
        Memory store=new Memory();store.data="v6|new-format";
        CampaignController c=new CampaignController(store);
        c.recordResult(FIRST,wonTutorial());
        assertTrue(c.progress().cleared(FIRST));assertEquals(0,store.writes);assertEquals("v6|new-format",store.data);
        assertFalse(c.warning().isEmpty());
    }
    @Test void victoryPersistsAndReloadOpensNextNotThird(){
        Memory store=new Memory();CampaignController c=new CampaignController(store);
        BattleSession session=wonTutorial();
        c.recordResult(FIRST,session);c.recordResult(FIRST,session);
        assertEquals(1,store.writes);
        CampaignController reload=new CampaignController(store);
        assertTrue(reload.progress().unlocked(SECOND));assertFalse(reload.progress().unlocked(CampaignLevel.SPLIT_STREAM));
        assertEquals(session.getTick(),reload.progress().bestTicks(FIRST));assertEquals("",reload.warning());
    }
    @Test void unfinishedOrDefeatedMatchDoesNotSave(){
        Memory store=new Memory();CampaignController c=new CampaignController(store);
        BattleSession s=FIRST.newSession();
        c.recordResult(FIRST,s);
        s.getWorld().getBase(1).capture(Faction.ENEMY,1);s.update(.05);
        assertEquals(MatchState.DEFEAT,s.getState());c.recordResult(FIRST,s);
        assertEquals(0,store.writes);assertFalse(c.progress().unlocked(SECOND));
    }
    @Test void failedWriteKeepsSessionProgressAndNextWinRetries(){
        Memory store=new Memory();store.fail=true;
        CampaignController c=new CampaignController(store);BattleSession session=wonTutorial();
        c.recordResult(FIRST,session);
        assertTrue(c.progress().unlocked(SECOND));assertFalse(c.warning().isEmpty());
        store.fail=false;c.recordResult(FIRST,session);
        assertEquals(2,store.writes);assertTrue(new CampaignController(store).progress().unlocked(SECOND));
        assertEquals("",c.warning());
    }
    @Test void corruptSnapshotCanRecoverOnVictory(){
        Memory store=new Memory();store.data="oops";
        CampaignController c=new CampaignController(store);
        assertFalse(c.warning().isEmpty());
        c.recordResult(FIRST,wonTutorial());
        assertTrue(new CampaignController(store).progress().cleared(FIRST));assertEquals("",c.warning());
    }
    @Test void readFailureNeverOverwritesUnknownData(){
        CampaignController c=new CampaignController(new CampaignController.Storage(){
            public String read(){throw new IllegalStateException();}
            public void write(String s){fail("Unknown underlying save must not be overwritten");}
        });
        c.recordResult(FIRST,wonTutorial());
        assertTrue(c.progress().cleared(FIRST));assertFalse(c.warning().isEmpty());
    }
    @Test void tutorialNaturallyTeachesCaptureBoostAndVictory(){
        BattleSession s=FIRST.newSession();TutorialGuide guide=new TutorialGuide();
        assertEquals(2,guide.hint(s).targetId());
        guide.onAction(s.dispatchFrom(1,2),s);s.update(5);
        assertEquals(Faction.PLAYER,s.getWorld().getBase(2).getOwner());
        assertTrue(s.getWorld().hasTrail(Faction.PLAYER,1,2));
        assertEquals(TutorialGuide.Cue.SHARE_QUARTER,guide.hint(s).cue());
        s.setShare(DispatchShare.QUARTER);
        assertEquals("2/4  Use a living trail",guide.hint(s).title());
        BattleSession.Action boosted=s.dispatchFrom(1,2);
        assertEquals(BattleSession.Action.SENT_BOOSTED,boosted);
        guide.onAction(boosted,s);s.update(6);
        assertEquals(TutorialGuide.Cue.BASE,guide.hint(s).cue());
        // Ignoring the upgrade hint does not prevent winning or recording a victory.
        s.setShare(DispatchShare.ALL);
        assertEquals(BattleSession.Action.SENT,s.dispatchFrom(2,3));s.update(8);
        assertEquals(MatchState.VICTORY,s.getState());
    }
    @Test void expiredTutorialTrailSuggestsRecoverableReinforcement(){
        BattleSession s=FIRST.newSession();TutorialGuide guide=new TutorialGuide();
        s.dispatchFrom(1,2);s.update(20);
        assertFalse(s.getWorld().hasTrail(Faction.PLAYER,1,2));
        s.setShare(DispatchShare.QUARTER);
        assertEquals("2/4  Create a living trail",guide.hint(s).title());
        assertEquals(2,guide.hint(s).targetId());
        s.dispatchFrom(1,2);s.update(6);
        assertEquals("2/4  Use a living trail",guide.hint(s).title());
    }
    @Test void v1SaveMigratesAndUnlocksFifthMission(){
        var load=ProgressCodec.decode("v1|first-contact:211|crossroads:530|split-stream:900|bloom-basin:1200");
        assertEquals(ProgressCodec.Status.READY,load.status());
        CampaignProgress p=load.progress();
        assertEquals(4,p.completedCount());assertEquals(CampaignLevel.LANTERN_RIDGE,p.continueLevel());
        assertEquals(530L,p.bestTicks(SECOND,Difficulty.NORMAL));
        assertNull(p.bestTicks(SECOND,Difficulty.HARD));
        assertTrue(p.unlocked(CampaignLevel.LANTERN_RIDGE));
        assertFalse(p.unlocked(CampaignLevel.TWIN_DELTA));
        assertTrue(ProgressCodec.encode(p).startsWith("v2|first-contact:normal:211"));
    }
    @Test void recordsIndependentAndAnyDifficultyUnlocks(){
        CampaignProgress p=new CampaignProgress().recordVictory(FIRST,Difficulty.HARD,300)
            .recordVictory(SECOND,Difficulty.EASY,800)
            .recordVictory(SECOND,Difficulty.HARD,1500);
        assertTrue(p.unlocked(CampaignLevel.SPLIT_STREAM));
        assertEquals(300L,p.bestTicks(FIRST,Difficulty.EASY)); // tutorial shared
        assertEquals(800L,p.bestTicks(SECOND,Difficulty.EASY));
        assertEquals(1500L,p.bestTicks(SECOND,Difficulty.HARD));assertNull(p.bestTicks(SECOND,Difficulty.NORMAL));
        assertSame(p,p.recordVictory(SECOND,Difficulty.EASY,900));
        CampaignProgress next=p.recordVictory(SECOND,Difficulty.HARD,1000);
        assertEquals(800L,next.bestTicks(SECOND,Difficulty.EASY));assertEquals(1000L,next.bestTicks(SECOND,Difficulty.HARD));
        assertEquals(ProgressCodec.encode(next),ProgressCodec.encode(ProgressCodec.decode(ProgressCodec.encode(next)).progress()));
    }
    @Test void starsDependOnExactActiveTicksAndNeverGateUnlock(){
        for(CampaignLevel level:CampaignLevel.values()){
            assertEquals(0,level.stars(0));assertEquals(3,level.stars(level.goldSeconds()*20L));
            assertEquals(2,level.stars(level.goldSeconds()*20L+1));
            assertEquals(2,level.stars(level.silverSeconds()*20L));
            assertEquals(1,level.stars(level.silverSeconds()*20L+1));
        }
        CampaignProgress p=new CampaignProgress().recordVictory(FIRST,Difficulty.EASY,20000);
        assertEquals(1,p.stars(FIRST,Difficulty.NORMAL));assertTrue(p.unlocked(SECOND));
        assertEquals(0,p.stars(SECOND,Difficulty.NORMAL));
    }
    @Test void identicalTutorialAtAllDifficulties(){
        for(Difficulty d:Difficulty.values()){
            BattleSession s=FIRST.newSession(d);s.update(30);
            assertTrue(s.getWorld().getArmies().isEmpty());assertEquals(12,s.getWorld().getBase(3).getGarrison());
        }
    }
    @Test void difficultyNeverChangesMapResourcesOrMovementRules(){
        for(CampaignLevel level:CampaignLevel.values()){
            var base=level.newSession().getWorld();
            for(Difficulty difficulty:Difficulty.values()){
                var world=level.newSession(difficulty).getWorld();
                for(Base b:base.getBases()){
                    Base other=world.getBase(b.getId());
                    assertEquals(b.getRole(),other.getRole());assertEquals(b.getOwner(),other.getOwner());assertEquals(b.getGarrison(),other.getGarrison());
                    assertEquals(b.getProductionRate(),other.getProductionRate());assertEquals(b.getPosition(),other.getPosition());
                }
            }
        }
    }
    @Test void allMapsAreFreshReadableAndIncreasingDecisionCadence(){
        int previousInterval=Integer.MAX_VALUE;
        HashSet<String> ids=new HashSet<>();
        for(CampaignLevel level:CampaignLevel.values()){
            assertTrue(ids.add(level.id()));
            BattleSession a=level.newSession(),b=level.newSession();
            assertNotSame(a.getWorld(),b.getWorld());assertEquals(MatchState.RUNNING,a.getState());
            assertTrue(a.getWorld().isLivingTrailsEnabled());
            for(CampaignLevel.Nest n:level.nests()){
                assertTrue(n.x()>=75&&n.x()<=1025&&n.y()>=185&&n.y()<=525);
                for(CampaignLevel.Nest other:level.nests())if(n!=other)
                    assertTrue(Math.hypot(n.x()-other.x(),n.y()-other.y())>=125,level.id());
                assertEquals(n.garrison(),a.getWorld().getBase(n.id()).getGarrison());
            }
            if(level.opponentSettings()!=null){
                int interval=level.opponentSettings().decisionIntervalTicks();
                if(level==CampaignLevel.ROOTWORKS||level==CampaignLevel.AMBER_BREACH)previousInterval=Integer.MAX_VALUE;
                assertTrue(interval<previousInterval);previousInterval=interval;
            }
        }
        BattleSession training=FIRST.newSession();training.update(30);
        assertTrue(training.getWorld().getArmies().isEmpty());assertEquals(12,training.getWorld().getBase(3).getGarrison());
    }
}
