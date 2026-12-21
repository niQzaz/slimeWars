package io.github.niqzaz.slimewars.model;

import java.util.Collection;
import io.github.niqzaz.slimewars.evolution.EvolutionRules;
import java.util.Collections;
import java.util.List;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;

/** Owns one match's state, clock, independent army ID sequence and earned routes. */
public final class GameWorld {
    private final NavigableMap<Integer, Base> bases = new TreeMap<>();
    private final NavigableMap<Long, Army> armies = new TreeMap<>();
    private final NavigableMap<Long, LivingTrail> trails = new TreeMap<>();
    private final boolean livingTrailsEnabled;
    private final EvolutionRules evolution;
    private final BiomeRule biome;
    private long nextArmyId = 1;
    private long tick;
    private ApexColony apex;
    private final List<MarchRoute.Ridge> ridges;
    private final java.util.Map<Long, MarchRoute> routes = new java.util.HashMap<>();

    public List<MarchRoute.Ridge> ridges() { return ridges; }

    public MarchRoute route(Base from, Base to) {
        long key = ((long)from.getId()<<32) | (to.getId() & 0xffffffffL);
        MarchRoute route = routes.get(key);
        if (route == null) {
            if (getBase(from.getId()) != from || getBase(to.getId()) != to)
                throw new IllegalArgumentException("Unknown route endpoint");
            route = new MarchRoute(from.getPosition(), to.getPosition(), ridges);
            routes.put(key, route);
        }
        return route;
    }

    public double distance(Base from, Base to) {
        return ridges.isEmpty() ? from.getPosition().distanceTo(to.getPosition()) : route(from, to).length();
    }

    public GameWorld() { this(true); }

    /** Classic mode allows controlled comparison without changing any other rule. */
    public GameWorld(boolean livingTrailsEnabled) {
        this(livingTrailsEnabled,EvolutionRules.NONE);
    }
    public GameWorld(boolean livingTrailsEnabled,EvolutionRules evolution){
        this(livingTrailsEnabled,evolution,BiomeRule.NONE);
    }
    public GameWorld(boolean livingTrailsEnabled,EvolutionRules evolution,BiomeRule biome){
        this(livingTrailsEnabled, evolution, biome, List.of());
    }
    public GameWorld(boolean livingTrailsEnabled, EvolutionRules evolution, BiomeRule biome,
                     List<MarchRoute.Ridge> ridges) {
        this.ridges = List.copyOf(ridges);
        for (int i = 1; i < ridges.size(); i++)
            if (ridges.get(i).x()-ridges.get(i-1).x() <= 2*MarchRoute.Ridge.APPROACH)
                throw new IllegalArgumentException("Overlapping or unordered ridges");
        this.livingTrailsEnabled=livingTrailsEnabled;
        this.evolution=livingTrailsEnabled?Objects.requireNonNull(evolution):EvolutionRules.NONE;
        this.biome=livingTrailsEnabled?Objects.requireNonNull(biome):BiomeRule.NONE;
    }

    public ApexColony apex(){return apex;}
    /** Must be configured before the first tick; only the new finale uses it. */
    public void configureApex(ApexColony.Kind kind){
        if(!livingTrailsEnabled||tick!=0||apex!=null||!armies.isEmpty()
            ||getBase(ApexColony.CORE)==null||getBase(ApexColony.CORE).getOwner()!=Faction.ENEMY
            ||getBase(ApexColony.FEEDER_A)==null||getBase(ApexColony.FEEDER_B)==null)
            throw new IllegalStateException("Invalid Apex arena");
        apex=new ApexColony(kind);
        getBase(ApexColony.CORE).setShielded(true);
    }
    public EvolutionRules evolution(){return evolution;}
    public BiomeRule biome(){return biome;}
    public int extraTrailTicks(Base source){return source.getRole().trailExtensionTicks()+evolution.trailTicks(source.getOwner())+biome.trailTicks();}
    public boolean isLivingTrailsEnabled() { return livingTrailsEnabled; }
    public long getTick() { return tick; }

    public void addBase(Base base) {
        Objects.requireNonNull(base, "base");
        for (MarchRoute.Ridge r : ridges)
            if (Math.abs(base.getPosition().x() - r.x()) <= MarchRoute.Ridge.APPROACH)
                throw new IllegalArgumentException("Base intersects ridge");
        if (bases.putIfAbsent(base.getId(), base) != null) {
            throw new IllegalArgumentException("Duplicate base ID: " + base.getId());
        }
        base.applyRules(evolution,biome);
    }

    public Base getBase(int id) { return bases.get(id); }
    public Army getArmy(long id) { return armies.get(id); }

    /** Read-only collections, iterated in ascending ID order. */
    public Collection<Base> getBases() { return Collections.unmodifiableCollection(bases.values()); }
    public Collection<Army> getArmies() { return Collections.unmodifiableCollection(armies.values()); }

    private static long routeKey(int sourceId, int targetId) {
        return ((long)sourceId << 32) | (targetId & 0xFFFFFFFFL);
    }

    private boolean active(LivingTrail trail) {
        return trail.activeAt(tick, bases.get(trail.sourceBaseId()), bases.get(trail.targetBaseId()));
    }

    /** Immutable current route, or null if expired, severed, disabled, or not yet earned. */
    public LivingTrail getTrail(int sourceId, int targetId) {
        if (!livingTrailsEnabled) return null;
        LivingTrail trail = trails.get(routeKey(sourceId, targetId));
        return trail != null && active(trail) ? trail : null;
    }

    /** Stable source/target order, with invalid connections excluded immediately. */
    public List<LivingTrail> getTrails() {
        if (trails.isEmpty()) return List.of();
        return trails.values().stream().filter(this::active).toList();
    }

