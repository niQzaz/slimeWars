import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.ai.Difficulty;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.CRC32;

/** Visual fixtures only, never compiled into the game. */
public class EvolutionSmokeFixture {
    public static void main(String[] args)throws Exception{
        EvolutionRun first=new EvolutionRun(42,Difficulty.EASY,0,EvolutionRun.Phase.REWARD,List.of());
        String choice=first.offers().get(0).id;
        EvolutionRun second=new EvolutionRun(42,Difficulty.EASY,1,EvolutionRun.Phase.REWARD,List.of(choice));
        EvolutionRun run=switch(args[1]){
            case "reward"->first;
            case "failed"->new EvolutionRun(42,Difficulty.EASY,1,EvolutionRun.Phase.FAILED,List.of(choice));
            case "complete"->new EvolutionRun(42,Difficulty.EASY,2,EvolutionRun.Phase.COMPLETE,List.of(choice,second.offers().get(0).id));
            default->throw new IllegalArgumentException();
        };
        String data=run.encode();
        CRC32 crc=new CRC32();crc.update(data.getBytes(StandardCharsets.UTF_8));
        Files.writeString(Path.of(args[0]),data+"\n"+Long.toHexString(crc.getValue()));
    }
}
