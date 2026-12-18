package io.github.niqzaz.slimewars.simulation;

import io.github.niqzaz.slimewars.model.Army;
import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.GameWorld;

import java.util.ArrayList;
import java.util.List;

public final class CombatSystem {
    /** Arrivals within the same simulation tick are resolved by ascending army ID. */
    public void update(GameWorld world) {
        List<Army> arrivals = new ArrayList<>();
        for (Army army : world.getArmies()) {
            if (army.hasArrived()) {
                arrivals.add(army);
            }
        }
        // GameWorld iterates in ID order. Apply each outcome before considering the next.
        for (Army army : arrivals) {
            Base target = world.getBase(army.getTargetBaseId());
            if (target.getOwner() == army.getOwner()) {
                target.addUnits(army.getSize());
            } else if (army.getSize() > target.getGarrison()) {
                target.capture(army.getOwner(), army.getSize() - target.getGarrison());
            } else {
                // Equality leaves the owner unchanged with a zero garrison.
                target.removeUnits(army.getSize());
            }
            world.removeArmy(army.getId());
        }
    }
}
