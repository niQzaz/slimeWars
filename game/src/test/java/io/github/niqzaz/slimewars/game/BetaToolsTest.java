package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.CampaignProgress;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BetaToolsTest {
    @Test void diagnosticsDefaultsOffAndSurvivesEachSettingChange(){
        var previous=PresentationSettings.decode("v3|101|EN|HARD|LOW");
        assertFalse(previous.diagnostics());
        var selected=previous.toggleDiagnostics();
        assertEquals(selected,PresentationSettings.decode(selected.encode()));
        assertTrue(selected.toggleMusic().diagnostics());
        assertTrue(selected.toggleEffects().diagnostics());
        assertTrue(selected.toggleMotion().diagnostics());
        assertTrue(selected.toggleLanguage().diagnostics());
        assertTrue(selected.cycleQuality().diagnostics());
        assertTrue(selected.withDifficulty(Difficulty.EASY).diagnostics());
        assertEquals(previous,selected.toggleDiagnostics());
    }
    @Test void toolButtonsUseDisjointHitTargetsAtMinimumAndWideWidths(){
        CampaignProgress p=new CampaignProgress();
        for(float width:new float[]{1100,1555}){
            assertEquals(MenuLayout.Action.TOOLS,MenuLayout.pick(MenuLayout.Page.SETTINGS,MenuLayout.TOOLS.centerX(),MenuLayout.TOOLS.centerY(),p,width).action());
            HudLayout.Area[] areas={MenuLayout.COPY_PROGRESS,MenuLayout.IMPORT_PROGRESS,MenuLayout.DIAGNOSTICS};
            MenuLayout.Action[] actions={MenuLayout.Action.COPY_PROGRESS,MenuLayout.Action.IMPORT_PROGRESS,MenuLayout.Action.DIAGNOSTICS};
            for(int i=0;i<areas.length;i++) {
                var a=areas[i];
                assertEquals(actions[i],MenuLayout.pick(MenuLayout.Page.TOOLS,a.centerX(),a.centerY(),p,width).action());
                for(int j=0;j<areas.length;j++)if(i!=j)assertFalse(areas[j].contains(a.centerX(),a.centerY()));
            }
            assertEquals(MenuLayout.Action.BACK,MenuLayout.pick(MenuLayout.Page.TOOLS,MenuLayout.BACK.centerX(),MenuLayout.BACK.centerY(),p,width).action());
        }
    }
}
