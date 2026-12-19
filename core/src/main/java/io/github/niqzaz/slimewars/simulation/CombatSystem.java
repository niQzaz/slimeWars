package io.github.niqzaz.slimewars.simulation;

import io.github.niqzaz.slimewars.model.Army;
import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.GameWorld;
import io.github.niqzaz.slimewars.model.Faction;

import java.util.ArrayList;
import java.util.List;

public final class CombatSystem {
    /** Shared authoritative wave rule, also used on isolated AI forecast snapshots. */
    public static void resolveWave(Base target,Faction owner,int units) {
        if(target.getOwner()==owner) target.addUnits(units);
        else {
            int damage=target.absorbHostileWave(units);
            if(damage>target.getGarrison()) target.capture(owner,damage-target.getGarrison());
            else target.removeUnits(damage);
        }
    }

    /** Within a tick, resolve by ascending army ID, then ascending wave index. */
    public void update(GameWorld world) {
        List<Long> completed = null;
        for (Army army : world.getArmies()) {
            int units;
            while ((units = army.takeArrivedWave()) != 0) {
                Base target = world.getBase(army.getTargetBaseId());
                resolveWave(target,army.getOwner(),units);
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
