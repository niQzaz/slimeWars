package io.github.niqzaz.slimewars.model;

import java.util.Collection;
import java.util.Collections;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;

/** Owns one match's state, including its independent, monotonic army ID sequence. */
public final class GameWorld {
    private final NavigableMap<Integer, Base> bases = new TreeMap<>();
    private final NavigableMap<Long, Army> armies = new TreeMap<>();
    private long nextArmyId = 1;

    public void addBase(Base base) {
        Objects.requireNonNull(base, "base");
        if (bases.putIfAbsent(base.getId(), base) != null) {
            throw new IllegalArgumentException("Duplicate base ID: " + base.getId());
        }
    }

    public Base getBase(int id) { return bases.get(id); }
    public Army getArmy(long id) { return armies.get(id); }

    /** Read-only collections, iterated in ascending ID order. */
    public Collection<Base> getBases() { return Collections.unmodifiableCollection(bases.values()); }
    public Collection<Army> getArmies() { return Collections.unmodifiableCollection(armies.values()); }

    /**
     * Atomically validates and applies a dispatch. Rejected orders change neither
     * the garrison nor the army ID sequence. Must be called on the simulation thread.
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

        // Construct before mutation, including speed and distance validation.
        long id = nextArmyId;
        long followingId = Math.incrementExact(id);
        Army army = new Army(id, issuer, size, source.getPosition(), targetId, target.getPosition(), speed);
        source.removeUnits(size);
        armies.put(id, army);
        nextArmyId = followingId;
        return army;
    }

    public void removeArmy(long id) {
        armies.remove(id);
    }
}
