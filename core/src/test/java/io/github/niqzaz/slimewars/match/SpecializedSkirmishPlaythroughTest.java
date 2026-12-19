package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.ai.*;
import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SpecializedSkirmishPlaythroughTest {
    private record Order(int from,int to,DispatchShare share,double score){}
    @Test void roleMapCanBeWonInBothModesAtEveryDifficulty(){
        for(boolean trails:new boolean[]{true,false})for(Difficulty d:Difficulty.values()){
            BattleSession session=LevelFactory.newSkirmish(trails,d);
            for(int step=0;step<600&&session.getState()==MatchState.RUNNING;step++){
                for(int rep=0;rep<2;rep++){
                    // Hard uses visible reinforcements and counter-pressure, not resource changes.
                    Order order;
                    if(d==Difficulty.HARD){
                        var tactical=LogisticsReferencePlayer.choose(session.getWorld());
                        order=tactical==null?null:new Order(tactical.from(),tactical.to(),tactical.share(),tactical.score());
                    }else order=choose(session.getWorld(),false);
                    if(order==null)break;
                    session.setShare(order.share());
                    var action=session.dispatchFrom(order.from(),order.to());
                    assertTrue(action==BattleSession.Action.SENT||action==BattleSession.Action.SENT_BOOSTED);
                }
                session.update(.5);
            }
            System.out.printf("Specialized skirmish %s %s: %s tick %d%n",trails?"TRAILS":"CLASSIC",d,session.getState(),session.getTick());
            assertEquals(MatchState.VICTORY,session.getState(),trails+"/"+d);
        }
    }
    private Order choose(GameWorld world,boolean pressEarly){
        Order best=null;
        for(Base from:world.getBases())if(from.getOwner()==Faction.PLAYER&&from.getGarrison()>1)
            for(Base to:world.getBases())if(to!=from&&to.getOwner()!=Faction.PLAYER){
                double eta=from.getPosition().distanceTo(to.getPosition())/100;
                if(world.getArmies().stream().anyMatch(a->a.getOwner()==Faction.PLAYER&&a.getTargetBaseId()==to.getId()))continue;
                int threatened=world.getArmies().stream().filter(a->a.getOwner()==Faction.ENEMY&&a.getTargetBaseId()==from.getId()).mapToInt(Army::getSize).sum();
                int incoming=world.getArmies().stream().filter(a->a.getOwner()==Faction.ENEMY&&a.getTargetBaseId()==to.getId()).mapToInt(Army::getSize).sum();
                long need=to.rawForDamage(to.getGarrison()+incoming+(long)Math.ceil(to.getProductionRate()*(eta+2))+(pressEarly?2:3));
                for(DispatchShare sh:DispatchShare.values()){
                    int units=sh.unitsFrom(from.getGarrison());
                    if(units<need||from.getGarrison()-units<from.previewHostileDamage(threatened)+(pressEarly?0:-2))continue;
                    double score=(to.getOwner()==Faction.NEUTRAL?(pressEarly?85:105):130)-eta*9-units*.65
                        +(to.getRole()==BaseRole.NURSERY?10:0);
                    if(best==null||score>best.score())best=new Order(from.getId(),to.getId(),sh,score);
                    break;
                }
            }
        return best;
    }
}
