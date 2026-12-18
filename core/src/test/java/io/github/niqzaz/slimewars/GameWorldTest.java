package io.github.niqzaz.slimewars;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.simulation.GameSimulation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameWorldTest {
    @Test
    void rejectsDuplicateBaseIdsAndProtectsCollections() {
        GameWorld world = new GameWorld();
        Base base = new Base(1, new Position(0, 0), Faction.PLAYER, 10);
        world.addBase(base);
        assertThrows(IllegalArgumentException.class, () ->
            world.addBase(new Base(1, new Position(1, 1), Faction.ENEMY, 3)));
        assertSame(base, world.getBase(1));
        assertThrows(UnsupportedOperationException.class, () -> world.getBases().clear());
        assertThrows(UnsupportedOperationException.class, () -> world.getArmies().clear());
    }

    @Test
    void invalidModelMutationsCannotCreateNegativeGarrison() {
        assertThrows(IllegalArgumentException.class,
            () -> new Base(1, new Position(0, 0), Faction.PLAYER, -1));
        Base base = new Base(1, new Position(0, 0), Faction.PLAYER, 5);
        assertThrows(IllegalArgumentException.class, () -> base.removeUnits(6));
        assertThrows(IllegalArgumentException.class, () -> base.removeUnits(-1));
        assertThrows(IllegalArgumentException.class, () -> base.addUnits(-1));
        assertThrows(IllegalArgumentException.class, () -> base.capture(Faction.ENEMY, 0));
        assertEquals(5, base.getGarrison());
        assertEquals(Faction.PLAYER, base.getOwner());
    }

    @Test
    void armiesReceiveWorldLocalIdsNeverReusedAfterArrival() {
        GameWorld first = smallWorld();
        GameWorld second = smallWorld();
        SendArmyCommand command = new SendArmyCommand(Faction.PLAYER, 1, 2, 1);
        assertEquals(1L, command.execute(first).getId());
        assertEquals(1L, command.execute(second).getId());
        new GameSimulation(first).step();
        assertTrue(first.getArmies().isEmpty());
        assertEquals(2L, command.execute(first).getId());
    }

    private GameWorld smallWorld() {
        GameWorld world = new GameWorld();
        world.addBase(new Base(1, new Position(0, 0), Faction.PLAYER, 10));
        world.addBase(new Base(2, new Position(1, 0), Faction.NEUTRAL, 0));
        return world;
    }
}
