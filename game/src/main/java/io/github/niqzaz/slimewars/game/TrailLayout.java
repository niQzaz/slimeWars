package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.Position;

import java.util.Collection;

/** Direction and label geometry, shared by drawing and headless geometry tests. */
final class TrailLayout {
    static final float END_INSET = 48;
    static final float LANE_OFFSET = 9;
    static final float LABEL_WIDTH = 94;
    static final float LABEL_HEIGHT = 31;

    private TrailLayout() {}

    record Point(float x, float y) {}
    record Segment(float x, float y, float ux, float uy, float length) {
        Point at(float fraction, float sideways) {
            return new Point(x + ux * length * fraction - uy * sideways,
                y + uy * length * fraction + ux * sideways);
        }
    }

    /** Opposite directions use opposite normal offsets; they do not obscure one another. */
    static Segment segment(Position source, Position target) {
        return segment(source,target,END_INSET,END_INSET,LANE_OFFSET);
    }

    static Segment segment(Position source, Position target,float start,float end,float lane) {
        double dx = target.x() - source.x(), dy = target.y() - source.y();
        double distance = Math.hypot(dx, dy);
        if (distance <= start + end + 5 || !Double.isFinite(distance)) return null;
        float ux = (float)(dx / distance), uy = (float)(dy / distance);
        return new Segment((float)source.x() + ux * start - uy * lane,
            (float)source.y() + uy * start + ux * lane,
            ux, uy, (float)distance - start - end);
    }

    static boolean labelClear(Point p, Collection<Base> bases, Collection<Point> placed) {
        if (p.y() - LABEL_HEIGHT/2 < HudLayout.BOARD_BOTTOM
            || p.y() + LABEL_HEIGHT/2 > HudLayout.BOARD_TOP) return false;
        for (Base base : bases) {
            // Keep the entire label away from base bodies and their identifiers.
            if (Math.abs(p.x() - base.getPosition().x()) < LABEL_WIDTH/2 + 44
                && Math.abs(p.y() - base.getPosition().y()) < LABEL_HEIGHT/2 + 64) return false;
        }
        for (Point prev : placed) {
            if (Math.abs(p.x() - prev.x()) < LABEL_WIDTH + 8
                && Math.abs(p.y() - prev.y()) < LABEL_HEIGHT + 8) return false;
        }
        return true;
    }
}
