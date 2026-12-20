package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.campaign.*;
import io.github.niqzaz.slimewars.challenge.*;
import io.github.niqzaz.slimewars.evolution.*;
import java.util.ArrayList;
import java.util.List;

/** Presentation-only resume policy. No save keys, mutations, locks or generation rules. */
final class PlayerJourney {
    enum Target { MISSION, SHORT, RESUME, CHOOSE }
    record Active(ChallengeSpec challenge, boolean shortRun, int stage, int total, String phase) {
        String title(){return challenge==null?(shortRun?"Short expedition":"Long expedition"):
            switch(challenge.kind()){case DAILY->"Daily challenge";case WEEKLY->"Weekly challenge";default->"Code challenge";};}
        String status(UiText ui){
            return ui.t(phase)+" / "+ui.t("Battle")+" "+stage+"/"+total;
        }
        String identity(){
            if(challenge==null)return "";
            return challenge.calendar()?challenge.date().toString():challenge.code();
        }
    }
    static Active active(RunBattle run,ChallengeSpec spec){
        if(run==null)return null;
        if(run instanceof EvolutionRun e){
            if(e.finished())return null;
            return new Active(spec,true,e.stage()+1,3,e.phase()==EvolutionRun.Phase.REWARD?"Choose mutation":e.phase()==EvolutionRun.Phase.BATTLE?"Resume battle":"Ready for battle");
        }
        RouteRun r=(RouteRun)run;
        if(r.finished())return null;
        return new Active(spec,false,r.stage()+1,5,switch(r.phase()){
            case REWARD->"Choose mutation";case ROUTE->"Choose path";case EVENT->"Recovery chamber";
            case BATTLE->"Resume battle";default->"Ready for battle";
        });
    }
    static List<Active> activeRuns(EvolutionRun shortRun,RouteRun longRun,ChallengeStore challenges){
        List<Active> result=new ArrayList<>();
        Active a=active(shortRun,null);if(a!=null)result.add(a);
        a=active(longRun,null);if(a!=null)result.add(a);
        for(ChallengeSpec spec:challenges.recent()){
            ChallengeAttempt attempt=challenges.get(spec);
            a=attempt==null?null:active(attempt.run(),spec);
            if(a!=null)result.add(a);
        }
        return List.copyOf(result);
    }
    static Target target(CampaignProgress p,List<Active> active){
        if(active.size()>1)return Target.CHOOSE;
        if(active.size()==1)return Target.RESUME;
        return p.completedCount()==CampaignLevel.values().length?Target.SHORT:Target.MISSION;
    }
    private PlayerJourney(){}
}
