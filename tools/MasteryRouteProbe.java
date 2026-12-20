import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.mastery.*;
import io.github.niqzaz.slimewars.ai.*;
import io.github.niqzaz.slimewars.match.*;
public class MasteryRouteProbe {
 public static void main(String[] args){
  int ok=0,total=0;
  for(Starter starter:new Starter[]{Starter.NETWORK,Starter.VANGUARD}) for(long seed:new long[]{42,123,456}) for(Difficulty difficulty:Difficulty.values()){
   RouteRun run=RouteRun.start(seed,difficulty,starter);double time=0;
   for(int stage=0;stage<5;stage++){
    run=run.begin();BattleSession victory=null;
    for(int opening=0;opening<5&&victory==null;opening++)
    for(int cadence:new int[]{8,12,6,16,4,20,5,7,9,10,13,18,24,30}) {
      BattleSession s=run.newSession();
      if(opening>0){s.setShare(opening==1||opening==3?DispatchShare.HALF:DispatchShare.THREE_QUARTERS);s.dispatchFrom(1,s.objectiveTargets().isEmpty()?5:s.objectiveTargets().get(0));
      if(opening>=3){s.setShare(DispatchShare.HALF);s.dispatchFrom(3,s.objectiveTargets().isEmpty()?7:s.objectiveTargets().get(s.objectiveTargets().size()-1));}}
      for(int i=0;i<6000&&s.getState()==MatchState.RUNNING;i++){
       if(i%cadence==0){int priority=s.objectiveTargets().stream().filter(id->s.getWorld().getBase(id).getOwner()!=io.github.niqzaz.slimewars.model.Faction.PLAYER).findFirst().orElse(s.objectiveTargets().isEmpty()?0:s.objectiveTargets().get(0));var order=LogisticsReferencePlayer.choose(s.getWorld(),priority);
       if(order!=null){s.setShare(order.share());s.dispatchFrom(order.from(),order.to());}else LogisticsReferencePlayer.invest(s,15);}
       s.update(.05);
      }
      if(s.getState()==MatchState.VICTORY){victory=s;break;}
    }
    if(victory==null){System.out.println("FAILED "+starter+" "+seed+" "+difficulty+" stage "+stage);break;}
    System.out.printf("WIN seed=%d %s stage=%d sector=%d biome=%s goal=%s elite=%s ticks=%d%n",seed,difficulty,stage+1,run.expedition().number(),run.biome(),run.objective(),run.node().elite(),victory.getTick());time+=victory.getTick()*.05;run=run.finish(victory);
    if(run.phase()==RouteRun.Phase.REWARD)run=run.choose(run.offers().get(0));
    if(run.phase()==RouteRun.Phase.EVENT)run=run.event(RouteRun.Event.ADAPT);
    if(run.phase()==RouteRun.Phase.ROUTE)run=run.branch((stage+(int)seed)%2);
   }
   total++;if(run.phase()==RouteRun.Phase.COMPLETE){ok++;System.out.printf("COMPLETE starter=%s seed=%d difficulty=%s time=%.2fs decisions=%s%n",starter,seed,difficulty,time,run.nodes());}
  }
  System.out.printf("Runs cleared: %d/%d%n",ok,total);
 }
}
