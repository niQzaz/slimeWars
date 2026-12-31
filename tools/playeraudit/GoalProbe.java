import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import java.util.*;

public class GoalProbe {
    public static void main(String[] args) {
        if(!GoalProbe.class.desiredAssertionStatus()) throw new IllegalStateException("Use -ea");
        var s=CampaignLevel.BIFURCATED_FRONT.newSession();
        s.startReplayGoal(ReplayGoal.GATES);
        assert s.dispatchFrom(1,5)==BattleSession.Action.BLOCKED;
        assert s.dispatchGroup(List.of(3,1),5)==BattleSession.Action.BLOCKED;
        assert s.replayCount()==0;
        s.pause();s.dispatchFrom(3,5);s.resume();
        assert s.replayCount()==0;
        s.dispatchFrom(3,5);s.dispatchFrom(3,5);
        assert s.replayCount()==1;
        s.dispatchFrom(4,6);
        assert s.replayCount()==2 && !s.replayWon();
        assert CampaignLevel.BIFURCATED_FRONT.newSession().replayGoal()==null;
        s=CampaignLevel.TWIN_DELTA.newSession();
        s.startReplayGoal(ReplayGoal.GROUP);
        s.dispatchGroup(List.of(1,1),8);
        s.dispatchGroup(List.of(1,2),3);
        assert s.replayCount()==0;
        s.dispatchGroup(List.of(1,2),8);
        assert s.replayCount()==1;
        System.out.println("level,stage,goal,difficulty,step,state,count,ticks,early,openingTicks");
        int goals=0;
        for(var l:CampaignLevel.values())for(int stage=0;stage<2;stage++){
            var goal=ReplayGoal.forStage(l,stage);
            if(goal==null)continue;
            goals++;
            for(var d:Difficulty.values()){
                boolean won=false;
                for(int step:new int[]{10,12,14,16,18,20,22,24,26,28,30,32}){
                    s=l.newSession(d);
                    s.startReplayGoal(goal);
                    open(s,goal);
                    boolean early=s.replayCount()==goal.required; long openingTicks=s.getTick();
                    finish(s,step);
                    won|=s.replayWon();
                    System.out.println(l+","+stage+","+goal+","+d+","+step+","+s.getState()+","+s.replayCount()+","+s.getTick()+","+early+","+openingTicks);
                }
                if(!won)throw new AssertionError(l+" "+goal+" "+d);
            }
        }
        assert goals==24;
    }

    static void open(BattleSession s,ReplayGoal goal){
        var w=s.getWorld();
        s.setShare(DispatchShare.QUARTER);
        switch(goal){
            case GROUP -> s.dispatchGroup(List.of(1,2),w.getBases().stream().filter(b->b.getOwner()==Faction.ENEMY).findFirst().orElseThrow().getId());
            case BUILD -> {s.upgradeBase(1);s.upgradeBase(2);}
            case GATES -> {s.dispatchFrom(3,5);s.dispatchFrom(4,6);}
            case EXPAND -> {
                if(w.getBase(3).getOwner()==Faction.PLAYER){
                    s.setShare(DispatchShare.HALF);s.dispatchFrom(2,4);s.dispatchFrom(3,5);
                }else{s.dispatchFrom(1,3);s.dispatchFrom(2,4);}
            }
            case SHARES -> {s.dispatchFrom(1,2);s.setShare(DispatchShare.HALF);s.dispatchFrom(2,1);}
            case SUPPLY -> {int post=w.getBase(3).getOwner()==Faction.PLAYER?3:4;s.dispatchFrom(1,post);s.dispatchFrom(2,post);}
            case TRAIL -> {s.dispatchFrom(1,2);s.update(5.0);s.dispatchFrom(1,2);s.dispatchFrom(1,2);}
        }
    }
    static void finish(BattleSession s,int step){
        var w=s.getWorld();
        s.setShare(DispatchShare.THREE_QUARTERS);
        while(s.getTick()<3600 && s.getState()==MatchState.RUNNING){
            var own=w.getBases().stream().filter(b->b.getOwner()==Faction.PLAYER && b.getGarrison()>=5)
                .sorted(Comparator.comparingInt(Base::getGarrison).reversed()).toList();
            for(var b:own){
                var dest=w.getBases().stream().filter(c->w.canMarch(b,c))
                    .filter(c->c.getOwner()!=Faction.PLAYER || w.border().opposite(c.getId())!=0)
                    .min(Comparator.comparingDouble(c->(c.getOwner()==Faction.PLAYER?2000:c.getOwner()==Faction.NEUTRAL?1000:0)+c.getGarrison()+.03*w.distance(b,c))).orElse(null);
                if(dest!=null){s.dispatchFrom(b.getId(),dest.getId());break;}
            }
            s.update(step/20.0);
        }
    }
}
