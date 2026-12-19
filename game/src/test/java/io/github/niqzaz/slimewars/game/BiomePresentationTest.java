package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.model.BiomeRule;
import io.github.niqzaz.slimewars.match.ExpeditionObjective;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BiomePresentationTest {
    @Test void numericDescriptionsMatchRulesAndBothLanguages(){
        for(UiText ui:UiText.values()){
            assertTrue(BiomePresentation.effect(BiomeRule.FOREST,ui).contains("+"+BiomeRule.FOREST.trailSeconds));
            assertTrue(BiomePresentation.effect(BiomeRule.CRYSTAL,ui).contains("+"+BiomeRule.CRYSTAL.relayProductionPercent+"%"));
            assertTrue(BiomePresentation.effect(BiomeRule.ICE,ui).contains(BiomeRule.ICE.offTrailPercent+"%"));
        }
        for(BiomeRule r:BiomeRule.values())assertNotEquals(BiomePresentation.effect(r,UiText.EN),BiomePresentation.effect(r,UiText.RU));
        assertNotEquals(BiomePresentation.instruction(ExpeditionObjective.DUAL_RELAY,UiText.EN),BiomePresentation.instruction(ExpeditionObjective.DUAL_RELAY,UiText.RU));
    }
}
