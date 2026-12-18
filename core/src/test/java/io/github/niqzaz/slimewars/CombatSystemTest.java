package io.github.niqzaz.slimewars;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.simulation.GameSimulation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CombatSystemTest {
    @Test
    void friendlyArrivalReinforcesGarrison() {
        assertCombat(Faction.PLAYER, 7, 5, Faction.PLAYER, 12);
    }

    @Test
    void strongerArmyCapturesEnemyBase() {
        assertCombat(Faction.ENEMY, 7, 10, Faction.PLAYER, 3);
    }

    @Test
    void strongerArmyCapturesNeutralBase() {
        assertCombat(Faction.NEUTRAL, 7, 10, Faction.PLAYER, 3);
    }

    @Test
    void weakerArmyIsDestroyedAndReducesDefenders() {
        assertCombat(Faction.ENEMY, 7, 5, Faction.ENEMY, 2);
    }

    @Test
    void equalForcesKeepDefendingOwnerAndZeroGarrison() {
        assertCombat(Faction.ENEMY, 7, 7, Faction.ENEMY, 0);
        assertCombat(Faction.NEUTRAL, 7, 7, Faction.NEUTRAL, 0);
    }

    @Test
    void emptyHostileBaseIsCapturedWithAllAttackersSurviving() {
        assertCombat(Faction.ENEMY, 0, 7, Faction.PLAYER, 7);
    }

    @Test
    void simultaneousArrivalsResolveByArmyIdAndUseUpdatedOwnership() {
        GameWorld world = new GameWorld();
        // Insert bases in a different order than their IDs.
        world.addBase(new Base(3, new Position(0, 0), Faction.NEUTRAL, 5, 0));
        world.addBase(new Base(2, new Position(1, 0), Faction.ENEMY, 8, 0));
        world.addBase(new Base(1, new Position(-1, 0), Faction.PLAYER, 7, 0));

        Army first = new SendArmyCommand(Faction.PLAYER, 1, 3, 7).execute(world);
        Army second = new SendArmyCommand(Faction.ENEMY, 2, 3, 8).execute(world);
        assertTrue(first.getId() < second.getId());

        GameSimulation simulation = new GameSimulation(world);
        simulation.step();
        // P's first three reduce neutral 5 to 2; E's first three capture with one.
        assertEquals(Faction.ENEMY, world.getBase(3).getOwner());
        assertEquals(1, world.getBase(3).getGarrison());
        assertEquals(2, world.getArmies().size());
        simulation.update(.30);
        // The next two pairs resolve in the same ID order, re-reading ownership.
        assertEquals(Faction.ENEMY, world.getBase(3).getOwner());
        assertEquals(2, world.getBase(3).getGarrison());
        assertTrue(world.getArmies().isEmpty());
    }

    @Test
    void arrivalsAreResolvedAgainstOwnershipAtArrivalNotAtDispatch() {
        GameWorld world = new GameWorld();
        Base target = new Base(2, new Position(1, 0), Faction.ENEMY, 7, 0);
        world.addBase(new Base(1, new Position(0, 0), Faction.PLAYER, 20, 0));
        world.addBase(target);
        new SendArmyCommand(Faction.PLAYER, 1, 2, 10).execute(world);
        new SendArmyCommand(Faction.PLAYER, 1, 2, 5).execute(world);
        new GameSimulation(world).update(.5);
        assertEquals(Faction.PLAYER, target.getOwner());
        assertEquals(8, target.getGarrison());
    }

    @Test
    void captureResetsProductionProgressOfPreviousOwner() {
        GameWorld world = new GameWorld();
        Base target = new Base(2, new Position(1, 0), Faction.ENEMY, 3);
        world.addBase(new Base(1, new Position(0, 0), Faction.PLAYER, 20, 0));
        world.addBase(target);
        GameSimulation simulation = new GameSimulation(world);
        simulation.update(0.5);
        assertEquals(0.5, target.getProductionProgress(), 1e-12);
        new SendArmyCommand(Faction.PLAYER, 1, 2, 10).execute(world);
        simulation.step();
        assertEquals(Faction.ENEMY, target.getOwner()); // equal first wave
        simulation.update(.15);
        assertEquals(Faction.PLAYER, target.getOwner());
        assertEquals(3, target.getGarrison());
        assertEquals(0.0, target.getProductionProgress());
        simulation.update(.30); // two final friendly waves
        assertEquals(7, target.getGarrison());
        simulation.update(.65);
        assertEquals(7, target.getGarrison());
        simulation.step();
        assertEquals(8, target.getGarrison());
    }

    @Test
    void productionOccursBeforeCombatInSameTick() {
        GameWorld world = new GameWorld();
        Base target = new Base(2, new Position(1, 0), Faction.ENEMY, 1);
        world.addBase(new Base(1, new Position(0, 0), Faction.PLAYER, 20, 0));
        world.addBase(target);
        GameSimulation simulation = new GameSimulation(world);
        simulation.update(0.95);
        new SendArmyCommand(Faction.PLAYER, 1, 2, 2).execute(world);
        simulation.step();
        assertEquals(Faction.ENEMY, target.getOwner());
        assertEquals(0, target.getGarrison());
    }

    private void assertCombat(Faction owner, int defenders, int attackers,
                              Faction expectedOwner, int expectedGarrison) {
        GameWorld world = new GameWorld();
        Base target = new Base(2, new Position(1, 0), owner, defenders, 0);
        world.addBase(new Base(1, new Position(0, 0), Faction.PLAYER, 20, 0));
        world.addBase(target);
        new SendArmyCommand(Faction.PLAYER, 1, 2, attackers).execute(world);
        new GameSimulation(world).update(.05 + (Army.waveCountFor(attackers)-1)*Army.WAVE_INTERVAL_SECONDS);
        assertEquals(expectedOwner, target.getOwner());
        assertEquals(expectedGarrison, target.getGarrison());
        assertEquals(20 - attackers, world.getBase(1).getGarrison());
        assertTrue(world.getArmies().isEmpty());
        assertTrue(world.getBases().stream().allMatch(base -> base.getGarrison() >= 0));
    }
}
