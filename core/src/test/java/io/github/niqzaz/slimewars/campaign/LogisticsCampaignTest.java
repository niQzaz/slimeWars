package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;

import static io.github.niqzaz.slimewars.campaign.CampaignLevel.*;
import static org.junit.jupiter.api.Assertions.*;

final class LogisticsCampaignTest {
    private static final String OLD="v2|first-contact:normal:211|crossroads:hard:530|split-stream:easy:900"
        +"|bloom-basin:normal:1200|lantern-ridge:normal:900|twin-delta:hard:700|spore-ring:normal:800|heart-of-gel:hard:1000";

    @Test void previousFinaleUnlocksMissionNineAndEveryRecordSurvivesTransfer(){
        var decoded=ProgressCodec.decode(OLD);
        assertEquals(ProgressCodec.Status.READY,decoded.status());
        CampaignProgress original=decoded.progress();
        assertEquals(8,original.completedCount());assertEquals(ROOTWORKS,original.continueLevel());
        assertTrue(original.unlocked(ROOTWORKS));assertFalse(original.unlocked(SHELL_PASS));
        assertEquals(OLD,ProgressCodec.encode(original));
        CampaignProgress advanced=original.recordVictory(ROOTWORKS,Difficulty.NORMAL,600);
        assertTrue(ProgressCodec.encode(advanced).startsWith("v3|"));
        assertTrue(advanced.unlocked(SHELL_PASS));assertFalse(advanced.unlocked(CURRENT_GATE));
        var transferred=ProgressTransfer.decode(ProgressTransfer.encode(advanced));
        assertEquals(ProgressCodec.Status.READY,transferred.status());
        assertEquals(ProgressCodec.encode(advanced),ProgressCodec.encode(transferred.progress()));
        for(CampaignLevel level:CampaignLevel.values())if(!level.hasSpecializations())
            for(Difficulty d:Difficulty.values())assertEquals(original.bestTicks(level,d),transferred.progress().bestTicks(level,d));
        assertEquals(ProgressCodec.Status.CORRUPT,ProgressCodec.decode(OLD+"|rootworks:normal:600").status());
        assertEquals(ProgressCodec.Status.FUTURE,ProgressCodec.decode("v6|future").status());
    }
    @Test void expandedSaveSupportsEveryRecordAtMaximumTickCount(){
        CampaignProgress full=new CampaignProgress();
        for(CampaignLevel l:CampaignLevel.values())
            for(Difficulty d:Difficulty.values())full=full.recordVictory(l,d,Long.MAX_VALUE);
        String code=ProgressTransfer.encode(full);
        assertTrue(code.length()<=ProgressTransfer.MAX_LENGTH);
        var transferred=ProgressTransfer.decode(code);
        assertEquals(ProgressCodec.Status.READY,transferred.status());
        assertEquals(16,transferred.progress().completedCount());
        assertEquals(code,ProgressTransfer.encode(transferred.progress()));
    }
    @Test void missionRolesAreImmutableAndIdenticalAcrossDifficulties(){
        assertEquals(16,CampaignLevel.values().length);assertEquals(ROOTWORKS,HEART_OF_GEL.next());
        assertEquals(AMBER_BREACH,MYCELIAL_SIEGE.next());assertNull(CITADEL_BREACH.next());
        for(CampaignLevel level:CampaignLevel.values()){
            for(Difficulty d:Difficulty.values()){
                var world=level.newSession(d).getWorld();
                for(var nest:level.nests())assertEquals(nest.role(),world.getBase(nest.id()).getRole());
            }
        }
        assertEquals(BaseRole.NURSERY,ROOTWORKS.newSession().getWorld().getBase(3).getRole());
        assertEquals(BaseRole.FORTRESS,SHELL_PASS.newSession().getWorld().getBase(4).getRole());
        assertEquals(BaseRole.RELAY,CURRENT_GATE.newSession().getWorld().getBase(1).getRole());
        assertEquals(4,MYCELIAL_SIEGE.nests().stream().map(CampaignLevel.Nest::role).distinct().count());
    }
    @Test void missionNineAllowsRealNurseryCaptureAndProduction(){
        BattleSession session=ROOTWORKS.newSession();
        session.setShare(DispatchShare.QUARTER);
        assertEquals(BattleSession.Action.SENT,session.dispatchFrom(1,3));
        session.update(4);
        Base nursery=session.getWorld().getBase(3);
        assertEquals(Faction.PLAYER,nursery.getOwner());assertEquals(BaseRole.NURSERY,nursery.getRole());
        assertEquals(1.35,nursery.getProductionRate(),1e-9);
        var hint=AdvancedMissionGuide.hint(ROOTWORKS,session.getWorld());
        assertNotEquals(3,hint.targetId());
    }
    @Test void missionTenArmorRequiresLargerRealDispatch(){
        BattleSession session=SHELL_PASS.newSession();
        session.setShare(DispatchShare.QUARTER);
        assertEquals(BattleSession.Action.SENT,session.dispatchFrom(1,4));session.update(6);
        Base fort=session.getWorld().getBase(4);
        assertNotEquals(Faction.PLAYER,fort.getOwner());
        session.setShare(DispatchShare.HALF);
        assertEquals(BattleSession.Action.SENT,session.dispatchFrom(1,4));session.update(6);
        assertEquals(Faction.PLAYER,fort.getOwner());assertEquals(BaseRole.FORTRESS,fort.getRole());
    }
    @Test void missionElevenEarnsAllThreeRelayTiersWithRealCommands(){
        BattleSession session=CURRENT_GATE.newSession();
        session.setShare(DispatchShare.QUARTER);
        assertEquals("Create a relay route",AdvancedMissionGuide.hint(CURRENT_GATE,session.getWorld()).title());
        for(int tier=1;tier<=3;tier++){
            assertEquals(tier==1?BattleSession.Action.SENT:BattleSession.Action.SENT_BOOSTED,session.dispatchFrom(1,2));
            assertEquals("Let the waves arrive",AdvancedMissionGuide.hint(CURRENT_GATE,session.getWorld()).title());
            session.update(4);
            LivingTrail trail=session.getWorld().getTrail(1,2);
            assertNotNull(trail);assertEquals(tier,trail.level());assertEquals(240+80*tier,trail.lifetimeTicks());
            assertEquals(tier<3?"Strengthen your route":"Use your tier III route",AdvancedMissionGuide.hint(CURRENT_GATE,session.getWorld()).title());
        }
    }
    @Test void guidanceHandlesLostBasesAndAIJunctionsWithoutChangingWorld(){
        BattleSession session=MYCELIAL_SIEGE.newSession();GameWorld world=session.getWorld();
        assertNotNull(AdvancedMissionGuide.hint(MYCELIAL_SIEGE,world));
        var snapshot=world.getBases().stream().map(Base::getGarrison).toList();
        AdvancedMissionGuide.hint(MYCELIAL_SIEGE,world);
        assertEquals(snapshot,world.getBases().stream().map(Base::getGarrison).toList());
        // Wait for legal autonomous AI dispatches; no artificial route creation.
        for(int k=0;k<200&&world.getTrails().isEmpty();k++)session.update(.25);
        assertTrue(world.getTrails().stream().anyMatch(t->t.owner()==Faction.ENEMY));
        if(world.getBases().stream().anyMatch(b->b.getOwner()==Faction.PLAYER))
            assertEquals("Sever the rival network",AdvancedMissionGuide.hint(MYCELIAL_SIEGE,world).title());
    }
}
