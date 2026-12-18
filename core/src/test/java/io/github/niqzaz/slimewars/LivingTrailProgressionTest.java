package io.github.niqzaz.slimewars;

import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.simulation.GameSimulation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LivingTrailProgressionTest {
    private static GameWorld world(boolean enabled, Faction owner) {
        GameWorld w = new GameWorld(enabled);
        for (int i=1;i<=3;i++) w.addBase(new Base(i,new Position(i*100,0),owner,100,0));
        return w;
    }
    private static Army send(GameWorld w,int from,int to,int units) {
        return w.sendArmy(w.getBase(from).getOwner(),from,to,units,100);
    }
    private static void complete(GameSimulation sim, Army a) {
        while (!a.isComplete()) sim.step();
    }
    private static void level(GameWorld w,int expected,int bonus,long ticks) {
        LivingTrail t=w.getTrail(1,2);
        assertNotNull(t);
        assertEquals(expected,t.level());
        assertEquals(bonus,t.speedBonusPercent());
        assertEquals(ticks,t.remainingTicks(w.getTick()));
    }
    @Test void progressesOnlyAfterTailAndCapsForBothFactions() {
        for(Faction owner:new Faction[]{Faction.PLAYER,Faction.ENEMY}) {
            GameWorld w=world(true,owner); GameSimulation sim=new GameSimulation(w);
            complete(sim,send(w,1,2,6)); level(w,1,25,240);
            Army second=send(w,1,2,6);
            assertEquals(125,second.getSpeed()); level(w,1,25,240);
            sim.update(.8); assertFalse(second.isComplete()); assertEquals(1,w.getTrail(1,2).level());
            complete(sim,second); level(w,2,40,320);
            Army third=send(w,1,2,6);
            assertEquals(140,third.getSpeed());
            complete(sim,third); level(w,3,55,400);
            Army fourth=send(w,1,2,6);
            assertEquals(155,fourth.getSpeed(),1e-9);
            complete(sim,fourth); level(w,3,55,400);
            assertEquals(100,send(w,2,1,6).getSpeed());
        }
    }
    @Test void tinyOrdersCannotCreateOrMaintainProgress() {
        GameWorld w=world(true,Faction.PLAYER); GameSimulation sim=new GameSimulation(w);
        complete(sim,send(w,1,2,1)); assertNull(w.getTrail(1,2));
        complete(sim,send(w,1,2,6)); LivingTrail before=w.getTrail(1,2);
        for(int size=1;size<=5;size++) {
            complete(sim,send(w,1,2,size)); assertSame(before,w.getTrail(1,2));
        }
    }
    @Test void parallelArrivalsCannotPromoteMoreThanOncePerGeneration() {
        GameWorld w=world(true,Faction.PLAYER); GameSimulation sim=new GameSimulation(w);
        Army first=send(w,1,2,6), second=send(w,1,2,6);
        complete(sim,first); assertTrue(second.isComplete()); level(w,1,25,240);
        Army a=send(w,1,2,6), b=send(w,1,2,6);
        complete(sim,a); assertTrue(b.isComplete()); level(w,2,40,320);
    }
    @Test void expiredGenerationResetsToOneDespiteCommittedBoost() {
        GameWorld w=world(true,Faction.PLAYER); GameSimulation sim=new GameSimulation(w);
        complete(sim,send(w,1,2,6)); complete(sim,send(w,1,2,6));
        sim.update(15.95);
        Army a=send(w,1,2,6); assertEquals(140,a.getSpeed());
        sim.step(); assertNull(w.getTrail(1,2));
        complete(sim,a); level(w,1,25,240);
    }
    @Test void junctionCaptureDestroysBothDirectionsAndAllIncidentLinks() {
        GameWorld w=world(true,Faction.PLAYER); GameSimulation sim=new GameSimulation(w);
        complete(sim,send(w,1,2,6)); complete(sim,send(w,1,2,6));
        complete(sim,send(w,2,1,6)); complete(sim,send(w,2,3,6));
        assertEquals(4,w.networkImportance(2));
        w.getBase(2).capture(Faction.ENEMY,10);
        assertEquals(0,w.networkImportance(2)); assertTrue(w.getTrails().isEmpty());
        w.getBase(2).capture(Faction.PLAYER,10);
        complete(sim,send(w,1,2,6)); level(w,1,25,240);
    }
    @Test void aiUsesLevelTwoToBeatAnOtherwiseTooFastAttack() {
        GameWorld w=new GameWorld();
        w.addBase(new Base(1,new Position(0,0),Faction.ENEMY,70,0));
        w.addBase(new Base(2,new Position(100,0),Faction.ENEMY,0,0));
        w.addBase(new Base(3,new Position(100,75),Faction.PLAYER,100,0));
        GameSimulation sim=new GameSimulation(w);
        complete(sim,send(w,1,2,6)); complete(sim,send(w,1,2,6));
        send(w,3,2,30);
        Army response=new io.github.niqzaz.slimewars.ai.EnemyAi(
            new io.github.niqzaz.slimewars.ai.EnemyAi.Settings(0,40,8,2)).update(w,w.getTick());
        assertNotNull(response); assertEquals(2,response.getTargetBaseId());
        assertEquals(140,response.getSpeed()); assertEquals(40,response.getTrailBonusPercent());
        assertTrue(w.getBase(1).getGarrison()>=8);
    }
    @Test void classicNeverCreatesProgressOrNetworkValue() {
        GameWorld w=world(false,Faction.PLAYER); GameSimulation sim=new GameSimulation(w);
        for(int i=0;i<4;i++) {
            Army a=send(w,1,2,6); assertEquals(100,a.getSpeed()); complete(sim,a);
        }
        assertTrue(w.getTrails().isEmpty()); assertEquals(0,w.networkImportance(1));
    }
}
