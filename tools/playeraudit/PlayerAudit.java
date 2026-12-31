import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.*;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.challenge.ChallengeSpec;
import io.github.niqzaz.slimewars.evolution.EvolutionRun;
import java.time.LocalDate;
import java.util.*;
public class PlayerAudit {
    // Only visible units, legal dispatches, no planning from future events.
    static int order(BattleSession s,String plan) {
        var w=s.getWorld();
        int focus=0;
        if(plan.equals("FOCUS") && s.rematch()!=null) focus=s.rematch().active();
        if(plan.equals("FOCUS") && s.expedition()!=null && !s.objectiveTargets().isEmpty())focus=s.objectiveTargets().get(0);
        var own=w.getBases().stream().filter(b->b.getOwner()==Faction.PLAYER && b.getGarrison()>=5)
                .sorted(Comparator.comparingInt(Base::getGarrison).reversed()).toList();
        for(var b:own){
            Base dest=focus>0?w.getBase(focus):null;
            if(dest==b)continue;
            if(dest==null){
                var pref=plan.equals("EXPAND")?Faction.NEUTRAL:Faction.ENEMY;
                dest=w.getBases().stream().filter(c->c.getOwner()!=Faction.PLAYER&&w.canMarch(b,c))
                   .min(Comparator.comparingDouble(c->(c.getOwner()==pref?0:1000)+c.getGarrison()+.03*w.distance(b,c))).orElse(null);
            }
            if(dest==null||!w.canMarch(b,dest)){
                var target=dest;
                dest=w.getBases().stream().filter(c->c.getOwner()==Faction.PLAYER&&w.canMarch(b,c)&&w.border().opposite(c.getId())!=0)
                    .min(Comparator.comparingDouble(c->target==null?w.distance(b,c):Math.abs(c.getPosition().y()-target.getPosition().y()))).orElse(null);
            }
            if(dest==null)continue;
            var act=s.dispatchFrom(b.getId(),dest.getId());
            if(act==BattleSession.Action.SENT_BOOSTED)return 2;
            if(act==BattleSession.Action.SENT)return 1;
            throw new AssertionError(act);
        }
        return 0;
    }
    static void test(BattleSession s,String mode,String map,Difficulty d,int step,int seed,String plan,boolean swap){
        var rng=new Random(seed);
        if(swap)for(Base b:s.getWorld().getBases())if(b.getOwner()!=Faction.NEUTRAL)
            b.capture(b.getOwner()==Faction.PLAYER?Faction.ENEMY:Faction.PLAYER,b.getGarrison());
        s.setShare(DispatchShare.valueOf(System.getProperty("share","THREE_QUARTERS")));
        s.update(2);
        int count=0,boosts=0,post=0;
        while(s.getTick()<2400 && s.getState()==MatchState.RUNNING){
            boolean late=s.getTick()>=160;
            String cmd=plan.equals("SWITCH")?(late?"FOCUS":"RUSH"):plan;
            int a=cmd.equals("BANK")&&!late?0:order(s,cmd);
            if(a>0){count++;if(late)post++;}
            if(a==2)boosts++;
            s.update(Math.min(2400-s.getTick(),step+rng.nextInt(13)-6)/20.0);
        }
        System.out.println(String.join(",",mode,map,d.name(),""+step,""+seed,plan,""+swap,s.getState().name(),""+s.getTick(),""+count,""+boosts,""+post,s.rematch()==null?"-":s.rematch().moving()?"moving":"fixed",s.objective().name()));
    }
    public static void main(String[] args){
        System.out.println("mode,map,difficulty,step,seed,plan,swap,state,ticks,orders,boosts,late,route,objective");
        for(int day=1;day<=31;day++){
            var spec=ChallengeSpec.daily(LocalDate.of(2026,12,day));
            for(String plan:List.of("RUSH","FOCUS")){
                var s=((EvolutionRun)spec.start()).begin().newSession();
                test(s,"DAY"+day,""+s.expedition().number(),Difficulty.NORMAL,30,42,plan,false);
            }
        }
        for(int i=1;i<=24;i++)for(String plan:List.of("RUSH","FOCUS"))
            for(int seed=0;seed<4;seed++)test(new Expedition(i).newSession(Difficulty.NORMAL),"SECTOR",""+i,Difficulty.NORMAL,30,seed,plan,false);
        for(var l:CampaignLevel.values())for(int step:new int[]{30,60})for(int seed=20;seed<26;seed++){
            for(String plan:List.of("RUSH","EXPAND","BANK"))
                test(l.newSession(Difficulty.NORMAL),"CAMPAIGN",l.name(),Difficulty.NORMAL,step,seed,plan,false);
            for(boolean swap:new boolean[]{false,true})for(String plan:List.of("RUSH","SWITCH","FOCUS"))
                test(Rematch.start(l,Difficulty.NORMAL),"REMATCH",l.name(),Difficulty.NORMAL,step,seed,plan,swap);
        }
    }
}
