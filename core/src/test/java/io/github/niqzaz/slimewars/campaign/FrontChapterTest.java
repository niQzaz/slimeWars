package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class FrontChapterTest {
    @Test void allNewMapsHaveAWinningLegalRouteOnAllDifficulties() {
        for(CampaignLevel l:CampaignLevel.values())if(l.isFrontChapter())
            for(Difficulty d:Difficulty.values()){
                var s=FrontChapterReference.win(l,d);
                assertNotNull(s,l.id()+"/"+d);
                assertNull(s.front());
                assertNull(s.expedition());
                System.out.printf("%s %s victory at tick %d%n",l.id(),d,s.getTick());
            }
    }
    @Test void oldCompletionUnlocksNewChapterWithoutChangingRecords() {
        CampaignProgress old=new CampaignProgress();
        for(CampaignLevel l:CampaignLevel.values())if(!l.isFrontChapter())old=old.recordVictory(l,500);
        String snapshot=ProgressCodec.encode(old);
        assertTrue(snapshot.startsWith("v3|"));
        var restored=ProgressCodec.decode(snapshot);
        assertEquals(ProgressCodec.Status.READY,restored.status());
        assertEquals(CampaignLevel.AMBER_BREACH,restored.progress().continueLevel());
        assertEquals(snapshot,ProgressCodec.encode(restored.progress()));
        assertFalse(restored.progress().unlocked(CampaignLevel.FLOODED_FLANK));
        var newProgress=restored.progress().recordVictory(CampaignLevel.AMBER_BREACH,800);
        String newSnapshot=ProgressCodec.encode(newProgress);
        assertTrue(newSnapshot.startsWith("v5|"));
        assertEquals(ProgressCodec.Status.CORRUPT,ProgressCodec.decode("v3"+newSnapshot.substring(2)).status());
        assertEquals(newSnapshot,ProgressCodec.encode(ProgressCodec.decode(newSnapshot).progress()));
        assertEquals(CampaignLevel.FLOODED_FLANK,ProgressCodec.decode(newSnapshot).progress().continueLevel());
        assertEquals(newSnapshot,ProgressCodec.encode(ProgressTransfer.decode(ProgressTransfer.encode(newProgress)).progress()));
    }
    @Test void wallsAndCommandsRemainSymmetricAndGuidanceIsLegal() {
        for(CampaignLevel l:CampaignLevel.values()){
            var s=l.newSession();
            var w=s.getWorld();
            assertEquals(l.border(),w.border());
            if(!l.isFrontChapter())assertTrue(w.border().gates().isEmpty());
            for(Base a:w.getBases())for(Base b:w.getBases())if(a!=b){
                boolean allowed=!w.border().separates(a,b)||w.border().opposite(a.getId())==b.getId();
                assertEquals(allowed,w.canMarch(a,b));
                assertEquals(allowed,w.canMarch(b,a));
            }
            if(l.isFrontChapter()){
                var hint=AdvancedMissionGuide.hint(l,w);
                assertNotNull(hint);
                if(hint.sourceId()!=0&&hint.targetId()!=0)
                    assertTrue(w.canMarch(w.getBase(hint.sourceId()),w.getBase(hint.targetId())));
            }
        }
        var s=CampaignLevel.AMBER_BREACH.newSession();
        int before=s.getWorld().getBase(1).getGarrison();
        assertEquals(BattleSession.Action.BLOCKED,s.dispatchFrom(1,4));
        assertEquals(before,s.getWorld().getBase(1).getGarrison());
        assertEquals(BattleSession.Action.SENT,s.dispatchFrom(1,3));
    }
}
