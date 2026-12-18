package io.github.niqzaz.slimewars.simulation;

import io.github.niqzaz.slimewars.model.Army;
import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.GameWorld;

import java.util.ArrayList;
import java.util.List;

public final class CombatSystem {
    /** Within a tick, resolve by ascending army ID, then ascending wave index. */
    public void update(GameWorld world) {
        List<Long> completed = null;
        for (Army army : world.getArmies()) {
            int units;
            while ((units = army.takeArrivedWave()) != 0) {
                Base target = world.getBase(army.getTargetBaseId());
                // Ownership and garrison are read anew for every arrival.
                if (target.getOwner() == army.getOwner()) {
                    target.addUnits(units);
                } else {
                    int damage=target.absorbHostileWave(units);
                    if (damage > target.getGarrison()) target.capture(army.getOwner(), damage-target.getGarrison());
                    else target.removeUnits(damage);
                }
                target.recordArrival(army.getOwner());
            }
            if (army.isComplete()) {
                world.completeArmy(army);
                if (completed == null) completed = new ArrayList<>();
                completed.add(army.getId());
            }
        }
        if (completed != null) {
            for (long id : completed) world.removeArmy(id);
        }
    }
}
