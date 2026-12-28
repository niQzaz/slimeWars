import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import io.github.niqzaz.slimewars.game.RematchAdvice;
import io.github.niqzaz.slimewars.match.*;
import java.util.List;

/** Paired counterfactual. A scripted change of plan is not evidence of human uptake. */
public final class RecoveryProbe {
    public static void main(String[] args) {
        System.out.println("map,difficulty,share,interval,respond,changedAt,result,ticks");
        for (var level : CampaignLevel.values())
        for (var difficulty : Difficulty.values())
        for (var share : List.of(DispatchShare.HALF, DispatchShare.ALL))
        for (double interval : new double[]{1.4,1.5,1.6})
        for (boolean respond : new boolean[]{false,true}) {
            var battle = Rematch.start(level,difficulty);
            battle.setShare(share);
            long changed = -1;
            while (battle.getTick() < 2400 && battle.getState() == MatchState.RUNNING) {
                if (respond && changed < 0 && RematchAdvice.target(battle) != null)
                    changed = battle.getTick();
                RematchProbe.order(battle,changed < 0 ? RematchProbe.Plan.RUSH : RematchProbe.Plan.CONTROL);
                battle.update(Math.min(interval,(2400-battle.getTick())/20.0));
            }
            System.out.println(level+","+difficulty+","+share+","+interval+","+respond+","+changed+","
                    +battle.getState()+","+battle.getTick());
        }
    }
}
