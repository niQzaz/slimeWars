package io.github.niqzaz.slimewars.model;

/** Every accepted order has exactly two endpoints, never a hidden waypoint. */
public final class MarchRoute {
    private final Position start,end;
    private final double length;

    MarchRoute(Position start, Position end) {
        this.start=start;
        this.end=end;
        length=start.distanceTo(end);
        if (!Double.isFinite(length)) throw new IllegalArgumentException("Non-finite route");
    }
    public Position start() { return start; }
    public Position end() { return end; }
    public double length() { return length; }
    public Position at(double distance) {
        if (distance<=0) return start;
        if (distance>=length) return end;
        double f=distance/length;
        return new Position(start.x()+(end.x()-start.x())*f, start.y()+(end.y()-start.y())*f);
    }
}
