package io.github.niqzaz.slimewars.ai;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.match.DispatchShare;
import io.github.niqzaz.slimewars.simulation.GameSimulation;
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
        return choose(world, settings, priorityTargets, 0, 0);
    }
    static EnemyAi.Order choose(GameWorld world, EnemyAi.Settings settings, Set<Integer> priorityTargets,
                                int relay, int ticksLeft) {
        List<Board> boards=new ArrayList<>();
        List<Source> sources=new ArrayList<>();
        for(Base b:world.getBases()){
            BattleForecast f=new BattleForecast(world,b);
            Board board=new Board(b,f,f.baseline(),world.networkImportance(b.getId()),nearestPlayer(world,b));
            boards.add(board);
            if(b.getOwner()!=Faction.ENEMY)continue;
            // The share itself must leave a safe reserve, including visible hostile arrivals.
            int reserve=reserve(settings,world,b,board.network(),priorityTargets.contains(b.getId()));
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
        if (defense != null) return defense;
        if (relay != 0 && ticksLeft > 0) {
            for (Board target : boards) if (target.base().getId() == relay) {
                EnemyAi.Order response = contest(world, settings, sources, target, ticksLeft);
                if (response != null) return response;
            }
        }
        return attack != null ? attack : logistics;
    }

    private record Plan(EnemyAi.Order first, int recapture, int cost) {
        boolean improves(Plan best) {
            return best == null || recapture < best.recapture ||
                (recapture == best.recapture && cost < best.cost);
        }
    }

    // Only the first command is committed. The next decision observes the new board afresh.
    private static EnemyAi.Order contest(GameWorld w, EnemyAi.Settings settings, List<Source> sources,
                                         Board board, int deadline) {
        Base target = board.base();
        if (!board.baseline().complete() || target.getOwner() == Faction.ENEMY ||
            (target.getOwner() != Faction.PLAYER && board.baseline().owner() != Faction.PLAYER) ||
            board.forecast().captureTick(0,0,0,0,deadline) > 0) return null;
        List<Source> near = new ArrayList<>(sources);
        near.sort(java.util.Comparator.comparingDouble((Source s) -> travelTime(w,s.board.base,target))
            .thenComparingInt(s -> s.board.base.getId()));
        Plan best = null;
        for (int count = 1; count <= 2; count++) {
            int limit = count == 1 ? near.size() : Math.min(3,near.size());
            for (int i = 0; i < limit; i++) {
                Source first = near.get(i);
                Base a = first.board.base;
                double eta = travelTime(w,a,target);
                if (DefenseForecast.arrivalTick(eta) > deadline) continue;
                for (int units : first.shares) {
                    EnemyAi.Order order = new EnemyAi.Order(a.getId(),target.getId(),units,0);
                    if (count == 1) {
                        int tick = board.forecast.captureTick(units,eta,0,0,deadline);
                        Plan plan = new Plan(order,tick,units);
                        if (tick > 0 && plan.improves(best)) best = plan;
                        continue;
                    }
                    for (int j = 0; j < limit; j++) if (j != i) {
                        Source second = near.get(j);
                        Base b = second.board.base;
                        int wait = settings.decisionIntervalTicks();
                        double eta2 = wait * GameSimulation.FIXED_STEP_SECONDS
                            + travelTime(w,b,target);
                        if (DefenseForecast.arrivalTick(eta2) > deadline) continue;
                        int future = second.board.forecast.availableAt(wait);
                        if (future <= 0) continue;
                        int reserve = reserve(settings,w,b,second.board.network,false);
                        for (DispatchShare share : SHARES) {
                            int amount = share.unitsFrom(future);
                            if (amount < 2 || future-amount < reserve ||
                                !second.board.forecast.safeDelayedDeparture(wait,amount)) continue;
                            int tick = board.forecast.captureTick(units,eta,amount,eta2,deadline);
                            Plan plan = new Plan(order,tick,units+amount);
                            if (tick > 0 && plan.improves(best)) best = plan;
                        }
                    }
                }
            }
            if (best != null) return best.first;
        }
        return null;
    }

    private static int reserve(EnemyAi.Settings settings,GameWorld world,Base b,int network,boolean priority) {
        return settings.reserve()+(priority?8:0)+Math.min(4,network)
            +(world.isLivingTrailsEnabled()&&b.getRole()==BaseRole.RELAY&&settings.tactical()?2:0);
    }

    private static boolean hasOutgoing(GameWorld world,Base base){
        for(Army a:world.getArmies())if(a.getOwner()==base.getOwner()&&a.getSourceBaseId()==base.getId())return true;
        return false;
    }
    private static double travelTime(GameWorld world,Base source,Base target){
        return world.distance(source,target)/
            world.getDispatchSpeed(source.getOwner(),source.getId(),target.getId(),SendArmyCommand.DEFAULT_ARMY_SPEED);
    }
    private static double nearestPlayer(GameWorld world,Base source){
        double nearest=Double.POSITIVE_INFINITY;
        for(Base b:world.getBases())if(b.getOwner()==Faction.PLAYER)
            nearest=Math.min(nearest,world.distance(source,b));
        return nearest;
    }
    private static EnemyAi.Order better(EnemyAi.Order current,EnemyAi.Order next){
        return current==null||next.score()>current.score()?next:current;
    }
}
