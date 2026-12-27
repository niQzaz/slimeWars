package io.github.niqzaz.slimewars.campaign;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import java.util.List;

/** Deterministic reference player for the new chapter. Uses only visible state and legal orders. */
final class FrontChapterReference {
    record Order(int from,int to,DispatchShare share,double score) {}
    static BattleSession win(CampaignLevel level,Difficulty difficulty) {
        for(int reserve:new int[]{10,4,18})
            for(int cadence:new int[]{10,20,6})
                for(boolean economy:new boolean[]{true,false}){
                    BattleSession s=level.newSession(difficulty);
                    for(int tick=0;tick<4800&&s.getState()==MatchState.RUNNING;tick++){
                        if(tick%cadence==0){
                            Order order=choose(s.getWorld(),reserve);
                            if(order!=null){
                                s.setShare(order.share());
                                var result=s.dispatchFrom(order.from(),order.to());
                                if(result!=BattleSession.Action.SENT&&result!=BattleSession.Action.SENT_BOOSTED)
                                    throw new AssertionError(result);
                            } else if(economy) {
                                for(Base b:s.getWorld().getBases())
                                    if(b.getOwner()==Faction.PLAYER&&b.getRole()==BaseRole.NURSERY&&b.getGarrison()>45
                                       &&s.upgradeBase(b.getId())==BattleSession.Action.UPGRADE_STARTED) break;
                            }
                        }
                        s.update(.05);
                    }
                    if(s.getState()==MatchState.VICTORY)return s;
                }
        return null;
    }
    private static int incoming(GameWorld w,Base b,Faction side){
        return w.getArmies().stream().filter(a->a.getOwner()==side&&a.getTargetBaseId()==b.getId()).mapToInt(Army::getSize).sum();
    }
    private static Order choose(GameWorld w,int reserve) {
        Order best=null;
        for(Base from:w.getBases())if(from.getOwner()==Faction.PLAYER){
            for(Base to:w.getBases())if(w.canMarch(from,to)){
                double eta=w.distance(from,to)/w.getDispatchSpeed(Faction.PLAYER,from.getId(),to.getId(),100);
                int hostile=incoming(w,to,Faction.ENEMY), friendly=incoming(w,to,Faction.PLAYER);
                int sourceThreat=incoming(w,from,Faction.ENEMY);
                long available=from.getGarrison()-Math.max(reserve,from.previewHostileDamage(sourceThreat)+2);
                for(DispatchShare share:DispatchShare.values()){
                    int units=share.unitsFrom(from.getGarrison());
                    if(units<2||units>available)continue;
                    double score;
                    if(to.getOwner()!=Faction.PLAYER){
                        if(friendly>0)continue;
                        long need=to.rawForDamage(to.getGarrison()+hostile+(int)Math.ceil(to.getProductionRate()*(eta+2))+3);
                        if(units<need)continue;
                        score=130-eta*9-units*.5+(to.getRole()==BaseRole.NURSERY?10:0);
                    } else {
                        if(hostile>to.getGarrison()+friendly&&units+friendly+to.getGarrison()>hostile){
                            score=185-eta*7-units*.4;
                        } else {
                            // Supply the facing post or a captured bridgehead, never skip a gate.
                            boolean frontline=w.getBases().stream().anyMatch(b->b.getOwner()!=Faction.PLAYER&&w.canMarch(to,b));
                            boolean fromFront=w.getBases().stream().anyMatch(b->b.getOwner()!=Faction.PLAYER&&w.canMarch(from,b));
                            if(!frontline||fromFront||friendly>10||units<8||to.getGarrison()>=from.getGarrison()+units)continue;
                            score=25+units*.6-eta*3;
                        }
                    }
                    if(best==null||score>best.score())best=new Order(from.getId(),to.getId(),share,score);
                    if(to.getOwner()!=Faction.PLAYER)break;
                }
            }
        }
        return best;
    }
    public static void main(String[] args) {
        for(CampaignLevel level:CampaignLevel.values()) if(level.isFrontChapter())
            for(Difficulty d:Difficulty.values()){
                var s=win(level,d);
                System.out.println(level+" "+d+" "+(s==null?"FAIL":s.getTick()));
            }
    }
}
