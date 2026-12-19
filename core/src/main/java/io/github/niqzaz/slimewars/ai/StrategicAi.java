package io.github.niqzaz.slimewars.ai;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.match.DispatchShare;
import io.github.niqzaz.slimewars.model.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Plans one visible action per decision interval. No manual troop sizing or future-state access. */
final class StrategicAi {
    private static final DispatchShare[] SHARES=DispatchShare.values();
    private record Board(Base base,BattleForecast forecast,BattleForecast.Result baseline,int network,double front) {}
    private record Source(Board board,List<Integer> shares) {}
    private StrategicAi(){}

    static EnemyAi.Order choose(GameWorld world,EnemyAi.Settings settings){
        return choose(world,settings,0);
    }
    static EnemyAi.Order choose(GameWorld world,EnemyAi.Settings settings,int priorityTarget){
        return choose(world,settings,priorityTarget==0?Set.of():Set.of(priorityTarget));
    }
    static EnemyAi.Order choose(GameWorld world,EnemyAi.Settings settings,Set<Integer> priorityTargets){
        List<Board> boards=new ArrayList<>();
        List<Source> sources=new ArrayList<>();
        for(Base b:world.getBases()){
            BattleForecast f=new BattleForecast(world,b);
            Board board=new Board(b,f,f.baseline(),world.networkImportance(b.getId()),nearestPlayer(world,b));
            boards.add(board);
            if(b.getOwner()!=Faction.ENEMY)continue;
            // The share itself must leave a safe reserve, including visible hostile arrivals.
            int reserve=settings.reserve()+(priorityTargets.contains(b.getId())?8:0)+Math.min(4,board.network())+(world.isLivingTrailsEnabled()&&b.getRole()==BaseRole.RELAY&&settings.tactical()?2:0);
            List<Integer> shares=new ArrayList<>(4);
            int previous=0;
            for(DispatchShare share:SHARES){
                int units=share.unitsFrom(b.getGarrison());
                if(units==previous||units<2||b.getGarrison()-units<reserve)continue;
                previous=units;
                if(f.afterDeparture(units).holds(Faction.ENEMY))shares.add(units);
            }
            if(!shares.isEmpty())sources.add(new Source(board,shares));
        }
        EnemyAi.Order defense=null,attack=null,logistics=null;
        for(Source source:sources){
            Base from=source.board().base();
            for(Board board:boards){
                Base to=board.base();
                if(from==to||!board.baseline().complete())continue;
                double eta=travelTime(world,from,to);
                if(to.getOwner()==Faction.ENEMY){
                    if(!board.baseline().holds(Faction.ENEMY)){
                        // Never feed a doomed defense. Save every hostile prefix, including a same-tick capture.
                        for(int units:source.shares()){
                            var result=board.forecast().withReinforcement(units,eta);
                            if(!result.holds(Faction.ENEMY))continue;
                            double score=180+(priorityTargets.contains(to.getId())?120:0)+board.network()*5.0+Math.min(18,to.getProductionRate()*5)
                                -units*.65-eta*6;
                            defense=better(defense,new EnemyAi.Order(from.getId(),to.getId(),units,score));
                            break;
                        }
                    }else if(!board.forecast().hasArrivals()&&source.board().front()-board.front()>=100){
                        int units=source.shares().get(source.shares().size()-1);
                        // Reserve half the colony for future decisions; six units are needed to upgrade.
                        if(units>from.getGarrison()/2&&source.shares().size()>1)units=source.shares().get(source.shares().size()-2);
                        if(units<LivingTrail.MIN_PROGRESS_UNITS)continue;
                        double score=(source.board().front()-board.front())*.1+units*.35-eta*7;
                        if(world.isLivingTrailsEnabled()){
                            LivingTrail trail=world.getTrail(from.getId(),to.getId());
                            if(trail!=null&&DefenseForecast.arrivalTick(eta+(Army.waveCountFor(units)-1)*Army.WAVE_INTERVAL_SECONDS)<trail.remainingTicks(world.getTick()))
                                score+=6+trail.level()*3;
                            if(to.getRole()==BaseRole.RELAY)score+=5;
                        }
                        if(score>0)logistics=better(logistics,new EnemyAi.Order(from.getId(),to.getId(),units,score));
                    }
                    continue;
                }
                // Existing orders already win; never send an unnecessary second army.
                if(board.baseline().owner()==Faction.ENEMY&&board.baseline().garrison()>=settings.captureMargin())continue;
                for(int units:source.shares()){
                    BattleForecast.Result result=board.forecast().withReinforcement(units,eta);
                    if(!result.complete()||result.owner()!=Faction.ENEMY||result.garrison()<settings.captureMargin())continue;
                    double score=(to.getOwner()==Faction.PLAYER?125:95)+(priorityTargets.contains(to.getId())?120:0)-units*1.6-eta*7;
                    if(to.getRole()==BaseRole.NURSERY)score+=8;
                    if(world.isLivingTrailsEnabled()&&to.getRole()==BaseRole.RELAY)score+=7+world.biome().relayProductionPercent*.4;
                    if(settings.tactical()){
                        // An exposed launch point or active junction is an opportunity for a counterattack.
                        score+=Math.min(24,board.network()*4)+Math.min(18,to.getProductionRate()*8);
                        if(to.getOwner()==Faction.PLAYER&&hasOutgoing(world,to))score+=10;
                    }
                    attack=better(attack,new EnemyAi.Order(from.getId(),to.getId(),units,score));
                    break; // smallest successful legal share on this route
                }
            }
        }
        return defense!=null?defense:attack!=null?attack:logistics;
    }

    private static boolean hasOutgoing(GameWorld world,Base base){
        for(Army a:world.getArmies())if(a.getOwner()==base.getOwner()&&a.getSourceBaseId()==base.getId())return true;
        return false;
    }
    private static double travelTime(GameWorld world,Base source,Base target){
        return source.getPosition().distanceTo(target.getPosition())/
            world.getDispatchSpeed(source.getOwner(),source.getId(),target.getId(),SendArmyCommand.DEFAULT_ARMY_SPEED);
    }
    private static double nearestPlayer(GameWorld world,Base source){
        double nearest=Double.POSITIVE_INFINITY;
        for(Base b:world.getBases())if(b.getOwner()==Faction.PLAYER)
            nearest=Math.min(nearest,source.getPosition().distanceTo(b.getPosition()));
        return nearest;
    }
    private static EnemyAi.Order better(EnemyAi.Order current,EnemyAi.Order next){
        return current==null||next.score()>current.score()?next:current;
    }
}
