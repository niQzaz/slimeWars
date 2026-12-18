package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.Faction;
import io.github.niqzaz.slimewars.model.GameWorld;
import io.github.niqzaz.slimewars.model.Position;
import io.github.niqzaz.slimewars.simulation.GameSimulation;

import java.util.Objects;

/**
 * Headless match controller. Translates a player selection/dispatch into a validated
 * command, owns the match lifecycle and keeps presentation out of the game model.
 */
public final class BattleSession {
    public enum Action {
        SELECTED, CANCELLED, SENT, NO_BASE, NOT_OWNED, NO_UNITS, MATCH_OVER
    }

    private final GameWorld world;
    private final GameSimulation simulation;
    private MatchState state;
    private Integer selectedBaseId;
    private DispatchShare share = DispatchShare.HALF;

    public BattleSession(GameWorld world) {
        this.world = Objects.requireNonNull(world, "world");
        this.simulation = new GameSimulation(world);
        this.state = MatchState.evaluate(world);
    }

    public GameWorld getWorld() { return world; }
    public MatchState getState() { return state; }
    public long getTick() { return simulation.getTick(); }
    public DispatchShare getShare() { return share; }

    public void setShare(DispatchShare share) {
        this.share = Objects.requireNonNull(share, "share");
    }

    public Base getSelectedBase() {
        Base selected = selectedBaseId == null ? null : world.getBase(selectedBaseId);
        return selected != null && selected.getOwner() == Faction.PLAYER ? selected : null;
    }

    public int getSelectedSendSize() {
        Base selected = getSelectedBase();
        return selected == null ? 0 : share.unitsFrom(selected.getGarrison());
    }

    public void cancelSelection() {
        selectedBaseId = null;
    }

    /** Active match time ends on the exact decisive tick, not on the next render frame. */
    public void update(double seconds) {
        if (state != MatchState.RUNNING) {
            return;
        }
        simulation.updateWhile(seconds, () -> MatchState.evaluate(world) == MatchState.RUNNING);
        state = MatchState.evaluate(world);
        if (state != MatchState.RUNNING || getSelectedBase() == null) {
            cancelSelection();
        }
    }

    public Action clickAt(Position position) {
        Objects.requireNonNull(position, "position");
        if (state != MatchState.RUNNING) {
            return Action.MATCH_OVER;
        }
        Base closest = null;
        double closestDistance = LevelFactory.BASE_RADIUS;
        // Ties use the first base in stable ID order.
        for (Base base : world.getBases()) {
            double distance = position.distanceTo(base.getPosition());
            if (distance <= LevelFactory.BASE_RADIUS
                && (closest == null || distance < closestDistance)) {
                closest = base;
                closestDistance = distance;
            }
        }
        if (closest == null) {
            cancelSelection();
            return Action.NO_BASE;
        }
        return clickBase(closest.getId());
    }

    public Action clickBase(int baseId) {
        if (state != MatchState.RUNNING) {
            return Action.MATCH_OVER;
        }
        Base target = world.getBase(baseId);
        if (target == null) {
            cancelSelection();
            return Action.NO_BASE;
        }

        Base source = getSelectedBase();
        if (source == null) {
            cancelSelection();
            if (target.getOwner() != Faction.PLAYER) {
                return Action.NOT_OWNED;
            }
            selectedBaseId = target.getId();
            return Action.SELECTED;
        }
        if (source.getId() == target.getId()) {
            cancelSelection();
            return Action.CANCELLED;
        }

        int units = share.unitsFrom(source.getGarrison());
        if (units == 0) {
            return Action.NO_UNITS;
        }
        new SendArmyCommand(Faction.PLAYER, source.getId(), target.getId(), units).execute(world);
        cancelSelection();
        return Action.SENT;
    }
}
