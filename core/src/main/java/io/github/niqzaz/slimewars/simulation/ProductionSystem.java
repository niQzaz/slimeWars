package io.github.niqzaz.slimewars.simulation;

import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.GameWorld;

public final class ProductionSystem {
    public void update(GameWorld world, double seconds) {
        for (Base base : world.getBases()) {
            base.produce(seconds);
        }
    }
}
