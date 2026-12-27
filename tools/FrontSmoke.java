package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.niqzaz.slimewars.ai.Difficulty;
import java.nio.file.Files;
import io.github.niqzaz.slimewars.campaign.*;

/** Render real application screens and drive the input processor in an isolated desktop profile. */
public final class FrontSmoke extends ApplicationAdapter {
    private SlimeWarsGame game;
    private int step;
    private boolean chapter,world;
    private final int width, height;
    private final UiText language;
    private FrontSmoke(int w,int h,UiText language) { width=w; height=h; this.language=language; }
    public static void main(String[] args) throws Exception {
        System.setProperty("user.home",Files.createTempDirectory("front-smoke-").toString());
        int w=Integer.parseInt(args[0]), h=Integer.parseInt(args[1]);
        var config=new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(w,h);
        config.disableAudio(true);
        config.useVsync(false);
        var smoke=new FrontSmoke(w,h,UiText.valueOf(args[2]));
        smoke.chapter=args.length>3&&args[3].equals("chapter");
        smoke.world=args.length>3&&args[3].equals("world");
        new Lwjgl3Application(smoke,config);
    }
    @Override public void create() {
        if(chapter){
            CampaignProgress progress=new CampaignProgress();
            for(CampaignLevel level:CampaignLevel.values())if(level!=CampaignLevel.CITADEL_BREACH)
                progress=progress.recordVictory(level,500);
            Gdx.app.getPreferences("slimewars-campaign").putString("snapshot",ProgressCodec.encode(progress)).flush();
        }
        if(world){
            CampaignProgress progress=new CampaignProgress();
            for(CampaignLevel level:CampaignLevel.values())if(level.ordinal()<8)
                progress=progress.recordVictory(level,level.ordinal()<4?100:60000);
            ExpeditionProgress sectors=progress.expeditions();
            for(int n=1;n<=8;n++)sectors=sectors.win(new io.github.niqzaz.slimewars.match.Expedition(n),Difficulty.NORMAL,100,n<=6?7:3);
            progress=progress.withExpeditions(sectors);
            Gdx.app.getPreferences("slimewars-campaign").putString("snapshot",ProgressCodec.encode(progress)).flush();
        }
        game=new SlimeWarsGame(!world);
        game.create();
        game.changeSettings(new PresentationSettings(false,false,false,language,Difficulty.NORMAL));
    }
    @Override public void resize(int w,int h) { game.resize(w,h); }
    private int x(double x) {return (int)Math.round(width/2.0+(x-550)*height/700.0);}
    private int y(double y) {return (int)Math.round((700-y)*height/700.0);}
    private InputProcessor input(){return Gdx.input.getInputProcessor();}
    private void tap(HudLayout.Area a) {
        input().touchDown(x(a.centerX()),y(a.centerY()),0,0);
        input().touchUp(x(a.centerX()),y(a.centerY()),0,0);
    }
    private void frames(int count) {
        for(int i=0;i<count;i++) game.getScreen().render(.05f);
    }
    private void shot(String label) {
        game.getScreen().render(0);
        byte[] data=ScreenUtils.getFrameBufferPixels(0,0,width,height,true);
        for(int i=3;i<data.length;i+=4) data[i]=(byte)255;
        Pixmap p=new Pixmap(width,height,Pixmap.Format.RGBA8888);
        p.getPixels().put(data).flip();
        PixmapIO.writePNG(Gdx.files.local("visual-evidence/"+width+"-"+language+"-"+label+".png"),p);
        p.dispose();
    }
    private void checkBattle() {
        if (!(game.getScreen() instanceof GameScreen)) throw new AssertionError("Practice card did not launch");
        frames(5);
    }
    private void checkInterruptions() {
        BattleInputController controller = (BattleInputController)input();
        input().touchDown(x(156),y(225),0,0);
        input().touchDragged(x(215),y(483),0);
        input().touchDragged(x(405),y(350),0);
        if (controller.getGesture()==null || controller.getGesture().sendingCount()!=2)
            throw new AssertionError("Expected live group before pause");
        game.pause();
        game.resume();
        if (controller.getGesture()!=null || input().touchUp(x(405),y(350),0,0))
            throw new AssertionError("Stale group release survived background");
        int rx=x(HudLayout.RESTART.centerX()), ry=y(HudLayout.RESTART.centerY());
        input().touchDown(rx,ry,0,0);
        input().keyDown(Input.Keys.R);
        if (input().touchUp(rx,ry,0,0) || controller.pending()!=BattleInputController.Pending.RESTART)
            throw new AssertionError("Old touch confirmed keyboard restart");
        game.pause();
        game.resume();
        if (controller.pending()!=BattleInputController.Pending.NONE)
            throw new AssertionError("Confirmation survived background");
        tap(HudLayout.RESTART);
        if (controller.pending()!=BattleInputController.Pending.RESTART)
            throw new AssertionError("Expected fresh confirmation on paused screen");
        input().keyDown(Input.Keys.BACK);
        tap(HudLayout.RESUME);
    }
    private void chapterFrame() {
        int turn=step++;
        if(turn==0){game.openMissions(CampaignLevel.AMBER_BREACH);return;}
        if(turn==9){Gdx.app.exit();return;}
        CampaignLevel level=CampaignLevel.values()[CampaignLevel.AMBER_BREACH.ordinal()+(turn-1)/2];
        if(turn%2==1){
            frames(8);
            if(turn==1)shot("chapter-menu");
            tap(MenuLayout.card(level,width*700f/height));
        } else {
            checkBattle();
            shot("chapter-"+level.id());
            if(level==CampaignLevel.AMBER_BREACH){
                input().touchDown(x(155),y(225),0,0);
                input().touchDragged(x(695),y(350),0);
                DispatchGesture gesture=((BattleInputController)input()).getGesture();
                if(gesture==null||!gesture.blocked())throw new AssertionError("Campaign gate bypass");
                input().touchUp(x(695),y(350),0,0);
            }
            game.openMissions(level);
        }
    }
    private void worldFrame(){
        float w=width*700f/height;
        switch(step++){
            case 0 -> {frames(8);tap(MenuLayout.HOME_CAMPAIGN);}
            case 1 -> {frames(8);shot("world");tap(MenuLayout.region(CampaignRegion.BORDERLANDS));}
            case 2 -> {
                frames(8);shot("world-locked");
                tap(MenuLayout.card(CampaignLevel.AMBER_BREACH,w));
                if(!(game.getScreen() instanceof MenuScreen))throw new AssertionError("Locked mission launched");
                tap(MenuLayout.back(w));
            }
            case 3 -> {frames(8);tap(MenuLayout.region(CampaignRegion.VERDANT));}
            case 4 -> {frames(8);shot("world-region");tap(MenuLayout.REGION_SECTORS);}
            case 5 -> {frames(8);shot("world-sector");tap(MenuLayout.BACK);}
            case 6 -> {frames(8);tap(MenuLayout.WORLD_COLONY);}
            case 7 -> {frames(8);shot("world-colony");tap(MenuLayout.COLONY_WORLD);}
            case 8 -> {frames(8);tap(MenuLayout.region(CampaignRegion.MYCELIUM));}
            case 9 -> {frames(8);tap(MenuLayout.card(CampaignLevel.ROOTWORKS,w));}
            case 10 -> {checkBattle();shot("world-next-mission");Gdx.app.exit();}
        }
    }
    @Override public void render() {
        if(world){worldFrame();return;}
        if(chapter){chapterFrame();return;}
        switch(step++) {
            case 0 -> {
                frames(8);
                shot("home");
                tap(MenuLayout.FRONT_PICK);
                frames(8);
                shot("practice");
                tap(MenuLayout.BACK);
                frames(8);
                tap(MenuLayout.CONTINUE);
            }
            case 1 -> {
                checkBattle();
                checkInterruptions();
                shot("gates");
                input().touchDown(x(215),y(483),0,0);
                input().touchDragged(x(885),y(483),0);
                DispatchGesture gesture=((BattleInputController)input()).getGesture();
                if(gesture==null || !gesture.blocked()) throw new AssertionError("Ungated crossing allowed");
                shot("blocked");
                input().touchUp(x(885),y(483),0,0);
                frames(3);shot("rejected");
                input().touchDown(x(156),y(225),0,0);
                input().touchDragged(x(215),y(483),0);
                input().touchDragged(x(405),y(350),0);
                gesture=((BattleInputController)input()).getGesture();
                if(gesture==null || gesture.blocked() || gesture.hover()==null || gesture.sendingCount()!=2)
                    throw new AssertionError("Expected grouped supply");
                shot("supply");
                input().touchUp(x(405),y(350),0,0);
                frames(76);
                input().touchDown(x(405),y(350),0,0);
                input().touchDragged(x(695),y(350),0);
                gesture=((BattleInputController)input()).getGesture();
                if(gesture==null || gesture.blocked() || gesture.hover()==null || gesture.sendingCount()!=1)
                    throw new AssertionError("Expected straight assault");
                shot("aim");
                input().touchUp(x(695),y(350),0,0);
                frames(29);
                shot("march");
                input().keyDown(Input.Keys.BACK);
                frames(8);
                shot("pause");
                tap(HudLayout.MENU_HALF);
                frames(8);
                tap(HudLayout.RESTART);
            }
            case 2 -> {frames(8);tap(MenuLayout.front(2));}
            case 3 -> {
                checkBattle();shot("wings");
                input().keyDown(Input.Keys.NUM_4);
                input().touchDown(x(408),y(232),0,0);
                input().touchDragged(x(692),y(232),0);
                input().touchUp(x(692),y(232),0,0);
                input().keyDown(Input.Keys.NUM_2);
                input().touchDown(x(145),y(470),0,0);
                input().touchDragged(x(408),y(472),0);
                input().touchUp(x(408),y(472),0,0);
                frames(100);shot("trail");
                frames(32);shot("hold");
                game.openPracticeMenu();
            }
            case 4 -> {frames(8);tap(MenuLayout.front(0));}
            case 5 -> {
                checkBattle();
                frames(15);
                input().touchDown(x(245),y(215),0,0);
                input().touchDragged(x(450),y(260),0);
                input().touchUp(x(450),y(260),0,0);
                frames(98);shot("threat");
                input().touchDown(x(245),y(215),0,0);
                input().touchDragged(x(450),y(260),0);
                shot("help");
                input().touchUp(x(450),y(260),0,0);
                frames(560);shot("result");
                input().keyDown(Input.Keys.BACK);
            }
            case 6 -> {frames(8);tap(MenuLayout.front(1));}
            case 7 -> {
                checkBattle();
                shot("center");
                if (!Gdx.app.getPreferences("slimewars-campaign").getString("snapshot","").isEmpty())
                    throw new AssertionError("Practice wrote campaign progress");
                Gdx.app.exit();
            }
        }
    }
    @Override public void dispose(){game.dispose();}
}
