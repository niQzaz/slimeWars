package io.github.niqzaz.slimewars;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.simulation.GameSimulation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ArmyWaveTest {
    private static GameWorld world(int attackers, Faction defender, int defenders) {
        GameWorld world = new GameWorld();
        world.addBase(new Base(1, new Position(0,0), Faction.PLAYER, attackers, 0));
        world.addBase(new Base(2, new Position(100,0), defender, defenders, 0));
        return world;
    }

    @Test
    void waveSizeConservesAllUnitsIncludingIntegerLimit() {
        for (int count : new int[]{1,2,3,4,10,71,72,73,180,Integer.MAX_VALUE}) {
            GameWorld world = world(count, Faction.ENEMY, 0);
            Army a = new SendArmyCommand(Faction.PLAYER,1,2,count).execute(world);
            assertEquals(0, world.getBase(1).getGarrison());
            assertEquals(count, a.getInitialSize());
            assertTrue(a.getWaveCount() <= Army.MAX_WAVES);
            long sum = 0;
            for (int i=0;i<a.getWaveCount();i++) {
                assertTrue(a.getWaveSize(i)>0);
                sum += a.getWaveSize(i);
            }
            assertEquals(count,sum);
        }
    }

    @Test
    void hostileGarrisonFallsInStepsAndTailReinforcesAfterCapture() {
        GameWorld world = world(12, Faction.ENEMY, 5);
        Army a = new SendArmyCommand(Faction.PLAYER,1,2,12).execute(world);
        Base target = world.getBase(2);
        GameSimulation sim = new GameSimulation(world);
        sim.update(.95);
        assertEquals(5,target.getGarrison());
        sim.step(); // 3 arrive
        assertEquals(2,target.getGarrison());
        assertEquals(Faction.ENEMY,target.getOwner());
        assertEquals(9,a.getSize());
        assertEquals(1,target.getArrivalSerial());
        assertEquals(Faction.PLAYER,target.getLastArrivalFaction());
        sim.update(.15); // next 3 capture with 1
        assertEquals(1,target.getGarrison());
        assertEquals(Faction.PLAYER,target.getOwner());
        assertEquals(6,a.getSize());
        sim.update(.15);
        assertEquals(4,target.getGarrison());
        assertEquals(3,a.getSize());
        sim.update(.15);
        assertEquals(7,target.getGarrison());
        assertTrue(a.isComplete());
        assertEquals(0,a.getSize());
        assertEquals(4,target.getArrivalSerial());
        assertTrue(world.getArmies().isEmpty());
    }

    @Test
    void friendlyReinforcementAndNeutralAttackAlsoArriveGradually() {
        for (Faction faction : new Faction[]{Faction.PLAYER,Faction.NEUTRAL}) {
            GameWorld world = world(6, faction, 3);
            new SendArmyCommand(Faction.PLAYER,1,2,6).execute(world);
            GameSimulation sim = new GameSimulation(world);
            sim.update(1);
            Base b = world.getBase(2);
            assertEquals(faction,b.getOwner());
            assertEquals(faction == Faction.PLAYER ? 6 : 0,b.getGarrison());
            sim.update(.15);
            assertEquals(Faction.PLAYER,b.getOwner());
            assertEquals(faction == Faction.PLAYER ? 9 : 3,b.getGarrison());
        }
    }

    @Test
    void committedTailSurvivesSourceCapture() {
        GameWorld world = world(9, Faction.NEUTRAL, 5);
        Army a = new SendArmyCommand(Faction.PLAYER,1,2,9).execute(world);
        world.getBase(1).capture(Faction.ENEMY,5);
        new GameSimulation(world).update(1.3);
        assertTrue(a.isComplete());
        assertEquals(Faction.PLAYER,world.getBase(2).getOwner());
        assertEquals(4,world.getBase(2).getGarrison());
    }

    @Test
    void waveProgressAndEtaRespectIndividualLaunchDelay() {
        GameWorld world = world(9,Faction.ENEMY,20);
        Army a = new SendArmyCommand(Faction.PLAYER,1,2,9).execute(world);
        assertTrue(a.isWaveLaunched(0));
        assertFalse(a.isWaveLaunched(1));
        a.advance(.2);
        assertEquals(.2,a.getWaveProgress(0,0),1e-10);
        assertEquals(.05,a.getWaveProgress(1,0),1e-10);
        assertEquals(0,a.getWaveProgress(2,0));
        assertEquals(.8,a.getSecondsUntilNextArrival(),1e-10);
        assertEquals(3,a.getUnitsArrivingWithin(.8));
        assertEquals(6,a.getUnitsArrivingWithin(.95));
        assertEquals(9,a.getUnitsArrivingWithin(1.1));
        assertEquals(.2,a.getElapsedSeconds(),1e-10);
        assertEquals(0,a.takeArrivedWave());
    }

    @Test
    void largeMovementDeltaConsumesAllReadyWavesExactlyOnce() {
        GameWorld world = world(180,Faction.PLAYER,0);
        Army a = new SendArmyCommand(Faction.PLAYER,1,2,180).execute(world);
        a.advance(100);
        int sum=0,count=0,units;
        while((units=a.takeArrivedWave())!=0) {sum+=units;count++;}
        assertEquals(180,sum);
        assertEquals(Army.MAX_WAVES,count);
        assertEquals(0,a.takeArrivedWave());
        assertTrue(a.hasArrived());
    }

    @Test
    void pauseFreezesMarchAndPartialCombat() {
        GameWorld world=world(12,Faction.ENEMY,20);
        BattleSession session=new BattleSession(world);
        Army a=new SendArmyCommand(Faction.PLAYER,1,2,12).execute(world);
        session.update(1);
        session.pause();
        session.update(50);
        assertEquals(1,a.getResolvedWaves());
        assertEquals(17,world.getBase(2).getGarrison());
        session.resume();
        session.update(.15);
        assertEquals(2,a.getResolvedWaves());
        assertEquals(14,world.getBase(2).getGarrison());
    }
}
