package io.github.niqzaz.slimewars.simulation;

import io.github.niqzaz.slimewars.model.Army;
import io.github.niqzaz.slimewars.model.GameWorld;

public final class MovementSystem {
    public void update(GameWorld world, double seconds) {
        for (Army army : world.getArmies()) {
            army.advance(seconds);
        }
    }
}
