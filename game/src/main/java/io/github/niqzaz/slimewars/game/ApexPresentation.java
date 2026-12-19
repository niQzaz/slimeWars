package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.match.ExpeditionObjective;

final class ApexPresentation {
    private ApexPresentation(){}
    static String name(ExpeditionObjective o,UiText ui){
        return ui.t(o==ExpeditionObjective.APEX_SYMBIONT?"Symbiont":"Pulsar");
    }
    static String instruction(ExpeditionObjective o,UiText ui){
        return ui.t(o==ExpeditionObjective.APEX_SYMBIONT?"Hold both feeders, then capture the core.":"Own a feeder and a linked tier II trail; capture the core.");
    }
    static String status(GameWorld world,UiText ui){
        ApexColony apex=world.apex();
        if(apex.phase()==ApexColony.Phase.DEFEATED)return ui.t("Core captured");
        if(apex.phase()==ApexColony.Phase.EXPOSED)return ui.t("Core exposed");
        if(apex.phase()==ApexColony.Phase.UNSEALING)
            return ui.t("Shield opening")+": "+((ApexColony.UNSEAL_TICKS-apex.chargeTicks()+19)/20)+" "+ui.t("sec");
        return ui.t("Shield active");
    }
    static String detail(GameWorld world,UiText ui){
        ApexColony apex=world.apex();
        int required=apex.kind()==ApexColony.Kind.SYMBIONT?2:1;
        String s=ui.t("Feeders")+": "+Math.min(required,apex.feeders(world))+"/"+required;
        if(apex.kind()==ApexColony.Kind.PULSAR)s+="  /  "+ui.t(apex.conducting(world)?"Trail II ready":"Trail II needed");
        return s;
    }
}
