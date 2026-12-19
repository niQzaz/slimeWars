package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.model.Faction;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ExpeditionProgressTest {
    @Test void unlockAndReplayMergeBestTimeAndIndependentMedals(){
        Expedition e=new Expedition(1);var p=new ExpeditionProgress();
        assertFalse(p.unlocked(2));
        assertThrows(IllegalArgumentException.class,()->p.win(new Expedition(2),Difficulty.NORMAL,1000,3));
        var won=p.win(e,Difficulty.NORMAL,1000,3);
        assertTrue(won.unlocked(2));assertEquals(1,won.cleared());
        var slower=won.win(e,Difficulty.NORMAL,3000,5);
        assertEquals(1000,slower.record(1,Difficulty.NORMAL).ticks());
        assertEquals(7,slower.record(1,Difficulty.NORMAL).medals());
        assertNull(slower.record(1,Difficulty.HARD));
        assertSame(slower,slower.merge(won));
        assertEquals(3,slower.medals(Difficulty.NORMAL));
    }
    @Test void oldCampaignAndNewSectorRecordsRoundTripInOneSaveCode(){
        var old=ProgressCodec.decode("v2|first-contact:normal:500").progress();
        var p=old.withExpeditions(old.expeditions().win(new Expedition(1),Difficulty.HARD,1000,7));
        assertTrue(ProgressCodec.encode(p).startsWith("v4|"));
        var loaded=ProgressTransfer.decode(ProgressTransfer.encode(p));
        assertEquals(ProgressCodec.Status.READY,loaded.status());
        assertEquals(500,loaded.progress().bestTicks(CampaignLevel.FIRST_CONTACT));
        assertEquals(7,loaded.progress().expeditions().record(1,Difficulty.HARD).medals());
        assertEquals(ProgressTransfer.encode(p),ProgressTransfer.encode(old.merge(loaded.progress())));
    }
    @Test void invalidExpeditionDataCannotBeImported(){
        for(String bad:new String[]{"v4|e2:normal:100:3","v4|e1:normal:100:2","v4|e1:normal:100:1","v4|e1:normal:100:3|e1:normal:100:3","v4|e25:normal:100:3"})
            assertEquals(ProgressCodec.Status.CORRUPT,ProgressCodec.decode(bad).status(),bad);
        assertEquals(ProgressCodec.Status.FUTURE,ProgressCodec.decode("v5|something").status());
    }
    @Test void allRecordsFitTransferAndCampaignWinsPreserveExpeditions(){
        CampaignProgress p=new CampaignProgress();
        var x=p.expeditions();
        for(int n=1;n<=Expedition.COUNT;n++)
            for(Difficulty d:Difficulty.values())x=x.win(new Expedition(n),d,Long.MAX_VALUE,5);
        p=p.withExpeditions(x);
        for(CampaignLevel l:CampaignLevel.values())for(Difficulty d:Difficulty.values())p=p.recordVictory(l,d,Long.MAX_VALUE);
        String code=ProgressTransfer.encode(p);
        assertTrue(code.length()<=ProgressTransfer.MAX_LENGTH);
        assertEquals(ProgressCodec.Status.READY,ProgressTransfer.decode(code).status());
        assertEquals(Expedition.COUNT,p.expeditions().cleared());
    }
    @Test void routeVictoryCannotUnlockOrRecordFixedSector(){
        var store=new ProgressTransferTest.Storage("v2");
        var c=new CampaignController(store);var e=new Expedition(1);
        var session=e.newSession(Difficulty.EASY,io.github.niqzaz.slimewars.evolution.EvolutionRules.NONE,
            3,5,false,io.github.niqzaz.slimewars.model.BiomeRule.FOREST,ExpeditionObjective.DUAL_RELAY);
        session.update(.05);
        session.getWorld().getBase(7).capture(Faction.PLAYER,10);
        session.getWorld().getBase(8).capture(Faction.PLAYER,10);
        session.update(.05);assertEquals(MatchState.VICTORY,session.getState());
        assertEquals(0,e.medals(session));
        c.recordExpedition(Difficulty.EASY,session);
        assertEquals(0,store.writes);assertEquals(1,c.progress().expeditions().frontier());
    }
    @Test void controllerWritesOnlyVictoryAndImportsNewProgress(){
        var store=new ProgressTransferTest.Storage("v2");
        CampaignController c=new CampaignController(store);
        Expedition e=new Expedition(2);var locked=e.newSession(Difficulty.NORMAL);
        c.recordExpedition(Difficulty.NORMAL,locked);assertEquals(0,store.writes);
        e=new Expedition(1);var world=e.newWorld();BattleSession won=new BattleSession(world,null,e);
        for(var base:world.getBases())if(base.getOwner()==Faction.ENEMY)base.capture(Faction.PLAYER,2);
        // Complete a genuine decisive tick, not an already-ended constructor state.
        won.update(.05);
        // Session starts running but detects elimination before ticking; controller rejects zero ticks.
        assertEquals(0,won.getTick());c.recordExpedition(Difficulty.NORMAL,won);assertEquals(0,store.writes);
        world=e.newWorld();won=new BattleSession(world,null,e);won.update(.05);
        for(var base:world.getBases())if(base.getOwner()==Faction.ENEMY)base.capture(Faction.PLAYER,2);
        won.update(.05);c.recordExpedition(Difficulty.NORMAL,won);
        assertEquals(1,store.writes);assertEquals(2,c.progress().expeditions().frontier());
        var dst=new CampaignController(new ProgressTransferTest.Storage("v2|first-contact:normal:200"));
        assertEquals(CampaignController.ImportResult.IMPORTED,dst.importCode(c.exportCode()));
        assertEquals(1,dst.progress().completedCount());assertEquals(1,dst.progress().expeditions().cleared());
    }
}
