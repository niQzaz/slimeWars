package io.github.niqzaz.slimewars;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.simulation.GameSimulation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameSimulationTest {
    @Test
    void incompleteFramesDoNotAdvanceSimulation() {
        GameSimulation simulation = scenario();
        simulation.update(0.02);
        assertEquals(0, simulation.getTick());
        simulation.update(0.02);
        assertEquals(0, simulation.getTick());
        simulation.update(0.01);
        assertEquals(1, simulation.getTick());
        simulation.update(0.0);
        assertEquals(1, simulation.getTick());
    }

    @Test
    void equalInputSequencesProduceExactlyEqualWorlds() {
        GameSimulation first = scenario();
        GameSimulation second = scenario();
        for (int i = 0; i < 80; i++) {
            if (i == 20 || i == 40) {
                dispatchExtra(first);
                dispatchExtra(second);
            }
            first.step();
            second.step();
            assertEquals(snapshot(first), snapshot(second));
        }
    }

    @Test
    void framePartitioningDoesNotChangeFixedTickResults() {
        GameSimulation largeFrames = scenario();
        GameSimulation smallFrames = scenario();
        GameSimulation regularFrames = scenario();
        // Both issue commands at simulation tick 20, not at arbitrary render frames.
        largeFrames.update(1.0);
        for (int frame = 0; frame < 60; frame++) {
            smallFrames.update(1.0 / 60.0);
        }
        for (int frame = 0; frame < 20; frame++) {
            regularFrames.update(0.05);
        }
        assertEquals(snapshot(largeFrames), snapshot(smallFrames));
        assertEquals(snapshot(largeFrames), snapshot(regularFrames));
        dispatchExtra(largeFrames);
        dispatchExtra(smallFrames);
        dispatchExtra(regularFrames);

        largeFrames.update(3.0);
        for (int frame = 0; frame < 432; frame++) {
            smallFrames.update(1.0 / 144.0);
        }
        for (int frame = 0; frame < 60; frame++) {
            regularFrames.update(0.05);
        }
        assertEquals(80, largeFrames.getTick());
        assertEquals(snapshot(largeFrames), snapshot(smallFrames));
        assertEquals(snapshot(largeFrames), snapshot(regularFrames));
    }

    @Test
    void invalidOrUnrepresentableElapsedTimeIsRejected() {
        GameSimulation simulation = scenario();
        Object before = snapshot(simulation);
        for (double invalid : new double[] {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.MAX_VALUE}) {
            assertThrows(IllegalArgumentException.class, () -> simulation.update(invalid));
            assertEquals(before, snapshot(simulation));
        }
    }

    private GameSimulation scenario() {
        GameWorld world = new GameWorld();
        world.addBase(new Base(1, new Position(0, 0), Faction.PLAYER, 30));
        world.addBase(new Base(2, new Position(200, 0), Faction.ENEMY, 20));
        world.addBase(new Base(3, new Position(100, 0), Faction.NEUTRAL, 7));
        new SendArmyCommand(Faction.PLAYER, 1, 3, 10, 50).execute(world);
        new SendArmyCommand(Faction.ENEMY, 2, 3, 8, 50).execute(world);
        return new GameSimulation(world);
    }

    private void dispatchExtra(GameSimulation simulation) {
        new SendArmyCommand(Faction.PLAYER, 1, 2, 5, 50).execute(simulation.getWorld());
    }

    private List<?> snapshot(GameSimulation simulation) {
        GameWorld world = simulation.getWorld();
        return List.of(
            simulation.getTick(), world.getTrails(),
            world.getBases().stream().map(base -> List.of(
                base.getId(), base.getPosition(), base.getOwner(), base.getGarrison(),
                base.getLevel(), base.getProductionRate(), base.getProductionProgress(), base.getArrivalSerial(), base.getOwnershipRevision())).toList(),
            world.getArmies().stream().map(army -> List.of(
                army.getId(), army.getOwner(), army.getSize(), army.getStartPosition(),
                army.getPosition(), army.getTargetBaseId(), army.getTargetPosition(),
                army.getSpeed(), army.hasArrived(), army.getElapsedSeconds(), army.getResolvedWaves(), army.getSourceBaseId(), army.isTrailBoosted())).toList()
        );
    }
}
