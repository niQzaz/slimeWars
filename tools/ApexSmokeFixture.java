import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.mastery.Starter;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

/** Synthetic earlier results only. The actual boss starts untouched. */
public class ApexSmokeFixture {
    public static void main(String[] args)throws Exception{
        var r=RouteRun.startApex(Long.parseLong(args[1]),Difficulty.EASY,Starter.BALANCED);
        for(int i=0;i<4;i++){
            r=RouteSmokeFixture.resolve(r,true).choose(null);
            if(r.phase()==RouteRun.Phase.EVENT)r=r.event(RouteRun.Event.KEEP);
            if(r.phase()==RouteRun.Phase.ROUTE)r=r.branch(0);
        }
        String data=r.encode();CRC32 crc=new CRC32();crc.update(data.getBytes(StandardCharsets.UTF_8));
        Files.writeString(Path.of(args[0]),data+"\n"+Long.toHexString(crc.getValue()));
    }
}
