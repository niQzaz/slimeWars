package io.github.niqzaz.slimewars.model;

/** Immutable position in world units, independent of any renderer. */
public record Position(double x, double y) {
    public Position {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Coordinates must be finite");
        }
    }

    public double distanceTo(Position other) {
        return Math.hypot(other.x - x, other.y - y);
    }
}
