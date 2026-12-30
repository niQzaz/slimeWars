package io.github.niqzaz.slimewars.ai;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.model.Army;
import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.BaseRole;
import io.github.niqzaz.slimewars.model.Faction;
import io.github.niqzaz.slimewars.model.GameWorld;
import io.github.niqzaz.slimewars.model.LivingTrail;

import java.util.Objects;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Deterministic, fully visible-state opponent. One validated order per decision interval;
 * no extra production, hidden bonuses, frame-time dependence, or random cheating.
 */
public final class EnemyAi {
    public record Settings(int initialDelayTicks, int decisionIntervalTicks, int reserve, int captureMargin, boolean tactical, boolean strategic) {
        public Settings(int initialDelayTicks, int decisionIntervalTicks, int reserve, int captureMargin, boolean tactical) {
            this(initialDelayTicks,decisionIntervalTicks,reserve,captureMargin,tactical,false);
        }
        public Settings(int initialDelayTicks, int decisionIntervalTicks, int reserve, int captureMargin) {
            this(initialDelayTicks, decisionIntervalTicks, reserve, captureMargin, false);
        }
        public Settings {
            if (initialDelayTicks < 0 || decisionIntervalTicks <= 0 || reserve < 0 || captureMargin <= 0) {
                throw new IllegalArgumentException("Invalid AI settings");
            }
        }
        public Settings withStrategy() {return new Settings(initialDelayTicks,decisionIntervalTicks,reserve,captureMargin,tactical,true);}
        // 4 seconds to orient the player, then an order opportunity every 2 seconds.
        public static Settings standard() { return new Settings(80, 40, 8, 2); }
    }

    record Order(int sourceId, int targetId, int units, double score) {}
    private record Threat(long attackers, long reinforcements, double firstArrival) {}

    private final Settings settings;
    private CampaignResponse response;

    public static EnemyAi campaign(Settings settings,Difficulty difficulty) {
        // Keep the map cadence on Hard. More frequent sorties drain exposed bases.
        var ai=new EnemyAi(difficulty==Difficulty.HARD ? settings : difficulty.tune(settings));
        if(difficulty!=Difficulty.EASY)
            ai.response=new CampaignResponse(difficulty==Difficulty.HARD?2:1,difficulty==Difficulty.HARD);
        return ai;
    }

    private final boolean coordinated;
    private Set<Integer> priorityTargets;
    private long nextDecisionTick;
    private final Map<Integer,DefenseForecast.Pressure> pressures = new HashMap<>();

    public EnemyAi(Settings settings) {
        this(settings,0);
    }

    public EnemyAi(Settings settings,int priorityTarget) {
        this(settings,priorityTarget==0?Set.of():Set.of(priorityTarget));
    }
    public EnemyAi(Settings settings,Set<Integer> priorityTargets){
        this(settings,priorityTargets,false);
    }
    public EnemyAi(Settings settings, Set<Integer> priorityTargets, boolean coordinated) {
        this.coordinated = coordinated;
        this.settings = Objects.requireNonNull(settings, "settings");
        this.priorityTargets=Set.copyOf(priorityTargets);
        nextDecisionTick = settings.initialDelayTicks();
    }

    /** Called before each fixed tick. Returns the dispatched army or null if no legal order is useful. */
    public Army update(GameWorld world, long tick) {
        return updateHold(world, tick, 0, 0);
    }

    /** Track the visible marker while keeping the same decision cooldown across switches. */
    public Army updateObjective(GameWorld world,long tick,int id,int ticksLeft){
        if(!priorityTargets.contains(id))priorityTargets=Set.of(id);
        return updateHold(world,tick,id,ticksLeft);
    }

