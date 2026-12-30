import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import java.util.*;

/** Same orders and clock except for the first target preference. No per-map shortcuts. */
public final class OpeningProbe {
    public static void main(String[] args) {
        System.out.println("level,open,seed,diff,step,state,ticks,stars");
        for (var level : List.of(CampaignLevel.BLOOM_BASIN, CampaignLevel.ROOTWORKS, CampaignLevel.MYCELIAL_SIEGE))
            for (int open = 0; open <= 1; open++)
                for (var difficulty : Difficulty.values())
                    for (int step : new int[]{20,26,30,34,40})
                        for (int seed = -1; seed < 20; seed++)
                            run(level,open,seed,difficulty,step);
    }

    private static void run(CampaignLevel level,int open,int seed,Difficulty difficulty,int step) {
        var battle=level.newSession(difficulty);
        var world=battle.getWorld();
        battle.setShare(DispatchShare.THREE_QUARTERS);
        var rng=new Random(seed);
        if (seed>=0) battle.update(2);
        int orders=0;
        while (battle.getTick()<2400 && battle.getState()==MatchState.RUNNING) {
            var preferred=orders<open ? Faction.NEUTRAL : Faction.ENEMY;
            var sources=world.getBases().stream()
                    .filter(b->b.getOwner()==Faction.PLAYER && b.getGarrison()>=5)
                    .sorted(Comparator.comparingInt(Base::getGarrison).reversed()).toList();
            for (Base b : sources) {
                var dest=world.getBases().stream()
                        .filter(c->c.getOwner()!=Faction.PLAYER && world.canMarch(b,c))
                        .min(Comparator.comparingDouble(c->(c.getOwner()==preferred?0:1000)
                                +c.getGarrison()+.03*world.distance(b,c))).orElse(null);
                if (dest!=null) {
                    battle.dispatchFrom(b.getId(),dest.getId());
                    orders++;
                    break;
                }
            }
            int interval=step+(seed<0 ? 0 : rng.nextInt(13)-6);
            battle.update(Math.min(2400-battle.getTick(),interval)/20.0);
        }
        int stars=battle.getState()==MatchState.VICTORY ? level.stars(battle.getTick()) : 0;
        System.out.println(level+","+open+","+seed+","+difficulty+","+step+","+battle.getState()
                +","+battle.getTick()+","+stars);
    }
}
