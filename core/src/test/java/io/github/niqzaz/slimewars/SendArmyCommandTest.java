package io.github.niqzaz.slimewars;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SendArmyCommandTest {
    private GameWorld world;
    private Base source;
    private Base target;
    private Base neutral;

    @BeforeEach
    void setUp() {
        world = new GameWorld();
        source = new Base(1, new Position(0, 0), Faction.PLAYER, 20);
        target = new Base(2, new Position(30, 40), Faction.ENEMY, 10);
        neutral = new Base(3, new Position(50, 0), Faction.NEUTRAL, 5);
        world.addBase(source);
        world.addBase(target);
        world.addBase(neutral);
    }

    @Test
    void dispatchSubtractsUnitsAndCreatesArmyWithCorrectData() {
        Army army = new SendArmyCommand(Faction.PLAYER, 1, 2, 8, 50).execute(world);

        assertEquals(12, source.getGarrison());
        assertEquals(10, target.getGarrison());
        assertEquals(1, world.getArmies().size());
        assertSame(army, world.getArmy(army.getId()));
        assertEquals(1L, army.getId());
        assertEquals(Faction.PLAYER, army.getOwner());
        assertEquals(8, army.getSize());
        assertEquals(source.getPosition(), army.getStartPosition());
        assertEquals(source.getPosition(), army.getPosition());
        assertEquals(2, army.getTargetBaseId());
        assertEquals(target.getPosition(), army.getTargetPosition());
        assertEquals(50.0, army.getSpeed());
    }

    @Test
    void maySendEntireGarrisonAndEnemyMaySendItsOwnArmy() {
        Army playerArmy = new SendArmyCommand(Faction.PLAYER, 1, 3, 20).execute(world);
        Army enemyArmy = new SendArmyCommand(Faction.ENEMY, 2, 1, 10).execute(world);
        assertEquals(0, source.getGarrison());
        assertEquals(0, target.getGarrison());
        assertEquals(Faction.ENEMY, enemyArmy.getOwner());
        assertTrue(playerArmy.getId() < enemyArmy.getId());
        assertEquals(SendArmyCommand.DEFAULT_ARMY_SPEED, playerArmy.getSpeed());
    }

    @Test
    void invalidCommandsDoNotChangeWorldOrConsumeId() {
        List<SendArmyCommand> invalid = List.of(
            new SendArmyCommand(Faction.ENEMY, 1, 2, 1),
            new SendArmyCommand(Faction.PLAYER, 99, 2, 1),
            new SendArmyCommand(Faction.PLAYER, 1, 99, 1),
            new SendArmyCommand(Faction.PLAYER, 1, 1, 1),
            new SendArmyCommand(Faction.PLAYER, 1, 2, 21),
            new SendArmyCommand(Faction.PLAYER, 1, 2, 0),
            new SendArmyCommand(Faction.PLAYER, 1, 2, -1),
            new SendArmyCommand(Faction.NEUTRAL, 3, 2, 1),
            new SendArmyCommand(null, 1, 2, 1),
            new SendArmyCommand(Faction.PLAYER, 1, 2, 1, 0),
            new SendArmyCommand(Faction.PLAYER, 1, 2, 1, -1),
            new SendArmyCommand(Faction.PLAYER, 1, 2, 1, Double.NaN),
            new SendArmyCommand(Faction.PLAYER, 1, 2, 1, Double.POSITIVE_INFINITY)
        );
        for (SendArmyCommand command : invalid) {
            assertThrows(IllegalArgumentException.class, () -> command.execute(world), command.toString());
            assertEquals(20, source.getGarrison());
            assertEquals(10, target.getGarrison());
            assertEquals(5, neutral.getGarrison());
            assertTrue(world.getArmies().isEmpty());
        }
        assertEquals(1L, new SendArmyCommand(Faction.PLAYER, 1, 2, 1).execute(world).getId());
    }

    @Test
    void repeatedOrdersValidateAgainstCurrentGarrison() {
        new SendArmyCommand(Faction.PLAYER, 1, 2, 15).execute(world);
        assertThrows(IllegalArgumentException.class,
            () -> new SendArmyCommand(Faction.PLAYER, 1, 2, 6).execute(world));
        assertEquals(5, source.getGarrison());
        assertEquals(1, world.getArmies().size());
    }

    @Test
    void ownershipIsCheckedAtExecutionNotConstruction() {
        SendArmyCommand command = new SendArmyCommand(Faction.PLAYER, 1, 2, 1);
        source.capture(Faction.ENEMY, 5);
        assertThrows(IllegalArgumentException.class, () -> command.execute(world));
        assertEquals(5, source.getGarrison());
    }
}
