package io.github.niqzaz.slimewars.model;

import java.util.ArrayList;
import java.util.List;

/** Immutable path shared by simulation, planning, aim and artwork. Distance is arc length. */
public final class MarchRoute {
    /** Each ridge spans the board. The only crossing is a short, horizontal neck. */
    public record Ridge(int x, int gateY) {
        public static final int APPROACH = 38, HALF_OPENING = 58;
        public Ridge {
            if (x < 80 || x > 1020 || gateY < 200 || gateY > 510)
                throw new IllegalArgumentException("Gate outside battlefield");
        }
    }

    private final Position[] points;
    private final double[] cumulative;

    MarchRoute(Position start, Position end, List<Ridge> ridges) {
        if (ridges.isEmpty()) {
            points = new Position[]{start, end};
        } else {
            List<Position> path = new ArrayList<>();
            path.add(start);
            int dir = start.x() < end.x() ? 1 : -1;
            for (int i = 0; i < ridges.size(); i++) {
                Ridge r = ridges.get(dir > 0 ? i : ridges.size() - 1 - i);
                if ((start.x()-r.x()) * (end.x()-r.x()) >= 0) continue;
                path.add(new Position(r.x() - dir * Ridge.APPROACH, r.gateY()));
                path.add(new Position(r.x() + dir * Ridge.APPROACH, r.gateY()));
            }
            path.add(end);
            points = path.toArray(new Position[0]);
        }
        cumulative = new double[points.length];
        for (int i = 1; i < points.length; i++)
            cumulative[i] = cumulative[i-1] + points[i-1].distanceTo(points[i]);
        if (!Double.isFinite(length())) throw new IllegalArgumentException("Non-finite route");
    }
    public int legs() { return points.length - 1; }
    public Position point(int i) { return points[i]; }
    public double length() { return cumulative[legs()]; }
    public double offset(int i) { return cumulative[i]; }
    public int legAt(double distance) {
        int i = 0;
        while (i+1 < legs() && distance >= cumulative[i+1]) i++;
        return i;
    }
    public Position at(double distance) {
        if (distance <= 0) return points[0];
        if (distance >= length()) return points[legs()];
        int i = legAt(distance);
        Position a = points[i], b = points[i+1];
        double f = (distance-cumulative[i])/(cumulative[i+1]-cumulative[i]);
        return new Position(a.x()+(b.x()-a.x())*f, a.y()+(b.y()-a.y())*f);
    }
}
