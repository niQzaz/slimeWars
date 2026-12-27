package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Open-world reference player. Only observed state + ordinary share/dispatch commands.
 * This is a feasibility probe, not a measure of human difficulty. */
final class CampaignDifficultyPlaythroughTest {
    private record Order(int from,int to,DispatchShare share,double score) {}
    @Test void allActiveMapsAreWinnableAtEveryDifficultyWithLegalCommands(){
        for(CampaignLevel level:CampaignLevel.values()){
            if(level.isTutorial()||level.isFrontChapter())continue; // FrontChapterTest exercises the new maps with legal supply.
            for(Difficulty difficulty:Difficulty.values()){
                BattleSession session=winningRoute(level,difficulty,null);
                assertNotNull(session,level.id()+"/"+difficulty);
                System.out.printf("%s %s victory at tick %d%n",level.id(),difficulty,session.getTick());
            }
        }
    }
    record Move(long tick,int from,int to,DispatchShare share) {}
    /** Search a small, fixed set of legal policies, including saving for paid levels.
     * When requested, record all accepted commands for independent replay. */
    static BattleSession winningRoute(CampaignLevel level,Difficulty difficulty,java.util.List<Move> trace){
        for(int reserve:new int[]{15,8,25,-1})
        for(int cadence:new int[]{10,8,12,6,16,4,20})
        for(boolean tactical:new boolean[]{true,false}){
            BattleSession s=level.newSession(difficulty);
            java.util.List<Move> moves=new java.util.ArrayList<>();
            for(int i=0;i<6000&&s.getState()==MatchState.RUNNING;i++){
                if(i%cadence==0){
                    for(int repeat=0;repeat<2;repeat++){
                        var order=tactical?LogisticsReferencePlayer.choose(s.getWorld()):null;
                        Order fallback=tactical?null:new CampaignDifficultyPlaythroughTest().choose(s.getWorld(),level==CampaignLevel.HEART_OF_GEL);
                        if(order!=null||fallback!=null){
                            int from=order!=null?order.from():fallback.from();
                            int to=order!=null?order.to():fallback.to();
                            DispatchShare share=order!=null?order.share():fallback.share();
                            s.setShare(share);
                            var action=s.dispatchFrom(from,to);
                            if(action==BattleSession.Action.SENT||action==BattleSession.Action.SENT_BOOSTED)
                                moves.add(new Move(s.getTick(),from,to,share));
                            else throw new AssertionError(action);
                        }else {
                            if(reserve>=0){
                                var before=s.getWorld().getBases().stream().map(b->b.isConstructing()).toList();
                                if(LogisticsReferencePlayer.invest(s,reserve)){
                                    int index=0;
                                    for(Base b:s.getWorld().getBases()){
                                        if(!before.get(index)&&b.isConstructing())moves.add(new Move(s.getTick(),b.getId(),0,null));
                                        index++;
                                    }
                                }
                            }
                            break;
                        }
                    }
                }
                s.update(.05);
            }
            if(s.getState()==MatchState.VICTORY){
                if(trace!=null)trace.addAll(moves);
                return s;
            }
        }
        return null;
    }
    private Order choose(GameWorld world,boolean cautious){
        Order best=null;
        for(Base from:world.getBases())if(from.getOwner()==Faction.PLAYER&&from.getGarrison()>1){
            for(Base to:world.getBases())if(to!=from&&to.getOwner()!=Faction.PLAYER){
                double eta=from.getPosition().distanceTo(to.getPosition())/100;
                if(world.getArmies().stream().anyMatch(a->a.getOwner()==Faction.PLAYER&&a.getTargetBaseId()==to.getId()))continue;
                int hostileAtSource=world.getArmies().stream().filter(a->a.getOwner()==Faction.ENEMY&&a.getTargetBaseId()==from.getId()).mapToInt(Army::getSize).sum();
                int incoming=world.getArmies().stream().filter(a->a.getOwner()==Faction.ENEMY&&a.getTargetBaseId()==to.getId()).mapToInt(Army::getSize).sum();
                long need=to.rawForDamage(to.getGarrison()+incoming+(int)Math.ceil(to.getProductionRate()*(eta+2))+2+(cautious?3:0));
                DispatchShare chosen=null;
                for(DispatchShare sh:DispatchShare.values()){
                    int units=sh.unitsFrom(from.getGarrison());
                    if(units>=need&&from.getGarrison()-units>=from.previewHostileDamage(hostileAtSource)-2){chosen=sh;break;}
                }
                if(chosen==null)continue;
                int units=chosen.unitsFrom(from.getGarrison());
                double score=(to.getOwner()==Faction.NEUTRAL||cautious?100:130)-eta*9-units*.65;
                if(best==null||score>best.score())best=new Order(from.getId(),to.getId(),chosen,score);
            }
        }
        return best;
    }
}
