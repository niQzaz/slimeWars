package io.github.niqzaz.slimewars.model;

import java.util.Objects;

/** A stationary base. Production rate is measured in units per second. */
public final class Base {
    public static final double DEFAULT_PRODUCTION_RATE = 1.0;

    private final int id;
    private final Position position;
    private final double productionRate;
    private Faction owner;
    private int garrison;
    private double productionProgress;

    public Base(int id, Position position, Faction owner, int garrison) {
        this(id, position, owner, garrison, DEFAULT_PRODUCTION_RATE);
    }

    public Base(int id, Position position, Faction owner, int garrison, double productionRate) {
        if (id <= 0 || garrison < 0 || !Double.isFinite(productionRate) || productionRate < 0) {
            throw new IllegalArgumentException("Invalid base configuration");
        }
        this.id = id;
        this.position = Objects.requireNonNull(position, "position");
        this.owner = Objects.requireNonNull(owner, "owner");
        this.garrison = garrison;
        this.productionRate = productionRate;
    }

    public int getId() { return id; }
    public Position getPosition() { return position; }
    public Faction getOwner() { return owner; }
    public int getGarrison() { return garrison; }
    public double getProductionRate() { return productionRate; }
    public double getProductionProgress() { return productionProgress; }

    /** At the representational limit, additional units are discarded rather than overflowing. */
    public void addUnits(int units) {
        if (units < 0) {
            throw new IllegalArgumentException("Cannot add a negative number of units");
        }
        garrison = (int) Math.min(Integer.MAX_VALUE, (long) garrison + units);
    }

    public void removeUnits(int units) {
        if (units < 0 || units > garrison) {
            throw new IllegalArgumentException("Not enough units in the garrison");
        }
        garrison -= units;
    }

    /** The new owner starts with a fresh production cycle. */
    public void capture(Faction newOwner, int survivors) {
        Objects.requireNonNull(newOwner, "newOwner");
        if (newOwner == owner || newOwner == Faction.NEUTRAL || survivors <= 0) {
            throw new IllegalArgumentException("Invalid capture");
        }
        owner = newOwner;
        garrison = survivors;
        productionProgress = 0.0;
    }

    /** Update a fractional-unit accumulator; only complete units enter the garrison. */
    public void produce(double seconds) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Invalid production time");
        }
        if (owner == Faction.NEUTRAL || productionRate == 0) {
            return;
        }
        double accumulated = productionProgress + seconds * productionRate;
        // Correct small binary rounding errors at integer boundaries, not ordinary fractions.
        double nearestInteger = Math.rint(accumulated);
        if (nearestInteger >= 1 && Math.abs(accumulated - nearestInteger) <= 1e-12) {
            accumulated = nearestInteger;
        }
        if (accumulated >= Integer.MAX_VALUE) {
            addUnits(Integer.MAX_VALUE);
            productionProgress = Double.isFinite(accumulated) ? accumulated % 1.0 : 0.0;
            return;
        }
        int completeUnits = (int) accumulated;
        addUnits(completeUnits);
        productionProgress = accumulated - completeUnits;
    }
}
