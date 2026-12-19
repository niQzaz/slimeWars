package io.github.niqzaz.slimewars.evolution;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.simulation.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class EvolutionTest {
    private static GameWorld world(boolean trails,Mutation... mutations){return new GameWorld(trails,new EvolutionRules(List.of(mutations)));}
    private static Base base(GameWorld world,int id,Faction faction,BaseRole role){
        Base base=new Base(id,new Position(id*50,100),faction,10,1,role);world.addBase(base);return base;
    }
    @Test void productionAndMovement(){
        GameWorld w=world(true,Mutation.REGENERATION,Mutation.SPORE_NURSERY);
        Base a=base(w,1,Faction.PLAYER,BaseRole.NURSERY),b=base(w,2,Faction.PLAYER,BaseRole.STANDARD),c=base(w,3,Faction.ENEMY,BaseRole.NURSERY);
        assertEquals(1.35*1.15*1.20,a.getProductionRate(),1e-12);
        assertEquals(1.15*.92,b.getProductionRate(),1e-12);
        assertEquals(1.35,c.getProductionRate(),1e-12);
        assertEquals(90,w.getDispatchSpeed(Faction.PLAYER,1,3,100),1e-12);
        assertEquals(100,w.getDispatchSpeed(Faction.ENEMY,3,1,100),1e-12);
        a.produce(1);assertEquals(11,a.getGarrison());assertEquals(a.getProductionRate(),a.copyForForecast().getProductionRate());
    }
    @Test void armorCarryAndOwnership(){
        GameWorld w=world(true,Mutation.LIVING_ARMOR);
        Base a=base(w,1,Faction.PLAYER,BaseRole.FORTRESS);
        assertEquals(.85*.9,a.getProductionRate(),1e-12);
        assertEquals(1,a.absorbHostileWave(1));assertEquals(0,a.absorbHostileWave(1));
        assertEquals(3,a.rawForDamage(2));assertEquals(2,a.copyForForecast().armorPeriod());
        a.capture(Faction.ENEMY,10);assertEquals(3,a.armorPeriod());assertEquals(0,a.getArmorCarry());assertEquals(.85,a.getProductionRate());
    }
    @Test void parasiteOnlyFirstCaptureAndForecast(){
        GameWorld w=world(true,Mutation.PARASITIC_PULSE);
        Base a=base(w,1,Faction.NEUTRAL,BaseRole.STANDARD);
        Base prediction=a.copyForForecast();
        CombatSystem.resolveWave(prediction,Faction.PLAYER,12);
        assertEquals(5,prediction.getGarrison());assertEquals(10,a.getGarrison());
        CombatSystem.resolveWave(a,Faction.PLAYER,12);
        assertEquals(5,a.getGarrison());assertEquals(.9,a.getProductionRate());
        CombatSystem.resolveWave(a,Faction.ENEMY,8);CombatSystem.resolveWave(a,Faction.PLAYER,5);
        assertEquals(2,a.getGarrison());assertEquals(2,a.copyForForecast().getGarrison());
    }
    @Test void trailDurationStackAndLockedSpeed(){
        GameWorld w=world(true,Mutation.NEURAL_NETWORK,Mutation.MOBILE_GEL);
        Base a=base(w,1,Faction.PLAYER,BaseRole.RELAY), b=base(w,2,Faction.PLAYER,BaseRole.STANDARD);
        Army march=w.sendArmy(Faction.PLAYER,1,2,2,100);
        assertEquals(112,w.getDispatchSpeed(Faction.PLAYER,1,2,100),1e-9);
        GameSimulation sim=new GameSimulation(w);sim.update(2);
        LivingTrail trail=w.getTrail(1,2);assertNotNull(trail);
        assertEquals(340,trail.lifetimeTicks()); // 12 + 4 Relay + 4 neural - 3 mobile
        assertEquals(125,w.getDispatchSpeed(Faction.PLAYER,1,2,100));
        Army boosted=w.sendArmy(Faction.PLAYER,1,2,6,100);
        assertTrue(boosted.isTrailBoosted());
        sim.update(3);assertEquals(2,w.getTrail(1,2).level());assertEquals(420,w.getTrail(1,2).lifetimeTicks());
        b.capture(Faction.ENEMY,10);assertNull(w.getTrail(1,2));assertEquals(112,w.getDispatchSpeed(Faction.PLAYER,1,2,100),1e-9);
        assertEquals(.92,a.getProductionRate(),1e-9);
    }
    @Test void classicIgnoresMutations(){
        GameWorld w=world(false,Mutation.REGENERATION,Mutation.LIVING_ARMOR);
        Base a=base(w,1,Faction.PLAYER,BaseRole.FORTRESS);
        assertEquals(.85,a.getProductionRate());assertEquals(3,a.armorPeriod());assertEquals(100,w.getDispatchSpeed(Faction.PLAYER,1,2,100));
        assertTrue(w.evolution().mutations().isEmpty());
    }
    private static BattleSession result(EvolutionRun run,boolean win){
        BattleSession s=run.newSession();
        Faction loser=win?Faction.ENEMY:Faction.PLAYER;
        for(Base b:s.getWorld().getBases())if(b.getOwner()==loser)b.capture(win?Faction.PLAYER:Faction.ENEMY,1);
        s.update(.05);assertEquals(win?MatchState.VICTORY:MatchState.DEFEAT,s.getState());return s;
    }
    @Test void runRoundTripAndNoDuplicateRewards(){
        for(long seed=-9;seed<=9;seed++){
            EvolutionRun first=EvolutionRun.start(seed,Difficulty.NORMAL).begin();
            assertEquals(first,EvolutionRun.decode(first.encode()));assertEquals(first,first.begin());assertFalse(first.expedition().control());
            EvolutionRun reward=first.finish(result(first,true));
            assertEquals(3,new HashSet<>(reward.offers()).size());
            assertEquals(reward.offers(),EvolutionRun.decode(reward.encode()).offers());
            assertThrows(IllegalStateException.class,reward::begin);
            Mutation chosen=reward.offers().get(0);
            EvolutionRun second=reward.choose(chosen).begin();
            assertTrue(second.expedition().control());assertEquals(List.of(chosen),second.mutations());
            assertThrows(IllegalStateException.class,()->second.choose(chosen));
            EvolutionRun reward2=second.finish(result(second,true));
            assertFalse(reward2.offers().contains(chosen));assertEquals(3,reward2.offers().size());
            EvolutionRun third=reward2.choose(null).begin();assertEquals(Expedition.Layout.SIEGE,third.expedition().layout());
            assertEquals(List.of(chosen),third.mutations());
            EvolutionRun complete=third.finish(result(third,true));
            assertEquals(3,complete.wins());assertEquals(EvolutionRun.Phase.COMPLETE,complete.phase());assertTrue(complete.offers().isEmpty());
            assertEquals(complete,EvolutionRun.decode(complete.encode()));
        }
    }
    @Test void failureAndMalformedCheckpoint(){
        EvolutionRun run=EvolutionRun.start(42,Difficulty.HARD).begin();
        EvolutionRun failed=run.finish(result(run,false));assertTrue(failed.finished());assertEquals(0,failed.wins());
        assertThrows(IllegalStateException.class,failed::begin);
        assertThrows(IllegalArgumentException.class,()->EvolutionRun.decode(run.encode().replaceFirst("1","2")));
        assertThrows(IllegalArgumentException.class,()->EvolutionRun.decode(run.encode()+"x"));
        assertThrows(IllegalArgumentException.class,()->new EvolutionRun(1,Difficulty.NORMAL,1,EvolutionRun.Phase.READY,List.of("bogus")));
    }
    @Test void framePartitionDeterminismWithMutations(){
        Expedition e=new Expedition(3);
        EvolutionRules rules=new EvolutionRules(List.of(Mutation.PARASITIC_PULSE,Mutation.MOBILE_GEL));
        BattleSession a=e.newSession(Difficulty.NORMAL,rules,3),b=e.newSession(Difficulty.NORMAL,rules,3);
        a.dispatchFrom(1,5);b.dispatchFrom(1,5);
        for(int i=0;i<300;i++){a.update(.05);b.update(.01);b.update(.04);}
        assertEquals(a.getTick(),b.getTick());
        for(Base x:a.getWorld().getBases()){
            Base y=b.getWorld().getBase(x.getId());
            assertEquals(x.getOwner(),y.getOwner());assertEquals(x.getGarrison(),y.getGarrison());assertEquals(x.getProductionProgress(),y.getProductionProgress());
        }
    }
    @Test void legalCommandPlaythrough(){
        EvolutionRun run=EvolutionRun.start(42,Difficulty.EASY);
        for(int stage=0;stage<3;stage++){
            run=run.begin();BattleSession victory=null;
            for(int cadence:new int[]{8,12,6,16,4,20,5,7,9,10,13,18,24}) {
                BattleSession s=run.newSession();
                for(int i=0;i<6000&&s.getState()==MatchState.RUNNING;i++){
                    if(i%cadence==0){
                        var order=LogisticsReferencePlayer.choose(s.getWorld(),s.expedition().control()?s.expedition().targetId():0);
                        if(order!=null){s.setShare(order.share());s.dispatchFrom(order.from(),order.to());}
                    }s.update(.05);
                }
                if(s.getState()==MatchState.VICTORY){victory=s;break;}
            }
            assertNotNull(victory,"Stage "+stage);
            System.out.println("Evolution legal victory stage "+(stage+1)+" ticks="+victory.getTick()+" mutations="+run.mutations());
            run=run.finish(victory);
            if(run.phase()==EvolutionRun.Phase.REWARD)run=run.choose(run.offers().get(0));
        }
        assertEquals(EvolutionRun.Phase.COMPLETE,run.phase());
    }
}
