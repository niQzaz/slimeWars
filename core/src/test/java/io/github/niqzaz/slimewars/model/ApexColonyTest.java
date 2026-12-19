package io.github.niqzaz.slimewars.model;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.evolution.EvolutionRules;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.simulation.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ApexColonyTest {
    private GameWorld world(ApexColony.Kind kind){
        GameWorld w=new GameWorld();
        w.addBase(new Base(1,new Position(0,0),Faction.PLAYER,200,0));
        w.addBase(new Base(7,new Position(1,0),Faction.ENEMY,10,0,BaseRole.RELAY));
        w.addBase(new Base(8,new Position(2,0),Faction.ENEMY,10,0,BaseRole.RELAY));
        w.addBase(new Base(9,new Position(3,0),Faction.ENEMY,30,0));
        w.addBase(new Base(10,new Position(4,0),Faction.ENEMY,1,0));
        w.configureApex(kind);return w;
    }
    private void capture(GameWorld w,int id){CombatSystem.resolveWave(w.getBase(id),Faction.PLAYER,40);}
    private void ticks(GameWorld w,int n){new GameSimulation(w).update(n*.05);}
    private void send(GameWorld w,int from,int to,int count){
        w.sendArmy(Faction.PLAYER,from,to,count,100);ticks(w,20);
    }
    @Test void shieldBlocksEvenHugeWavesButAllowsFriendlyReinforcement(){
        GameWorld w=world(ApexColony.Kind.SYMBIONT);Base core=w.getBase(9);
        assertTrue(core.isShielded());assertEquals(0,core.previewHostileDamage(Integer.MAX_VALUE));
        assertEquals(Long.MAX_VALUE,core.rawForDamage(1));
        w.sendArmy(Faction.PLAYER,1,9,200,100);ticks(w,100);
        assertEquals(30,core.getGarrison());assertTrue(w.getArmies().isEmpty());
        CombatSystem.resolveWave(core,Faction.ENEMY,7);assertEquals(37,core.getGarrison());
        assertTrue(core.copyForForecast().isShielded());assertEquals(0,core.copyForForecast().previewHostileDamage(1000));
    }
    @Test void symbiontNeedsBothThenExactlyFortyTicks(){
        GameWorld w=world(ApexColony.Kind.SYMBIONT);
        capture(w,7);ticks(w,100);assertEquals(ApexColony.Phase.SHIELDED,w.apex().phase());
        capture(w,8);ticks(w,39);assertEquals(39,w.apex().chargeTicks());assertTrue(w.getBase(9).isShielded());
        ticks(w,1);assertEquals(ApexColony.Phase.EXPOSED,w.apex().phase());assertFalse(w.getBase(9).isShielded());
        CombatSystem.resolveWave(w.getBase(9),Faction.PLAYER,31);ticks(w,1);
        assertEquals(ApexColony.Phase.DEFEATED,w.apex().phase());
    }
    @Test void interruptionResetsUnsealingAndRestoresShieldAfterExposure(){
        GameWorld w=world(ApexColony.Kind.SYMBIONT);capture(w,7);capture(w,8);ticks(w,25);
        w.getBase(8).capture(Faction.ENEMY,1);ticks(w,1);assertEquals(0,w.apex().chargeTicks());
        capture(w,8);ticks(w,40);assertFalse(w.getBase(9).isShielded());
        w.getBase(7).capture(Faction.ENEMY,1);ticks(w,1);assertTrue(w.getBase(9).isShielded());assertEquals(0,w.apex().chargeTicks());
    }
    @Test void pulsarRequiresAnEarnedLevelTwoFeederTrailAndExpires(){
        GameWorld w=world(ApexColony.Kind.PULSAR);
        capture(w,7);capture(w,8);ticks(w,60);
        assertTrue(w.getBase(9).isShielded());assertFalse(w.apex().conducting(w));
        send(w,1,7,6);assertEquals(1,w.getTrail(1,7).level());ticks(w,40);
        assertTrue(w.getBase(9).isShielded());
        send(w,1,7,6);assertEquals(2,w.getTrail(1,7).level());
        ticks(w,40);assertEquals(ApexColony.Phase.EXPOSED,w.apex().phase());
        ticks(w,400);assertTrue(w.getBase(9).isShielded());assertFalse(w.apex().conducting(w));
    }
    @Test void pulsarCanUseOneFeederAndEitherDirection(){
        GameWorld w=world(ApexColony.Kind.PULSAR);capture(w,8);
        send(w,8,1,6);send(w,8,1,6);ticks(w,40);
        assertEquals(1,w.apex().feeders(w));assertFalse(w.getBase(9).isShielded());
        w.getBase(8).capture(Faction.ENEMY,2);ticks(w,1);assertTrue(w.getBase(9).isShielded());
    }
    @Test void unrelatedTierTwoTrailCannotDisruptPulsar(){
        GameWorld w=world(ApexColony.Kind.PULSAR);capture(w,7);capture(w,10);
        send(w,1,10,6);send(w,1,10,6);ticks(w,80);
        assertTrue(w.hasTrailAtLevel(Faction.PLAYER,2));assertTrue(w.getBase(9).isShielded());
    }
    @Test void shieldUpdateAtTickBoundaryIsDeterministicAndPauseFreezes(){
        GameWorld w=world(ApexColony.Kind.SYMBIONT);capture(w,7);capture(w,8);
        BattleSession s=new BattleSession(w,null,new Expedition(3),5,5,ExpeditionObjective.APEX_SYMBIONT);
        s.update(.5);s.pause();s.update(100);assertEquals(10,w.apex().chargeTicks());s.resume();s.update(1.5);
        assertFalse(w.getBase(9).isShielded());assertEquals(40,s.getTick());assertEquals(MatchState.RUNNING,s.getState());
        w.sendArmy(Faction.PLAYER,1,9,100,100);s.update(20);
        assertEquals(MatchState.VICTORY,s.getState());assertEquals(Faction.ENEMY,w.getBase(10).getOwner());
    }
    @Test void bossArenaOnlyForFinaleAndNeverChangesOldSector(){
        Expedition e=new Expedition(3);
        assertNull(e.newWorld().apex());
        assertThrows(IllegalArgumentException.class,()->e.newSession(Difficulty.EASY,EvolutionRules.NONE,3,5,false,BiomeRule.FOREST,ExpeditionObjective.APEX_PULSAR));
        for(Difficulty d:Difficulty.values()){
            BattleSession s=e.newSession(d,EvolutionRules.NONE,5,5,false,BiomeRule.FOREST,ExpeditionObjective.APEX_PULSAR);
            assertEquals(ApexColony.Kind.PULSAR,s.getWorld().apex().kind());
            assertTrue(s.getWorld().getBase(9).isShielded());assertEquals(0,e.medals(s));
        }
    }
    @Test void ordinaryModesAndInvalidConfigurationKeepOriginalRules(){
        GameWorld classic=new GameWorld(false);
        assertThrows(IllegalStateException.class,()->classic.configureApex(ApexColony.Kind.PULSAR));
        GameWorld w=world(ApexColony.Kind.PULSAR);
        assertThrows(IllegalStateException.class,()->w.configureApex(ApexColony.Kind.SYMBIONT));
        assertThrows(IllegalArgumentException.class,()->new BattleSession(w));
        Base b=new Base(1,new Position(0,0),Faction.ENEMY,10,0);
        CombatSystem.resolveWave(b,Faction.PLAYER,11);assertEquals(Faction.PLAYER,b.getOwner());
    }
}
