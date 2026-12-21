package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.simulation.GameSimulation;
import java.util.List;

/** Tick-relative dispatch preview. No predictions about commands that have not been issued. */
public record MarchTiming(long units,long first,long last,long danger,long saved,int sources,boolean gates) {
    public static long tick(double seconds) {
        return Math.max(1,(long)Math.ceil(seconds/GameSimulation.FIXED_STEP_SECONDS-1e-9));
    }
    public static MarchTiming forOrder(BattleSession s,List<Base> from,Base to) {
        GameWorld w = s.getWorld();
        long first = Long.MAX_VALUE, last = 0, danger = Long.MAX_VALUE, saved = 0, total = 0;
        int sources = 0;
        boolean gates = false;
        for (Base b : from) {
            int count = s.sendSizeFrom(b);
            if (b == to || count == 0) continue;
            if (!w.canMarch(b,to)) return null;
            double distance = w.distance(b,to);
            double speed = w.getDispatchSpeed(Faction.PLAYER,b.getId(),to.getId(),SendArmyCommand.DEFAULT_ARMY_SPEED);
            long lead = tick(distance/speed);
            int waves = distance == 0 ? 1 : Army.waveCountFor(count);
            first = Math.min(first,lead);
            last = Math.max(last,tick(distance/speed+(waves-1)*Army.WAVE_INTERVAL_SECONDS));
            gates |= w.border().separates(b,to);
            double normal = SendArmyCommand.DEFAULT_ARMY_SPEED*w.evolution().speed(Faction.PLAYER)*w.biome().offTrailSpeed();
            saved = Math.max(0,tick(distance/normal)-lead);
            total += count;
            sources++;
        }
        if (sources == 0) return null;
        if (to.getOwner() == Faction.PLAYER)
            for (Army army : w.getArmies())
                if (army.getTargetBaseId() == to.getId() && army.getOwner() == Faction.ENEMY)
                    danger = Math.min(danger,tick(army.getSecondsUntilNextArrival()));
        return new MarchTiming(total,first,last,danger,sources==1?saved:0,sources,gates);
    }
}