    public Army updateHold(GameWorld world, long tick, int relay, int ticksLeft) {
        Objects.requireNonNull(world, "world");
        if (tick < nextDecisionTick) {
            return null;
        }
        nextDecisionTick = tick > Long.MAX_VALUE - settings.decisionIntervalTicks()
            ? Long.MAX_VALUE : tick + settings.decisionIntervalTicks();
        if(response!=null) {
            Order reply=response.choose(world,tick);
            if(reply!=null)return new SendArmyCommand(Faction.ENEMY,reply.sourceId(),reply.targetId(),reply.units()).execute(world);
        }
        if(settings.strategic()) {
            Order order=StrategicAi.choose(world,settings,priorityTargets,coordinated ? relay : 0,ticksLeft);
            if(order==null){invest(world);return null;}
            return new SendArmyCommand(Faction.ENEMY,order.sourceId(),order.targetId(),order.units()).execute(world);
        }
        pressures.clear();
        if (settings.tactical()) {
            for (Base base : world.getBases())
                if (base.getOwner()==Faction.ENEMY)
                    pressures.put(base.getId(), DefenseForecast.evaluate(world,base,settings.captureMargin()));
        }
        Order order = defend(world);
        if (order == null) {
            order = attack(world);
        }
        if (order == null) {
            order = consolidate(world);
        }
        if(order==null){invest(world);return null;}
        return new SendArmyCommand(Faction.ENEMY, order.sourceId(),
            order.targetId(), order.units()).execute(world);
    }

    /** Only invest when no useful dispatch exists, never at a threatened base.
     * Leave a normal defense reserve and choose the best marginal production.
     * The same price and validation as the player; at most one action per decision. */
    private void invest(GameWorld world) {
        Base best = null;
        double score = 0;
        for (Base base : world.getBases()) {
            if (!base.canUpgrade(Faction.ENEMY) || base.getProductionRate() <= 0
                || base.isShielded() || priorityTargets.contains(base.getId())) continue;
            int cost = base.getLevel().next().getUpgradeCost();
            if ((long)base.getGarrison()-cost < Math.max(10,settings.reserve()+settings.captureMargin())) continue;
            if (threatTo(world,base).attackers()>0) continue;
            double gain = base.getProductionRate()*(base.getLevel().next().getProductionMultiplier()
                /base.getLevel().getProductionMultiplier()-1)/cost;
            if (gain>score) {best=base;score=gain;}
        }
        if (best!=null) best.upgrade(Faction.ENEMY);
    }

    private Order defend(GameWorld world) {
        Order best = null;
        for (Base target : world.getBases()) {
            if (target.getOwner() != Faction.ENEMY) continue;
            if (settings.tactical()) {
                DefenseForecast.Pressure pressure=pressures.get(target.getId());
                long need=pressure.reserve()-target.getGarrison();
                if (need<=0 || pressure.firstDeficitTick()==Long.MAX_VALUE) continue;
                for (Base source : world.getBases()) {
                    if (source.getOwner()!=Faction.ENEMY || !world.canMarch(source,target)) continue;
                    int units=(int)Math.min(available(world,source),need);
                    if(units<=0) continue;
                    double eta=travelTime(world,source,target);
                    int timely=DefenseForecast.unitsBefore(units,eta,pressure.firstDeficitTick());
                    if(timely==0) continue;
                    // Actual waves reaching the danger window outrank bulk
                    // reinforcements whose tail would arrive too late.
                    double score=timely*4.0+units*.5-eta+Math.min(12,world.networkImportance(target.getId())*2);
                    best=better(best,new Order(source.getId(),target.getId(),units,score));
                }
                continue;
            }
            Threat threat = threatTo(world, target);
            if (threat.attackers() == 0) continue;
            double defenders = target.getGarrison() + threat.reinforcements()
                + Math.floor(target.getProductionProgress() + target.getProductionRate() * threat.firstArrival());
            double need = target.previewHostileDamage(threat.attackers()) + (double) settings.captureMargin() - defenders;
            if (need <= 0) continue;
            for (Base source : world.getBases()) {
                if (source.getOwner() != Faction.ENEMY || !world.canMarch(source,target)) continue;
                int available = available(world, source);
                double eta = travelTime(world, source, target);
                if (available == 0 || eta >= threat.firstArrival()) continue;
                int units = (int) Math.min(available, Math.ceil(need));
                // Prefer covering a larger deficit and getting there sooner.
                best = better(best, new Order(source.getId(), target.getId(), units, units * 4.0 - eta + Math.min(12, world.networkImportance(target.getId()) * 2)));
            }
        }
        return best;
    }

