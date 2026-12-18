package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.ai.EnemyAi;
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
        SELECTED, CANCELLED, SENT, NO_BASE, NOT_OWNED, NO_UNITS, MATCH_OVER, PAUSED
    }

    private final GameWorld world;
    private final GameSimulation simulation;
    private final EnemyAi opponent;
    private MatchState state;
    private boolean paused;
    private Integer selectedBaseId;
    private DispatchShare share = DispatchShare.HALF;

    /** Passive session remains available for deterministic fixtures and training scenarios. */
    public BattleSession(GameWorld world) {
        this(world, null);
    }

    /** A new session gets its own opponent and tick schedule. */
    public BattleSession(GameWorld world, EnemyAi opponent) {
        this.opponent = opponent;
        this.world = Objects.requireNonNull(world, "world");
        this.simulation = new GameSimulation(world);
        this.state = MatchState.evaluate(world);
    }

    public GameWorld getWorld() { return world; }
    public MatchState getState() { return state; }
    public long getTick() { return simulation.getTick(); }
    public DispatchShare getShare() { return share; }
    public boolean isPaused() { return paused; }

    public void pause() {
        if (state == MatchState.RUNNING) {
            paused = true;
            cancelSelection();
        }
    }

    public void resume() {
        paused = false;
    }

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
        if (state != MatchState.RUNNING || paused) {
            return;
        }
        simulation.updateWhile(seconds, () -> MatchState.evaluate(world) == MatchState.RUNNING, () -> {
            if (opponent != null) {
                opponent.update(world, simulation.getTick());
            }
        });
        state = MatchState.evaluate(world);
        if (state != MatchState.RUNNING || getSelectedBase() == null) {
            cancelSelection();
        }
    }

    public Action clickAt(Position position) {
        return clickAt(position, LevelFactory.BASE_RADIUS);
    }

    /** Presentation can enlarge touch hit targets without changing simulation geometry. */
    public Action clickAt(Position position, double hitRadius) {
        Objects.requireNonNull(position, "position");
        if (!Double.isFinite(hitRadius) || hitRadius <= 0) {
            throw new IllegalArgumentException("Invalid hit radius");
        }
        if (state != MatchState.RUNNING) {
            return Action.MATCH_OVER;
        }
        if (paused) return Action.PAUSED;
        Base closest = null;
        double closestDistance = hitRadius;
        // Ties use the first base in stable ID order.
        for (Base base : world.getBases()) {
            double distance = position.distanceTo(base.getPosition());
            if (distance <= hitRadius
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
        if (paused) return Action.PAUSED;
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
