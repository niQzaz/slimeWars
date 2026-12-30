import io.github.niqzaz.slimewars.ai.*;
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import java.util.*;

/** Fixed, reproducible single-order policies with paired timing jitter. */
public final class TacticalProbe {
    enum Plan { RUSH, EXPAND, NETWORK, INVEST }
    public static void main(String[] args) {
        System.out.println("map,difficulty,plan,step,seed,state,ticks,stars,orders,upgrades,neutral,boosts");
        int samples=args.length==0?2:Integer.parseInt(args[0]);
        for(var level:CampaignLevel.values())
            for(var d:Difficulty.values())
                for(var plan:Plan.values())
                    for(int step:new int[]{20,30})
                        for(int seed=-1;seed<samples;seed++) run(level,d,plan,step,seed);
    }
    static void run(CampaignLevel level,Difficulty d,Plan plan,int step,int seed) {
        var s=level.newSession(d);
        var w=s.getWorld();
        var rng=new Random(seed);
        if(seed>=0)s.update(2);
        s.setShare(DispatchShare.THREE_QUARTERS);
        int orders=0,upgrades=0,neutral=0,boosts=0;
        while(s.getTick()<2400 && s.getState()==MatchState.RUNNING){
            var own=w.getBases().stream().filter(b->b.getOwner()==Faction.PLAYER && b.getGarrison()>=5)
                .sorted(Comparator.comparingInt(Base::getGarrison).reversed()).toList();
            for(var b:own){
                if(plan==Plan.INVEST && orders==0 && b.getGarrison()>=30 &&
                    s.upgradeBase(b.getId())==BattleSession.Action.UPGRADE_STARTED){
                    upgrades++;orders++;break;
                }
                var pref=(plan==Plan.EXPAND&&orders==0 || plan==Plan.NETWORK&&orders<3)
                    ?Faction.NEUTRAL:Faction.ENEMY;
                var dest=w.getBases().stream().filter(c->c.getOwner()!=Faction.PLAYER&&w.canMarch(b,c))
                    .min(Comparator.comparingDouble(c->(c.getOwner()==pref?0:1000)+c.getGarrison()+.03*w.distance(b,c))).orElse(null);
                if(dest==null)dest=w.getBases().stream().filter(c->c.getOwner()==Faction.PLAYER&&w.canMarch(b,c)&&w.border().opposite(c.getId())!=0)
                    .min(Comparator.comparingDouble(c->w.distance(b,c))).orElse(null);
                if(dest!=null){
                    var action=s.dispatchFrom(b.getId(),dest.getId());
                    if(action==BattleSession.Action.SENT_BOOSTED)boosts++;
                    if(dest.getOwner()==Faction.NEUTRAL)neutral++;
                    orders++;break;
                }
            }
            s.update(Math.min(2400-s.getTick(),step+(seed<0?0:rng.nextInt(13)-6))/20.0);
        }
        int stars=s.getState()==MatchState.VICTORY?level.stars(s.getTick()):0;
        System.out.println(level+","+d+","+plan+","+step+","+seed+","+s.getState()+","+s.getTick()+","+stars+","+orders+","+upgrades+","+neutral+","+boosts);
    }
}
