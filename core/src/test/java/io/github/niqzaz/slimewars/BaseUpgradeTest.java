package io.github.niqzaz.slimewars;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.simulation.GameSimulation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BaseUpgradeTest {
    private static Base base(Faction faction, int garrison) {
        return new Base(1, new Position(0, 0), faction, garrison);
    }

    @Test
    void exactThresholdsUpgradeImmediatelyWithoutSpendingUnits() {
        Base b = base(Faction.PLAYER, 49);
        assertEquals(BaseLevel.ONE, b.getLevel());
        b.addUnits(1);
        assertEquals(BaseLevel.TWO, b.getLevel());
        assertEquals(50, b.getGarrison());
        assertEquals(1.5, b.getProductionRate());
        b.addUnits(50);
        assertEquals(BaseLevel.THREE, b.getLevel());
        assertEquals(100, b.getGarrison());
        assertEquals(2.0, b.getProductionRate());
        b.addUnits(80);
        assertEquals(BaseLevel.FOUR, b.getLevel());
        assertEquals(180, b.getGarrison());
        assertEquals(2.5, b.getProductionRate());
        b.addUnits(200);
        assertEquals(BaseLevel.FOUR, b.getLevel());
        assertEquals(380, b.getGarrison());
    }

    @Test
    void levelIsRetainedWhenUnitsLeaveOrBattleKillsDefenders() {
        Base b = base(Faction.PLAYER, 100);
        b.removeUnits(98);
        assertEquals(BaseLevel.THREE, b.getLevel());
        assertEquals(2, b.getGarrison());
        b.removeUnits(2);
        b.addUnits(1);
        assertEquals(BaseLevel.THREE, b.getLevel());
        assertEquals(2.0, b.getProductionRate());
    }

    @Test
    void reinforcementCanEarnMultipleRanksAndBothFactionsUseSameRules() {
        GameWorld world = new GameWorld();
        Base target = new Base(2, new Position(1, 0), Faction.ENEMY, 45, 0);
        world.addBase(target);
        world.addBase(new Base(1, new Position(0, 0), Faction.ENEMY, 150, 0));
        new SendArmyCommand(Faction.ENEMY, 1, 2, 140).execute(world);
        new GameSimulation(world).update(3.5);
        assertEquals(185, target.getGarrison());
        assertEquals(BaseLevel.FOUR, target.getLevel());
        assertEquals(0.0, target.getProductionRate());
    }

    @Test
    void reachingThresholdByProductionChangesRateAfterTheQualifyingTick() {
        GameWorld world = new GameWorld();
        Base b = base(Faction.PLAYER, 49);
        world.addBase(b);
        GameSimulation simulation = new GameSimulation(world);
        simulation.update(.95);
        assertEquals(BaseLevel.ONE, b.getLevel());
        assertEquals(49, b.getGarrison());
        simulation.step();
        assertEquals(BaseLevel.TWO, b.getLevel());
        assertEquals(50, b.getGarrison());
        simulation.update(2);
        assertEquals(53, b.getGarrison());
        assertEquals(0.0, b.getProductionProgress(), 1e-10);
    }

    @Test
    void neutralNeverUpgradesOrProducesUntilCaptured() {
        Base b = base(Faction.NEUTRAL, 180);
        b.addUnits(15);
        b.produce(100);
        assertEquals(BaseLevel.ONE, b.getLevel());
        assertEquals(195, b.getGarrison());
        assertEquals(0, b.getProductionRate());
        b.capture(Faction.PLAYER, 100);
        assertEquals(BaseLevel.THREE, b.getLevel());
        assertEquals(100, b.getGarrison());
    }

    @Test
    void captureResetsLevelToSurvivorsThresholdAndProgress() {
        Base b = base(Faction.ENEMY, 180);
        b.produce(.2);
        assertEquals(.5, b.getProductionProgress(), 1e-10);
        b.capture(Faction.PLAYER, 9);
        assertEquals(BaseLevel.ONE, b.getLevel());
        assertEquals(9, b.getGarrison());
        assertEquals(0, b.getProductionProgress());
        assertEquals(1, b.getProductionRate());
    }

    @Test
    void upgradeDoesNotLoseFractionalProduction() {
        Base b = base(Faction.PLAYER, 49);
        b.produce(.5);
        b.addUnits(1);
        b.produce(1);
        assertEquals(52, b.getGarrison());
        assertEquals(0, b.getProductionProgress(), 1e-10);
    }

    @Test
    void upgradeDeterministicAcrossFramePartitions() {
        GameWorld a = new GameWorld(), b = new GameWorld();
        Base x = base(Faction.PLAYER, 49), y = base(Faction.PLAYER, 49);
        a.addBase(x);
        b.addBase(y);
        GameSimulation one = new GameSimulation(a), two = new GameSimulation(b);
        one.update(110);
        for (int i = 0; i < 6600; i++) two.update(1.0 / 60);
        assertEquals(one.getTick(), two.getTick());
        assertEquals(x.getLevel(), y.getLevel());
        assertEquals(x.getGarrison(), y.getGarrison());
        assertEquals(x.getProductionProgress(), y.getProductionProgress());
        assertEquals(BaseLevel.FOUR, x.getLevel());
    }

    @Test
    void upgradesDoNotOverflowLargeRatesOrCounts() {
        Base b = new Base(1, new Position(0, 0), Faction.PLAYER, Integer.MAX_VALUE - 1, Double.MAX_VALUE);
        assertTrue(Double.isFinite(b.getProductionRate()));
        b.produce(2);
        assertEquals(Integer.MAX_VALUE, b.getGarrison());
        assertTrue(Double.isFinite(b.getProductionProgress()));
    }
}
