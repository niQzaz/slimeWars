package io.github.niqzaz.slimewars.model;

import java.util.Objects;

/**
 * One commanded army containing a bounded sequence of marching waves. Units are
 * reserved at dispatch, move along the same route, and resolve combat wave by wave.
 * No object, physics body or pathfinder is allocated per slime.
 */
public final class Army {
    public static final int UNITS_PER_WAVE = 3;
    public static final int MAX_WAVES = 24;
    public static final double WAVE_INTERVAL_SECONDS = 0.15;
    private static final double EPSILON = 1e-12;

    private final long id;
    private final Faction owner;
    private final int initialSize;
    private final int waveCount;
    private final Position startPosition;
    private final int sourceBaseId;
    private final long sourceRevision;
    private final LivingTrail dispatchTrail;
    private final int targetBaseId;
    private final Position targetPosition;
    private final double speed;
    private final double totalDistance;
    private double elapsedSeconds;
    private int resolvedWaves;
    private int remainingSize;

    Army(long id, Faction owner, int size, int sourceBaseId, long sourceRevision,
         Position startPosition, int targetBaseId, Position targetPosition, double speed,
         LivingTrail dispatchTrail) {
        if (id <= 0 || size <= 0 || sourceBaseId <= 0 || targetBaseId <= 0
            || sourceBaseId == targetBaseId || !Double.isFinite(speed) || speed <= 0) {
            throw new IllegalArgumentException("Invalid army configuration");
        }
        if (owner == Faction.NEUTRAL) {
            throw new IllegalArgumentException("Neutral armies are not supported");
        }
        this.id = id;
        this.owner = Objects.requireNonNull(owner, "owner");
        this.initialSize = size;
        this.remainingSize = size;
        this.startPosition = Objects.requireNonNull(startPosition, "startPosition");
        this.sourceBaseId = sourceBaseId;
        this.sourceRevision = sourceRevision;
        this.dispatchTrail = dispatchTrail;
        this.targetBaseId = targetBaseId;
        this.targetPosition = Objects.requireNonNull(targetPosition, "targetPosition");
        this.speed = speed;
        this.totalDistance = startPosition.distanceTo(targetPosition);
        if (!Double.isFinite(totalDistance)) {
            throw new IllegalArgumentException("Route distance must be finite");
        }
        // Co-located bases need no marching animation; resolve directly.
        this.waveCount = totalDistance == 0 ? 1 : waveCountFor(size);
    }

    public static int waveCountFor(int size) {
        if (size <= 0) throw new IllegalArgumentException("Invalid army size");
        return (int)Math.min(MAX_WAVES, (size + (long)UNITS_PER_WAVE - 1) / UNITS_PER_WAVE);
    }

    public long getId() { return id; }
    public Faction getOwner() { return owner; }
    /** Units not yet resolved, including the waves waiting to leave the source. */
    public int getSize() { return remainingSize; }
    public int getInitialSize() { return initialSize; }
    public int getWaveCount() { return waveCount; }
    public int getResolvedWaves() { return resolvedWaves; }
    public double getElapsedSeconds() { return elapsedSeconds; }
    public Position getStartPosition() { return startPosition; }
    public int getSourceBaseId() { return sourceBaseId; }
    public long getSourceRevision() { return sourceRevision; }
    public boolean isTrailBoosted() { return dispatchTrail != null; }
    public int getTrailBonusPercent() { return dispatchTrail == null ? 0 : dispatchTrail.speedBonusPercent(); }
    LivingTrail getDispatchTrail() { return dispatchTrail; }
    public int getTargetBaseId() { return targetBaseId; }
    public Position getTargetPosition() { return targetPosition; }
    public double getSpeed() { return speed; }
    public boolean isComplete() { return resolvedWaves == waveCount; }

    /** Balanced, nonempty waves; the few remainder units move in the first waves. */
    public int getWaveSize(int index) {
        checkWave(index);
        return initialSize / waveCount + (index < initialSize % waveCount ? 1 : 0);
    }

    public double getLaunchDelay(int index) {
        checkWave(index);
        return index * WAVE_INTERVAL_SECONDS;
    }

    public boolean isWaveLaunched(int index) {
        return elapsedSeconds + EPSILON >= getLaunchDelay(index);
    }

    /** Fraction along the route, clamped; optional extra time is presentation-only. */
    public double getWaveProgress(int index, double renderOffset) {
        double movingSeconds = Math.max(0, elapsedSeconds + renderOffset - getLaunchDelay(index));
        if (totalDistance == 0) return 1.0;
        double distance = movingSeconds * speed;
        return distance >= totalDistance || totalDistance - distance <= totalDistance * EPSILON
            ? 1.0 : distance / totalDistance;
    }

    /** True when the tail has reached the endpoint, not merely the leading wave. */
    public boolean hasArrived() { return getWaveProgress(waveCount - 1, 0) == 1.0; }

    public Position getPosition() {
        if (isComplete()) return targetPosition;
        double fraction = getWaveProgress(resolvedWaves, 0);
        if (fraction == 1) return targetPosition;
        if (fraction == 0) return startPosition;
        return new Position(
            startPosition.x() + (targetPosition.x() - startPosition.x()) * fraction,
            startPosition.y() + (targetPosition.y() - startPosition.y()) * fraction);
    }

    /** ETA to the next unresolved wave, accounting for its launch delay. */
    public double getSecondsUntilNextArrival() {
        return isComplete() ? Double.POSITIVE_INFINITY : secondsUntilWave(resolvedWaves);
    }

    /** Individual unresolved wave ETA for deterministic tactical forecasting. */
    public double getSecondsUntilWaveArrival(int index) {
        checkWave(index);
        if (index < resolvedWaves) throw new IllegalArgumentException("Wave already resolved");
        return secondsUntilWave(index);
    }

    /** Counts unresolved units expected to arrive within the supplied horizon. */
    public int getUnitsArrivingWithin(double seconds) {
        if (Double.isNaN(seconds) || seconds < 0) throw new IllegalArgumentException("Invalid horizon");
        int units = 0;
        for (int i = resolvedWaves; i < waveCount; i++) {
            if (secondsUntilWave(i) > seconds + EPSILON) break;
            units += getWaveSize(i);
        }
        return units;
    }

    private double secondsUntilWave(int index) {
        return Math.max(0, totalDistance / speed + getLaunchDelay(index) - elapsedSeconds);
    }

    /** Advance every wave's shared march clock. */
    public void advance(double seconds) {
        if (!Double.isFinite(seconds) || seconds < 0) throw new IllegalArgumentException("Invalid movement time");
        if (hasArrived() || seconds == 0) return;
        elapsedSeconds = Math.min(Double.MAX_VALUE, elapsedSeconds + seconds);
    }

    /** Combat consumes exactly one ready wave. A zero result means no wave is ready. */
    public int takeArrivedWave() {
        if (isComplete() || getWaveProgress(resolvedWaves, 0) != 1.0) return 0;
        int units = getWaveSize(resolvedWaves++);
        remainingSize -= units;
        return units;
    }

    private void checkWave(int index) {
        if (index < 0 || index >= waveCount) throw new IndexOutOfBoundsException("Invalid wave index");
    }
}