    /** Cheap fixed-tick query for expedition mastery, without constructing a route list. */
    public boolean hasTrailAtLevel(Faction faction,int minimum){
        for(LivingTrail trail:trails.values())
            if(trail.owner()==faction&&trail.level()>=minimum&&active(trail))return true;
        return false;
    }

    boolean hasTrailAtLevelIncident(Faction faction,int minimum,int a,int b){
        for(LivingTrail trail:trails.values())
            if(trail.owner()==faction&&trail.level()>=minimum&&active(trail)
                &&(trail.sourceBaseId()==a||trail.sourceBaseId()==b||trail.targetBaseId()==a||trail.targetBaseId()==b))return true;
        return false;
    }
    /** Weighted incident connections; an important junction is worth defending or disrupting. */
    public int networkImportance(int baseId) {
        int value = 0;
        for (LivingTrail trail : trails.values()) {
            if ((trail.sourceBaseId() == baseId || trail.targetBaseId() == baseId) && active(trail))
                value += trail.level();
        }
        return value;
    }

    public boolean hasTrail(Faction issuer, int sourceId, int targetId) {
        LivingTrail trail = getTrail(sourceId, targetId);
        return trail != null && trail.owner() == issuer;
    }

    /** Shared preview / AI estimate / actual command rule. An existing bonus never stacks. */
    public double getDispatchSpeed(Faction issuer, int sourceId, int targetId, double baseSpeed) {
        if (!Double.isFinite(baseSpeed) || baseSpeed <= 0) {
            throw new IllegalArgumentException("Invalid army speed");
        }
        LivingTrail trail = getTrail(sourceId, targetId);
        return trail != null && trail.owner() == issuer
            ? Math.min(Double.MAX_VALUE, baseSpeed * trail.speedMultiplier()) : Math.min(Double.MAX_VALUE,baseSpeed * evolution.speed(issuer) * biome.offTrailSpeed());
    }

    /**
     * Atomically validates and applies a dispatch. Rejected orders change neither
     * the garrison nor the army ID sequence. The earned speed is locked for this
     * whole march, even if the connection expires halfway through.
     */
    public Army sendArmy(Faction issuer, int sourceId, int targetId, int size, double speed) {
        Base source = bases.get(sourceId);
        Base target = bases.get(targetId);

        if (issuer == null || issuer == Faction.NEUTRAL) {
            throw new IllegalArgumentException("Issuer must be an active faction");
        }
        if (source == null || source.getOwner() != issuer) {
            throw new IllegalArgumentException("Issuer must own the source base");
        }
        if (target == null || sourceId == targetId) {
            throw new IllegalArgumentException("Invalid target base");
        }
        if (size <= 0 || size > source.getGarrison()) {
            throw new IllegalArgumentException("Invalid army size");
        }

        LivingTrail dispatchTrail = getTrail(sourceId, targetId);
        double effectiveSpeed = getDispatchSpeed(issuer, sourceId, targetId, speed);
        // Construct before mutation, including speed and distance validation.
        long id = nextArmyId;
        long followingId = Math.incrementExact(id);
        Army army = new Army(id, issuer, size, sourceId, source.getOwnershipRevision(),
            source.getPosition(), targetId, target.getPosition(), effectiveSpeed, dispatchTrail, route(source, target));
        source.removeUnits(size);
        armies.put(id, army);
        nextArmyId = followingId;
        return army;
    }

    /**
     * Combat calls this only after the final wave, not on dispatch or on every wave.
     * Earn/refresh only if the final wave ends with both endpoints friendly and
     * the source has never changed ownership during this order.
     */
    public void completeArmy(Army army) {
        Objects.requireNonNull(army, "army");
        if (armies.get(army.getId()) != army || !army.isComplete()) {
            throw new IllegalArgumentException("Cannot complete an unresolved army");
        }
        Base source = bases.get(army.getSourceBaseId());
        Base target = bases.get(army.getTargetBaseId());
        if (livingTrailsEnabled && source.getOwner() == army.getOwner()
            && target.getOwner() == army.getOwner()
            && source.getOwnershipRevision() == army.getSourceRevision()
            && !source.getPosition().equals(target.getPosition())
            && army.getInitialSize() >= LivingTrail.MIN_CREATE_UNITS) {
            long created = Math.incrementExact(tick);
            long key = routeKey(source.getId(), target.getId());
            LivingTrail previous = trails.get(key);
            int level = 1;
            // Evaluate on the completion boundary, including routes created by an
            // earlier army on this same tick. The exact dispatch generation can
            // be advanced once: parallel orders cannot leapfrog tiers or extend
            // an already refreshed route. Expired/reclaimed routes restart at I.
            if (previous != null && previous.activeAt(created, source, target)) {
                if (army.getDispatchTrail() != previous
                    || army.getInitialSize() < LivingTrail.MIN_PROGRESS_UNITS) return;
                level = Math.min(LivingTrail.MAX_LEVEL, previous.level() + 1);
            }
            long lifetime = Math.max(1,LivingTrail.lifetimeTicks(level) + extraTrailTicks(source));
            long expires = created > Long.MAX_VALUE - lifetime ? Long.MAX_VALUE : created + lifetime;
            LivingTrail trail = new LivingTrail(source.getId(), target.getId(), army.getOwner(),
                created, expires, source.getOwnershipRevision(), target.getOwnershipRevision(), level);
            trails.put(key, trail);
        }
    }

    /** Called once, after production, movement and ordered combat for this tick. */
    public void finishTick() {
        tick = Math.incrementExact(tick);
        if (!trails.isEmpty()) trails.values().removeIf(trail -> !active(trail));
        if(apex!=null)apex.update(this);
    }

    public void removeArmy(long id) {
        armies.remove(id);
    }
}
