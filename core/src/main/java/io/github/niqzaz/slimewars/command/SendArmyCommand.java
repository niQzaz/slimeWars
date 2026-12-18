package io.github.niqzaz.slimewars.command;

import io.github.niqzaz.slimewars.model.Army;
import io.github.niqzaz.slimewars.model.Faction;
import io.github.niqzaz.slimewars.model.GameWorld;

/** Immutable order, validated against the current world only when executed. */
public record SendArmyCommand(Faction issuer, int sourceBaseId, int targetBaseId, int size, double speed) {
    public static final double DEFAULT_ARMY_SPEED = 100.0;

    public SendArmyCommand(Faction issuer, int sourceBaseId, int targetBaseId, int size) {
        this(issuer, sourceBaseId, targetBaseId, size, DEFAULT_ARMY_SPEED);
    }

    public Army execute(GameWorld world) {
        return world.sendArmy(issuer, sourceBaseId, targetBaseId, size, speed);
    }
}
