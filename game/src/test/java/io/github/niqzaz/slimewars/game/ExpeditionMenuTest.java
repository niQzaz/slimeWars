package io.github.niqzaz.slimewars.game;
import io.github.niqzaz.slimewars.campaign.*;
import io.github.niqzaz.slimewars.match.Expedition;
import io.github.niqzaz.slimewars.ai.Difficulty;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ExpeditionMenuTest {
    @Test void menuAllowsOnlyUnlockedSectorsAndMatchesLayout(){
        var p=new CampaignProgress();
        assertEquals(MenuLayout.Action.EXPEDITIONS,MenuLayout.pick(MenuLayout.Page.CAMPAIGN_HUB,MenuLayout.EXPEDITIONS.centerX(),MenuLayout.EXPEDITIONS.centerY(),p).action());
        for(float width:new float[]{1100,1555}){
            assertEquals(MenuLayout.Action.EXP_PLAY,pick(p,MenuLayout.EXP_PLAY,width,1));
            assertEquals(MenuLayout.Action.NONE,pick(p,MenuLayout.EXP_NEXT,width,1));
            assertEquals(MenuLayout.Action.NONE,pick(p,MenuLayout.EXP_PREV,width,1));
            assertEquals(MenuLayout.Action.NONE,pick(p,MenuLayout.EXP_PLAY,width,2));
            var won=p.withExpeditions(p.expeditions().win(new Expedition(1),Difficulty.NORMAL,1000,3));
            assertEquals(MenuLayout.Action.EXP_NEXT,pick(won,MenuLayout.EXP_NEXT,width,1));
            assertEquals(MenuLayout.Action.EXP_PREV,pick(won,MenuLayout.EXP_PREV,width,2));
        }
    }
    @Test void keyLabelsAreLocalized(){
        for(String s:new String[]{"Expeditions","Hold the golden relay for 20 seconds.","Build a level II trail and win","Total conquest","Sectors cleared"})
            assertNotEquals(s,UiText.RU.t(s));
    }
    private MenuLayout.Action pick(CampaignProgress p,HudLayout.Area a,float width,int n){
        return MenuLayout.pick(MenuLayout.Page.EXPEDITIONS,a.centerX(),a.centerY(),p,width,0,n).action();
    }
}
