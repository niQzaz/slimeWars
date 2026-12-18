package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.model.Faction;
import io.github.niqzaz.slimewars.model.GameWorld;

/** Match outcome from the player's point of view. A travelling army keeps its faction alive. */
public enum MatchState {
    RUNNING, VICTORY, DEFEAT, DRAW;

    public static MatchState evaluate(GameWorld world) {
        boolean playerAlive = isAlive(world, Faction.PLAYER);
        boolean enemyAlive = isAlive(world, Faction.ENEMY);
        if (!playerAlive && !enemyAlive) {
            return DRAW;
        }
        if (!playerAlive) {
            return DEFEAT;
        }
        if (!enemyAlive) {
            return VICTORY;
        }
        return RUNNING;
    }

    private static boolean isAlive(GameWorld world, Faction faction) {
        return world.getBases().stream().anyMatch(base -> base.getOwner() == faction)
            || world.getArmies().stream().anyMatch(army -> army.getOwner() == faction);
    }
}
