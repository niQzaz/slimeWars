import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import java.util.List;

/** Fixed commands at exact match ticks. Output describes game states, never player retention. */
public final class FrontBalance {
    private enum Tactic { GROUP, SPLIT, BACKUP, UPGRADE }
    public static void main(String[] args) {
        System.out.println("difficulty,ai,start_s,percent,orders,outcome,ticks");
        for (Difficulty d:Difficulty.values()) for(boolean smart:List.of(false,true))
            for(int delay:new int[]{0,2,4,6,10}) for(DispatchShare share:DispatchShare.values())
                for(Tactic tactic:Tactic.values()) {
                    if(tactic==Tactic.UPGRADE && delay==0) continue;
                    BattleSession s=FrontMap.CENTER.start(d,true,smart);
                    s.setShare(share);
                    if (tactic==Tactic.UPGRADE) {
                        s.update(1);
                        if (s.upgradeBase(1)!=BattleSession.Action.UPGRADE_STARTED)
                            throw new AssertionError("Invest before launching");
                    }
                    s.update(delay-s.getTick()*.05);
                    if (tactic==Tactic.SPLIT) {
                        s.dispatchFrom(1,11);
                        s.update(1);
                        s.dispatchFrom(3,11);
                    } else s.dispatchGroup(List.of(1,3),11);
                    if(tactic==Tactic.BACKUP) {
                        s.update(5);
                        s.setShare(DispatchShare.ALL);
                        s.dispatchGroup(List.of(1,3),11);
                    }
                    s.update(60-s.getTick()*.05);
                    System.out.println(d+","+(smart?"front":"control")+","+delay+","+share.getPercent()
                        +","+tactic+","+s.getState()+","+s.getTick());
                }
    }
}
