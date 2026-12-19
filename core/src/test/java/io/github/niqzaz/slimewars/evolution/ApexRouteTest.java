package io.github.niqzaz.slimewars.evolution;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.mastery.Starter;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ApexRouteTest {
    static RouteRun win(RouteRun r){
        r=r.begin();BattleSession s=r.newSession();
        // Synthetic terminal states only for validating route transitions.
        for(Base b:s.getWorld().getBases())if(b.getOwner()==Faction.ENEMY)b.capture(Faction.PLAYER,1);
        s.update(.05);assertEquals(MatchState.VICTORY,s.getState());return r.finish(s);
    }
    static RouteRun finale(RouteRun r,int path){
        for(int i=0;i<4;i++){
            r=win(r).choose(null);
            if(r.phase()==RouteRun.Phase.EVENT)r=r.event(RouteRun.Event.KEEP);
            if(r.phase()==RouteRun.Phase.ROUTE)r=r.branch((path>>i)&1);
            r=RouteRun.decode(r.encode());
        }
        return r;
    }
    @Test void allNewSeedsAndBranchesRetainOldStageMapsAndBossKind(){
        for(long seed=-10;seed<10;seed++)for(Starter starter:Starter.values())for(int path=0;path<8;path++){
            RouteRun r=RouteRun.startApex(seed,Difficulty.NORMAL,starter);
            RouteRun legacy=RouteRun.start(seed,Difficulty.NORMAL,starter);
            assertEquals(4,r.generator());assertEquals(starter,r.starter());assertEquals(r.mutations(),legacy.mutations());
            assertEquals(r.finale(),(seed&1)==0?ExpeditionObjective.APEX_SYMBIONT:ExpeditionObjective.APEX_PULSAR);
            r=finale(r,path);legacy=finale(legacy,path);
            assertEquals(legacy.nodes(),r.nodes());assertEquals(legacy.mutations(),r.mutations());
            assertEquals(ExpeditionObjective.CONQUEST,legacy.objective());
            assertEquals(r.finale(),r.objective());assertEquals(r,RouteRun.decode(r.encode()));
            assertEquals(r.objective().apexKind(),r.begin().newSession().getWorld().apex().kind());
            assertEquals(RouteRun.Phase.COMPLETE,win(r).phase());
        }
    }
    @Test void preventsClaimingOldConquestAsBossVictory(){
        RouteRun r=finale(RouteRun.startApex(42,Difficulty.NORMAL,Starter.BALANCED),0).begin();
        BattleSession wrong=r.expedition().newSession(r.difficulty(),r.rules(),5,5,false,r.biome(),ExpeditionObjective.CONQUEST);
        for(Base b:wrong.getWorld().getBases())if(b.getOwner()==Faction.ENEMY)b.capture(Faction.PLAYER,1);
        wrong.update(.05);assertEquals(MatchState.VICTORY,wrong.getState());
        assertThrows(IllegalStateException.class,()->r.finish(wrong));
        assertTrue(r.newSession().getWorld().getBase(9).isShielded());
        assertEquals(0,r.newSession().getTick());
    }
}
