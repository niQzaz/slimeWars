package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.*;
import io.github.niqzaz.slimewars.challenge.*;
import io.github.niqzaz.slimewars.evolution.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class PlayerJourneyTest {
    @TempDir Path root;
    @Test void homeUsesCampaignUntilFinishedThenShortExpedition(){
        CampaignProgress p=new CampaignProgress();
        assertEquals(PlayerJourney.Target.MISSION,PlayerJourney.target(p,List.of()));
        for(CampaignLevel l:CampaignLevel.values())p=p.recordVictory(l,500);
        assertEquals(PlayerJourney.Target.SHORT,PlayerJourney.target(p,List.of()));
    }
    @Test void activeSlotsAreIndependentAndSelectionDoesNotRewriteTheirBytes() throws Exception {
        var shortStore=new EvolutionStore(root.resolve("evolution-v1"));
        var longStore=new RouteStore(root.resolve("route-v1"));
        var archive=new ChallengeStore(root.resolve("challenges-v1"));
        var d=ChallengeSpec.daily(LocalDate.of(2024,2,29));
        var w=ChallengeSpec.weekly(LocalDate.of(2024,2,29));
        assertTrue(shortStore.save(EvolutionRun.start(1,Difficulty.EASY).begin()));
        assertTrue(longStore.save(RouteRun.start(2,Difficulty.NORMAL)));
        assertTrue(archive.save(ChallengeAttempt.start(d).begin()));
        assertTrue(archive.save(ChallengeAttempt.start(w)));
        Map<Path,byte[]> blobs=new HashMap<>();
        try(var paths=Files.walk(root)){for(Path p:paths.filter(Files::isRegularFile).toList())blobs.put(p,Files.readAllBytes(p));}
        var active=PlayerJourney.activeRuns(new EvolutionStore(root.resolve("evolution-v1")).run(),new RouteStore(root.resolve("route-v1")).run(),new ChallengeStore(root.resolve("challenges-v1")));
        assertEquals(4,active.size());
        assertEquals(PlayerJourney.Target.CHOOSE,PlayerJourney.target(new CampaignProgress(),active));
        assertEquals(PlayerJourney.Target.RESUME,PlayerJourney.target(new CampaignProgress(),active.subList(0,1)));
        assertTrue(active.stream().anyMatch(a->d.equals(a.challenge())));
        assertTrue(active.stream().anyMatch(a->w.equals(a.challenge())));
        assertEquals("Resume battle",active.get(0).phase());
        for(var e:blobs.entrySet())assertArrayEquals(e.getValue(),Files.readAllBytes(e.getKey()));
    }
    @Test void sectionsHaveOneParentAndNoExtraTopLevelModes(){
        assertEquals(MenuLayout.Page.CAMPAIGN_HUB,MenuLayout.parent(MenuLayout.Page.EXPEDITIONS,false));
        assertEquals(MenuLayout.Page.CAMPAIGN_HUB,MenuLayout.parent(MenuLayout.Page.LEVELS,false));
        assertEquals(MenuLayout.Page.CAMPAIGN_HUB,MenuLayout.parent(MenuLayout.Page.PRACTICE,false));
        assertEquals(MenuLayout.Page.EXPEDITION_HUB,MenuLayout.parent(MenuLayout.Page.ROUTE,false));
        assertEquals(MenuLayout.Page.CHALLENGES,MenuLayout.parent(MenuLayout.Page.ROUTE,true));
        assertEquals(MenuLayout.Page.EXPEDITION_HUB,MenuLayout.parent(MenuLayout.Page.CHALLENGES,false));
        var p=new CampaignProgress();
        for(var a:List.of(MenuLayout.EVOLUTION,MenuLayout.ROUTE)){
            assertNotEquals(MenuLayout.Action.EVOLUTION,MenuLayout.pick(MenuLayout.Page.EXPEDITIONS,a.centerX(),a.centerY(),p).action());
            assertNotEquals(MenuLayout.Action.ROUTE,MenuLayout.pick(MenuLayout.Page.EXPEDITIONS,a.centerX(),a.centerY(),p).action());
        }
        checkAreas(List.of(MenuLayout.CONTINUE,MenuLayout.HOME_CAMPAIGN,MenuLayout.HOME_EXPEDITIONS,MenuLayout.MASTERY,MenuLayout.SETTINGS));
        var worldAreas=new java.util.ArrayList<HudLayout.Area>(List.of(MenuLayout.BACK,MenuLayout.EXPEDITIONS,MenuLayout.SKIRMISH,MenuLayout.WORLD_RUNS,MenuLayout.WORLD_COLONY));
        for(CampaignRegion region:CampaignRegion.values())worldAreas.add(MenuLayout.region(region));
        checkAreas(worldAreas);
        checkAreas(List.of(MenuLayout.BACK,MenuLayout.EVOLUTION,MenuLayout.ROUTE,MenuLayout.CHALLENGES));
    }
    @Test void trainingIsReplayableFromPracticeWithoutANewMode(){
        var progress=new CampaignProgress().recordVictory(CampaignLevel.FIRST_CONTACT,300);
        var button=MenuLayout.TRAINING;
        var choice=MenuLayout.pick(MenuLayout.Page.PRACTICE,button.centerX(),button.centerY(),progress);
        assertEquals(MenuLayout.Action.TRAINING,choice.action());
        assertEquals(CampaignLevel.FIRST_CONTACT,choice.level());
        var practice=new ArrayList<HudLayout.Area>(List.of(MenuLayout.BACK,MenuLayout.PRACTICE_TRAILS,MenuLayout.PRACTICE_CLASSIC,button));
        for(int i=0;i<4;i++)practice.add(MenuLayout.front(i));
        checkAreas(practice);
    }
    private void checkAreas(List<HudLayout.Area> areas){
        for(var a:areas){
            assertTrue(a.width()>=60&&a.height()>=60&&a.x()>=0&&a.y()>=0&&a.x()+a.width()<=1100&&a.y()+a.height()<=700);
            for(var b:areas)if(a!=b)assertTrue(a.x()+a.width()<b.x()||b.x()+b.width()<a.x()||a.y()+a.height()<b.y()||b.y()+b.height()<a.y());
        }
    }
}
