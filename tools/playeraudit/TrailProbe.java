import io.github.niqzaz.slimewars.ai.*;
import io.github.niqzaz.slimewars.campaign.*;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.evolution.EvolutionRules;
import java.util.*;
public class TrailProbe {
    // Matched test fixture: reuse production initial bases, copy the Normal opponent setup from 40837be.
    static BattleSession copy(CampaignLevel l,boolean on){
        var w=new GameWorld(on,EvolutionRules.NONE,BiomeRule.NONE,l.border());
        for(var b:l.newSession().getWorld().getBases())w.addBase(b);
        var cfg=l.opponentSettings();
        if(cfg==null)return new BattleSession(w);
        if(l.ordinal()>=4)cfg=cfg.withStrategy();
        if(l.ordinal()>=4 && !l.isFrontChapter() && l.nests().stream().filter(n->n.owner()==Faction.ENEMY).count()>=3)
            cfg=new EnemyAi.Settings(cfg.initialDelayTicks(),cfg.decisionIntervalTicks(),cfg.reserve()+4,cfg.captureMargin(),cfg.tactical(),cfg.strategic());
        return new BattleSession(w,l.ordinal()>=4&&l!=CampaignLevel.ROOTWORKS?EnemyAi.campaign(cfg,Difficulty.NORMAL):new EnemyAi(cfg));
    }
    public static void main(String[] args){
        System.out.println("mode,map,difficulty,step,seed,plan,swap,state,ticks,orders,boosts,late,route,objective");
        for(var l:CampaignLevel.values())for(int step:new int[]{30,60})for(int seed=20;seed<26;seed++)
            for(boolean on:new boolean[]{true,false})PlayerAudit.test(copy(l,on),on?"ON":"OFF",l.name(),Difficulty.NORMAL,step,seed,"RUSH",false);
    }
}
