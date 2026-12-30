package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.match.ReplayGoal;

/** Device-only collection, independent of campaign unlocks and best times. */
final class ReplayJournal {
    private ReplayJournal(){}
    static Preferences open(){
        try{return Gdx.app.getPreferences("slimewars-replay-goals-v1");}
        catch(RuntimeException unavailable){return null;}
    }
    static int stage(Preferences prefs,CampaignLevel level){
        if(prefs==null)return -1;
        try{
            int value=prefs.getInteger(level.id(),0);
            return value>=0 && value<=2?value:-1;
        }catch(RuntimeException invalid){return -1;}
    }
    static int record(Preferences prefs,CampaignLevel level,BattleSession session){
        if(!session.replayWon())return 0;
        int before=stage(prefs,level);
        if(session.replayGoal()!=ReplayGoal.forStage(level,before))return -1;
        try{
            prefs.putInteger(level.id(),before+1);
            prefs.flush();
            return before+1;
        }catch(RuntimeException failure){
            try{prefs.putInteger(level.id(),before);}catch(RuntimeException ignored){}
            return -1;
        }
    }
    static String label(ReplayGoal goal,UiText ui){
        boolean ru=ui==UiText.RU;
        return switch(goal){
            case EXPAND -> ru?"Приказы к 2 нейтральным базам":"Target two neutral bases";
            case GROUP -> ru?"Атака группой на врага":"Group attack on an enemy";
            case BUILD -> ru?"Начни два улучшения":"Start two upgrades";
            case TRAIL -> ru?"Два ускорения по тропе":"Two trail boosts";
            case SHARES -> ru?"Три разные доли войск":"Use three dispatch sizes";
            case SUPPLY -> ru?"Два подкрепления своим":"Send two reinforcements";
            case GATES -> ru?"Отряды через оба прохода":"Cross both gates";
        };
    }
    static String advice(ReplayGoal goal,UiText ui){
        boolean ru=ui==UiText.RU;
        return switch(goal){
            case EXPAND -> ru?"Отправь войска к двум разным нейтральным базам":"Send troops to two different neutral bases";
            case GROUP -> ru?"Проведи через две свои базы к вражеской":"Drag across two owned bases to an enemy";
            case BUILD -> ru?"Дважды коснись каждой из двух своих баз":"Double-tap each of two owned bases";
            case TRAIL -> ru?"Дождись тропы и отправь по ней ещё два отряда":"Wait for a trail, then send two more armies along it";
            case SHARES -> ru?"Используй три разных процента отправки":"Send troops using three different percentages";
            case SUPPLY -> ru?"Дважды отправь войска на свою базу":"Send reinforcements to your own bases twice";
            case GATES -> ru?"Отправь отряды с базы 3 на 5 и с 4 на 6":"Send troops from 3 to 5 and from 4 to 6";
        };
    }
    static String progress(BattleSession s,UiText ui){
        return label(s.replayGoal(),ui)+"  "+s.replayCount()+"/"+s.replayGoal().required;
    }
}
