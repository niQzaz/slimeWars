package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.challenge.*;
import io.github.niqzaz.slimewars.campaign.CampaignProgress;
import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.ai.Difficulty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.time.LocalDate;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class ChallengeStoreTest {
    @TempDir Path root;
    final ChallengeSpec daily=ChallengeSpec.daily(LocalDate.of(2026,12,20));
    final ChallengeSpec weekly=ChallengeSpec.weekly(LocalDate.of(2026,12,20));
    @Test void independentCheckpointsAcrossDatesModesAndLegacyFiles() throws Exception {
        Path d=root.resolve("challenges-v1");
        Path old=root.resolve("route-v1");assertTrue(new RouteStore(old).save(RouteRun.start(2,Difficulty.HARD)));
        byte[] before=Files.readAllBytes(old);
        ChallengeStore s=new ChallengeStore(d);
        var a=ChallengeAttempt.start(daily).begin();var b=ChallengeAttempt.start(weekly).begin();
        assertTrue(s.save(a));assertTrue(s.save(b));
        var previous=ChallengeAttempt.start(ChallengeSpec.daily(daily.date().minusDays(365)));
        assertTrue(s.save(previous));assertEquals(3,s.recent().size());
        ChallengeStore reopened=new ChallengeStore(d);
        assertEquals(a,reopened.get(daily));assertEquals(b,reopened.get(weekly));assertEquals(previous,reopened.get(previous.spec()));
        assertEquals(3,reopened.recent().size());assertArrayEquals(before,Files.readAllBytes(old));
    }
    @Test void corruptEntryCannotBeOverwrittenAndDoesNotBlockOthers() throws Exception {
        Path d=root.resolve("challenges-v1");ChallengeStore s=new ChallengeStore(d);assertTrue(s.save(ChallengeAttempt.start(daily)));
        Path f;try(var files=Files.list(d)){f=files.findFirst().orElseThrow();}
        Files.writeString(f,"damaged");s=new ChallengeStore(d);
        assertTrue(s.blocked(daily));assertFalse(s.save(ChallengeAttempt.start(daily)));assertEquals("damaged",Files.readString(f));
        assertTrue(s.save(ChallengeAttempt.start(weekly)));assertNotNull(new ChallengeStore(d).get(weekly));
    }
    @Test void failedWriteDoesNotChangeLiveRecord() throws Exception{
        Path d=root.resolve("challenges-v1");ChallengeStore s=new ChallengeStore(d);var a=ChallengeAttempt.start(daily);
        assertTrue(s.save(a));
        Path backup=root.resolve("backup");Files.move(d,backup);Files.writeString(d,"not a directory");
        assertFalse(s.save(a.begin()));assertEquals(a,s.get(daily));assertFalse(s.warning().isEmpty());
        Files.delete(d);Files.move(backup,d);
        assertTrue(s.save(a.begin()));assertEquals(a.begin(),new ChallengeStore(d).get(daily));
    }
    @Test void homeEntryAndChallengeControlsFitAndDoNotOverlap(){
        var a=MenuLayout.CHALLENGES;
        assertEquals(MenuLayout.Action.CHALLENGES,MenuLayout.pick(MenuLayout.Page.EXPEDITION_HUB,a.centerX(),a.centerY(),new CampaignProgress()).action());
        assertTrue(a.y()>MenuLayout.MASTERY.y()+MenuLayout.MASTERY.height());
        HudLayout.Area[] bottom={MenuLayout.BACK,MenuLayout.CH_COPY,MenuLayout.CH_PASTE,MenuLayout.CH_PLAY};
        for(int i=1;i<bottom.length;i++)assertTrue(bottom[i].x()>bottom[i-1].x()+bottom[i-1].width());
        for(String key:new String[]{"Challenges","Daily","Weekly","History","Copy code","Paste code","Personal best","Invalid or unsupported challenge code."})assertNotEquals(key,UiText.RU.t(key));
    }
}
