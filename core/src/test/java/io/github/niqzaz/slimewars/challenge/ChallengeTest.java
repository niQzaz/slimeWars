package io.github.niqzaz.slimewars.challenge;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.mastery.Starter;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ChallengeTest {
    private static final LocalDate DAY=LocalDate.of(2026,12,20);
    @Test void utcBoundaryAndMondayAcrossYear(){
        Clock time=Clock.fixed(Instant.parse("2026-12-20T23:59:59Z"),ZoneId.of("Asia/Tokyo"));
        assertEquals(DAY,ChallengeSpec.today(time));
        assertEquals(DAY.plusDays(1),ChallengeSpec.today(Clock.offset(time,Duration.ofSeconds(1))));
        assertEquals(LocalDate.of(2026,12,14),ChallengeSpec.weekly(DAY).date());
        assertEquals(LocalDate.of(2025,12,29),ChallengeSpec.weekly(LocalDate.of(2026,1,1)).date());
        assertEquals(ChallengeSpec.weekly(DAY),ChallengeSpec.weekly(DAY.minusDays(6)));
        assertNotEquals(ChallengeSpec.weekly(DAY),ChallengeSpec.weekly(DAY.plusDays(1)));
    }
    @Test void calendarArchiveNoExpiryAndDistinctSeeds(){
        Set<Long> seeds=new HashSet<>();
        for(int i=0;i<366*3;i++){
            var s=ChallengeSpec.daily(DAY.minusDays(i));
            assertTrue(seeds.add(s.seed()));assertEquals(s,ChallengeSpec.decode(s.code()));
            assertEquals(s.start(),ChallengeSpec.decode(s.code()).start());
            if(i%7==0){var w=ChallengeSpec.weekly(DAY.minusDays(i));assertTrue(seeds.add(w.seed()));assertEquals(w,ChallengeSpec.decode(w.code()));}
        }
        assertEquals(LocalDate.of(1969,12,29),ChallengeSpec.weekly(ChallengeSpec.MIN_DATE).date());
        assertThrows(IllegalArgumentException.class,()->ChallengeSpec.daily(ChallengeSpec.MIN_DATE.minusDays(1)));
    }
    @Test void versionedSharedCodePreservesAllLegacyRules(){
        for(long seed:new long[]{Long.MIN_VALUE,-1,0,42,Long.MAX_VALUE})
          for(Difficulty difficulty:Difficulty.values())
            for(int g=1;g<=4;g++)for(Starter starter:Starter.values()){
                if(g<3&&starter!=Starter.BALANCED||g==3&&starter==Starter.BALANCED)continue;
                RouteRun run=RouteRun.startVersioned(g,seed,difficulty,starter);
                var spec=ChallengeSpec.from(run);
                assertEquals(26,spec.code().length());
                assertEquals(run,ChallengeSpec.decode(spec.code()).start());
                assertEquals(run,RouteRun.decode(run.encode()));
            }
        EvolutionRun e=EvolutionRun.start(-123,Difficulty.HARD);
        assertEquals(e,ChallengeSpec.decode(ChallengeSpec.from(e).code()).start());
    }
    @Test void invalidCodesRejectTruncationTyposWrongVersionAndNonCanonical(){
        var s=ChallengeSpec.daily(DAY);String code=s.code();
        assertEquals(s,ChallengeSpec.decode(" "+code+"\n"));
        for(int i=0;i<code.length();i++){
            int pos=i;String bad=code.substring(0,pos)+(code.charAt(pos)=='A'?'B':'A')+code.substring(pos+1);
            assertThrows(IllegalArgumentException.class,()->ChallengeSpec.decode(bad));
        }
        for(String bad:new String[]{"","SLIME-MASTERY-1:",code.substring(0,25),code+"=", "SW2-"+code.substring(4),"x".repeat(500)})
            assertThrows(IllegalArgumentException.class,()->ChallengeSpec.decode(bad));
        assertThrows(IllegalArgumentException.class,()->new ChallengeSpec(ChallengeSpec.Kind.DAILY,2,Difficulty.NORMAL,Starter.BALANCED,0));
        assertThrows(IllegalArgumentException.class,()->new ChallengeSpec(ChallengeSpec.Kind.WEEKLY,4,Difficulty.HARD,Starter.BALANCED,4));
    }
    // Synthetic outcome only: these exercise state/checkpoint/score invariants, not balance.
    static BattleSession result(ChallengeAttempt a,boolean win,int delay){
        BattleSession s=a.run().newSession();
        for(int i=0;i<delay;i++)s.update(.05);
        Faction loser=win?Faction.ENEMY:Faction.PLAYER;
        for(Base b:s.getWorld().getBases())if(b.getOwner()==loser)b.capture(win?Faction.PLAYER:Faction.ENEMY,1);
        for(Army army:new ArrayList<>(s.getWorld().getArmies()))if(army.getOwner()==loser)s.getWorld().removeArmy(army.getId());
        s.update(.05);assertEquals(win?MatchState.VICTORY:MatchState.DEFEAT,s.getState());return s;
    }
    @Test void recordRanksWinsBeforeTimeAndRetriesCannotEraseBest(){
        ChallengeAttempt a=ChallengeAttempt.start(ChallengeSpec.daily(DAY)).begin();
        assertEquals(a,a.begin());
        assertThrows(IllegalStateException.class,a::retry);
        BattleSession first=result(a,true,30);
        a=a.finish(first);assertEquals(1,a.bestWins());assertEquals(first.getTick(),a.bestTicks());
        ChallengeAttempt saved=a;
        assertThrows(IllegalStateException.class,()->saved.finish(first));assertEquals(a,ChallengeAttempt.decode(a.encode()));
        a=a.choose(null).begin();a=a.finish(result(a,true,30));
        long two=a.bestTicks();assertEquals(2,a.bestWins());
        a=a.choose(null).begin();a=a.finish(result(a,false,3));assertTrue(a.finished());
        a=a.retry().begin();assertEquals(2,a.attempts());
        a=a.finish(result(a,true,1));assertEquals(2,a.bestWins());assertEquals(two,a.bestTicks());
        a=a.choose(null).begin();a=a.finish(result(a,true,1));assertTrue(a.bestTicks()<two);
        a=a.choose(null).begin();a=a.finish(result(a,true,100));assertEquals(3,a.bestWins());assertTrue(a.finished());
        assertEquals(a,ChallengeAttempt.decode(a.encode()));
    }
    @Test void weeklyRoundTripAllFiveBattlesBranchesAndEvent(){
        for(int path=0;path<8;path++){
            ChallengeAttempt a=ChallengeAttempt.start(ChallengeSpec.weekly(DAY));
            for(int i=0;i<5;i++){
                a=a.begin();a=ChallengeAttempt.decode(a.encode());RouteRun r=(RouteRun)a.run();
                if(i==4)assertTrue(r.objective().apex());
                a=a.finish(result(a,true,1));assertEquals(i+1,a.bestWins());
                if(i<4){
                    a=a.choose(null);
                    if(((RouteRun)a.run()).phase()==RouteRun.Phase.EVENT)a=a.event(RouteRun.Event.KEEP);
                    if(((RouteRun)a.run()).phase()==RouteRun.Phase.ROUTE)a=a.branch((path>>i)&1);
                }
                a=ChallengeAttempt.decode(a.encode());
            }
            assertTrue(a.finished());assertEquals(5,a.bestWins());
        }
    }
    @Test void rejectMismatchedCheckpointAndCorruptScore(){
        var s=ChallengeSpec.daily(DAY);
        var a=ChallengeAttempt.start(s);
        assertThrows(IllegalArgumentException.class,()->new ChallengeAttempt(s,ChallengeSpec.daily(DAY.minusDays(1)).start(),1,0,0,0));
        assertThrows(IllegalArgumentException.class,()->new ChallengeAttempt(s,a.run(),0,0,0,0));
        assertThrows(IllegalArgumentException.class,()->new ChallengeAttempt(s,a.run(),1,0,4,1));
        assertThrows(IllegalArgumentException.class,()->ChallengeAttempt.decode(a.encode()+"x"));
    }
}
