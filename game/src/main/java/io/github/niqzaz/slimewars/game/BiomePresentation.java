package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.model.BiomeRule;
import io.github.niqzaz.slimewars.match.ExpeditionObjective;
import io.github.niqzaz.slimewars.match.Expedition;

/** Names and quantities come from the same core environment rule used in battle. */
final class BiomePresentation {
    static String effect(BiomeRule b,UiText ui){
        return switch(b){
            case FOREST->"+"+b.trailSeconds+" "+ui.t("sec")+" "+ui.t("trail life");
            case CRYSTAL->"+"+b.relayProductionPercent+"% "+ui.t("relay output");
            case ICE->b.offTrailPercent+"% "+ui.t("off-trail speed");
            case NONE->ui.t("No biome modifier");
        };
    }
    static String summary(BiomeRule b,UiText ui){
        return switch(b){
            case FOREST->ui.t("Glowing forest");case CRYSTAL->ui.t("Crystal caverns");
            case ICE->ui.t("Frozen lands");case NONE->"";
        }+(b==BiomeRule.NONE?effect(b,ui):": "+effect(b,ui));
    }
    static String preview(Expedition sector,BiomeRule rule,UiText ui){
        return ui.t(Biome.values()[sector.biomeIndex()].title)+": "+effect(rule,ui);
    }
    static String cardPreview(Expedition sector,BiomeRule rule,UiText ui){
        return rule==BiomeRule.CRYSTAL?ui.t("Crystals")+": "+effect(rule,ui):preview(sector,rule,ui);
    }
    static String objective(ExpeditionObjective o,UiText ui){
        return ui.t(switch(o){case CONQUEST->"Total conquest";case RELAY_HOLD->"Hold the relay";case DUAL_RELAY->"Capture both relays";case APEX_SYMBIONT->"Symbiont";case APEX_PULSAR->"Pulsar";});
    }
    static String instruction(ExpeditionObjective o,UiText ui){
        return ui.t(switch(o){
            case CONQUEST->"Eliminate all enemy bases and armies.";
            case RELAY_HOLD->"Hold the golden relay for 20 seconds.";
            case DUAL_RELAY->"Capture both marked relays before your rival.";
            case APEX_SYMBIONT->"Hold both feeders, then capture the core.";
            case APEX_PULSAR->"Own a feeder and a linked tier II trail; capture the core.";
        });
    }
    private BiomePresentation(){}
}
