package io.github.niqzaz.slimewars;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.simulation.GameSimulation;
import io.github.niqzaz.slimewars.simulation.MovementSystem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MovementSystemTest {
    @Test
    void movesInStraightLineAtConstantSpeed() {
        GameWorld world = worldWithTarget(new Position(30, 40));
        Army army = new SendArmyCommand(Faction.PLAYER, 1, 2, 5, 10).execute(world);
        GameSimulation simulation = new GameSimulation(world);
        simulation.update(2.5);
        assertEquals(15, army.getPosition().x(), 1e-10);
        assertEquals(20, army.getPosition().y(), 1e-10);
        assertFalse(army.hasArrived());
        assertEquals(1, world.getArmies().size());
        simulation.update(2.5);
        assertFalse(army.hasArrived());
        assertEquals(3, world.getBase(2).getGarrison());
        assertEquals(2, army.getSize());
        simulation.update(Army.WAVE_INTERVAL_SECONDS);
        assertTrue(army.hasArrived());
        assertEquals(world.getBase(2).getPosition(), army.getPosition());
        assertTrue(world.getArmies().isEmpty());
    }

    @Test
    void doesNotOvershootEvenWhenStepExceedsDistance() {
        GameWorld world = worldWithTarget(new Position(2, 0));
        Army army = new SendArmyCommand(Faction.PLAYER, 1, 2, 3, 100).execute(world);

        MovementSystem movement = new MovementSystem();
        movement.update(world, GameSimulation.FIXED_STEP_SECONDS);
        assertTrue(army.hasArrived());
        assertEquals(new Position(2, 0), army.getPosition());
        movement.update(world, GameSimulation.FIXED_STEP_SECONDS);
        assertEquals(new Position(2, 0), army.getPosition());
    }

    @Test
    void differentBasesAtSamePositionResolveWithoutDivisionByZero() {
        GameWorld world = worldWithTarget(new Position(0, 0));
        Army army = new SendArmyCommand(Faction.PLAYER, 1, 2, 5).execute(world);
        assertEquals(new Position(0, 0), army.getPosition());
        new GameSimulation(world).step();
        assertTrue(world.getArmies().isEmpty());
        assertEquals(5, world.getBase(2).getGarrison());
    }

    private GameWorld worldWithTarget(Position target) {
        GameWorld world = new GameWorld();
        world.addBase(new Base(1, new Position(0, 0), Faction.PLAYER, 10, 0));
        world.addBase(new Base(2, target, Faction.PLAYER, 0, 0));
        return world;
    }
}
