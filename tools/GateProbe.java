import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import java.util.List;

/** Fixed orders only. Each row represents one deterministic test, not a human win rate. */
class GateProbe {
    public static void main(String[] args) {
        System.out.println("map,difficulty,send_pct,reinforcement,first_attack_s,result,seconds,post_captured,post_lost");
        for (var map:List.of(FrontMap.WINGS, FrontMap.NURSERY_PASS))
        for (var d:Difficulty.values()) for(var portion:DispatchShare.values())
        for(String layout:List.of("NONE","BOTTOM","SPLIT","TOP"))
        for(int delay:new int[]{0,2,4,6,8,10}) {
            if (layout.equals("NONE") && portion!=DispatchShare.ALL) continue;
            if (map==FrontMap.NURSERY_PASS && (layout.equals("SPLIT") || layout.equals("TOP"))) continue;
            var s=map.start(d,true);var w=s.getWorld();
            int goal=map==FrontMap.WINGS?8:6;
            s.setShare(portion);
            switch (layout) {
                case "BOTTOM"->s.dispatchGroup(List.of(1,3),5);
                case "SPLIT"->{s.dispatchFrom(3,5);s.dispatchFrom(1,7);}
                case "TOP"->s.dispatchGroup(List.of(1,3),7);
            }
            boolean captured=false,lost=false;
            for (int i=0;i<1200 && s.getState()==MatchState.RUNNING;i++) {
                if (i==delay*20) {
                    s.setShare(DispatchShare.ALL);
                    s.dispatchFrom(5,goal);
                }
                s.update(.05);
                captured |= w.getBase(goal).getOwner()==Faction.PLAYER;
                lost |= captured && w.getBase(goal).getOwner()!=Faction.PLAYER;
                for (var a:w.getArmies())
                    if (!w.canMarch(w.getBase(a.getSourceBaseId()),w.getBase(a.getTargetBaseId()))) throw new AssertionError();
            }
            System.out.printf(java.util.Locale.ROOT,"%s,%s,%d,%s,%d,%s,%.2f,%s,%s%n",map,d,portion.getPercent(),layout,delay,s.getState(),s.getTick()*.05,captured,lost);
        }
    }
}
