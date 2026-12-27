package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.*;
import java.util.Objects;

/** Four landscape cards per page. Drawn and actionable areas share coordinates. */
final class MenuLayout {
    enum Page { HOME, CAMPAIGN_HUB, EXPEDITION_HUB, ACTIVE_RUNS, PRACTICE, LEVELS, SETTINGS, TOOLS, EXPEDITIONS, EVOLUTION, ROUTE, MASTERY, STARTER, CHALLENGES }
    enum Action { NONE, TOGGLE_REMATCH, REMATCH, CONTINUE, CAMPAIGN_HUB, EXPEDITION_HUB, ACTIVE_0, ACTIVE_1, ACTIVE_2, ACTIVE_3, ACTIVE_PREV, ACTIVE_NEXT, PRACTICE_TRAILS, PRACTICE_CLASSIC, TRAINING, FRONT_1, FRONT_2, FRONT_3, FRONT_4, REGION, REGION_SECTORS, LEVELS, SKIRMISH, SETTINGS, BACK, LEVEL, MUSIC, EFFECTS, MOTION, LANGUAGE, QUALITY, PREVIOUS, NEXT, DIFFICULTY, TOOLS, COPY_PROGRESS, IMPORT_PROGRESS, DIAGNOSTICS, EXPEDITIONS, EXP_PLAY, EXP_PREV, EXP_NEXT, EVOLUTION, EV_START, EV_CONTINUE, EV_REWARD_0, EV_REWARD_1, EV_REWARD_2, EV_SKIP, ROUTE, RT_START, RT_CONTINUE, RT_BRANCH_0, RT_BRANCH_1, RT_REWARD_0, RT_REWARD_1, RT_REWARD_2, RT_SKIP, RT_KEEP, RT_ADAPT, RT_REMOVE, MASTERY, MASTER_ACH, MASTER_MUT, MASTER_BIO, MASTER_REC, MASTER_COPY, MASTER_IMPORT, STARTER, STARTER_0, STARTER_1, STARTER_2, CHALLENGES, CH_DAILY, CH_WEEKLY, CH_HISTORY, CH_PREV, CH_NEXT, CH_DATE, CH_TODAY, CH_COPY, CH_PASTE, CH_PLAY, CH_ROW_0, CH_ROW_1, CH_ROW_2, CH_ROW_3, CH_RUN_COPY }
    record Choice(Action action, CampaignLevel level, Difficulty difficulty) {
        Choice(Action action,CampaignLevel level){this(action,level,null);}
    }
    static final int CARDS_PER_PAGE=4;
    static final HudLayout.Area CHALLENGES=new HudLayout.Area(65,137,970,92);
    static HudLayout.Area challengeTab(int i){return new HudLayout.Area(65+i*333,526,315,68);}
    static final HudLayout.Area CH_PREV=new HudLayout.Area(65,434,96,70);
    static final HudLayout.Area CH_DATE=new HudLayout.Area(173,434,440,70);
    static final HudLayout.Area CH_NEXT=new HudLayout.Area(625,434,96,70);
    static final HudLayout.Area CH_TODAY=new HudLayout.Area(733,434,302,70);
    static final HudLayout.Area CH_COPY=new HudLayout.Area(266,34,183,76);
    static final HudLayout.Area CH_PASTE=new HudLayout.Area(462,34,183,76);
    static final HudLayout.Area CH_PLAY=new HudLayout.Area(658,34,377,76);
    static final HudLayout.Area CH_TERMINAL_COPY=new HudLayout.Area(682,193,332,72);
    static final HudLayout.Area CH_RUN_COPY=new HudLayout.Area(276,34,362,76);
    static HudLayout.Area challengeRow(int i){return new HudLayout.Area(65,342-i*79,970,70);}
    static final HudLayout.Area MASTERY=new HudLayout.Area(548,42,238,76);
    static final HudLayout.Area STARTER=new HudLayout.Area(270,34,370,76);
    static HudLayout.Area masteryTab(int i){return new HudLayout.Area(65+246*i,530,234,60);}
    static HudLayout.Area masteryCard(int i,int columns){float w=(970-(columns-1)*16f)/columns;return new HudLayout.Area(65+(i%columns)*(w+16),318-(i/columns)*171,w,157);}
    static HudLayout.Area starterCard(int i){return new HudLayout.Area(65+i*333,172,315,347);}
    static final HudLayout.Area MASTER_COPY=new HudLayout.Area(546,34,240,76);
    static final HudLayout.Area MASTER_IMPORT=new HudLayout.Area(800,34,235,76);
    static final HudLayout.Area FRONT_PICK=new HudLayout.Area(65,84,435,96);
    static final HudLayout.Area CONTINUE=new HudLayout.Area(65,225,435,104);
    static final HudLayout.Area HOME_CAMPAIGN=new HudLayout.Area(548,365,489,172);
    static final HudLayout.Area HOME_EXPEDITIONS=new HudLayout.Area(548,175,489,172);
    static final HudLayout.Area SETTINGS=new HudLayout.Area(800,42,237,76);
    static HudLayout.Area region(CampaignRegion region){
        return new HudLayout.Area(65+246*region.ordinal(),220,232,346);
    }
    static final HudLayout.Area EXPEDITIONS=new HudLayout.Area(65,126,232,76);
    static final HudLayout.Area SKIRMISH=new HudLayout.Area(311,126,232,76);
    static final HudLayout.Area WORLD_RUNS=new HudLayout.Area(557,126,232,76);
    static final HudLayout.Area WORLD_COLONY=new HudLayout.Area(803,126,232,76);
    static final HudLayout.Area REGION_SECTORS=new HudLayout.Area(785,34,250,76);
    static final HudLayout.Area COLONY_WORLD=new HudLayout.Area(804,604,231,54);
    static final HudLayout.Area EVOLUTION=new HudLayout.Area(65,247,470,286);
    static final HudLayout.Area ROUTE=new HudLayout.Area(553,247,482,286);
    static HudLayout.Area front(int index) {
        return new HudLayout.Area(65 + 246*index,137,232,116);
    }
    static final HudLayout.Area PRACTICE_TRAILS=new HudLayout.Area(65,327,470,222);
    static final HudLayout.Area TRAINING=new HudLayout.Area(797,34,238,76);
    static final HudLayout.Area PRACTICE_CLASSIC=new HudLayout.Area(553,327,482,222);
    static HudLayout.Area activeRow(int i){return new HudLayout.Area(65,423-i*87,970,75);}
    static HudLayout.Area routeCard(int i,int count){return count==2?new HudLayout.Area(65+i*500,180,480,252):new HudLayout.Area(65+i*333,180,315,252);}
    static final HudLayout.Area EV_PRIMARY=new HudLayout.Area(660,34,375,76);
    static final HudLayout.Area EV_SKIP=new HudLayout.Area(638,34,397,76);
    static HudLayout.Area mutation(int i){return new HudLayout.Area(65+i*333,165,315,354);}
    static final HudLayout.Area EXP_PREV=new HudLayout.Area(280,34,170,76);
    static final HudLayout.Area EXP_NEXT=new HudLayout.Area(470,34,170,76);
    static final HudLayout.Area EXP_PLAY=new HudLayout.Area(660,34,375,76);
    static final HudLayout.Area MUSIC=new HudLayout.Area(65,470,970,86);
    static final HudLayout.Area EFFECTS=new HudLayout.Area(65,370,970,86);
    static final HudLayout.Area MOTION=new HudLayout.Area(65,270,970,86);
    static final HudLayout.Area LANGUAGE=new HudLayout.Area(65,170,970,86);
    static final HudLayout.Area QUALITY=new HudLayout.Area(280,34,755,76);
    static final HudLayout.Area TOOLS=new HudLayout.Area(780,584,255,70);
    static final HudLayout.Area COPY_PROGRESS=new HudLayout.Area(65,345,475,86);
    static final HudLayout.Area IMPORT_PROGRESS=new HudLayout.Area(560,345,475,86);
    static final HudLayout.Area DIAGNOSTICS=new HudLayout.Area(65,150,970,86);
    static final HudLayout.Area BACK=new HudLayout.Area(48,34,205,76);
    static int pageCount(){return (CampaignLevel.values().length+CARDS_PER_PAGE-1)/CARDS_PER_PAGE;}
    static int pageOf(CampaignLevel level){return level.ordinal()/CARDS_PER_PAGE;}
    static float contentWidth(float worldWidth){return Math.min(1400,Math.max(1100,worldWidth));}
    static float contentLeft(float worldWidth){return (1100-contentWidth(worldWidth))/2;}
    static HudLayout.Area back(float worldWidth){return new HudLayout.Area(contentLeft(worldWidth)+48,34,205,76);}
    static HudLayout.Area rematchToggle(float width){return new HudLayout.Area(contentLeft(width)+342,580,218,76);}
    static HudLayout.Area previous(float worldWidth){return new HudLayout.Area(340,34,158,76);}
    static HudLayout.Area next(float worldWidth){return new HudLayout.Area(602,34,158,76);}
    static HudLayout.Area difficulty(Difficulty d,float worldWidth){
        float right=contentLeft(worldWidth)+contentWidth(worldWidth)-45;
        return new HudLayout.Area(right-468+d.ordinal()*158,582,152,68);
    }
    static HudLayout.Area card(CampaignLevel level) {return card(level,1100);}
    static HudLayout.Area card(CampaignLevel level,float worldWidth) {
        float width=(contentWidth(worldWidth)-90-54)/CARDS_PER_PAGE;
        return new HudLayout.Area(contentLeft(worldWidth)+45+(level.ordinal()%CARDS_PER_PAGE)*(width+18),141,width,408);
    }
    static Choice pick(Page page,float x,float y,CampaignProgress progress) {return pick(page,x,y,progress,1100);}
    static Choice pick(Page page,float x,float y,CampaignProgress progress,float width){return pick(page,x,y,progress,width,0);}
    static Choice pick(Page page,float x,float y,CampaignProgress progress,float width,int levelPage) {
        return pick(page,x,y,progress,width,levelPage,progress.expeditions().frontier());
    }
    static Choice pick(Page page,float x,float y,CampaignProgress progress,float width,int levelPage,int sector){
        Objects.requireNonNull(progress);
        if(page==Page.EVOLUTION||page==Page.ROUTE||page==Page.MASTERY||page==Page.STARTER||page==Page.CHALLENGES||page==Page.ACTIVE_RUNS)return new Choice(Action.NONE,null);
        if(page==Page.HOME) {
            if(MASTERY.contains(x,y))return new Choice(Action.MASTERY,null);
            if(CONTINUE.contains(x,y))return new Choice(Action.CONTINUE,progress.continueLevel());
            if(HOME_CAMPAIGN.contains(x,y))return new Choice(Action.CAMPAIGN_HUB,null);
            if(HOME_EXPEDITIONS.contains(x,y))return new Choice(Action.EXPEDITION_HUB,null);
            if(SETTINGS.contains(x,y))return new Choice(Action.SETTINGS,null);
        } else if(page==Page.CAMPAIGN_HUB) {
            if(BACK.contains(x,y))return new Choice(Action.BACK,null);
            for(CampaignRegion r:CampaignRegion.values())if(region(r).contains(x,y))return new Choice(Action.REGION,r.first());
            if(WORLD_RUNS.contains(x,y))return new Choice(Action.EXPEDITION_HUB,null);
            if(WORLD_COLONY.contains(x,y))return new Choice(Action.MASTERY,null);
            if(EXPEDITIONS.contains(x,y))return new Choice(Action.EXPEDITIONS,null);
            if(SKIRMISH.contains(x,y))return new Choice(Action.SKIRMISH,null);
        } else if(page==Page.EXPEDITION_HUB) {
            if(BACK.contains(x,y))return new Choice(Action.BACK,null);
            if(EVOLUTION.contains(x,y))return new Choice(Action.EVOLUTION,null);
            if(ROUTE.contains(x,y))return new Choice(Action.ROUTE,null);
            if(CHALLENGES.contains(x,y))return new Choice(Action.CHALLENGES,null);
        } else if(page==Page.PRACTICE) {
            if(BACK.contains(x,y))return new Choice(Action.BACK,null);
            for(int i=0;i<4;i++) if(front(i).contains(x,y))
                return new Choice(Action.values()[Action.FRONT_1.ordinal()+i],null);
            if(TRAINING.contains(x,y))return new Choice(Action.TRAINING,CampaignLevel.FIRST_CONTACT);
            if(PRACTICE_TRAILS.contains(x,y))return new Choice(Action.PRACTICE_TRAILS,null);
            if(PRACTICE_CLASSIC.contains(x,y))return new Choice(Action.PRACTICE_CLASSIC,null);
            for(Difficulty d:Difficulty.values())if(difficulty(d,1100).contains(x,y))return new Choice(Action.DIFFICULTY,null,d);
        } else if(page==Page.EXPEDITIONS) {
            if(BACK.contains(x,y))return new Choice(Action.BACK,null);
            if(sector>1&&EXP_PREV.contains(x,y))return new Choice(Action.EXP_PREV,null);
            if(sector<progress.expeditions().frontier()&&EXP_NEXT.contains(x,y))return new Choice(Action.EXP_NEXT,null);
            if(progress.expeditions().unlocked(sector)&&EXP_PLAY.contains(x,y))return new Choice(Action.EXP_PLAY,null);
            for(Difficulty d:Difficulty.values())if(difficulty(d,1100).contains(x,y))return new Choice(Action.DIFFICULTY,null,d);
        } else if(page==Page.SETTINGS) {
            if(BACK.contains(x,y))return new Choice(Action.BACK,null);
            if(MUSIC.contains(x,y))return new Choice(Action.MUSIC,null);
            if(EFFECTS.contains(x,y))return new Choice(Action.EFFECTS,null);
            if(MOTION.contains(x,y))return new Choice(Action.MOTION,null);
            if(LANGUAGE.contains(x,y))return new Choice(Action.LANGUAGE,null);
            if(QUALITY.contains(x,y))return new Choice(Action.QUALITY,null);
            if(TOOLS.contains(x,y))return new Choice(Action.TOOLS,null);
        } else if(page==Page.TOOLS) {
            if(BACK.contains(x,y))return new Choice(Action.BACK,null);
            if(COPY_PROGRESS.contains(x,y))return new Choice(Action.COPY_PROGRESS,null);
            if(IMPORT_PROGRESS.contains(x,y))return new Choice(Action.IMPORT_PROGRESS,null);
            if(DIAGNOSTICS.contains(x,y))return new Choice(Action.DIAGNOSTICS,null);
        } else {
            if(back(width).contains(x,y))return new Choice(Action.BACK,null);
            if(REGION_SECTORS.contains(x,y)&&CampaignRegion.values()[levelPage].sectorsAvailable(progress))return new Choice(Action.REGION_SECTORS,CampaignRegion.values()[levelPage].first());
            if(levelPage>0&&previous(width).contains(x,y))return new Choice(Action.PREVIOUS,null);
            if(levelPage<pageCount()-1&&next(width).contains(x,y))return new Choice(Action.NEXT,null);
            for(Difficulty d:Difficulty.values())if(difficulty(d,width).contains(x,y))return new Choice(Action.DIFFICULTY,null,d);
            for(CampaignLevel l:CampaignLevel.values()) if(pageOf(l)==levelPage&&card(l,width).contains(x,y)&&progress.unlocked(l))
                return new Choice(Action.LEVEL,l);
        }
        return new Choice(Action.NONE,null);
    }
    static Page parent(Page page,boolean challenge){
        return switch(page){
            case LEVELS, EXPEDITIONS, PRACTICE -> Page.CAMPAIGN_HUB;
            case EVOLUTION, ROUTE -> challenge?Page.CHALLENGES:Page.EXPEDITION_HUB;
            case CHALLENGES -> Page.EXPEDITION_HUB;
            case STARTER -> Page.ROUTE;
            case TOOLS -> Page.SETTINGS;
            default -> Page.HOME;
        };
    }
    private MenuLayout() {}
}
