package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.Faction;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.function.BooleanSupplier;
import static org.junit.jupiter.api.Assertions.*;

class TutorialGuideTest {
    private void until(BattleSession s,BooleanSupplier done){
        for(int i=0;i<600&&!done.getAsBoolean();i++)s.update(.05);
        assertTrue(done.getAsBoolean(),"Expected simulation state at tick "+s.getTick());
    }
    private BattleSession.Action send(TutorialGuide g,BattleSession s,int source,int target){
        var action=s.dispatchFrom(source,target);
        g.onAction(action,s);
        return action;
    }
    @Test void trainingTracksRealOrdersAndConstructionBeforeFinalAttack(){
        var s=CampaignLevel.FIRST_CONTACT.newSession();
        var g=new TutorialGuide();
        assertTrue(g.hint(s).title().startsWith("1/4"));
        assertEquals(BattleSession.Action.SENT,send(g,s,1,2));
        assertEquals(TutorialGuide.Cue.NONE,g.hint(s).cue());
        until(s,()->s.getWorld().getBase(2).getOwner()==Faction.PLAYER);
        assertEquals(TutorialGuide.Cue.SHARE_QUARTER,g.hint(s).cue());
        s.setShare(DispatchShare.QUARTER);
        until(s,()->s.getWorld().hasTrail(Faction.PLAYER,1,2));
        assertEquals("2/4  Use a living trail",g.hint(s).title());
        assertEquals(BattleSession.Action.SENT_BOOSTED,send(g,s,1,2));
        assertEquals("3/4  Upgrade a base",g.hint(s).title());
        int upgrade=g.hint(s).sourceId();
        var action=s.upgradeBase(upgrade);
        assertEquals(BattleSession.Action.UPGRADE_STARTED,action);
        g.onAction(action,s);
        assertEquals("3/4  Upgrade a base",g.hint(s).title());
        s.pause();s.update(10);assertTrue(s.getWorld().getBase(upgrade).isConstructing());s.resume();
        until(s,()->s.getWorld().getBase(upgrade).getLevel().getNumber()==2);
        assertTrue(g.hint(s).title().startsWith("4/4"));
        s.setShare(DispatchShare.ALL);
        var attack=g.hint(s);
        if(attack.cue()==TutorialGuide.Cue.NONE){
            until(s,()->g.hint(s).cue()==TutorialGuide.Cue.ROUTE);
            attack=g.hint(s);
        }
        send(g,s,attack.sourceId(),3);
        until(s,()->s.getState()==MatchState.VICTORY);
        assertEquals(MatchState.VICTORY,s.getState());
    }
    @Test void selectingQuarterWithoutABoostDoesNotCompleteLesson(){
        var s=CampaignLevel.FIRST_CONTACT.newSession();
        var g=new TutorialGuide();
        send(g,s,1,2);
        until(s,()->s.getWorld().hasTrail(Faction.PLAYER,1,2));
        s.setShare(DispatchShare.QUARTER);
        assertTrue(g.hint(s).title().startsWith("2/4"));
        g.onAction(BattleSession.Action.NO_UNITS,s);
        assertTrue(g.hint(s).title().startsWith("2/4"));
        s.setShare(DispatchShare.HALF);
        send(g,s,1,2);
        assertEquals(TutorialGuide.Cue.SHARE_QUARTER,g.hint(s).cue());
    }
    @Test void trainingDoesNotGateDirectVictoryOrRewriteMapRules(){
        var s=CampaignLevel.FIRST_CONTACT.newSession();
        var g=new TutorialGuide();
        long tick=s.getTick();
        int count=s.getWorld().getBase(1).getGarrison();
        for(int i=0;i<100;i++)g.hint(s);
        assertEquals(tick,s.getTick());
        assertEquals(count,s.getWorld().getBase(1).getGarrison());
        s.setShare(DispatchShare.ALL);
        send(g,s,1,3);
        until(s,()->s.getState()==MatchState.VICTORY);
        assertEquals("1/4  Capture a neutral base",g.hint(s).title());
    }
    @Test void groupLessonOnlyCompletesForARealGroup(){
        var s=CampaignLevel.SPLIT_STREAM.newSession();
        var g=new TutorialGuide(CampaignLevel.SPLIT_STREAM);
        var hint=g.hint(s);
        assertEquals(TutorialGuide.Cue.GROUP,hint.cue());
        var single=s.dispatchGroup(List.of(hint.sourceId()),hint.targetId());
        g.onAction(single,s);
        assertEquals(TutorialGuide.Cue.GROUP,g.hint(s).cue());
        var group=s.dispatchGroup(List.of(hint.sourceId(),hint.viaId()),hint.targetId());
        assertEquals(BattleSession.Action.GROUP_SENT,group);
        g.onAction(group,s);
        assertEquals("Group order successful",g.hint(s).title());
        assertEquals(TutorialGuide.Cue.GROUP,new TutorialGuide(CampaignLevel.SPLIT_STREAM).hint(CampaignLevel.SPLIT_STREAM.newSession()).cue());
    }
}
