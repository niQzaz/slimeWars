package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.ai.Difficulty;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.CRC32;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static io.github.niqzaz.slimewars.campaign.CampaignController.ImportResult.*;

class ProgressTransferTest {
    static class Storage implements CampaignController.Storage {
        String snapshot; int writes; boolean fail;
        Storage(String snapshot){this.snapshot=snapshot;}
        public String read(){return snapshot;}
        public void write(String s){if(fail)throw new IllegalStateException(); snapshot=s;writes++;}
    }
    static String wrap(String payload){
        CRC32 crc=new CRC32();crc.update(payload.getBytes(StandardCharsets.UTF_8));
        return String.format(Locale.ROOT,"SLIMEWARS-1:%08x:%s",crc.getValue(),payload);
    }
    @Test void importMergesBestRecordsAndUnlocksWithoutDowngrades(){
        Storage store=new Storage("v2|first-contact:normal:500|crossroads:easy:800");
        CampaignController c=new CampaignController(store);
        String code=wrap("v2|first-contact:normal:600|crossroads:easy:700|crossroads:hard:900");
        assertEquals(IMPORTED,c.importCode(code));
        assertEquals(500,c.progress().bestTicks(CampaignLevel.FIRST_CONTACT));
        assertEquals(700,c.progress().bestTicks(CampaignLevel.CROSSROADS,Difficulty.EASY));
        assertEquals(900,c.progress().bestTicks(CampaignLevel.CROSSROADS,Difficulty.HARD));
        assertEquals(2,c.progress().completedCount());
        assertEquals(1,store.writes);
        assertEquals(UNCHANGED,c.importCode(code));
        assertEquals(1,store.writes);
        assertEquals(c.exportCode(),new CampaignController(store).exportCode());
    }
    @Test void corruptedFutureAndDiscontinuousCodesNeverWrite(){
        Storage s=new Storage("v2");CampaignController c=new CampaignController(s);
        for(String invalid:new String[]{null,"","SLIMEWARS-1:12345678:v2",wrap("v2|crossroads:normal:500"),wrap("v2|first-contact:normal:0"),"x".repeat(4097)})
            assertEquals(INVALID,c.importCode(invalid));
        assertEquals(INCOMPATIBLE,c.importCode(wrap("v5")));
        assertEquals(0,s.writes);assertEquals("v2",s.snapshot);
    }
    @Test void writeFailureLeavesCurrentProgressAndCanRetry(){
        Storage s=new Storage("v2");CampaignController c=new CampaignController(s);
        String code=wrap("v2|first-contact:normal:1234");
        s.fail=true;assertEquals(WRITE_FAILED,c.importCode(code));
        assertEquals(0,c.progress().completedCount());assertEquals("v2",s.snapshot);
        s.fail=false;assertEquals(IMPORTED,c.importCode(code));
        assertEquals(code,c.exportCode());
    }
    @Test void futureStorageIsProtectedAndLegacyTransferMigrates(){
        Storage newer=new Storage("v5|future");CampaignController c=new CampaignController(newer);
        assertNull(c.exportCode());assertEquals(UNAVAILABLE,c.importCode(wrap("v2")));assertEquals(0,newer.writes);
        Storage old=new Storage("v2");CampaignController legacy=new CampaignController(old);
        assertEquals(IMPORTED,legacy.importCode(wrap("v1|first-contact:1234")));
        assertEquals(wrap("v2|first-contact:normal:1234"),legacy.exportCode());
    }
}
