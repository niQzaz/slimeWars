import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.match.LevelFactory;
import io.github.niqzaz.slimewars.model.Faction;
import io.github.niqzaz.slimewars.model.GameWorld;
import io.github.niqzaz.slimewars.simulation.GameSimulation;
import java.util.Arrays;

/** Reproducible, informational host CPU probe, never used as a flaky timing assertion. */
public final class CorePerfProbe {
    public static void main(String[] args) {
        run(20, 1);
        run(300, 1);
        run(20, 72);
        run(300, 72);
    }

    private static void run(int armies, int units) {
        GameWorld world = LevelFactory.createPrototype();
        world.getBase(1).addUnits(armies * units);
        world.getBase(3).addUnits(armies * units);
        // Long, slow stress routes keep the group count constant throughout the sample.
        for (int i = 0; i < armies; i++) {
            boolean player = i % 2 == 0;
            new SendArmyCommand(player ? Faction.PLAYER : Faction.ENEMY,
                player ? 1 : 3, player ? 3 : 1, units, 0.1).execute(world);
        }
        GameSimulation simulation = new GameSimulation(world);
        for (int i = 0; i < 2000; i++) simulation.step();
        long[] times = new long[6000];
        for (int i = 0; i < times.length; i++) {
            long start = System.nanoTime();
            simulation.step();
            times[i] = System.nanoTime() - start;
        }
        Arrays.sort(times);
        System.out.printf(java.util.Locale.ROOT,
            "%d armies of %d units, %d ticks: p50 %.4f ms, p95 %.4f ms, p99 %.4f ms, max %.4f ms%n",
            armies, units, times.length, times[2999]/1_000_000.0, times[5699]/1_000_000.0,
            times[5939]/1_000_000.0, times[5999]/1_000_000.0);
    }
}
