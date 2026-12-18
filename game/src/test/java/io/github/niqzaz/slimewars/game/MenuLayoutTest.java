package io.github.niqzaz.slimewars.game;
import io.github.niqzaz.slimewars.campaign.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class MenuLayoutTest {
    @Test void homeButtonsChooseDistinctActions(){
        CampaignProgress progress=new CampaignProgress();
        assertEquals(MenuLayout.Action.CONTINUE,pick(MenuLayout.Page.HOME,MenuLayout.CONTINUE,progress).action());
        assertEquals(CampaignLevel.FIRST_CONTACT,pick(MenuLayout.Page.HOME,MenuLayout.CONTINUE,progress).level());
        assertEquals(MenuLayout.Action.LEVELS,pick(MenuLayout.Page.HOME,MenuLayout.LEVELS,progress).action());
        assertEquals(MenuLayout.Action.SKIRMISH,pick(MenuLayout.Page.HOME,MenuLayout.SKIRMISH,progress).action());
    }
    @Test void lockedLevelsAreNotActionableUntilVictory(){
        CampaignProgress p=new CampaignProgress();
        HudLayout.Area second=MenuLayout.card(CampaignLevel.CROSSROADS);
        assertEquals(MenuLayout.Action.NONE,pick(MenuLayout.Page.LEVELS,second,p).action());
        p=p.recordVictory(CampaignLevel.FIRST_CONTACT,200);
        assertEquals(CampaignLevel.CROSSROADS,pick(MenuLayout.Page.LEVELS,second,p).level());
        assertEquals(CampaignLevel.CROSSROADS,pick(MenuLayout.Page.HOME,MenuLayout.CONTINUE,p).level());
        assertEquals(MenuLayout.Action.BACK,pick(MenuLayout.Page.LEVELS,MenuLayout.BACK,p).action());
    }
    @Test void cardsFitMinimumWidthAndHaveDisjointHitTargets(){
        float end=0;
        for(CampaignLevel l:CampaignLevel.values()){
            HudLayout.Area a=MenuLayout.card(l);
            assertTrue(a.x()>end);assertTrue(a.x()+a.width()<=1100);end=a.x()+a.width();
            assertTrue(a.y()>MenuLayout.BACK.y()+MenuLayout.BACK.height());
        }
        assertFalse(HudLayout.MODE_HALF.contains(HudLayout.MENU_HALF.centerX(),HudLayout.MENU_HALF.centerY()));
    }
    @Test void wideCardsExpandAndKeepMatchingHitTargets(){
        float width=1555;
        CampaignProgress progress=new CampaignProgress().recordVictory(CampaignLevel.FIRST_CONTACT,100);
        HudLayout.Area a=MenuLayout.card(CampaignLevel.CROSSROADS,width);
        assertTrue(a.width()>MenuLayout.card(CampaignLevel.CROSSROADS).width());
        assertEquals(CampaignLevel.CROSSROADS,MenuLayout.pick(MenuLayout.Page.LEVELS,a.centerX(),a.centerY(),progress,width).level());
        HudLayout.Area back=MenuLayout.back(width);
        assertEquals(MenuLayout.Action.BACK,MenuLayout.pick(MenuLayout.Page.LEVELS,back.centerX(),back.centerY(),progress,width).action());
    }
    private MenuLayout.Choice pick(MenuLayout.Page page,HudLayout.Area a,CampaignProgress p){
        return MenuLayout.pick(page,a.centerX(),a.centerY(),p);
    }
}
