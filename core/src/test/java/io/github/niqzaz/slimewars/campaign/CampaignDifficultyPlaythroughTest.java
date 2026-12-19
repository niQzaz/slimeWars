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
            if(level.isTutorial())continue;
            for(Difficulty difficulty:Difficulty.values()){
                // The finale on Hard rewards an expansion-first, larger safety margin.
                boolean cautious=level==CampaignLevel.HEART_OF_GEL&&difficulty==Difficulty.HARD;
                BattleSession session=level.newSession(difficulty);
                for(int halfSeconds=0;halfSeconds<480&&session.getState()==MatchState.RUNNING;halfSeconds++){
                    for(int repeat=0;repeat<2;repeat++){
                        Order order;
                        if(level.hasSpecializations()&&difficulty==Difficulty.HARD){
                            var tactical=LogisticsReferencePlayer.choose(session.getWorld());
                            order=tactical==null?null:new Order(tactical.from(),tactical.to(),tactical.share(),tactical.score());
                        }else order=choose(session.getWorld(),cautious);
                        if(order==null)break;
                        session.setShare(order.share());
                        BattleSession.Action action=session.dispatchFrom(order.from(),order.to());
                        assertTrue(action==BattleSession.Action.SENT||action==BattleSession.Action.SENT_BOOSTED);
                    }
                    session.update(.5);
                }
                assertEquals(MatchState.VICTORY,session.getState(),level.id()+"/"+difficulty);
                System.out.printf("%s %s victory at tick %d%n",level.id(),difficulty,session.getTick());
            }
        }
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
