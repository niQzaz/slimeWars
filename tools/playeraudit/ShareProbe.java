import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import io.github.niqzaz.slimewars.match.DispatchShare;
public class ShareProbe {
    public static void main(String[] args){
        System.out.println("mode,map,difficulty,step,seed,plan,swap,state,ticks,orders,boosts,late,route,objective");
        for(var share:DispatchShare.values()){
            System.setProperty("share",share.name());
            for(var level:CampaignLevel.values())for(int step:new int[]{30,60,100})for(int seed=20;seed<26;seed++)
                PlayerAudit.test(level.newSession(Difficulty.NORMAL),share.name(),level.name(),Difficulty.NORMAL,step,seed,"RUSH",false);
        }
    }
}
