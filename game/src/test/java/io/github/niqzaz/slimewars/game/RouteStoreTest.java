package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.CampaignProgress;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class RouteStoreTest {
    @TempDir Path dir;
    @Test void separateCheckpointsAndAtomicResume() throws Exception {
        Path old=dir.resolve("evolution-v1"),file=dir.resolve("route-v1");
        EvolutionRun legacy=EvolutionRun.start(1,Difficulty.HARD).begin();
        assertTrue(new EvolutionStore(old).save(legacy));
        byte[] before=Files.readAllBytes(old);
        RouteStore store=new RouteStore(file);
        RouteRun run=RouteRun.start(123,Difficulty.NORMAL);
        assertTrue(store.save(run));assertEquals(run,new RouteStore(file).run());
        run=run.begin();assertTrue(store.save(run));assertEquals(run,new RouteStore(file).run());
        Files.writeString(dir.resolve("route-abandoned.tmp"),"partial");
        assertEquals(run,new RouteStore(file).run());assertArrayEquals(before,Files.readAllBytes(old));
    }
    @Test void newApexCheckpointAndLocalization() throws Exception {
        Path file=dir.resolve("route-v1");
        var run=RouteRun.startApex(123,Difficulty.NORMAL,io.github.niqzaz.slimewars.mastery.Starter.BALANCED).begin();
        assertTrue(new RouteStore(file).save(run));assertEquals(run,new RouteStore(file).run());
        for(String key:new String[]{"Symbiont","Pulsar","Shield active","Shield opening","Core exposed","Trail II needed"})
            assertNotEquals(key,UiText.RU.t(key));
    }
    @Test void corruptFileIsPreserved() throws Exception {
        Path file=dir.resolve("route-v1");
        Files.writeString(file,"invalid");
        RouteStore store=new RouteStore(file);
        assertTrue(store.blocked());assertFalse(store.save(RouteRun.start(1,Difficulty.EASY)));
        assertEquals("invalid",Files.readString(file));
    }
    @Test void entryButtonsDoNotOverlapAndAreLocalized(){
        CampaignProgress p=new CampaignProgress();
        var a=MenuLayout.EVOLUTION;var b=MenuLayout.ROUTE;
        assertTrue(a.x()+a.width()<b.x());
        assertEquals(MenuLayout.Action.EVOLUTION,MenuLayout.pick(MenuLayout.Page.EXPEDITION_HUB,a.centerX(),a.centerY(),p).action());
        assertEquals(MenuLayout.Action.ROUTE,MenuLayout.pick(MenuLayout.Page.EXPEDITION_HUB,b.centerX(),b.centerY(),p).action());
        for(String s:new String[]{"Evolving expeditions","Route","Recovery chamber","Elite battle","Choosing replaces","Faster enemy decisions"})
            assertNotEquals(s,UiText.RU.t(s));
    }
}
