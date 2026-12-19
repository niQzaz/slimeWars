import io.github.niqzaz.slimewars.mastery.*;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.ExpeditionProgress;
import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;
import java.util.List;

/** Synthetic UI-state fixture, not gameplay balance evidence. */
public class MasterySmokeFixture {
    public static void main(String[] args)throws Exception{
        var old=new ExpeditionProgress().win(new Expedition(1),Difficulty.NORMAL,1200,7)
            .win(new Expedition(2),Difficulty.NORMAL,900,3);
        MasteryProfile p=new MasteryProfile().migrate(old);
        var e=new Expedition(2);var w=e.newWorld();BattleSession s=new BattleSession(w,null,e);
        w.getBase(e.targetId()).capture(Faction.PLAYER,25);s.update(21);
        if(s.getState()!=MatchState.VICTORY)throw new IllegalStateException("Relay fixture failed");
        p=p.observe(s).discover(List.of(Mutation.NEURAL_NETWORK,Mutation.MOBILE_GEL,Mutation.REGENERATION,Mutation.PARASITIC_PULSE));
        RouteRun r=RouteRun.start(42,Difficulty.NORMAL);
        for(int stage=0;stage<5;stage++){
            r=r.begin();BattleSession battle=r.newSession();
            for(Base b:battle.getWorld().getBases())if(b.getOwner()==Faction.ENEMY)b.capture(Faction.PLAYER,1);
            battle.update(.05);r=r.finish(battle);p=p.checkpoint(r,620-stage*10);
            if(r.finished())break;
            r=r.choose(r.offers().get(0));
            if(r.phase()==RouteRun.Phase.EVENT)r=r.event(RouteRun.Event.ADAPT);
            if(r.phase()==RouteRun.Phase.ROUTE)r=r.branch(0);
        }
        String data=p.encode();CRC32 crc=new CRC32();crc.update(data.getBytes(StandardCharsets.UTF_8));
        Files.writeString(Path.of(args[0]),"SLIME-MASTERY-1:"+Long.toHexString(crc.getValue())+":"+data);
    }
}
