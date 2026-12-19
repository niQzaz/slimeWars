package io.github.niqzaz.slimewars.evolution;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class RouteRunTest {
    private static RouteRun resolve(RouteRun r,boolean won){
        r=r.begin();BattleSession b=r.newSession();
        for(Base base:b.getWorld().getBases())if(base.getOwner()==(won?Faction.ENEMY:Faction.PLAYER))
            base.capture(won?Faction.PLAYER:Faction.ENEMY,1);
        b.update(.05);
        assertEquals(won?MatchState.VICTORY:MatchState.DEFEAT,b.getState());
        return r.finish(b);
    }
    private static RouteRun restored(RouteRun r){
        RouteRun copy=RouteRun.decode(r.encode());
        assertEquals(r,copy);assertEquals(r.nodes(),copy.nodes());assertEquals(r.mutations(),copy.mutations());
        assertEquals(r.branches(),copy.branches());assertEquals(r.offers(),copy.offers());
        return copy;
    }
    @Test void allBranchesForHundredSeedsCompleteWithoutDuplicates(){
        for(long seed=-50;seed<50;seed++)for(int path=0;path<8;path++){
            RouteRun r=RouteRun.start(seed,Difficulty.values()[Math.floorMod((int)seed,3)]);
            Set<BiomeRule> biomes=new HashSet<>();
            for(int stage=0;stage<5;stage++){
                biomes.add(r.biome());
                assertEquals(stage==2?ExpeditionObjective.DUAL_RELAY:ExpeditionObjective.legacy(r.expedition()),r.objective());
                assertEquals(stage,r.stage());assertEquals(stage,r.wins());
                assertEquals(stage==1||stage==3,r.expedition().control());
                r=restored(r.begin());assertEquals(r,r.begin());assertEquals(5,r.newSession().evolutionStages());
                r=restored(resolve(r,true));
                if(stage==4)break;
                assertEquals(r.node().elite()?3:2,r.offers().size());
                assertEquals(r.offers().size(),new HashSet<>(r.offers()).size());
                assertTrue(Collections.disjoint(r.mutations(),r.offers()));
                Mutation offered=r.offers().get(0);
                List<Mutation> old=r.mutations();
                r=restored(r.choose(offered));assertTrue(r.mutations().contains(offered));assertTrue(r.mutations().size()<=2);
                if(old.size()==2){assertFalse(r.mutations().contains(old.get(0)));assertTrue(r.mutations().contains(old.get(1)));}
                if(stage==2){
                    assertEquals(RouteRun.Phase.EVENT,r.phase());
                    RouteRun.Event event=RouteRun.Event.values()[Math.floorMod(path,3)];
                    r=restored(r.event(event));
                }
                if(stage<3){
                    assertEquals(2,r.branches().size());
                    assertNotEquals(r.branches().get(0).expedition(),r.branches().get(1).expedition());
                    assertFalse(r.branches().get(0).elite());assertTrue(r.branches().get(1).elite());
                    r=restored(r.branch((path>>stage)&1));
                }
            }
            assertEquals(RouteRun.Phase.COMPLETE,r.phase());assertEquals(5,r.wins());
            assertEquals(Expedition.Layout.SIEGE,r.expedition().layout());
            assertEquals(5,r.nodes().stream().map(RouteRun.Node::expedition).distinct().count());
            assertTrue(biomes.containsAll(List.of(BiomeRule.FOREST,BiomeRule.CRYSTAL,BiomeRule.ICE)));
        }
    }
    @Test void v1CheckpointsKeepOriginalMapsRewardsAndRules(){
        // Literal checkpoint produced by 0.16.0-dev, before introducing generator 2.
        String old="1|1|42|NORMAL|B,W,R:-,C:0|READY|1|19N,12N|";
        RouteRun r=RouteRun.decode(old);
        assertEquals(old,r.encode());assertEquals(1,r.generator());assertEquals(12,r.expedition().number());
        assertEquals(BiomeRule.NONE,r.biome());assertEquals(ExpeditionObjective.RELAY_HOLD,r.objective());
        BattleSession battle=r.begin().newSession();
        assertEquals(BiomeRule.NONE,battle.getWorld().biome());
        RouteRun reward=resolve(r,true);assertEquals(2,reward.offers().size());
        RouteRun next=reward.choose(null).branch(0);
        assertEquals(1,next.generator());assertEquals(ExpeditionObjective.CONQUEST,next.objective());
        assertEquals(BiomeRule.NONE,next.biome());assertEquals(next,RouteRun.decode(next.encode()));
        assertThrows(RuntimeException.class,()->RouteRun.decode(old.replace("1|1|","1|9|")));
    }
    @Test void versionTwoRejectsResultUsingLegacyEnvironment(){
        RouteRun r=RouteRun.start(42,Difficulty.EASY).begin();
        BattleSession wrong=r.expedition().newSession(r.difficulty(),r.rules(),1,5,false);
        for(Base b:wrong.getWorld().getBases())if(b.getOwner()==Faction.ENEMY)b.capture(Faction.PLAYER,1);
        wrong.update(.05);
        assertEquals(MatchState.VICTORY,wrong.getState());
        assertThrows(IllegalStateException.class,()->r.finish(wrong));
    }
    @Test void skipRecoveryAndInvalidTransitions(){
        RouteRun start=RouteRun.start(42,Difficulty.EASY);
        assertThrows(IllegalStateException.class,()->start.branch(0));
        assertThrows(IllegalStateException.class,()->start.choose(null));
        RouteRun battle=start.begin();
        assertThrows(IllegalStateException.class,()->battle.finish(battle.newSession()));
        RouteRun r=resolve(battle,true).choose(null).branch(0);
        r=resolve(r,true).choose(null).branch(1);
        RouteRun event=resolve(r,true).choose(null);
        assertEquals(RouteRun.Phase.EVENT,event.phase());assertTrue(event.mutations().isEmpty());
        assertThrows(IllegalStateException.class,()->event.event(RouteRun.Event.REMOVE));
        assertEquals(List.of(event.eventMutation()),event.event(RouteRun.Event.ADAPT).mutations());
        assertTrue(event.event(RouteRun.Event.KEEP).mutations().isEmpty());
        RouteRun failed=resolve(event.event(RouteRun.Event.KEEP).branch(0),false);
        assertEquals(3,failed.wins());assertEquals(RouteRun.Phase.FAILED,failed.phase());
        assertThrows(IllegalStateException.class,failed::begin);
        assertThrows(RuntimeException.class,()->RouteRun.decode(failed.encode().replace("|FAILED|","|COMPLETE|")));
        assertThrows(RuntimeException.class,()->RouteRun.decode(failed.encode().replaceFirst("1","2")));
        assertThrows(RuntimeException.class,()->RouteRun.decode(failed.encode()+"x"));
    }
    @Test void shortModeAndLongModeKeepDifferentTotalsAndWorlds(){
        var shortRun=EvolutionRun.start(2,Difficulty.HARD).begin();
        assertEquals(3,shortRun.newSession().evolutionStages());
        assertEquals(0,new Expedition(1).newSession(Difficulty.HARD).evolutionStages());
        RouteRun r=RouteRun.start(2,Difficulty.HARD).begin();
        assertEquals(5,r.newSession().evolutionStages());
        assertThrows(IllegalStateException.class,()->r.finish(shortRun.newSession()));
        assertTrue(new Expedition(1).newWorld().evolution().mutations().isEmpty());
    }
    @Test void eliteChangesOnlyDecisionCadence(){
        Expedition e=new Expedition(2);
        for(Difficulty difficulty:Difficulty.values()){
            BattleSession normal=e.newSession(difficulty,EvolutionRules.NONE,2,5,false);
            BattleSession elite=e.newSession(difficulty,EvolutionRules.NONE,2,5,true);
            for(Base b:normal.getWorld().getBases()){
                Base other=elite.getWorld().getBase(b.getId());
                assertEquals(b.getGarrison(),other.getGarrison());
                assertEquals(b.getProductionRate(),other.getProductionRate());
                assertEquals(b.getPosition(),other.getPosition());
                assertEquals(b.getOwner(),other.getOwner());
            }
            int eliteFirst=-1,normalFirst=-1;
            for(int tick=1;tick<=300;tick++){
                elite.update(.05);normal.update(.05);
                if(eliteFirst==-1&&!elite.getWorld().getArmies().isEmpty())eliteFirst=tick;
                if(normalFirst==-1&&!normal.getWorld().getArmies().isEmpty())normalFirst=tick;
                if(eliteFirst>0&&normalFirst>0)break;
            }
            assertTrue(eliteFirst>0&&normalFirst>eliteFirst,difficulty+" "+eliteFirst+" / "+normalFirst);
        }
    }
    @Test void legalCommandPlaythrough(){
        RouteRun r=RouteRun.start(42,Difficulty.EASY);
        for(int stage=0;stage<5;stage++){
            r=r.begin();BattleSession victory=null;
            for(int cadence:new int[]{8,12,6,16,4,20,5,7,9,10,13,18,24}){
                BattleSession s=r.newSession();
                for(int i=0;i<6000&&s.getState()==MatchState.RUNNING;i++){
                    if(i%cadence==0){
                        int priority=s.objectiveTargets().stream().filter(id->s.getWorld().getBase(id).getOwner()!=Faction.PLAYER).findFirst()
                            .orElse(s.objectiveTargets().isEmpty()?0:s.objectiveTargets().get(0));
                        var order=LogisticsReferencePlayer.choose(s.getWorld(),priority);
                        if(order!=null){s.setShare(order.share());s.dispatchFrom(order.from(),order.to());}
                    }s.update(.05);
                }
                if(s.getState()==MatchState.VICTORY){victory=s;break;}
            }
            assertNotNull(victory,"Stage "+stage+" sector "+r.expedition().number());
            System.out.println("Route legal victory "+(stage+1)+" sector="+r.expedition().number()+" elite="+r.node().elite()+" ticks="+victory.getTick());
            r=r.finish(victory);
            if(r.phase()==RouteRun.Phase.REWARD)r=r.choose(r.offers().get(0));
            if(r.phase()==RouteRun.Phase.EVENT)r=r.event(RouteRun.Event.ADAPT);
            if(r.phase()==RouteRun.Phase.ROUTE)r=r.branch(stage==1?1:0);
        }
        assertEquals(RouteRun.Phase.COMPLETE,r.phase());
    }
}
