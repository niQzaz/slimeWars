package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.model.BaseRole;

/** Localized role labels and compact mechanics, shared by HUD and tests. */
final class BaseRolePresentation {
    private BaseRolePresentation(){}
    static String name(BaseRole role,UiText ui){
        return ui.t(switch(role){
            case STANDARD -> "Standard";
            case NURSERY -> "Nursery";
            case FORTRESS -> "Fortress";
            case RELAY -> "Relay";
        });
    }
    static String effect(BaseRole role,UiText ui,boolean trails){
        return ui.t(switch(role){
            case STANDARD -> "Standard production";
            case NURSERY -> "+35% production";
            case FORTRESS -> "Blocks every 3rd; -15% output";
            case RELAY -> trails?"+4s outgoing trails":"No trails in Classic";
        });
    }
    static String legend(UiText ui,boolean trails){
        return ui.t(trails?"Nursery +35% output / Fortress blocks every 3rd / Relay +4s trails"
            :"Nursery +35% output / Fortress blocks every 3rd / Relay idle");
    }
}
