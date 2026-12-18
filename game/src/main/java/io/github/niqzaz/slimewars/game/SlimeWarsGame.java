package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.Screen;
import io.github.niqzaz.slimewars.campaign.*;
import java.util.function.Supplier;

/** Owns navigation and the one local progression snapshot; old screens are disposed. */
public final class SlimeWarsGame extends Game {
    private CampaignController campaign;
    private boolean transitionPending;
    @Override public void create() {
        campaign=new CampaignController(new CampaignController.Storage() {
            private Preferences preferences(){return Gdx.app.getPreferences("slimewars-campaign");}
            public String read(){return preferences().getString("snapshot","");}
            public void write(String snapshot){Preferences p=preferences();p.putString("snapshot",snapshot);p.flush();}
        });
        setScreen(new MenuScreen(this,campaign,MenuLayout.Page.HOME));
    }
    void openBattle(CampaignLevel level) {
        if(level!=null&&!campaign.progress().unlocked(level))return;
        navigate(()->new GameScreen(this,campaign,level));
    }
    void openMenu(boolean levels) {
        navigate(()->new MenuScreen(this,campaign,levels?MenuLayout.Page.LEVELS:MenuLayout.Page.HOME));
    }
    private void navigate(Supplier<Screen> factory) {
        if(transitionPending)return;
        transitionPending=true;
        Gdx.app.postRunnable(()->{
            Screen old=getScreen();
            try {setScreen(factory.get());if(old!=null)old.dispose();}
            finally {transitionPending=false;}
        });
    }
    @Override public void dispose() {
        if(getScreen()!=null)getScreen().dispose();
    }
}
