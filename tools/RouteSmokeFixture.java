import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

/** Synthetic battle results for real UI checkpoint tests, never shipped in the APK. */
public class RouteSmokeFixture {
    static RouteRun resolve(RouteRun r,boolean won){
        r=r.begin();BattleSession s=r.newSession();
        for(Base b:s.getWorld().getBases())if(b.getOwner()==(won?Faction.ENEMY:Faction.PLAYER))
            b.capture(won?Faction.PLAYER:Faction.ENEMY,1);
        s.update(.05);return r.finish(s);
    }
    public static void main(String[] args)throws Exception{
        RouteRun r=RouteRun.start(42,Difficulty.NORMAL);
        if(args[1].equals("legacy-ready")){
            r=RouteRun.decode("1|1|42|NORMAL|B,W,R:-,C:0|READY|1|19N,12N|");
        }else if(args[1].equals("forest-ready")||args[1].equals("ice-ready")){
            BiomeRule wanted=args[1].equals("forest-ready")?BiomeRule.FOREST:BiomeRule.ICE;
            java.util.Random random=new java.util.Random(17);
            for(int attempt=0;attempt<100&&r.biome()!=wanted;attempt++)r=RouteRun.start(random.nextLong(),Difficulty.NORMAL);
            if(r.biome()!=wanted)throw new IllegalStateException("Missing biome fixture");
        }else for(int stage=0;stage<5;stage++){
            r=resolve(r,!args[1].equals("failed"));
            if(args[1].equals("failed")||args[1].equals("complete")&&r.finished())break;
            if(args[1].equals("reward")&&stage==0||args[1].equals("elite-reward")&&stage==1||args[1].equals("replacement")&&stage==2)break;
            r=r.choose(r.offers().get(0));
            if(r.phase()==RouteRun.Phase.EVENT){
                if(args[1].equals("event"))break;
                r=r.event(RouteRun.Event.ADAPT);
            }
            if(r.phase()==RouteRun.Phase.ROUTE){
                if(args[1].equals("branch")||args[1].equals("dual-branch")&&stage==1)break;
                r=r.branch(stage==0?1:0);
                if(args[1].equals("dual-ready")&&stage==1)break;
            }
        }
        String data=r.encode();CRC32 crc=new CRC32();crc.update(data.getBytes(StandardCharsets.UTF_8));
        Files.writeString(Path.of(args[0]),data+"\n"+Long.toHexString(crc.getValue()));
    }
}
