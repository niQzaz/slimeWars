package io.github.niqzaz.slimewars.model;

import java.util.Objects;

/** A single moving group; individual slimes are not simulated. */
public final class Army {
    private final long id;
    private final Faction owner;
    private final int size;
    private final Position startPosition;
    private final int targetBaseId;
    private final Position targetPosition;
    private final double speed;
    private final double totalDistance;
    private double travelledDistance;

    Army(long id, Faction owner, int size, Position startPosition, int targetBaseId,
         Position targetPosition, double speed) {
        if (id <= 0 || size <= 0 || targetBaseId <= 0 || !Double.isFinite(speed) || speed <= 0) {
            throw new IllegalArgumentException("Invalid army configuration");
        }
        if (owner == Faction.NEUTRAL) {
            throw new IllegalArgumentException("Neutral armies are not supported");
        }
        this.id = id;
        this.owner = Objects.requireNonNull(owner, "owner");
        this.size = size;
        this.startPosition = Objects.requireNonNull(startPosition, "startPosition");
        this.targetBaseId = targetBaseId;
        this.targetPosition = Objects.requireNonNull(targetPosition, "targetPosition");
        this.speed = speed;
        this.totalDistance = startPosition.distanceTo(targetPosition);
        if (!Double.isFinite(totalDistance)) {
            throw new IllegalArgumentException("Route distance must be finite");
        }
    }

    public long getId() { return id; }
    public Faction getOwner() { return owner; }
    public int getSize() { return size; }
    public Position getStartPosition() { return startPosition; }
    public int getTargetBaseId() { return targetBaseId; }
    public Position getTargetPosition() { return targetPosition; }
    public double getSpeed() { return speed; }
    public boolean hasArrived() { return travelledDistance == totalDistance; }

    public Position getPosition() {
        if (hasArrived()) {
            return targetPosition;
        }
        if (travelledDistance == 0) {
            return startPosition;
        }
        double fraction = travelledDistance / totalDistance;
        return new Position(
            startPosition.x() + (targetPosition.x() - startPosition.x()) * fraction,
            startPosition.y() + (targetPosition.y() - startPosition.y()) * fraction
        );
    }

    /** Advance along the original segment, clamping exactly to its endpoint. */
    public void advance(double seconds) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Invalid movement time");
        }
        if (hasArrived() || seconds == 0) {
            return;
        }
        double nextDistance = travelledDistance + speed * seconds;
        if (nextDistance >= totalDistance
            || totalDistance - nextDistance <= totalDistance * 1e-12) {
            travelledDistance = totalDistance;
        } else {
            travelledDistance = nextDistance;
        }
    }
}
