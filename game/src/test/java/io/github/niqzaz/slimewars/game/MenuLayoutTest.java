package io.github.niqzaz.slimewars.game;
import io.github.niqzaz.slimewars.campaign.*;
import io.github.niqzaz.slimewars.ai.Difficulty;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class MenuLayoutTest {
    @Test void homeButtonsChooseDistinctActions(){
        CampaignProgress progress=new CampaignProgress();
        assertEquals(MenuLayout.Action.CONTINUE,pick(MenuLayout.Page.HOME,MenuLayout.CONTINUE,progress).action());
        assertEquals(CampaignLevel.FIRST_CONTACT,pick(MenuLayout.Page.HOME,MenuLayout.CONTINUE,progress).level());
        assertEquals(MenuLayout.Action.CAMPAIGN_HUB,pick(MenuLayout.Page.HOME,MenuLayout.HOME_CAMPAIGN,progress).action());
        assertEquals(MenuLayout.Action.EXPEDITION_HUB,pick(MenuLayout.Page.HOME,MenuLayout.HOME_EXPEDITIONS,progress).action());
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
            if(l.ordinal()%MenuLayout.CARDS_PER_PAGE==0)end=0;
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
    @Test void pageButtonsAndDifficultyHitTargetsMatchAcrossWidths(){
        CampaignProgress progress=new CampaignProgress();
        for(CampaignLevel l:CampaignLevel.values())if(l.ordinal()<4)progress=progress.recordVictory(l,500);
        for(float width:new float[]{1100,1555}){
            assertEquals(MenuLayout.Action.NEXT,MenuLayout.pick(MenuLayout.Page.LEVELS,MenuLayout.next(width).centerX(),72,progress,width,0).action());
            assertEquals(MenuLayout.Action.NEXT,MenuLayout.pick(MenuLayout.Page.LEVELS,MenuLayout.next(width).centerX(),72,progress,width,1).action());
            assertEquals(MenuLayout.Action.NEXT,MenuLayout.pick(MenuLayout.Page.LEVELS,MenuLayout.next(width).centerX(),72,progress,width,2).action());
            assertEquals(MenuLayout.Action.NONE,MenuLayout.pick(MenuLayout.Page.LEVELS,MenuLayout.next(width).centerX(),72,progress,width,3).action());
            assertEquals(MenuLayout.Action.PREVIOUS,MenuLayout.pick(MenuLayout.Page.LEVELS,MenuLayout.previous(width).centerX(),72,progress,width,1).action());
            for(Difficulty d:Difficulty.values()){
                HudLayout.Area a=MenuLayout.difficulty(d,width);
                var choice=MenuLayout.pick(MenuLayout.Page.LEVELS,a.centerX(),a.centerY(),progress,width,1);
                assertEquals(MenuLayout.Action.DIFFICULTY,choice.action());assertEquals(d,choice.difficulty());
            }
            HudLayout.Area fifth=MenuLayout.card(CampaignLevel.LANTERN_RIDGE,width);
            assertEquals(CampaignLevel.LANTERN_RIDGE,MenuLayout.pick(MenuLayout.Page.LEVELS,fifth.centerX(),fifth.centerY(),progress,width,1).level());
            assertEquals(CampaignLevel.FIRST_CONTACT,MenuLayout.pick(MenuLayout.Page.LEVELS,fifth.centerX(),fifth.centerY(),progress,width,0).level());
            HudLayout.Area sixth=MenuLayout.card(CampaignLevel.TWIN_DELTA,width);
            assertEquals(MenuLayout.Action.NONE,MenuLayout.pick(MenuLayout.Page.LEVELS,sixth.centerX(),sixth.centerY(),progress,width,1).action());
        }
    }
    @Test void newChapterHasThirdPageAndOnlyUnlockedCardsRespond(){
        CampaignProgress progress=new CampaignProgress();
        for(CampaignLevel l:CampaignLevel.values())if(!l.hasSpecializations())progress=progress.recordVictory(l,500);
        assertEquals(4,MenuLayout.pageCount());
        for(float width:new float[]{1100,1555}){
            for(CampaignLevel l:CampaignLevel.values())if(l.hasSpecializations()&&!l.isFrontChapter()){
                var a=MenuLayout.card(l,width);
                assertEquals(2,MenuLayout.pageOf(l));
                var choice=MenuLayout.pick(MenuLayout.Page.LEVELS,a.centerX(),a.centerY(),progress,width,2);
                assertEquals(l==CampaignLevel.ROOTWORKS?MenuLayout.Action.LEVEL:MenuLayout.Action.NONE,choice.action());
            }
        }
        progress=progress.recordVictory(CampaignLevel.ROOTWORKS,Difficulty.HARD,800);
        var shell=MenuLayout.card(CampaignLevel.SHELL_PASS);
        assertEquals(CampaignLevel.SHELL_PASS,MenuLayout.pick(MenuLayout.Page.LEVELS,shell.centerX(),shell.centerY(),progress,1100,2).level());
    }
    @Test void frontChapterFourthPageUnlocksOnlyTheFirstNewLevel() {
        CampaignProgress p=new CampaignProgress();
        for(CampaignLevel l:CampaignLevel.values())if(!l.isFrontChapter())p=p.recordVictory(l,500);
        for(float width:new float[]{1100,1555})for(CampaignLevel l:CampaignLevel.values())if(l.isFrontChapter()){
            var a=MenuLayout.card(l,width);
            assertEquals(3,MenuLayout.pageOf(l));
            assertEquals(l==CampaignLevel.AMBER_BREACH?MenuLayout.Action.LEVEL:MenuLayout.Action.NONE,
                MenuLayout.pick(MenuLayout.Page.LEVELS,a.centerX(),a.centerY(),p,width,3).action());
        }
    }
    @Test void worldRegionAndUtilityHitTargetsSelectCorrectDestinations(){
        CampaignProgress p=new CampaignProgress();
        for(float width:new float[]{1100,1555}){
            float end=0;
            for(CampaignRegion r:CampaignRegion.values()){
                var a=MenuLayout.region(r);assertTrue(a.x()>end);end=a.x()+a.width();
                var choice=MenuLayout.pick(MenuLayout.Page.CAMPAIGN_HUB,a.centerX(),a.centerY(),p,width);
                assertEquals(MenuLayout.Action.REGION,choice.action());assertEquals(r.first(),choice.level());
            }
            assertEquals(MenuLayout.Action.EXPEDITIONS,pick(MenuLayout.Page.CAMPAIGN_HUB,MenuLayout.EXPEDITIONS,p).action());
            assertEquals(MenuLayout.Action.SKIRMISH,pick(MenuLayout.Page.CAMPAIGN_HUB,MenuLayout.SKIRMISH,p).action());
            assertEquals(MenuLayout.Action.EXPEDITION_HUB,pick(MenuLayout.Page.CAMPAIGN_HUB,MenuLayout.WORLD_RUNS,p).action());
            assertEquals(MenuLayout.Action.MASTERY,pick(MenuLayout.Page.CAMPAIGN_HUB,MenuLayout.WORLD_COLONY,p).action());
            var sector=MenuLayout.REGION_SECTORS;
            assertEquals(MenuLayout.Action.REGION_SECTORS,MenuLayout.pick(MenuLayout.Page.LEVELS,sector.centerX(),sector.centerY(),p,width,0).action());
            assertEquals(MenuLayout.Action.NONE,MenuLayout.pick(MenuLayout.Page.LEVELS,sector.centerX(),sector.centerY(),p,width,1).action());
        }
    }

    private MenuLayout.Choice pick(MenuLayout.Page page,HudLayout.Area a,CampaignProgress p){
        return MenuLayout.pick(page,a.centerX(),a.centerY(),p);
    }
}
