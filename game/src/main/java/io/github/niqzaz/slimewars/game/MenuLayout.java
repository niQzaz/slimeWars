package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.campaign.*;
import java.util.Objects;

/** Drawing and action hit areas share one coordinate system. */
final class MenuLayout {
    enum Page { HOME, LEVELS, SETTINGS }
    enum Action { NONE, CONTINUE, LEVELS, SKIRMISH, SETTINGS, BACK, LEVEL, MUSIC, EFFECTS, MOTION }
    record Choice(Action action, CampaignLevel level) {}
    static final HudLayout.Area CONTINUE=new HudLayout.Area(65,305,435,86);
    static final HudLayout.Area LEVELS=new HudLayout.Area(65,201,435,86);
    static final HudLayout.Area SKIRMISH=new HudLayout.Area(65,97,435,86);
    static final HudLayout.Area SETTINGS=new HudLayout.Area(65,20,435,60);
    static final HudLayout.Area MUSIC=new HudLayout.Area(65,445,970,94);
    static final HudLayout.Area EFFECTS=new HudLayout.Area(65,326,970,94);
    static final HudLayout.Area MOTION=new HudLayout.Area(65,207,970,94);
    static final HudLayout.Area BACK=new HudLayout.Area(48,34,205,76);
    static float contentWidth(float worldWidth){return Math.min(1400,Math.max(1100,worldWidth));}
    static float contentLeft(float worldWidth){return (1100-contentWidth(worldWidth))/2;}
    static HudLayout.Area back(float worldWidth){return new HudLayout.Area(contentLeft(worldWidth)+48,34,205,76);}
    static HudLayout.Area card(CampaignLevel level) {return card(level,1100);}
    static HudLayout.Area card(CampaignLevel level,float worldWidth) {
        float width=(contentWidth(worldWidth)-90-54)/4;
        return new HudLayout.Area(contentLeft(worldWidth)+45+level.ordinal()*(width+18),141,width,408);
    }
    static Choice pick(Page page,float x,float y,CampaignProgress progress) {
        return pick(page,x,y,progress,1100);
    }
    static Choice pick(Page page,float x,float y,CampaignProgress progress,float worldWidth) {
        Objects.requireNonNull(progress);
        if(page==Page.HOME) {
            if(CONTINUE.contains(x,y))return new Choice(Action.CONTINUE,progress.continueLevel());
            if(LEVELS.contains(x,y))return new Choice(Action.LEVELS,null);
            if(SKIRMISH.contains(x,y))return new Choice(Action.SKIRMISH,null);
            if(SETTINGS.contains(x,y))return new Choice(Action.SETTINGS,null);
        } else if(page==Page.SETTINGS) {
            if(BACK.contains(x,y))return new Choice(Action.BACK,null);
            if(MUSIC.contains(x,y))return new Choice(Action.MUSIC,null);
            if(EFFECTS.contains(x,y))return new Choice(Action.EFFECTS,null);
            if(MOTION.contains(x,y))return new Choice(Action.MOTION,null);
        } else {
            if(back(worldWidth).contains(x,y))return new Choice(Action.BACK,null);
            for(CampaignLevel l:CampaignLevel.values()) if(card(l,worldWidth).contains(x,y)&&progress.unlocked(l))
                return new Choice(Action.LEVEL,l);
        }
        return new Choice(Action.NONE,null);
    }
    private MenuLayout() {}
}
