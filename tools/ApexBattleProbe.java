package io.github.niqzaz.slimewars.game;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import java.util.*;

/** Reference policy uses visible state and ordinary dispatch shares only.
 * No test setters, production bonuses or injected waves. */
public class ApexBattleProbe {
    private record LinkOrder(int from,int to,DispatchShare share,double score){}
    private static LinkOrder link(GameWorld w){
        LinkOrder best=null;
        for(Base a:w.getBases())for(Base b:w.getBases()){
            if(a==b||a.getOwner()!=Faction.PLAYER||b.getOwner()!=Faction.PLAYER||
                !ApexColony.feeder(a.getId())&&!ApexColony.feeder(b.getId()))continue;
            LivingTrail existing=w.getTrail(a.getId(),b.getId());
            if(existing!=null&&existing.level()>=2)continue;
            if(w.getArmies().stream().anyMatch(army->army.getOwner()==Faction.PLAYER&&army.getSourceBaseId()==a.getId()&&army.getTargetBaseId()==b.getId()))continue;
            double eta=a.getPosition().distanceTo(b.getPosition())/w.getDispatchSpeed(Faction.PLAYER,a.getId(),b.getId(),100);
            if(existing!=null&&existing.remainingTicks(w.getTick())<(eta+1)*20)continue;
            long incoming=w.getArmies().stream().filter(army->army.getOwner()==Faction.ENEMY&&army.getTargetBaseId()==a.getId()).mapToLong(Army::getSize).sum();
            for(DispatchShare share:DispatchShare.values()){
                int n=share.unitsFrom(a.getGarrison());
                if(n<(existing==null?2:6)||a.getGarrison()-n<Math.max(5,incoming+2))continue;
                double score=(existing!=null?100:0)-eta*10-n*.5+(ApexColony.feeder(b.getId())?4:0);
                if(best==null||score>best.score())best=new LinkOrder(a.getId(),b.getId(),share,score);
                break;
            }
        }
        return best;
    }
    public static boolean order(BattleSession s){
        GameWorld w=s.getWorld();ApexColony a=w.apex();
        int priority=!w.getBase(9).isShielded()?9:w.getBase(7).getOwner()!=Faction.PLAYER?7:8;
        var order=LogisticsReferencePlayer.choose(w,priority);
        LinkOrder trail=a.kind()==ApexColony.Kind.PULSAR&&a.feeders(w)>0&&!a.conducting(w)?link(w):null;
        if(trail!=null&&(order==null||w.getBase(order.to()).getOwner()!=Faction.PLAYER)){
            s.setShare(trail.share());s.dispatchFrom(trail.from(),trail.to());return true;
        }
        if(order!=null){
            s.setShare(order.share());s.dispatchFrom(order.from(),order.to());return true;
        }
        return LogisticsReferencePlayer.invest(s,15);
    }
    public static void main(String[] args){
        int pass=0,total=0;
        for(var goal:new ExpeditionObjective[]{ExpeditionObjective.APEX_SYMBIONT,ExpeditionObjective.APEX_PULSAR})
        for(var biome:new BiomeRule[]{BiomeRule.FOREST,BiomeRule.ICE})
        for(var difficulty:Difficulty.values())
        for(var mutations:List.of(List.<Mutation>of(),List.of(Mutation.NEURAL_NETWORK,Mutation.REGENERATION),List.of(Mutation.MOBILE_GEL,Mutation.PARASITIC_PULSE))){
            total++;
            BattleSession winner=null;int used=0,attempts=0;int exposed=0,opened=0;
            outer: for(int opening=0;opening<3;opening++)for(int cadence:new int[]{8,12,16,20,6,24,4,30,10}){
                attempts++;BattleSession s=new Expedition(biome==BiomeRule.FOREST?9:21).newSession(difficulty,new EvolutionRules(mutations),5,5,false,biome,goal);
                GameWorld w=s.getWorld();
                if(opening>0){
                    s.setShare(DispatchShare.HALF);s.dispatchFrom(1,opening==1?5:7);
                    s.setShare(DispatchShare.THREE_QUARTERS);s.dispatchFrom(3,opening==1?6:8);
                }
                int count=0,opens=0,expTicks=0; boolean wasExposed=false;
                for(int i=0;i<5400&&s.getState()==MatchState.RUNNING;i++){
                    if(i%cadence==0&&order(s))count++;
                    s.update(.05);
                    boolean exp=w.apex().phase()==ApexColony.Phase.EXPOSED;
                    if(exp){expTicks++;if(!wasExposed)opens++;}
                    wasExposed=exp;
                }
                if(s.getState()==MatchState.VICTORY){winner=s;used=count;exposed=expTicks;opened=opens;break outer;}
            }
            if(winner!=null){pass++;System.out.printf("WIN %s %s %s %s ticks=%d orders=%d openings=%d exposedTicks=%d attempts=%d%n",goal,biome,difficulty,mutations,winner.getTick(),used,opened,exposed,attempts);}
            else System.out.printf("FAIL %s %s %s %s attempts=%d%n",goal,biome,difficulty,mutations,attempts);
        }
        System.out.printf("Apex wins %d/%d%n",pass,total);if(pass!=total)System.exit(1);
    }
}
