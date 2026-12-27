import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import java.util.*;

public class RematchProbe {
    enum Plan { RUSH, CONTROL, FORECAST, EXPAND }
    public static void main(String[] args){
        System.out.println("mission,difficulty,plan,share,outcome,ticks,player,rival,finish");
        for(var level:CampaignLevel.values())for(var d:Difficulty.values())for(var plan:Plan.values())
            for(var share:List.of(DispatchShare.HALF,DispatchShare.ALL)){
                var s=Rematch.start(level,d);
                s.setShare(share);
                while(s.getTick()<2400&&s.getState()==MatchState.RUNNING){
                    order(s,plan);
                    s.update(1.5);
                }
                var r=s.rematch();
                System.out.println(level+","+d+","+plan+","+share+","+s.getState()+","+s.getTick()+","+
                    r.score(Faction.PLAYER)+","+r.score(Faction.ENEMY)+","+
                    (s.getState()==MatchState.RUNNING?"timeout":MatchState.evaluate(s.getWorld())==MatchState.RUNNING?"score":"elimination"));
            }
    }
    private static void order(BattleSession s,Plan plan){
        var w=s.getWorld();var r=s.rematch();
        Base target=w.getBase(plan==Plan.FORECAST&&r.moving()&&r.untilSwitch()<100?r.next():r.active());
        var own=w.getBases().stream().filter(b->b.getOwner()==Faction.PLAYER).toList();
        for(Base b:own){
            if(b.getGarrison()<5)continue;
            Base to=target;
            if(plan==Plan.RUSH||plan==Plan.EXPAND&&s.getTick()<200){
                to=w.getBases().stream().filter(t->t.getOwner()!=Faction.PLAYER&&w.canMarch(b,t))
                    .min(Comparator.comparingDouble(t->(plan==Plan.RUSH&&t.getOwner()==Faction.NEUTRAL?1000:0)+t.getGarrison()+w.distance(b,t)*.03)).orElse(target);
            }
            if(to==b)continue;
            if(!w.canMarch(b,to)){
                var dest=to;
                to=own.stream().filter(t->t!=b&&w.canMarch(b,t)&&w.canMarch(t,dest))
                    .min(Comparator.comparingDouble(t->w.distance(t,dest))).orElse(null);
            }
            if(to!=null)s.dispatchFrom(b.getId(),to.getId());
        }
    }
}
