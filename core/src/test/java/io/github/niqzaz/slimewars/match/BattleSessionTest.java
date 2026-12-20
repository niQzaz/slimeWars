package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.model.Army;
import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.Faction;
import io.github.niqzaz.slimewars.model.GameWorld;
import io.github.niqzaz.slimewars.model.Position;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static io.github.niqzaz.slimewars.match.BattleSession.Action.*;

class BattleSessionTest {
    @Test
    void canOnlySelectThePlayersOwnBase() {
        BattleSession session = new BattleSession(LevelFactory.createPrototype());
        assertEquals(NOT_OWNED, session.clickBase(3));
        assertEquals(NOT_OWNED, session.clickBase(5));
        assertNull(session.getSelectedBase());
        assertEquals(SELECTED, session.clickBase(1));
        assertEquals(1, session.getSelectedBase().getId());
        assertEquals(22, session.getSelectedSendSize());
    }

    @Test
    void leftClickSourceThenTargetSendsDefaultHalfAndClearsSelection() {
        BattleSession session = new BattleSession(LevelFactory.createPrototype());
        assertEquals(SELECTED, session.clickAt(session.getWorld().getBase(1).getPosition()));
        assertEquals(SENT, session.clickAt(session.getWorld().getBase(5).getPosition()));
        assertEquals(23, session.getWorld().getBase(1).getGarrison());
        Army army = session.getWorld().getArmy(1);
        assertEquals(22, army.getSize());
        assertEquals(5, army.getTargetBaseId());
        assertNull(session.getSelectedBase());
    }

    @Test
    void shareCanBeChangedBeforeDispatchAndFriendlyTargetIsSupported() {
        BattleSession session = new BattleSession(LevelFactory.createPrototype());
        session.clickBase(1);
        session.setShare(DispatchShare.QUARTER);
        assertEquals(11, session.getSelectedSendSize());
        session.setShare(DispatchShare.ALL);
        assertEquals(45, session.getSelectedSendSize());
        assertEquals(SENT, session.clickBase(2));
        assertEquals(0, session.getWorld().getBase(1).getGarrison());
        assertEquals(45, session.getWorld().getArmy(1).getSize());
        assertEquals(2, session.getWorld().getArmy(1).getTargetBaseId());
    }

    @Test
    void clickingSameBaseBlankMapOrCancellingDoesNotDispatch() {
        BattleSession session = new BattleSession(LevelFactory.createPrototype());
        session.clickBase(1);
        assertEquals(UPGRADE_STARTED, session.clickBase(1));
        assertEquals(30,session.getWorld().getBase(1).getGarrison());
        assertTrue(session.getWorld().getBase(1).isConstructing());
        assertNull(session.getSelectedBase());
        session.clickBase(2);
        assertEquals(NO_BASE, session.clickAt(new Position(30, 150)));
        assertNull(session.getSelectedBase());
        session.clickBase(1);
        session.cancelSelection();
        assertNull(session.getSelectedBase());
        assertTrue(session.getWorld().getArmies().isEmpty());
    }

    @Test
    void clickingBaseOnHitBoundarySelectsIt() {
        BattleSession session = new BattleSession(LevelFactory.createPrototype());
        Position center = session.getWorld().getBase(1).getPosition();
        assertEquals(SELECTED, session.clickAt(new Position(center.x() + LevelFactory.BASE_RADIUS, center.y())));
        session.cancelSelection();
        assertEquals(NO_BASE, session.clickAt(new Position(center.x() + LevelFactory.BASE_RADIUS + 0.1, center.y())));
    }

    @Test
    void emptySourceWaitsForProductionAndNeverCreatesZeroSizeArmy() {
        BattleSession session = new BattleSession(LevelFactory.createPrototype());
        Base source = session.getWorld().getBase(1);
        source.removeUnits(source.getGarrison());
        session.clickBase(1);
        assertEquals(NO_UNITS, session.clickBase(5));
        assertEquals(1, session.getSelectedBase().getId());
        assertTrue(session.getWorld().getArmies().isEmpty());
        session.update(1.0);
        assertEquals(1, session.getSelectedSendSize());
        assertEquals(SENT, session.clickBase(5));
        assertEquals(1, session.getWorld().getArmy(1).getSize());
    }

    @Test
    void captureOfSelectedSourceClearsSelectionOnUpdate() {
        GameWorld world = new GameWorld();
        world.addBase(new Base(1, new Position(0, 0), Faction.PLAYER, 2, 0));
        world.addBase(new Base(2, new Position(1, 0), Faction.ENEMY, 10, 0));
        world.addBase(new Base(3, new Position(10, 0), Faction.PLAYER, 2, 0));
        BattleSession session = new BattleSession(world);
        session.clickBase(1);
        new SendArmyCommand(Faction.ENEMY, 2, 1, 4).execute(world);
        session.update(0.20);
        assertEquals(Faction.ENEMY, world.getBase(1).getOwner());
        assertEquals(MatchState.RUNNING, session.getState());
        assertNull(session.getSelectedBase());
    }

    @Test
    void sharesRoundDownButOneUnitCanAlwaysBeSentWithoutOverflow() {
        assertEquals(0, DispatchShare.QUARTER.unitsFrom(0));
        assertEquals(1, DispatchShare.QUARTER.unitsFrom(1));
        assertEquals(2, DispatchShare.QUARTER.unitsFrom(11));
        assertEquals(5, DispatchShare.HALF.unitsFrom(11));
        assertEquals(8, DispatchShare.THREE_QUARTERS.unitsFrom(11));
        assertEquals(11, DispatchShare.ALL.unitsFrom(11));
        assertEquals(Integer.MAX_VALUE, DispatchShare.ALL.unitsFrom(Integer.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> DispatchShare.HALF.unitsFrom(-1));
    }
}
