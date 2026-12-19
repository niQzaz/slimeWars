package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.mastery.*;
import io.github.niqzaz.slimewars.evolution.Mutation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class MasteryStoreTest {
    @TempDir Path dir;
    @Test void persistAndRestoreUnionWithoutDuplication()throws Exception{
        Path path=dir.resolve("mastery-v1");
        var a=new MasteryStore(path);
        a.observe(a.profile().discover(List.of(Mutation.NEURAL_NETWORK)));
        var b=new MasteryStore(path);assertEquals(a.profile(),b.profile());
        String code=MasteryStore.encodeCode(new MasteryProfile().discover(List.of(Mutation.MOBILE_GEL)));
        assertEquals(MasteryStore.ImportResult.IMPORTED,b.importCode(code));
        assertEquals(2,b.profile().mutations());assertEquals(MasteryStore.ImportResult.UNCHANGED,b.importCode(code));
        assertEquals(b.profile(),new MasteryStore(path).profile());
        assertEquals(MasteryStore.ImportResult.INVALID,b.importCode(code+"x"));
        assertEquals(MasteryStore.ImportResult.INVALID,b.importCode("SLIMEWARS-1:old"));
    }
    @Test void corruptOrFutureFilesArePreserved()throws Exception{
        Path path=dir.resolve("mastery-v1");
        Files.writeString(path,"SLIME-MASTERY-2:future");
        var a=new MasteryStore(path);assertTrue(a.blocked());assertNull(a.exportCode());
        assertEquals(MasteryStore.ImportResult.UNAVAILABLE,a.importCode(MasteryStore.encodeCode(new MasteryProfile())));
        a.observe(new MasteryProfile().discover(List.of(Mutation.MOBILE_GEL)));
        assertEquals("SLIME-MASTERY-2:future",Files.readString(path));
    }
    @Test void failedWriteDoesNotLoseInMemoryDiscoveryAndRetries()throws Exception{
        Path parent=dir.resolve("parent");Files.writeString(parent,"block");
        Path path=parent.resolve("mastery-v1");var a=new MasteryStore(path);
        a.observe(new MasteryProfile().discover(List.of(Mutation.REGENERATION)));
        assertFalse(a.warning().isEmpty());assertTrue(a.profile().discovered(Mutation.REGENERATION));
        Files.delete(parent);a.observe(a.profile());assertTrue(a.warning().isEmpty());
        assertEquals(a.profile(),new MasteryStore(path).profile());
    }
    @Test void profileAndStarterAreasDoNotOverlap(){
        for(int i=0;i<4;i++)for(int j=0;j<4;j++)if(i!=j){
            var a=MenuLayout.masteryTab(i);var b=MenuLayout.masteryTab(j);assertFalse(a.contains(b.centerX(),b.centerY()));
        }
        assertFalse(MenuLayout.STARTER.contains(MenuLayout.EV_PRIMARY.centerX(),MenuLayout.EV_PRIMARY.centerY()));
        assertFalse(MenuLayout.MASTERY.contains(MenuLayout.EXPEDITIONS.centerX(),MenuLayout.EXPEDITIONS.centerY()));
    }
}
