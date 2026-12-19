package io.github.niqzaz.slimewars.mastery;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.ExpeditionProgress;
import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class MasteryProfileTest {
    @Test void startsWithNoPowerOrDiscoveries(){
        var p=new MasteryProfile();
        assertEquals(0,p.achievements());assertEquals(0,p.mutations());assertEquals(0,p.biomes());
        assertTrue(p.unlocked(Starter.BALANCED));assertFalse(p.unlocked(Starter.NETWORK));assertFalse(p.unlocked(Starter.VANGUARD));
        assertEquals(p,MasteryProfile.decode(p.encode()));
    }
    @Test void legacyMedalsMigrateAndMergeIsIdempotent(){
        var old=new ExpeditionProgress().win(new Expedition(1),Difficulty.NORMAL,1200,7)
            .win(new Expedition(2),Difficulty.EASY,900,3);
        var p=new MasteryProfile().migrate(old);
        assertTrue(p.earned(Achievement.FIRST_WIN));assertTrue(p.unlocked(Starter.NETWORK));assertFalse(p.unlocked(Starter.VANGUARD));
        assertTrue(p.discoveredBiome(0));assertTrue(p.discoveredBiome(1));assertEquals(2,p.biomes());
        assertEquals(p,p.merge(p).migrate(old));assertEquals(p,p.merge(new MasteryProfile()));
    }
    @Test void relayUnlockRequiresActualHoldAndVictory(){
        var e=new Expedition(2);var world=e.newWorld();var s=new BattleSession(world,null,e);
        world.getBase(e.targetId()).capture(Faction.PLAYER,25);s.update(19.95);
        var p=new MasteryProfile().observe(s);assertEquals(0,p.achievements());
        s.update(1);p=p.observe(s);
        assertEquals(MatchState.VICTORY,s.getState());assertTrue(p.unlocked(Starter.VANGUARD));assertTrue(p.earned(Achievement.RELAY));
        assertEquals(p,p.observe(s));
    }
    @Test void eliminationDoesNotUnlockRelayAndLossOnlyDiscovers(){
        var e=new Expedition(2);var w=e.newWorld();var s=new BattleSession(w,null,e);s.update(.05);
        for(Base b:w.getBases())if(b.getOwner()==Faction.ENEMY)b.capture(Faction.PLAYER,1);
        s.update(.05);var p=new MasteryProfile().observe(s);
        assertTrue(p.earned(Achievement.FIRST_WIN));assertFalse(p.earned(Achievement.RELAY));assertFalse(p.unlocked(Starter.VANGUARD));
        var w2=e.newWorld();var loss=new BattleSession(w2,null,e);loss.update(.05);
        for(Base b:w2.getBases())if(b.getOwner()==Faction.PLAYER)b.capture(Faction.ENEMY,1);
        loss.update(.05);var l=new MasteryProfile().observe(loss);
        assertEquals(0,l.achievements());assertTrue(l.discoveredBiome(1));
    }
    @Test void trailRequiresRealRepeatedDispatchAndVictory(){
        var e=new Expedition(1);var w=e.newWorld();var s=new BattleSession(w,null,e);
        s.dispatchFrom(1,3);s.update(5);s.dispatchFrom(1,3);s.update(5);
        assertTrue(s.expeditionTrailMastered());assertFalse(new MasteryProfile().observe(s).unlocked(Starter.NETWORK));
        for(Base b:w.getBases())if(b.getOwner()==Faction.ENEMY)b.capture(Faction.PLAYER,1);
        s.update(.05);assertTrue(new MasteryProfile().observe(s).unlocked(Starter.NETWORK));
    }
    @Test void dualRequiresBothMarkedTargets(){
        var e=new Expedition(5);var w=e.newWorld(EvolutionRules.NONE,BiomeRule.ICE);
        var s=new BattleSession(w,null,e,3,5,ExpeditionObjective.DUAL_RELAY);
        w.getBase(7).capture(Faction.PLAYER,1);s.update(.05);
        assertFalse(new MasteryProfile().observe(s).earned(Achievement.DUAL));
        w.getBase(8).capture(Faction.PLAYER,1);s.update(.05);
        assertEquals(MatchState.VICTORY,s.getState());assertTrue(new MasteryProfile().observe(s).earned(Achievement.DUAL));
    }
    private static RouteRun win(RouteRun r){
        r=r.begin();BattleSession s=r.newSession();
        for(Base b:s.getWorld().getBases())if(b.getOwner()==Faction.ENEMY)b.capture(Faction.PLAYER,1);
        s.update(.05);return r.finish(s);
    }
    @Test void specializedRoutesRespectTwoSlotsAndLegacyReplays(){
        for(Starter starter:Starter.values())for(int seed=0;seed<30;seed++)for(int branch=0;branch<8;branch++){
            RouteRun r=RouteRun.start(seed,Difficulty.HARD,starter),base=RouteRun.start(seed,Difficulty.HARD);
            assertEquals(base.nodes(),r.nodes());assertEquals(base.biome(),r.biome());
            assertEquals(starter,r.starter());assertEquals(starter==Starter.BALANCED?List.of():List.of(starter.mutation),r.mutations());
            assertEquals(starter==Starter.BALANCED?2:3,r.generator());
            for(int i=0;i<5;i++){
                assertEquals(r,RouteRun.decode(r.encode()));assertEquals(starter,RouteRun.decode(r.encode()).starter());
                assertEquals(r.rules().mutations(),r.begin().newSession().getWorld().evolution().mutations());
                r=win(r);
                if(r.finished())break;
                assertFalse(r.offers().stream().anyMatch(r.mutations()::contains));
                r=r.choose(r.offers().get(0));assertTrue(r.mutations().size()<=2);
                if(r.phase()==RouteRun.Phase.EVENT)r=r.event(RouteRun.Event.ADAPT);
                if(r.phase()==RouteRun.Phase.ROUTE)r=r.branch((branch>>i)&1);
            }
            assertEquals(5,r.wins());assertEquals(r,RouteRun.decode(r.encode()));
        }
        RouteRun r=RouteRun.start(42,Difficulty.EASY,Starter.NETWORK);
        assertThrows(RuntimeException.class,()->RouteRun.decode(r.encode().replace("S:network","S:balanced")));
        assertThrows(RuntimeException.class,()->RouteRun.decode(r.encode().replace("1|3|","1|2|")));
    }
    @Test void recordsAreMaxProgressMinTimeAndDistinctDifficulty(){
        var r=win(RouteRun.start(42,Difficulty.NORMAL,Starter.NETWORK));
        var p=new MasteryProfile().checkpoint(r,700);
        assertEquals(new MasteryProfile.Record(1,700),p.record(MasteryProfile.Mode.ROUTE,Difficulty.NORMAL));
        assertEquals(new MasteryProfile.Record(0,0),p.record(MasteryProfile.Mode.ROUTE,Difficulty.HARD));
        assertTrue(p.discovered(Mutation.NEURAL_NETWORK));assertEquals(p,p.checkpoint(r,900));
        var next=win(r.choose(r.offers().get(0)).branch(0));
        var q=new MasteryProfile().checkpoint(next,1000);
        assertEquals(new MasteryProfile.Record(2,700),p.merge(q).record(MasteryProfile.Mode.ROUTE,Difficulty.NORMAL));
        assertEquals(p.merge(q),q.merge(p));assertEquals(p.merge(q),MasteryProfile.decode(p.merge(q).encode()));
        // A migrated old checkpoint contributes progress, never a fabricated best time.
        assertEquals(new MasteryProfile.Record(2,0),new MasteryProfile().checkpoint(next,0).record(MasteryProfile.Mode.ROUTE,Difficulty.NORMAL));
    }
    @Test void discoveriesPersistAfterReplacementAndCompletion(){
        var r=RouteRun.start(42,Difficulty.EASY,Starter.VANGUARD);
        var p=new MasteryProfile().checkpoint(r,0);
        assertTrue(p.discovered(Mutation.MOBILE_GEL));
        for(int i=0;i<5;i++){
            r=win(r);p=p.checkpoint(r,500);
            if(r.finished())break;
            r=r.choose(r.offers().get(0));p=p.checkpoint(r,0);
            if(r.phase()==RouteRun.Phase.EVENT)r=r.event(RouteRun.Event.REMOVE);
            if(r.phase()==RouteRun.Phase.ROUTE)r=r.branch(0);
        }
        assertTrue(p.earned(Achievement.ROUTE));assertTrue(p.discovered(Mutation.MOBILE_GEL));assertTrue(new MasteryProfile().checkpoint(r,0).discovered(Mutation.MOBILE_GEL));assertEquals(5,p.record(MasteryProfile.Mode.ROUTE,Difficulty.EASY).wins());
    }
    @Test void rejectInvalidProfileAndUnknownVersions(){
        String empty=new MasteryProfile().encode();
        assertThrows(RuntimeException.class,()->MasteryProfile.decode(empty.replaceFirst("1","9")));
        assertThrows(RuntimeException.class,()->MasteryProfile.decode(empty.replaceFirst("1\\|0","1|64")));
        assertThrows(RuntimeException.class,()->MasteryProfile.decode(empty+"|0:0"));
        assertThrows(RuntimeException.class,()->MasteryProfile.decode("1|0|0|0|4:1|0:0|0:0|0:0|0:0|0:0"));
    }
}