    private Order attack(GameWorld world) {
        Order best = null;
        for (Base source : world.getBases()) {
            if (source.getOwner() != Faction.ENEMY) continue;
            int available = available(world, source);
            if (available < settings.captureMargin()) continue;
            for (Base target : world.getBases()) {
                if (target.getOwner() == Faction.ENEMY || !world.canMarch(source,target)) continue;
                boolean incoming = hasEnemyArmyHeadingTo(world, target);
                if (incoming && !settings.tactical()) continue;
                double eta = travelTime(world, source, target);
                // Estimate production during travel and visible friendly reinforcements.
                // Iterate a conservative estimate until the number of waves fits its own arrival horizon.
                double required = target.rawForDamage((long)settings.captureMargin()+target.getGarrison());
                // Tactical mode can support an existing order when visible defenders
                // have grown or received reinforcements. Credit only waves arriving
                // by the new order's horizon; never count a distant army as already there.
                if (incoming) required = Math.max(1, required - incomingWithin(world,target,eta));
                boolean needed = true;
                for (int attempt = 0; attempt <= Army.MAX_WAVES && required <= available; attempt++) {
                    double tailEta = eta + (Army.waveCountFor((int)required) - 1) * Army.WAVE_INTERVAL_SECONDS;
                    double defenders = target.getGarrison();
                    if (target.getOwner() != Faction.NEUTRAL) {
                        defenders += Math.ceil(target.getProductionProgress() + target.getProductionRate() * tailEta);
                    }
                    for (Army army : world.getArmies()) {
                        if (army.getTargetBaseId() == target.getId() && army.getOwner() == target.getOwner()) {
                            defenders += army.getUnitsArrivingWithin(tailEta);
                        }
                    }
                    double next = target.rawForDamage((long)Math.min(Long.MAX_VALUE,Math.ceil(defenders)+settings.captureMargin()))
                        - (incoming ? incomingWithin(world,target,tailEta) : 0);
                    if (next <= 0) { needed = false; break; }
                    if (next <= required) break;
                    required = next;
                }
                if (!needed || !Double.isFinite(required) || required > available) continue;
                int units = (int) required;
                // Cheap nearby neutral territory is attractive, but a feasible attack on a
                // player base also removes production. Stable ties use ascending base IDs.
                double strategicValue = target.getOwner() == Faction.PLAYER ? 125 : 95;
                double score = strategicValue - units * 1.6 - eta * 7.0;
                // Taking a logistics hub severs its active connections. Cap the
                // preference so opportunistic captures remain viable.
                score += Math.min(15, world.networkImportance(target.getId()) * 2.5);
                score += roleValue(world,target);
                if (settings.tactical()) {
                    // High-output colonies and affordable focused attacks are valuable.
                    score += 12 * target.getProductionRate() + (incoming ? 18 : 0);
                }
                best = better(best, new Order(source.getId(), target.getId(), units, score));
            }
        }
        return best;
    }

