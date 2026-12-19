package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.evolution.Mutation;
import java.util.List;
import java.util.stream.Collectors;

final class MutationPresentation {
    static String name(Mutation m,UiText ui){return ui.t(switch(m){
        case REGENERATION->"Regeneration";case LIVING_ARMOR->"Living armor";
        case NEURAL_NETWORK->"Neural network";case SPORE_NURSERY->"Spore nursery";
        case PARASITIC_PULSE->"Parasitic pulse";case MOBILE_GEL->"Mobile gel";
    });}
    static String plus(Mutation m,UiText ui){return switch(m){
        case REGENERATION->"+"+m.productionPercent+"% "+ui.t("production");
        case LIVING_ARMOR->ui.t("Fortress blocks every second");
        case NEURAL_NETWORK->"+"+m.trailSeconds+" "+ui.t("sec")+" "+ui.t("trail life");
        case SPORE_NURSERY->"+"+m.productionPercent+"% "+ui.t("nursery output");
        case PARASITIC_PULSE->"+"+m.captureUnits+" "+ui.t("first capture per base");
        case MOBILE_GEL->"+"+m.speedPercent+"% "+ui.t("off-trail speed");
    };}
    static String minus(Mutation m,UiText ui){return switch(m){
        case REGENERATION->m.speedPercent+"% "+ui.t("off-trail speed");
        case LIVING_ARMOR->m.productionPercent+"% "+ui.t("fortress output");
        case NEURAL_NETWORK,PARASITIC_PULSE->m.productionPercent+"% "+ui.t("production");
        case SPORE_NURSERY->Mutation.OTHER_NURSERY_PRODUCTION+"% "+ui.t("other base output");
        case MOBILE_GEL->m.trailSeconds+" "+ui.t("sec")+" "+ui.t("trail life");
    };}
    static String names(List<Mutation> list,UiText ui){
        return list.isEmpty()?ui.t("No mutations yet"):list.stream().map(m->name(m,ui)).collect(Collectors.joining(" / "));
    }
    private MutationPresentation(){}
}
