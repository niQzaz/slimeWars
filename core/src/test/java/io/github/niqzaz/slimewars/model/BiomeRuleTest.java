package io.github.niqzaz.slimewars.model;

import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.simulation.GameSimulation;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BiomeRuleTest {
    private static Base add(GameWorld w,int id,Faction f,BaseRole role){
        Base b=new Base(id,new Position(id*100,100),f,40,1,role);w.addBase(b);return b;
    }
    @Test void forestAddsLifetimeToBothFactionsAndStacksWithRelayAndMutation(){
        GameWorld w=new GameWorld(true,new EvolutionRules(List.of(Mutation.NEURAL_NETWORK)),BiomeRule.FOREST);
        add(w,1,Faction.PLAYER,BaseRole.RELAY);add(w,2,Faction.PLAYER,BaseRole.STANDARD);
        add(w,3,Faction.ENEMY,BaseRole.RELAY);add(w,4,Faction.ENEMY,BaseRole.STANDARD);
        w.sendArmy(Faction.PLAYER,1,2,2,100);w.sendArmy(Faction.ENEMY,3,4,2,100);
        GameSimulation sim=new GameSimulation(w);sim.update(2);
        LivingTrail p=w.getTrail(1,2),e=w.getTrail(3,4);
        assertNotNull(p);assertNotNull(e);
        assertEquals(480,p.lifetimeTicks());assertEquals(400,e.lifetimeTicks());
        w.sendArmy(Faction.PLAYER,1,2,6,100);w.sendArmy(Faction.ENEMY,3,4,6,100);sim.update(2);
        assertEquals(2,w.getTrail(1,2).level());assertEquals(560,w.getTrail(1,2).lifetimeTicks());
        assertEquals(2,w.getTrail(3,4).level());assertEquals(480,w.getTrail(3,4).lifetimeTicks());
        w.getBase(2).capture(Faction.ENEMY,1);assertNull(w.getTrail(1,2));
        sim.update(30);assertNull(w.getTrail(3,4));
    }
    @Test void iceChangesUnboostedDispatchOnlyAndTravelSpeedIsLocked(){
        GameWorld w=new GameWorld(true,new EvolutionRules(List.of(Mutation.REGENERATION)),BiomeRule.ICE);
        add(w,1,Faction.PLAYER,BaseRole.STANDARD);add(w,2,Faction.PLAYER,BaseRole.STANDARD);
        add(w,3,Faction.ENEMY,BaseRole.STANDARD);add(w,4,Faction.ENEMY,BaseRole.STANDARD);
        assertEquals(76.5,w.getDispatchSpeed(Faction.PLAYER,1,2,100),1e-9);
        assertEquals(85,w.getDispatchSpeed(Faction.ENEMY,3,4,100),1e-9);
        Army p=w.sendArmy(Faction.PLAYER,1,2,2,100),e=w.sendArmy(Faction.ENEMY,3,4,2,100);
        assertEquals(76.5,p.getSpeed(),1e-9);assertEquals(85,e.getSpeed(),1e-9);
        GameSimulation sim=new GameSimulation(w);sim.update(2);
        assertEquals(125,w.getDispatchSpeed(Faction.PLAYER,1,2,100),1e-9);
        assertEquals(125,w.getDispatchSpeed(Faction.ENEMY,3,4,100),1e-9);
        Army boosted=w.sendArmy(Faction.PLAYER,1,2,6,100);
        w.getBase(2).capture(Faction.ENEMY,1);assertNull(w.getTrail(1,2));
        assertEquals(125,boosted.getSpeed(),1e-9);
        assertEquals(76.5,w.getDispatchSpeed(Faction.PLAYER,1,2,100),1e-9);
    }
    @Test void crystalRelayProductionIsSymmetricAndCopiedIntoForecast(){
        GameWorld w=new GameWorld(true,new EvolutionRules(List.of(Mutation.REGENERATION)),BiomeRule.CRYSTAL);
        Base p=add(w,1,Faction.PLAYER,BaseRole.RELAY),e=add(w,2,Faction.ENEMY,BaseRole.RELAY);
        Base normal=add(w,3,Faction.ENEMY,BaseRole.STANDARD),neutral=add(w,4,Faction.NEUTRAL,BaseRole.RELAY);
        assertEquals(e.getLevel().getProductionMultiplier()*1.25,e.getProductionRate(),1e-9);
        assertEquals(p.getLevel().getProductionMultiplier()*1.25*1.15,p.getProductionRate(),1e-9);
        assertEquals(normal.getLevel().getProductionMultiplier(),normal.getProductionRate(),1e-9);
        assertEquals(0,neutral.getProductionRate());
        Base forecast=p.copyForForecast();assertEquals(p.getProductionRate(),forecast.getProductionRate());
        p.capture(Faction.ENEMY,10);forecast.capture(Faction.ENEMY,10);
        assertEquals(1.25,p.getProductionRate(),1e-9);assertEquals(p.getProductionRate(),forecast.getProductionRate());
        p.produce(.8);forecast.produce(.8);assertEquals(11,p.getGarrison());assertEquals(p.getGarrison(),forecast.getGarrison());
    }
    @Test void classicAndLegacyRemainNeutral(){
        GameWorld classic=new GameWorld(false,new EvolutionRules(List.of(Mutation.REGENERATION)),BiomeRule.ICE);
        Base base=add(classic,1,Faction.PLAYER,BaseRole.RELAY);add(classic,2,Faction.PLAYER,BaseRole.STANDARD);
        assertEquals(BiomeRule.NONE,classic.biome());assertEquals(100,classic.getDispatchSpeed(Faction.PLAYER,1,2,100));
        assertEquals(base.getLevel().getProductionMultiplier(),base.getProductionRate(),1e-9);
        assertEquals(BiomeRule.NONE,new GameWorld().biome());
    }
}
