package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.Faction;
import io.github.niqzaz.slimewars.model.GameWorld;
import io.github.niqzaz.slimewars.model.Position;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MatchStateTest {
    @Test
    void victoryDoesNotRequireCapturingRemainingNeutralBases() {
        GameWorld world = duel(20, 3);
        world.addBase(new Base(3, new Position(100, 0), Faction.NEUTRAL, 10));
        BattleSession session = new BattleSession(world);
        session.clickBase(1);
        session.clickBase(2);
        session.update(0.20);
        assertEquals(MatchState.VICTORY, session.getState());
        assertEquals(Faction.NEUTRAL, world.getBase(3).getOwner());
        assertNull(session.getSelectedBase());
    }

    @Test
    void defeatWhenLastPlayerBaseIsLostAndNoArmiesRemain() {
        GameWorld world = duel(2, 10);
        BattleSession session = new BattleSession(world);
        new SendArmyCommand(Faction.ENEMY, 2, 1, 5).execute(world);
        session.update(0.05);
        assertEquals(MatchState.DEFEAT, session.getState());
        assertEquals(Faction.ENEMY, world.getBase(1).getOwner());
    }

    @Test
    void lastTravellingEnemyArmyKeepsMatchRunningUntilResolved() {
        GameWorld world = duel(20, 3);
        new SendArmyCommand(Faction.ENEMY, 2, 1, 3, 0.1).execute(world);
        BattleSession session = new BattleSession(world);
        session.clickBase(1);
        session.clickBase(2);
        session.update(0.05);
        assertEquals(Faction.PLAYER, world.getBase(2).getOwner());
        assertEquals(MatchState.RUNNING, session.getState());
        session.update(10);
        assertEquals(MatchState.VICTORY, session.getState());
    }

    @Test
    void survivingPlayerArmyPreventsPrematureDefeat() {
        GameWorld world = duel(10, 20);
        world.addBase(new Base(3, new Position(100, 0), Faction.NEUTRAL, 1));
        BattleSession session = new BattleSession(world);
        new SendArmyCommand(Faction.PLAYER, 1, 3, 10, 100).execute(world);
        new SendArmyCommand(Faction.ENEMY, 2, 1, 5).execute(world);
        session.update(0.05);
        assertEquals(Faction.ENEMY, world.getBase(1).getOwner());
        assertEquals(MatchState.RUNNING, session.getState());
        session.update(0.95);
        assertEquals(Faction.PLAYER, world.getBase(3).getOwner());
        assertEquals(MatchState.RUNNING, session.getState());
    }

    @Test
    void decisiveTickStopsLargeFrameAndFutureUpdatesAndOrders() {
        BattleSession largeFrame = new BattleSession(duel(20, 3));
        BattleSession smallFrame = new BattleSession(duel(20, 3));
        for (BattleSession session : new BattleSession[] {largeFrame, smallFrame}) {
            session.clickBase(1);
            session.clickBase(2);
        }
        largeFrame.update(20);
        smallFrame.update(0.20);
        assertEquals(MatchState.VICTORY, largeFrame.getState());
        assertEquals(MatchState.VICTORY, smallFrame.getState());
        assertEquals(4L, largeFrame.getTick());
        assertEquals(smallFrame.getTick(), largeFrame.getTick());
        assertEquals(smallFrame.getWorld().getBase(2).getGarrison(),
            largeFrame.getWorld().getBase(2).getGarrison());
        int garrison = largeFrame.getWorld().getBase(1).getGarrison();
        largeFrame.update(60);
        assertEquals(4L, largeFrame.getTick());
        assertEquals(garrison, largeFrame.getWorld().getBase(1).getGarrison());
        assertEquals(BattleSession.Action.MATCH_OVER, largeFrame.clickBase(1));
    }

    @Test
    void bothFactionsAbsentIsADraw() {
        GameWorld world = new GameWorld();
        world.addBase(new Base(1, new Position(0, 0), Faction.NEUTRAL, 10));
        BattleSession session = new BattleSession(world);
        assertEquals(MatchState.DRAW, session.getState());
        session.update(1);
        assertEquals(0, session.getTick());
    }

    private GameWorld duel(int player, int enemy) {
        GameWorld world = new GameWorld();
        world.addBase(new Base(1, new Position(0, 0), Faction.PLAYER, player, 0));
        world.addBase(new Base(2, new Position(1, 0), Faction.ENEMY, enemy, 0));
        return world;
    }
}
