package io.github.niqzaz.slimewars;

import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.simulation.GameSimulation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProductionTest {
    @Test
    void activeBasesProduceOneUnitPerSecond() {
        GameWorld world = new GameWorld();
        Base player = new Base(1, new Position(0, 0), Faction.PLAYER, 5);
        Base enemy = new Base(2, new Position(1, 0), Faction.ENEMY, 0);
        world.addBase(player);
        world.addBase(enemy);
        GameSimulation simulation = new GameSimulation(world);
        simulation.update(0.95);
        assertEquals(5, player.getGarrison());
        assertEquals(0, enemy.getGarrison());
        simulation.update(0.05);
        assertEquals(6, player.getGarrison());
        assertEquals(1, enemy.getGarrison());
        simulation.update(2.5);
        assertEquals(8, player.getGarrison());
        assertEquals(3, enemy.getGarrison());
        assertEquals(0.5, player.getProductionProgress(), 1e-10);
    }

    @Test
    void neutralBasesNeverProduce() {
        GameWorld world = new GameWorld();
        Base neutral = new Base(1, new Position(0, 0), Faction.NEUTRAL, 5, 10.0);
        world.addBase(neutral);
        new GameSimulation(world).update(20);
        assertEquals(5, neutral.getGarrison());
        assertEquals(0.0, neutral.getProductionProgress());
    }

    @Test
    void fractionalProductionRateCarriesProgress() {
        GameWorld world = new GameWorld();
        Base base = new Base(1, new Position(0, 0), Faction.PLAYER, 0, 0.1);
        world.addBase(base);
        GameSimulation simulation = new GameSimulation(world);
        simulation.update(9.95);
        assertEquals(0, base.getGarrison());
        simulation.update(0.05);
        assertEquals(1, base.getGarrison());
        assertEquals(0.0, base.getProductionProgress(), 1e-12);
    }

    @Test
    void productionMayBeDisabledAndCannotOverflowGarrison() {
        GameWorld world = new GameWorld();
        Base disabled = new Base(1, new Position(0, 0), Faction.PLAYER, 7, 0);
        Base full = new Base(2, new Position(1, 0), Faction.ENEMY, Integer.MAX_VALUE);
        world.addBase(disabled);
        world.addBase(full);
        new GameSimulation(world).update(2);
        assertEquals(7, disabled.getGarrison());
        assertEquals(Integer.MAX_VALUE, full.getGarrison());
    }
}
