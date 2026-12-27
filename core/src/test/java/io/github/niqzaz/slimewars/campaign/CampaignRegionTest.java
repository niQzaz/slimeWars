package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.Expedition;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

final class CampaignRegionTest {
    @Test void allStableMissionAndSectorIdsBelongToExactlyOneRegionInExistingOrder(){
        List<CampaignLevel> levels=new ArrayList<>();
        List<Integer> sectors=new ArrayList<>();
        for(CampaignRegion r:CampaignRegion.values()){
            assertEquals(4,r.levels().size());
            levels.addAll(r.levels());
            for(int i=r.firstSector();i<=r.lastSector();i++){
                assertEquals(r,CampaignRegion.forSector(i));sectors.add(i);
            }
            for(CampaignLevel l:r.levels())assertEquals(r,CampaignRegion.of(l));
        }
        assertEquals(List.of(CampaignLevel.values()),levels);
        assertEquals(java.util.stream.IntStream.rangeClosed(1,Expedition.COUNT).boxed().toList(),sectors);
    }

    @Test void oldRecordsImmediatelyYieldRegionCompletionAndNextUnlock(){
        CampaignProgress p=new CampaignProgress();
        for(CampaignLevel l:CampaignRegion.VERDANT.levels())p=p.recordVictory(l,500);
        var snapshot=ProgressCodec.encode(p);
        assertEquals(ProgressCodec.Status.READY,ProgressCodec.decode(snapshot).status());
        var restored=ProgressCodec.decode(snapshot).progress();
        assertEquals(snapshot,ProgressCodec.encode(restored));
        assertEquals(CampaignRegion.VERDANT.status(p),CampaignRegion.VERDANT.status(restored));
        assertTrue(CampaignRegion.VERDANT.status(restored).conquered());
        assertFalse(CampaignRegion.VERDANT.status(restored).mastered());
        assertTrue(CampaignRegion.HIGHLANDS.status(restored).unlocked());
        assertFalse(CampaignRegion.MYCELIUM.status(restored).unlocked());
        assertEquals(1,CampaignRegion.conqueredCount(restored));
        assertEquals(0,CampaignRegion.masteredCount(restored));
    }

    @Test void sealsUseBestPerMapWithoutSummingRepeatedDifficultiesOrGrantingPower(){
        CampaignProgress p=new CampaignProgress();
        for(CampaignLevel l:CampaignRegion.VERDANT.levels()){
            p=p.recordVictory(l,Difficulty.NORMAL,60000);
            p=p.recordVictory(l,Difficulty.HARD,100);
        }
        ExpeditionProgress e=p.expeditions();
        for(int n=1;n<=6;n++){
            Expedition sector=new Expedition(n);
            e=e.win(sector,Difficulty.EASY,sector.speedSeconds()*20L+1,1|4);
            e=e.win(sector,Difficulty.HARD,100,1|2);
        }
        p=p.withExpeditions(e);
        var partial=CampaignRegion.VERDANT.status(p);
        assertEquals(12,partial.stars());
        assertEquals(12,partial.medals()); // two earned on each difficulty, not four
        assertFalse(partial.mastered());
        for(int n=1;n<=6;n++)e=e.win(new Expedition(n),Difficulty.HARD,100,7);
        p=p.withExpeditions(e);
        assertTrue(CampaignRegion.VERDANT.status(p).mastered());
        assertEquals(1,CampaignRegion.masteredCount(p));
        String snapshot=ProgressCodec.encode(p);
        assertTrue(snapshot.startsWith("v4|"));
        assertTrue(CampaignRegion.VERDANT.status(ProgressCodec.decode(snapshot).progress()).mastered());
        assertEquals(snapshot,ProgressCodec.encode(ProgressCodec.decode(snapshot).progress()));
    }

    @Test void sectorFrontierRemainsIndependentOfCampaignAndIsClampedToRegion(){
        CampaignProgress p=new CampaignProgress();
        assertEquals(1,CampaignRegion.VERDANT.recommendedSector(p));
        assertFalse(CampaignRegion.HIGHLANDS.sectorsAvailable(p));
        assertThrows(IllegalStateException.class,()->CampaignRegion.HIGHLANDS.recommendedSector(new CampaignProgress()));
        ExpeditionProgress e=p.expeditions();
        for(int n=1;n<=8;n++)e=e.win(new Expedition(n),Difficulty.NORMAL,100,3);
        p=p.withExpeditions(e);
        assertFalse(CampaignRegion.HIGHLANDS.status(p).unlocked());
        assertTrue(CampaignRegion.HIGHLANDS.sectorsAvailable(p));
        assertEquals(6,CampaignRegion.VERDANT.recommendedSector(p));
        assertEquals(9,CampaignRegion.HIGHLANDS.recommendedSector(p));
        assertEquals(0,CampaignRegion.conqueredCount(p));
    }
}
