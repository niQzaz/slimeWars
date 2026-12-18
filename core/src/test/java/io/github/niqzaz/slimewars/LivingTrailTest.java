package io.github.niqzaz.slimewars;

import io.github.niqzaz.slimewars.ai.EnemyAi;
import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.simulation.GameSimulation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LivingTrailTest {
    private static GameWorld world(boolean trails, Faction owner, Faction targetOwner, int defenders) {
        GameWorld world = new GameWorld(trails);
        world.addBase(new Base(1, new Position(0,0), owner, 100,0));
        world.addBase(new Base(2,new Position(100,0),targetOwner,defenders,0));
        world.addBase(new Base(3,new Position(800,0),owner == Faction.PLAYER ? Faction.ENEMY : Faction.PLAYER,100,0));
        return world;
    }

    private static Army send(GameWorld world, Faction owner, int from, int to, int units) {
        return new SendArmyCommand(owner,from,to,units).execute(world);
    }

    @Test
    void firstSuccessfulOrderCreatesDirectedTrailOnlyAtTailArrival() {
        GameWorld world = world(true,Faction.PLAYER,Faction.NEUTRAL,1);
        GameSimulation sim = new GameSimulation(world);
        Army first=send(world,Faction.PLAYER,1,2,6);
        assertFalse(first.isTrailBoosted());
        sim.update(.95);
        assertNull(world.getTrail(1,2));
        sim.step(); // first wave captures; tail is still marching
        assertEquals(Faction.PLAYER,world.getBase(2).getOwner());
        assertNull(world.getTrail(1,2));
        sim.update(.15);
        LivingTrail trail=world.getTrail(1,2);
        assertNotNull(trail);
        assertEquals(23,trail.createdTick());
        assertEquals(240,trail.remainingTicks(world.getTick()));
        assertEquals(5,world.getBase(2).getGarrison());
        assertNull(world.getTrail(2,1));
        assertEquals(1,world.getTrails().size());
        assertThrows(UnsupportedOperationException.class, ()->world.getTrails().clear());
    }

    @Test
    void sameRouteAcceleratesWholeOrderWithoutStackingOrRefreshingOnDispatch() {
        GameWorld world=world(true,Faction.PLAYER,Faction.PLAYER,10);
        GameSimulation sim=new GameSimulation(world);
        send(world,Faction.PLAYER,1,2,3);
        sim.update(1);
        LivingTrail before=world.getTrail(1,2);
        Army march=send(world,Faction.PLAYER,1,2,6);
        assertTrue(march.isTrailBoosted());
        assertEquals(125,march.getSpeed());
        assertEquals(before,world.getTrail(1,2));
        sim.update(.80);
        assertEquals(1,march.getResolvedWaves());
        assertEquals(before,world.getTrail(1,2));
        sim.update(.15);
        LivingTrail refreshed=world.getTrail(1,2);
        assertTrue(refreshed.createdTick()>before.createdTick());
        assertEquals(2,refreshed.level());
        assertEquals(320,refreshed.remainingTicks(world.getTick()));
        assertEquals(1,world.getTrails().size());
        Army third=send(world,Faction.PLAYER,1,2,3);
        assertTrue(third.isTrailBoosted());
        assertEquals(140,third.getSpeed());
        Army reverse=send(world,Faction.PLAYER,2,1,3);
        assertFalse(reverse.isTrailBoosted());
        assertEquals(100,reverse.getSpeed());
    }

    @Test
    void expiryIsExactAndDoesNotSlowAnAlreadyCommittedArmy() {
        GameWorld world=world(true,Faction.PLAYER,Faction.PLAYER,0);
        GameSimulation sim=new GameSimulation(world);
        send(world,Faction.PLAYER,1,2,3);
        sim.update(1);
        long expiry=world.getTrail(1,2).expiresTick();
        sim.update(11.95);
        assertEquals(expiry-1,world.getTick());
        assertEquals(1,world.getTrail(1,2).remainingTicks(world.getTick()));
        Army boosted=send(world,Faction.PLAYER,1,2,3);
        sim.step();
        assertEquals(expiry,world.getTick());
        assertNull(world.getTrail(1,2));
        assertEquals(125,boosted.getSpeed());
        Army standard=send(world,Faction.PLAYER,1,2,3);
        assertFalse(standard.isTrailBoosted());
        assertEquals(100,standard.getSpeed());
        sim.update(.75);
        assertTrue(boosted.isComplete());
        assertNotNull(world.getTrail(1,2));
    }

    @Test
    void equalOrLosingAttackCreatesNoRoute() {
        for(int defenders:new int[]{3,12}) {
            GameWorld world=world(true,Faction.PLAYER,Faction.ENEMY,defenders);
            send(world,Faction.PLAYER,1,2,3);
            new GameSimulation(world).update(1);
            assertEquals(Faction.ENEMY,world.getBase(2).getOwner());
            assertTrue(world.getTrails().isEmpty());
        }
    }

    @Test
    void eitherEndpointCaptureSeversRouteEvenIfImmediatelyRecaptured() {
        for (int id:new int[]{1,2}) {
            GameWorld world=world(true,Faction.PLAYER,Faction.PLAYER,20);
            GameSimulation sim=new GameSimulation(world);
            send(world,Faction.PLAYER,1,2,3);
            sim.update(1);
            assertNotNull(world.getTrail(1,2));
            Base b=world.getBase(id);
            b.capture(Faction.ENEMY,10);
            assertNull(world.getTrail(1,2));
            b.capture(Faction.PLAYER,20);
            assertNull(world.getTrail(1,2));
            assertTrue(world.getTrails().isEmpty());
            assertFalse(send(world,Faction.PLAYER,1,2,3).isTrailBoosted());
        }
    }

    @Test
    void sourceOwnershipChangeDuringMarchPreventsNewTrail() {
        GameWorld world=world(true,Faction.PLAYER,Faction.NEUTRAL,1);
        send(world,Faction.PLAYER,1,2,6);
        world.getBase(1).capture(Faction.ENEMY,5);
        world.getBase(1).capture(Faction.PLAYER,5);
        new GameSimulation(world).update(1.15);
        assertEquals(Faction.PLAYER,world.getBase(2).getOwner());
        assertTrue(world.getTrails().isEmpty());
    }

    @Test
    void laterSameTickCaptureInvalidatesEarlierCompletion() {
        GameWorld world = new GameWorld();
        world.addBase(new Base(1,new Position(0,0),Faction.PLAYER,2,0));
        world.addBase(new Base(2,new Position(100,0),Faction.PLAYER,0,0));
        world.addBase(new Base(3,new Position(200,0),Faction.ENEMY,3,0));
        // Both reach on tick 20. The friendly 2 earn a trail, then the hostile 3 capture.
        send(world,Faction.PLAYER,1,2,2);
        send(world,Faction.ENEMY,3,2,3);
        new GameSimulation(world).update(1);
        assertEquals(Faction.ENEMY,world.getBase(2).getOwner());
        assertEquals(1,world.getBase(2).getGarrison());
        assertNull(world.getTrail(1,2));
        assertNotNull(world.getTrail(3,2));
    }

    @Test
    void classicModeIsolatesTheFeatureAndWorldState() {
        GameWorld active=world(true,Faction.PLAYER,Faction.PLAYER,0);
        GameWorld classic=world(false,Faction.PLAYER,Faction.PLAYER,0);
        GameSimulation fast=new GameSimulation(active), slow=new GameSimulation(classic);
        send(active,Faction.PLAYER,1,2,3);
        send(classic,Faction.PLAYER,1,2,3);
        fast.update(1);slow.update(1);
        assertEquals(active.getBase(2).getGarrison(),classic.getBase(2).getGarrison());
        Army a=send(active,Faction.PLAYER,1,2,3), b=send(classic,Faction.PLAYER,1,2,3);
        fast.update(.8);slow.update(.8);
        assertTrue(a.isComplete());
        assertFalse(b.isComplete());
        assertEquals(6,active.getBase(2).getGarrison());
        assertEquals(3,classic.getBase(2).getGarrison());
        slow.update(.2);
        assertEquals(6,classic.getBase(2).getGarrison());
        assertTrue(classic.getTrails().isEmpty());
    }

    @Test
    void playerDispatchReportsBoostAndPauseFreezesExpiry() {
        GameWorld world=world(true,Faction.PLAYER,Faction.PLAYER,0);
        BattleSession session=new BattleSession(world);
        send(world,Faction.PLAYER,1,2,3);
        session.update(1);
        session.pause();
        session.update(100);
        assertEquals(240,world.getTrail(1,2).remainingTicks(session.getTick()));
        session.resume();
        assertEquals(BattleSession.Action.SENT_BOOSTED,session.dispatchFrom(1,2));
        assertTrue(world.getArmy(2).isTrailBoosted());
    }

    @Test
    void aiUsesSameBoostToReachDefenseBeforeAnUnboostedArmyCould() {
        GameWorld world=new GameWorld();
        world.addBase(new Base(1,new Position(0,0),Faction.ENEMY,50,0));
        world.addBase(new Base(2,new Position(100,0),Faction.ENEMY,2,0));
        world.addBase(new Base(3,new Position(100,90),Faction.PLAYER,100,0));
        send(world,Faction.ENEMY,1,2,3);
        new GameSimulation(world).update(1);
        assertEquals(Faction.ENEMY,world.getTrail(1,2).owner());
        send(world,Faction.PLAYER,3,2,20);
        Army reinforcement=new EnemyAi(new EnemyAi.Settings(0,40,8,2)).update(world,world.getTick());
        assertNotNull(reinforcement);
        assertEquals(2,reinforcement.getTargetBaseId());
        assertEquals(Faction.ENEMY,reinforcement.getOwner());
        assertTrue(reinforcement.isTrailBoosted());
        assertEquals(125,reinforcement.getSpeed());
    }

    @Test
    void trailStateIsDeterministicAcrossFramePartitioning() {
        GameWorld a=world(true,Faction.PLAYER,Faction.PLAYER,0);
        GameWorld b=world(true,Faction.PLAYER,Faction.PLAYER,0);
        GameSimulation first=new GameSimulation(a), second=new GameSimulation(b);
        send(a,Faction.PLAYER,1,2,12);send(b,Faction.PLAYER,1,2,12);
        first.update(1.5);
        for(int i=0;i<90;i++) second.update(1.0/60);
        assertEquals(a.getTrails(),b.getTrails());
        send(a,Faction.PLAYER,1,2,9);send(b,Faction.PLAYER,1,2,9);
        first.update(2);
        for(int i=0;i<288;i++) second.update(1.0/144);
        assertEquals(a.getTrails(),b.getTrails());
        assertEquals(a.getBase(2).getGarrison(),b.getBase(2).getGarrison());
        assertEquals(a.getTick(),b.getTick());
    }
}
