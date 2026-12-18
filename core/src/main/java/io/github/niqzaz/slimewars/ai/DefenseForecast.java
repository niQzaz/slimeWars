package io.github.niqzaz.slimewars.ai;

import io.github.niqzaz.slimewars.model.Army;
import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.GameWorld;
import io.github.niqzaz.slimewars.simulation.GameSimulation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Visible wave schedule, evaluated on the same ordered combat ticks.
 * Uses current production rate (conservative when a base later levels up).
 * Predicts the initial reserve necessary to hold the base, not a future capture.
 */
final class DefenseForecast {
    record Pressure(long reserve, long firstDeficitTick) {
        static final Pressure NONE = new Pressure(0, Long.MAX_VALUE);
    }
    private record Arrival(long tick, long army, int wave, long delta) {}
    private static final Comparator<Arrival> ORDER = Comparator.comparingLong(Arrival::tick)
        .thenComparingLong(Arrival::army).thenComparingInt(Arrival::wave);

    static long arrivalTick(double seconds) {
        // New and existing arrivals cannot resolve until the next simulation tick.
        return Math.max(1, (long) Math.ceil(seconds / GameSimulation.FIXED_STEP_SECONDS - 1e-9));
    }

    static Pressure evaluate(GameWorld world, Base target, int margin) {
        boolean hostile = false;
        for (Army army : world.getArmies())
            if (army.getTargetBaseId() == target.getId() && army.getOwner() != target.getOwner()) {
                hostile = true;
                break;
            }
        if (!hostile) return Pressure.NONE;
        List<Arrival> events = new ArrayList<>();
        for (Army army : world.getArmies()) {
            if (army.getTargetBaseId() != target.getId()) continue;
            boolean friendly = army.getOwner() == target.getOwner();
            for (int wave=army.getResolvedWaves(); wave<army.getWaveCount(); wave++) {
                long tick=arrivalTick(army.getSecondsUntilWaveArrival(wave));
                if (tick==Long.MAX_VALUE) continue;
                events.add(new Arrival(tick,army.getId(),wave,
                    friendly ? army.getWaveSize(wave) : -(long)army.getWaveSize(wave)));
            }
        }
        events.sort(ORDER);
        long net=0, required=0, first=Long.MAX_VALUE;
        int carry=target.getArmorCarry();
        for (Arrival a : events) {
            if (a.delta()>=0) {net+=a.delta();continue;}
            long raw=-a.delta();
            net-=target.getRole().hostileDamage(raw,carry);
            carry=target.getRole().nextArmorCarry(raw,carry);
            long produced=(long)Math.min(Integer.MAX_VALUE, Math.floor(target.getProductionProgress()
                + target.getProductionRate() * (a.tick()*GameSimulation.FIXED_STEP_SECONDS) + 1e-12));
            long atRisk=Math.max(0, (long)margin-net-produced);
            required=Math.max(required,atRisk);
            if(atRisk>target.getGarrison() && first==Long.MAX_VALUE) first=a.tick();
        }
        return new Pressure(required,first);
    }

    /** A new order receives a later army ID, hence only earlier ticks count
     * towards an already scheduled hostile-wave deadline. */
    static int unitsBefore(int units,double eta,long deadline) {
        int waves=eta==0 ? 1 : Army.waveCountFor(units);
        int timely=0;
        for(int i=0;i<waves;i++) {
            if(arrivalTick(eta+i*Army.WAVE_INTERVAL_SECONDS)>=deadline) break;
            timely+=units/waves+(i<units%waves?1:0);
        }
        return timely;
    }
    private DefenseForecast() {}
}
