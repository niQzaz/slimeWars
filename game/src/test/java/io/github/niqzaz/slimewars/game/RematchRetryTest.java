package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

final class RematchRetryTest {
    @Test void retryKeepsFastestAcrossMaps(@TempDir Path dir) throws Exception {
        Path file=dir.resolve("profile");
        var legacy=new RematchRecords.Legacy(){
            public String campaign(){return "";}
            public long best(String key){return 0;}
        };
        var store=new RematchRecords(file,legacy);
        store.read();
        var d=Difficulty.NORMAL;
        var a=CampaignLevel.CROSSROADS;
        var b=CampaignLevel.FIRST_CONTACT;
        assertTrue(store.win(a,d,500).isEmpty());
        Path obstacle=Files.createDirectory(dir.resolve("profile.tmp"));
        assertFalse(store.win(a,d,300).isEmpty());
        assertFalse(store.win(a,d,350).isEmpty());
        assertEquals(500,store.best(a,d));
        Files.delete(obstacle);
        assertTrue(store.win(b,d,400).isEmpty());
        var next=new RematchRecords(file,legacy);
        next.read();
        assertEquals(300,next.best(a,d));
        assertEquals(400,next.best(b,d));
    }
}
