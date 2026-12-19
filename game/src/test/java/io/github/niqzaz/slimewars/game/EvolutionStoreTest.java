package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.ai.Difficulty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class EvolutionStoreTest {
    @TempDir Path dir;
    @Test void atomicCheckpointRecovery() throws Exception {
        Path file=dir.resolve("run");
        EvolutionStore store=new EvolutionStore(file);
        EvolutionRun run=EvolutionRun.start(123,Difficulty.NORMAL);
        assertTrue(store.save(run));
        assertEquals(run,new EvolutionStore(file).run());
        run=run.begin();assertTrue(store.save(run));
        assertEquals(run,new EvolutionStore(file).run());
        Files.writeString(dir.resolve("evolution-abandoned.tmp"),"partial");
        assertEquals(run,new EvolutionStore(file).run());
    }
    @Test void corruptOrFutureNotOverwritten() throws Exception {
        Path file=dir.resolve("run");
        Files.writeString(file,"invalid");
        EvolutionStore store=new EvolutionStore(file);
        assertTrue(store.blocked());assertFalse(store.save(EvolutionRun.start(1,Difficulty.EASY)));
        assertEquals("invalid",Files.readString(file));
    }
    @Test void allMutationLabelsRussian(){
        for(Mutation m:Mutation.values()){
            assertNotEquals(MutationPresentation.name(m,UiText.EN),MutationPresentation.name(m,UiText.RU));
            assertNotEquals(MutationPresentation.plus(m,UiText.EN),MutationPresentation.plus(m,UiText.RU));
            assertNotEquals(MutationPresentation.minus(m,UiText.EN),MutationPresentation.minus(m,UiText.RU));
        }
    }
}
