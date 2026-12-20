package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.match.MatchState;
import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.Faction;
import io.github.niqzaz.slimewars.model.Position;

/** A world-space board gesture, independent of libGDX and pointer IDs. */
final class DispatchGesture {
    static final double HIT_RADIUS = 55;
    static final double DRAG_SLOP = 22;
    private final BattleSession session;
    private Position origin, cursor;
    private Integer sourceId;
    private long sourceRevision;
    private boolean dragged;

    DispatchGesture(BattleSession session, Position origin) {
        this.session = session;
        this.origin = origin;
        this.cursor = origin;
        Base base = session.findBaseAt(origin, HIT_RADIUS);
        if (base != null && base.getOwner() == Faction.PLAYER) {
            sourceId = base.getId();
            sourceRevision = base.getOwnershipRevision();
        }
    }

    void move(Position point) {
        cursor = point;
        if (origin.distanceTo(point) > DRAG_SLOP) dragged = true;
    }

    Base source() {
        Base base = sourceId == null ? null : session.getWorld().getBase(sourceId);
        return base != null && base.getOwner() == Faction.PLAYER && base.getOwnershipRevision() == sourceRevision ? base : null;
    }

    Base hover() {
        Base source = source();
        if (!dragged || source == null || !onBoard(cursor)) return null;
        Base target = session.findBaseAt(cursor, HIT_RADIUS);
        return target != null && target.getId() != source.getId() ? target : null;
    }

    Position cursor() { return cursor; }
    boolean isDragging() {
        return dragged && source() != null && !session.isPaused() && session.getState() == MatchState.RUNNING;
    }

    BattleSession.Action release(Position point) {
        move(point);
        if (!onBoard(point)) {
            session.cancelSelection();
            return BattleSession.Action.CANCELLED;
        }
        if (!dragged) return session.clickAt(point,HIT_RADIUS);
        Base target = hover();
        Base source = source();
        if (source == null || target == null) {
            session.cancelSelection();
            return BattleSession.Action.CANCELLED;
        }
        return session.dispatchFrom(source.getId(), target.getId());
    }

    static boolean onBoard(Position point) {
        return point.y() >= HudLayout.BOARD_BOTTOM && point.y() <= HudLayout.BOARD_TOP;
    }
}