    private Order consolidate(GameWorld world) {
        Order best = null;
        // Transfer spare units toward a friendly frontline base only when no attack is affordable.
        for (Base source : world.getBases()) {
            if (source.getOwner() != Faction.ENEMY) continue;
            int available = available(world, source);
            if (available < Math.max(4, settings.reserve())) continue;
            double sourceFront = nearestPlayerBase(world, source);
            for (Base target : world.getBases()) {
                if (!world.canMarch(source,target) || target.getOwner() != Faction.ENEMY || hasEnemyArmyHeadingTo(world, target)) continue;
                double targetFront = nearestPlayerBase(world, target);
                if (!Double.isFinite(sourceFront) || sourceFront - targetFront < 100) continue;
                int units = available / 2;
                if (world.isLivingTrailsEnabled() && units < LivingTrail.MIN_PROGRESS_UNITS) continue;
                double eta = travelTime(world, source, target);
                double score = (sourceFront - targetFront) * 0.1 - eta + units
                    + (world.isLivingTrailsEnabled() && target.getRole()==BaseRole.RELAY?5:0);
                LivingTrail trail = world.getTrail(source.getId(), target.getId());
                if (trail != null) {
                    double tailTicks = (eta + (Army.waveCountFor(units) - 1) * Army.WAVE_INTERVAL_SECONDS) * 20;
                    // Reward completing a useful reinforcement before this
                    // generation expires; never invent a movement advantage.
                    if (tailTicks < trail.remainingTicks(world.getTick()))
                        score += 4 + trail.level() * 2;
                }
                best = better(best, new Order(source.getId(), target.getId(), units, score));
            }
        }
        return best;
    }

    private int available(GameWorld world, Base base) {
        long reserve;
        if (settings.tactical()) {
            reserve=Math.max(Math.max(settings.reserve(),settings.captureMargin()),pressures.get(base.getId()).reserve());
            reserve+=Math.min(4,world.networkImportance(base.getId()));
            if(world.isLivingTrailsEnabled()&&base.getRole()==BaseRole.RELAY)reserve+=2;
        } else {
            Threat threat = threatTo(world,base);
            reserve=Math.max(settings.reserve(),
                Math.max(0,base.previewHostileDamage(threat.attackers())-threat.reinforcements())+(long)settings.captureMargin());
        }
        return (int) Math.max(0, base.getGarrison() - reserve);
    }

    private static int roleValue(GameWorld world,Base target) {
        return switch(target.getRole()){
            case STANDARD,FORTRESS -> 0;
            case NURSERY -> 8;
            case RELAY -> world.isLivingTrailsEnabled()?7:0;
        };
    }

    private static Threat threatTo(GameWorld world, Base target) {
        long attackers = 0, reinforcements = 0;
        double first = Double.POSITIVE_INFINITY;
        for (Army army : world.getArmies()) {
            if (army.getTargetBaseId() == target.getId() && army.getOwner() == Faction.PLAYER) {
                attackers += army.getSize();
                first = Math.min(first, arrivalTime(army));
            }
        }
        for (Army army : world.getArmies()) {
            if (army.getTargetBaseId() == target.getId() && army.getOwner() == Faction.ENEMY) {
                reinforcements += army.getUnitsArrivingWithin(first);
            }
        }
        return new Threat(attackers, reinforcements, first);
    }

    private static long incomingWithin(GameWorld world, Base target, double seconds) {
        long count = 0;
        for (Army army : world.getArmies()) {
            if (army.getOwner()==Faction.ENEMY && army.getTargetBaseId()==target.getId())
                count += army.getUnitsArrivingWithin(seconds);
        }
        return count;
    }

    private static boolean hasEnemyArmyHeadingTo(GameWorld world, Base target) {
        for (Army army : world.getArmies()) {
            if (army.getOwner() == Faction.ENEMY && army.getTargetBaseId() == target.getId()) return true;
        }
        return false;
    }

    private static double nearestPlayerBase(GameWorld world, Base source) {
        double nearest = Double.POSITIVE_INFINITY;
        for (Base base : world.getBases()) {
            if (base.getOwner() == Faction.PLAYER) {
                nearest = Math.min(nearest, world.distance(source,base));
            }
        }
        return nearest;
    }

    private static double travelTime(GameWorld world, Base source, Base target) {
        return world.distance(source,target)
            / world.getDispatchSpeed(source.getOwner(), source.getId(), target.getId(), SendArmyCommand.DEFAULT_ARMY_SPEED);
    }

    private static double arrivalTime(Army army) {
        return army.getSecondsUntilNextArrival();
    }

    private static Order better(Order current, Order candidate) {
        return current == null || candidate.score() > current.score() ? candidate : current;
    }
}
