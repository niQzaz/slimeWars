package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.model.*;

/** Legal-command test player: uses public visible reinforcement/pressure information.
 * Hard role maps reward earlier pressure and defensive reinforcement instead of pure expansion. */
public final class LogisticsReferencePlayer {
    public record Order(int from,int to,DispatchShare share,double score){}
    private LogisticsReferencePlayer(){}
    public static Order choose(GameWorld world){
        return choose(world,0);
    }
    public static Order choose(GameWorld world,int priority){
        Order best=null;
        for(Base from:world.getBases())if(from.getOwner()==Faction.PLAYER&&from.getGarrison()>1)
            for(Base to:world.getBases())if(to!=from){
                double eta=from.getPosition().distanceTo(to.getPosition())/world.getDispatchSpeed(Faction.PLAYER,from.getId(),to.getId(),100);
                long hostile=units(world,from,Faction.ENEMY),friendly=units(world,from,Faction.PLAYER);
                long incoming=units(world,to,Faction.ENEMY),sent=units(world,to,Faction.PLAYER);
                boolean defend=to.getOwner()==Faction.PLAYER;
                if(defend&&to.previewHostileDamage(incoming)<=to.getGarrison()+sent)continue;
                if(!defend&&sent>0)continue;
                long need=defend?to.previewHostileDamage(incoming)-to.getGarrison()-sent+2
                    :to.rawForDamage(to.getGarrison()+incoming+(long)Math.ceil(to.getProductionRate()*(eta+2))+2);
                for(DispatchShare sh:DispatchShare.values()){
                    int units=sh.unitsFrom(from.getGarrison());
                    if(units<need||from.getGarrison()-units<from.previewHostileDamage(Math.max(0,hostile-friendly))-2)continue;
                    double score=(defend?180:to.getOwner()==Faction.NEUTRAL?85:130)+(to.getId()==priority?150:0)-eta*9-units*.65
                        +(to.getRole()==BaseRole.NURSERY?10:0)+Math.min(10,world.networkImportance(to.getId())*2);
                    if(best==null||score>best.score())best=new Order(from.getId(),to.getId(),sh,score);
                    break;
                }
            }
        return best;
    }
    /** Legal investment when no practical dispatch is available. Reserve an army
     * for expansion and avoid consuming defenders already under attack. */
    public static boolean invest(BattleSession session,int reserve){
        GameWorld world=session.getWorld();
        Base best=null;
        double score=0;
        for(Base b:world.getBases()){
            if(!b.canUpgrade(Faction.PLAYER)||b.getProductionRate()<=0)continue;
            if(b.getGarrison()-b.getLevel().next().getUpgradeCost()<reserve)continue;
            if(units(world,b,Faction.ENEMY)>0)continue;
            double gain=b.getProductionRate()*(b.getLevel().next().getProductionMultiplier()/b.getLevel().getProductionMultiplier()-1)
                /b.getLevel().next().getUpgradeCost();
            if(gain>score){score=gain;best=b;}
        }
        return best!=null&&session.upgradeBase(best.getId())==BattleSession.Action.UPGRADE_STARTED;
    }
    private static long units(GameWorld world,Base target,Faction faction){
        long count=0;
        for(Army a:world.getArmies())if(a.getOwner()==faction&&a.getTargetBaseId()==target.getId())count+=a.getSize();
        return count;
    }
}
