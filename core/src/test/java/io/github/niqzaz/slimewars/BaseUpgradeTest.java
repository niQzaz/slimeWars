package io.github.niqzaz.slimewars;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.simulation.GameSimulation;
import io.github.niqzaz.slimewars.ai.EnemyAi;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BaseUpgradeTest {
    private static Base base(Faction faction, int garrison) {
        return new Base(1, new Position(0, 0), faction, garrison);
    }
    @Test void exactPricesAreSpentOnceAndIncreaseProduction() {
        Base b = new Base(1,new Position(0,0),Faction.PLAYER,14,0);
        assertFalse(b.upgrade(Faction.PLAYER));
        b.addUnits(1);
        assertEquals(BaseLevel.ONE,b.getLevel());
        assertTrue(b.upgrade(Faction.PLAYER));
        assertEquals(0,b.getGarrison());
        assertTrue(b.isConstructing());
        b.produce(3.5);
        assertEquals(BaseLevel.TWO,b.getLevel());
        assertEquals(1.5,b.getLevel().getProductionMultiplier());
        b.addUnits(24);
        assertFalse(b.upgrade(Faction.PLAYER));
        b.addUnits(1);
        assertTrue(b.upgrade(Faction.PLAYER));
        assertEquals(0,b.getGarrison());
        assertTrue(b.isConstructing());
        b.produce(3.5);
        assertEquals(BaseLevel.THREE,b.getLevel());
        assertEquals(2,b.getLevel().getProductionMultiplier());
        b.addUnits(40);
        assertTrue(b.upgrade(Faction.PLAYER));
        assertEquals(0,b.getGarrison());
        assertTrue(b.isConstructing());
        b.produce(3.5);
        assertEquals(BaseLevel.FOUR,b.getLevel());
        assertEquals(2.5,b.getLevel().getProductionMultiplier());
        b.addUnits(200);
        assertFalse(b.upgrade(Faction.PLAYER));
        assertEquals(200,b.getGarrison());
    }
    @Test void upgradedLevelPersistsWhenUnitsLeaveOrAreDestroyed() {
        Base b=new Base(1,new Position(0,0),Faction.PLAYER,100,0);
        assertTrue(b.upgrade(Faction.PLAYER));b.produce(3.5);
        assertTrue(b.upgrade(Faction.PLAYER));b.produce(3.5);
        b.removeUnits(60);
        b.addUnits(1);
        assertEquals(BaseLevel.THREE,b.getLevel());
        assertEquals(1,b.getGarrison());
    }
    @Test void reinforcementAndProductionNeverUpgradeAutomatically() {
        GameWorld world=new GameWorld();
        Base target=new Base(2,new Position(1,0),Faction.ENEMY,45,0);
        world.addBase(target);world.addBase(new Base(1,new Position(0,0),Faction.ENEMY,150,0));
        new SendArmyCommand(Faction.ENEMY,1,2,140).execute(world);
        new GameSimulation(world).update(3.5);
        assertEquals(185,target.getGarrison());
        assertEquals(BaseLevel.ONE,target.getLevel());
        Base p=base(Faction.PLAYER,49);
        p.produce(200);
        assertEquals(249,p.getGarrison());assertEquals(BaseLevel.ONE,p.getLevel());
    }
    @Test void neutralAndOpponentCannotSpendPlayerUnits() {
        Base b=base(Faction.NEUTRAL,180);
        assertFalse(b.upgrade(Faction.NEUTRAL));assertFalse(b.upgrade(Faction.PLAYER));
        b.produce(100);assertEquals(180,b.getGarrison());
        b.capture(Faction.PLAYER,100);
        assertEquals(BaseLevel.ONE,b.getLevel());
        assertFalse(b.upgrade(Faction.ENEMY));
        assertEquals(100,b.getGarrison());
    }
    @Test void captureResetsPaidLevelAndFractionalProgress() {
        Base b=base(Faction.ENEMY,180);
        assertTrue(b.upgrade(Faction.ENEMY));b.produce(3.5);
        assertTrue(b.upgrade(Faction.ENEMY));b.produce(3.5);
        assertTrue(b.upgrade(Faction.ENEMY));
        b.produce(.2);assertTrue(b.isConstructing());
        b.capture(Faction.PLAYER,100);
        assertEquals(BaseLevel.ONE,b.getLevel());
        assertEquals(100,b.getGarrison());
        assertEquals(0,b.getProductionProgress());
        assertEquals(1,b.getProductionRate());
        assertFalse(b.isConstructing());
        b.produce(4);assertEquals(BaseLevel.ONE,b.getLevel());
    }
    @Test void upgradeKeepsFractionalProductionAndForecastLevel() {
        Base b=base(Faction.PLAYER,49);
        b.produce(.5);assertTrue(b.upgrade(Faction.PLAYER));
        assertEquals(34,b.getGarrison());
        Base copy=b.copyForForecast();
        assertEquals(BaseLevel.ONE,copy.getLevel());
        assertTrue(copy.isConstructing());
        copy.produce(3.5);
        assertEquals(BaseLevel.TWO,copy.getLevel());
        assertEquals(BaseLevel.ONE,b.getLevel());
        assertFalse(b.upgrade(Faction.PLAYER));
        b.produce(3.45);
        assertEquals(BaseLevel.ONE,b.getLevel());
        assertEquals(37,b.getGarrison());
        assertEquals(.95,b.getProductionProgress(),1e-10);
        b.produce(.05);
        assertEquals(BaseLevel.TWO,b.getLevel());
        assertEquals(38,b.getGarrison());
        assertEquals(0,b.getProductionProgress(),1e-10);
        b.produce(1);
        assertEquals(39,b.getGarrison());
        assertEquals(.5,b.getProductionProgress(),1e-10);
    }
    @Test void upgradeBeforeFixedStepDeterministicAcrossFramePartitions() {
        GameWorld a=new GameWorld(),b=new GameWorld();
        Base x=base(Faction.PLAYER,49),y=base(Faction.PLAYER,49);
        a.addBase(x);b.addBase(y);
        assertTrue(x.upgrade(Faction.PLAYER));assertTrue(y.upgrade(Faction.PLAYER));
        GameSimulation one=new GameSimulation(a),two=new GameSimulation(b);
        one.update(110);
        for(int i=0;i<6600;i++)two.update(1.0/60);
        assertEquals(one.getTick(),two.getTick());
        assertEquals(x.getLevel(),y.getLevel());
        assertEquals(x.getGarrison(),y.getGarrison());
        assertEquals(x.getProductionProgress(),y.getProductionProgress());
        assertEquals(BaseLevel.TWO,x.getLevel());
    }
    @Test void upgradedRateDoesNotOverflowLargeRatesOrCounts() {
        Base b=new Base(1,new Position(0,0),Faction.PLAYER,Integer.MAX_VALUE-1,Double.MAX_VALUE);
        assertTrue(b.upgrade(Faction.PLAYER));
        assertTrue(Double.isFinite(b.getProductionRate()));
        b.produce(2);
        assertEquals(Integer.MAX_VALUE,b.getGarrison());
        assertTrue(Double.isFinite(b.getProductionProgress()));
    }
    @Test void sessionChecksOwnershipPauseAndCostWithoutSendingArmy() {
        GameWorld w=new GameWorld();
        Base p=base(Faction.PLAYER,14);w.addBase(p);
        w.addBase(new Base(2,new Position(300,0),Faction.ENEMY,5));
        BattleSession s=new BattleSession(w);
        assertEquals(BattleSession.Action.UPGRADE_TOO_EXPENSIVE,s.upgradeBase(1));
        assertEquals(14,p.getGarrison());
        assertEquals(BattleSession.Action.NOT_OWNED,s.upgradeBase(2));
        s.pause();p.addUnits(1);
        assertEquals(BattleSession.Action.PAUSED,s.upgradeBase(1));
        s.resume();
        assertEquals(BattleSession.Action.UPGRADE_STARTED,s.upgradeBase(1));
        assertEquals(0,p.getGarrison());
        assertTrue(w.getArmies().isEmpty());
        s.update(1);
        s.pause();
        double remaining=p.getConstructionRemainingSeconds();
        s.update(100);
        assertEquals(remaining,p.getConstructionRemainingSeconds());
        s.resume();
        s.update(2.45);
        assertEquals(BaseLevel.ONE,p.getLevel());
        s.update(.05);
        assertEquals(BaseLevel.TWO,p.getLevel());
    }
    @Test void enemyInvestsOnlyWhenSafeAndPaysSameCost() {
        GameWorld w=new GameWorld();
        w.addBase(new Base(1,new Position(0,0),Faction.PLAYER,1000));
        Base enemy=new Base(2,new Position(900,0),Faction.ENEMY,45);
        w.addBase(enemy);
        EnemyAi ai=new EnemyAi(new EnemyAi.Settings(0,40,8,2));
        assertNull(ai.update(w,0));
        assertEquals(BaseLevel.ONE,enemy.getLevel());
        assertTrue(enemy.isConstructing());
        assertEquals(30,enemy.getGarrison());
        assertNull(ai.update(w,1));assertEquals(30,enemy.getGarrison());
        enemy.produce(3.5);
        new SendArmyCommand(Faction.PLAYER,1,2,100).execute(w);
        ai.update(w,40);
        assertEquals(BaseLevel.TWO,enemy.getLevel());
    }
}
