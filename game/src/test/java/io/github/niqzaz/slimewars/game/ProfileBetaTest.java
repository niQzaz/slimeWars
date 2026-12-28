package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.utils.Clipboard;
import io.github.niqzaz.slimewars.campaign.*;
import io.github.niqzaz.slimewars.match.Expedition;
import java.nio.file.*;
import java.util.*;
import java.util.zip.CRC32;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static io.github.niqzaz.slimewars.ai.Difficulty.*;
import static io.github.niqzaz.slimewars.campaign.CampaignLevel.*;
import static io.github.niqzaz.slimewars.campaign.CampaignController.ImportResult.*;

final class ProfileBetaTest {
    @TempDir Path dir;
    private static final String KEY=RematchRecords.key(CROSSROADS,HARD);
    private RematchRecords open(String file,String campaign,long time){
        return new RematchRecords(dir.resolve(file),new RematchRecords.Legacy(){
            public String campaign(){return campaign;}
            public long best(String key){return KEY.equals(key)?time:0;}
        });
    }
    private static String legacy(){
        return ProgressTransfer.encode(new CampaignProgress().recordVictory(FIRST_CONTACT,123));
    }
    @Test void legacyAndEmptyRematches(){
        var store=open("a","",0);
        var c=new CampaignController(store);
        assertEquals(IMPORTED,c.importCode(legacy()));
        assertEquals(UNCHANGED,c.importCode(legacy()));
        var other=new CampaignController(open("b","",0));
        assertEquals(IMPORTED,other.importCode(c.exportCode()));
        assertEquals(123L,other.progress().bestTicks(FIRST_CONTACT).longValue());
        assertTrue(ProfileTransfer.decode(other.exportCode()).times().isEmpty());
    }
    @Test void cleanDeviceRoundTripAndRestart(){
        var p=new CampaignProgress();
        for(var level:CampaignLevel.values())p=p.recordVictory(level,1000);
        p=p.withExpeditions(p.expeditions().win(new Expedition(1),NORMAL,100,7));
        var source=open("src",ProgressCodec.encode(p),91);
        var c=new CampaignController(source);
        for(var level:CampaignLevel.values())for(var d:io.github.niqzaz.slimewars.ai.Difficulty.values())
            assertTrue(source.win(level,d,100+level.ordinal()).isEmpty());
        var destination=open("dst","",0);
        var second=new CampaignController(destination);
        assertEquals(IMPORTED,second.importCode(c.exportCode()));
        assertEquals(48,destination.times().size());
        var restarted=new CampaignController(open("dst","",0));
        assertTrue(c.exportCode().equals(restarted.exportCode()));
        assertEquals(UNCHANGED,restarted.importCode(c.exportCode()));
    }
    @Test void keepMinimaWithoutUnlocks(){
        var store=open("a","",120);
        var c=new CampaignController(store);
        assertTrue(store.win(CROSSROADS,NORMAL,41).isEmpty());
        String code=ProfileTransfer.encode("v2",Map.of(KEY,90L,RematchRecords.key(CROSSROADS,NORMAL),89L));
        assertEquals(IMPORTED,c.importCode(code));
        assertEquals(90,store.best(CROSSROADS,HARD));
        assertEquals(41,store.best(CROSSROADS,NORMAL));
        assertFalse(c.progress().unlocked(CROSSROADS));
        assertEquals(UNCHANGED,c.importCode(code));
        assertEquals(IMPORTED,c.importCode(legacy()));
        assertEquals(90,store.best(CROSSROADS,HARD));
    }
    private static String checked(String body){
        CRC32 crc=new CRC32();
        crc.update(body.getBytes(StandardCharsets.UTF_8));
        return ProfileTransfer.PREFIX+String.format(Locale.ROOT,"%08x:",crc.getValue())+body;
    }
    @Test void rejectEvenWithValidChecksum() {
        var c=new CampaignController(open("a","",0));
        for(String row:List.of("bad:1","v1.crossroads.FAKE:3",KEY+":0",KEY+":-1",KEY+":1.2",
            KEY+":9223372036854775808",KEY+":1|"+KEY+":2",KEY+":")){
            assertEquals(INVALID,c.importCode(checked("v2|first-contact:normal:2#|"+row)));
        }
        assertEquals(INVALID,c.importCode(checked("v2|missing:normal:1#")));
        assertEquals(INVALID,c.importCode(c.exportCode()+"x"));
        assertEquals(INVALID,c.importCode("x".repeat(16385)));
        assertEquals(INCOMPATIBLE,c.importCode("SLIMEWARS-3:future"));
        assertEquals(INCOMPATIBLE,c.importCode(checked("v6#")));
        assertFalse(Files.exists(dir.resolve("a")));
        assertEquals(0,c.progress().completedCount());
    }
    @Test void failedWriteAndInterruptedStaging()throws Exception{
        var store=open("a","",150);
        var c=new CampaignController(store);
        assertEquals(IMPORTED,c.importCode(legacy()));
        Path staging=dir.resolve("a.tmp");
        Files.createDirectory(staging);
        String next=ProfileTransfer.encode("v2|first-contact:normal:42",Map.of(KEY,88L));
        assertEquals(WRITE_FAILED,c.importCode(next));
        assertEquals(150,store.best(CROSSROADS,HARD));
        assertEquals(123L,c.progress().bestTicks(FIRST_CONTACT).longValue());
        Files.delete(staging);
        Files.writeString(staging,next);
        var restart=new CampaignController(open("a","",0));
        assertTrue(c.exportCode().equals(restart.exportCode()));
        assertEquals(IMPORTED,restart.importCode(next));
        assertTrue(next.equals(new CampaignController(open("a","",0)).exportCode()));
    }
    @Test void futureFilePreserved()throws Exception{
        Files.writeString(dir.resolve("a"),"SLIMEWARS-3:future");
        var store=open("a","",1);
        var c=new CampaignController(store);
        assertNull(c.exportCode());
        assertEquals(UNAVAILABLE,c.importCode(legacy()));
        assertFalse(store.win(FIRST_CONTACT,NORMAL,1).isEmpty());
        assertTrue(Files.readString(dir.resolve("a")).startsWith("SLIMEWARS-3:"));
    }
    @Test void clipboardUnavailableOrSilentFailure(){
        Clipboard silent=new Clipboard(){
            public boolean hasContents(){return false;}
            public String getContents(){return null;}
            public void setContents(String text){}
        };
        assertThrows(IllegalStateException.class,()->TransferClipboard.read(silent));
        assertThrows(IllegalStateException.class,()->TransferClipboard.copy(silent,legacy()));
    }
}
