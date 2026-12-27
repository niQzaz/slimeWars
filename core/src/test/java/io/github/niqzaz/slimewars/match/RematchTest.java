package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static io.github.niqzaz.slimewars.model.Faction.*;

class RematchTest {
    @Test void everyMapHasDistinctValidTargetsAndNoSectorIdentity(){
        for(var l:CampaignLevel.values())for(var d:Difficulty.values()){
            var s=Rematch.start(l,d);
            var route=Rematch.route(l);
            assertEquals(route.size(),route.stream().distinct().count());
            for(int id:route)assertNotNull(s.getWorld().getBase(id));
            assertNull(s.expedition());assertNull(s.front());assertNull(l.newSession(d).rematch());
            assertEquals(l.border().gates(),s.getWorld().border().gates());
            assertEquals(MatchState.RUNNING,s.getState());
        }
    }
    @Test void sameTickRecaptureResetsContinuousControl(){
        var w=CampaignLevel.FIRST_CONTACT.newSession().getWorld();
        var r=new Rematch(CampaignLevel.FIRST_CONTACT);
        var b=w.getBase(2);b.capture(PLAYER,3);r.tick(w);
        for(int i=0;i<399;i++)r.tick(w);
        assertEquals(399,r.score(PLAYER));assertEquals(MatchState.RUNNING,r.state(w));
        b.capture(ENEMY,4);b.capture(PLAYER,5);r.tick(w);
        assertEquals(0,r.score(PLAYER));
        for(int i=0;i<400;i++)r.tick(w);
        assertEquals(MatchState.VICTORY,r.state(w));
    }
    @Test void rotatingScorePreservesBothSidesAndChangesAtExactBoundary(){
        var w=CampaignLevel.CROSSROADS.newSession().getWorld();
        var r=new Rematch(CampaignLevel.CROSSROADS);
        w.getBase(2).capture(PLAYER,4);w.getBase(4).capture(ENEMY,3);
        for(int i=0;i<239;i++)r.tick(w);
        assertEquals(1,r.untilSwitch());assertEquals(2,r.active());
        r.tick(w);assertEquals(4,r.active());assertEquals(3,r.next());
        for(int i=0;i<480;i++)r.tick(w);
        assertEquals(240,r.score(PLAYER));assertEquals(240,r.score(ENEMY));
        assertEquals(2,r.active());
        w.getBase(2).capture(ENEMY,5);
        for(int i=0;i<259;i++)r.tick(w);
        assertEquals(MatchState.RUNNING,r.state(w));r.tick(w);
        assertEquals(MatchState.DEFEAT,r.state(w));
    }
    @Test void pauseAndDifferentFrameSizesDoNotChangeOutcome(){
        var a=Rematch.start(CampaignLevel.CROSSROADS,Difficulty.NORMAL);
        var b=Rematch.start(CampaignLevel.CROSSROADS,Difficulty.NORMAL);
        a.pause();a.update(20);assertEquals(0,a.getTick());a.resume();
        for(int i=0;i<500;i++)a.update(.05);
        b.update(25);
        assertEquals(a.getTick(),b.getTick());
        assertEquals(a.rematch().active(),b.rematch().active());
        for(var f:Faction.values())assertEquals(a.rematch().score(f),b.rematch().score(f));
    }
    @Test void rematchCannotBypassTheGate(){
        var s=Rematch.start(CampaignLevel.AMBER_BREACH,Difficulty.NORMAL);
        assertEquals(BattleSession.Action.BLOCKED,s.dispatchFrom(1,4));
        assertEquals(BattleSession.Action.SENT,s.dispatchFrom(3,4));
    }
}
