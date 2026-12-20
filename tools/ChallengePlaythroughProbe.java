import io.github.niqzaz.slimewars.challenge.*;
import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.game.ApexBattleProbe;
import java.time.LocalDate;

/** Legal deterministic reference-policy trials, not human balance evaluation. */
public class ChallengePlaythroughProbe {
    public static void main(String[] args){
        int cleared=0,total=0;
        LocalDate date=LocalDate.of(2026,12,20);
        for(int n=0;n<4;n++)for(boolean weekly:new boolean[]{false,true}){
            ChallengeSpec spec=weekly?ChallengeSpec.weekly(date.minusWeeks(n)):ChallengeSpec.daily(date.minusDays(n));
            spec=ChallengeSpec.decode(spec.code());ChallengeAttempt a=ChallengeAttempt.start(spec);
            for(int stage=0;stage<spec.stages();stage++){
                a=ChallengeAttempt.decode(a.begin().encode());
                BattleSession victory=null;
                outer:for(int opening=0;opening<5;opening++)for(int cadence:new int[]{8,12,6,16,4,20,5,7,9,10,13,18,24,30}){
                    BattleSession s=a.run().newSession();
                    if(opening>0){
                        s.setShare(opening==1||opening==3?DispatchShare.HALF:DispatchShare.THREE_QUARTERS);
                        s.dispatchFrom(1,s.objectiveTargets().isEmpty()?5:s.objectiveTargets().get(0));
                        if(opening>=3){s.setShare(DispatchShare.HALF);s.dispatchFrom(3,s.objectiveTargets().isEmpty()?7:s.objectiveTargets().get(s.objectiveTargets().size()-1));}
                    }
                    for(int i=0;i<6000&&s.getState()==MatchState.RUNNING;i++){
                        if(i%cadence==0){
                            if(s.objective().apex())ApexBattleProbe.order(s);
                            else{
                                int priority=s.objectiveTargets().stream().filter(id->s.getWorld().getBase(id).getOwner()!=Faction.PLAYER).findFirst().orElse(s.objectiveTargets().isEmpty()?0:s.objectiveTargets().get(0));
                                var order=LogisticsReferencePlayer.choose(s.getWorld(),priority);
                                if(order!=null){s.setShare(order.share());s.dispatchFrom(order.from(),order.to());}else LogisticsReferencePlayer.invest(s,15);
                            }
                        }
                        s.update(.05);
                    }
                    if(s.getState()==MatchState.VICTORY){victory=s;break outer;}
                }
                if(victory==null){System.out.println("FAILED "+spec.kind()+" "+spec.date()+" stage "+(stage+1));break;}
                a=a.finish(victory);
                System.out.printf("WIN %s %s stage=%d objective=%s battleTicks=%d totalTicks=%d%n",spec.kind(),spec.date(),stage+1,victory.objective(),victory.getTick(),a.bestTicks());
                if(!a.finished()){
                    if(a.run() instanceof EvolutionRun e)a=a.choose(e.offers().get(0));
                    else{
                        a=a.choose(((RouteRun)a.run()).offers().get(0));
                        if(((RouteRun)a.run()).phase()==RouteRun.Phase.EVENT)a=a.event(RouteRun.Event.ADAPT);
                        if(((RouteRun)a.run()).phase()==RouteRun.Phase.ROUTE)a=a.branch((stage+n)%2);
                    }
                }
                a=ChallengeAttempt.decode(a.encode());
            }
            total++;
            if(a.finished()&&a.wins()==spec.stages()){cleared++;System.out.printf("COMPLETE %s %s %s best=%.2fs%n",spec.kind(),spec.date(),spec.code(),a.bestTicks()*.05);}
        }
        System.out.printf("Challenges cleared: %d/%d%n",cleared,total);
        if(cleared!=total)System.exit(1);
    }
}
