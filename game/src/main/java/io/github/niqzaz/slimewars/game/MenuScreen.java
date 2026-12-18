package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.IntSet;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import io.github.niqzaz.slimewars.campaign.*;
import io.github.niqzaz.slimewars.model.Faction;

import java.util.Locale;

/** Original landscape campaign front end; hit targets are the actual rendered cards. */
final class MenuScreen extends ScreenAdapter {
    private static final Color BG=Color.valueOf("101A27"), PANEL=Color.valueOf("1C2A3A"), BOARD=Color.valueOf("142331"),
        BORDER=Color.valueOf("34485A"), WHITE=Color.valueOf("F3F7F9"), MUTED=Color.valueOf("A9BDC8"),
        MINT=Color.valueOf("73E9BA"), CORAL=Color.valueOf("FF9588"), LILAC=Color.valueOf("B8B8D3"), INK=Color.valueOf("122733");
    private final SlimeWarsGame game;
    private final CampaignController campaign;
    private final ExtendViewport viewport=new ExtendViewport(1100,700,0,700,new OrthographicCamera());
    private final ShapeRenderer shapes=new ShapeRenderer();
    private final SpriteBatch batch=new SpriteBatch();
    private final BitmapFont font=new BitmapFont(Gdx.files.classpath("ui/slime-ui.fnt"),Gdx.files.classpath("ui/slime-ui.png"),false);
    private final GlyphLayout glyph=new GlyphLayout();
    private final MenuInput input=new MenuInput();
    private MenuLayout.Page page;
    private int leftInset,rightInset,topInset,bottomInset;
    MenuScreen(SlimeWarsGame game,CampaignController campaign,MenuLayout.Page page) {
        this.game=game;this.campaign=campaign;this.page=page;
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
    }

    @Override public void show() {
        resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        Gdx.input.setCatchKey(Input.Keys.BACK,true);
        Gdx.input.setInputProcessor(input);
    }
    @Override public void resize(int width,int height) {
        leftInset=Gdx.graphics.getSafeInsetLeft();rightInset=Gdx.graphics.getSafeInsetRight();
        topInset=Gdx.graphics.getSafeInsetTop();bottomInset=Gdx.graphics.getSafeInsetBottom();
        viewport.update(Math.max(1,width-leftInset-rightInset),Math.max(1,height-topInset-bottomInset),true);
        viewport.setScreenPosition(viewport.getScreenX()+leftInset,viewport.getScreenY()+bottomInset);
        viewport.getCamera().position.set(550,350,0);viewport.apply();input.reset();
    }
    @Override public void render(float delta) {
        if(leftInset!=Gdx.graphics.getSafeInsetLeft()||rightInset!=Gdx.graphics.getSafeInsetRight()
            ||topInset!=Gdx.graphics.getSafeInsetTop()||bottomInset!=Gdx.graphics.getSafeInsetBottom())
            resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        ScreenUtils.clear(.035f,.055f,.082f,1);
        viewport.apply();
        shapes.setProjectionMatrix(viewport.getCamera().combined);batch.setProjectionMatrix(viewport.getCamera().combined);
        CampaignProgress progress=campaign.progress();
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(BG);shapes.rect(HudLayout.left(viewport.getWorldWidth()),0,viewport.getWorldWidth(),700);
        if(page==MenuLayout.Page.HOME) homeShapes(progress); else levelShapes(progress);
        shapes.end();
        batch.begin();
        if(page==MenuLayout.Page.HOME) homeText(progress); else levelText(progress);
        if(!campaign.warning().isEmpty()) text(campaign.warning(),page==MenuLayout.Page.HOME?65:MenuLayout.contentLeft(viewport.getWorldWidth())+284,72,21,CORAL);
        batch.end();
    }
    private void homeShapes(CampaignProgress progress) {
        button(MenuLayout.CONTINUE,MINT,true);
        button(MenuLayout.LEVELS,BORDER,false);
        button(MenuLayout.SKIRMISH,BORDER,false);
        panel(550,97,485,507,PANEL);
        panel(570,222,445,200,BOARD);
        diagram(progress.continueLevel(),590,230,405,184);
        float fraction=progress.completedCount()/(float)CampaignLevel.values().length;
        panel(583,155,419,11,BORDER);
        if(fraction>0){shapes.setColor(MINT);shapes.rect(583,155,419*fraction,11);}
        // Small slime with two eyes, built from original game primitives.
        shapes.setColor(MINT);shapes.circle(94,549,29,32);
        shapes.setColor(INK);shapes.circle(85,552,4,12);shapes.circle(103,552,4,12);
        shapes.setColor(WHITE);shapes.circle(82,561,3,10);
    }
    private void homeText(CampaignProgress progress) {
        text("SLIMEWARS",65,649,64,WHITE);
        text("Grow. Connect. Conquer.",65,502,31,MINT);
        text("Offline colony strategy",65,453,25,MUTED);
        center(progress.completedCount()==0?"Start campaign":progress.completedCount()==CampaignLevel.values().length?"Replay final mission":"Continue campaign",
            MenuLayout.CONTINUE.centerX(),MenuLayout.CONTINUE.centerY(),34,INK);
        center("Choose level",MenuLayout.LEVELS.centerX(),MenuLayout.LEVELS.centerY(),31,WHITE);
        center("Skirmish",MenuLayout.SKIRMISH.centerX(),MenuLayout.SKIRMISH.centerY(),31,WHITE);
        text(progress.completedCount()==CampaignLevel.values().length?"CAMPAIGN COMPLETE":"NEXT MISSION",583,573,22,MINT);
        text(progress.continueLevel().title(),583,533,40,WHITE);
        text(progress.continueLevel().difficulty(),583,489,20,MINT);
        text(progress.continueLevel().description(),583,451,21,MUTED);
        text(progress.completedCount()+" / "+CampaignLevel.values().length+" missions cleared",583,200,25,WHITE);
        text("Best times saved on this device",583,131,21,MUTED);
    }
    private void levelShapes(CampaignProgress progress) {
        for(CampaignLevel level:CampaignLevel.values()) {
            HudLayout.Area a=MenuLayout.card(level,viewport.getWorldWidth());
            boolean unlocked=progress.unlocked(level), cleared=progress.cleared(level);
            panel(a.x(),a.y(),a.width(),a.height(),cleared?MINT:unlocked?BORDER:BOARD);
            panel(a.x()+2,a.y()+2,a.width()-4,a.height()-4,PANEL);
            panel(a.x()+12,a.y()+125,a.width()-24,155,BOARD);
            diagram(level,a.x()+19,a.y()+135,a.width()-38,135);
            HudLayout.Area status=new HudLayout.Area(a.x()+12,a.y()+13,a.width()-24,78);
            button(status,unlocked?MINT:BORDER,unlocked);
            if(!unlocked) {
                float cx=a.centerX()-53,cy=a.y()+52;
                shapes.setColor(MUTED);shapes.rect(cx-9,cy-9,18,14);
                shapes.rect(cx-7,cy+4,3,9);shapes.rect(cx+4,cy+4,3,9);
                shapes.rect(cx-7,cy+10,14,3);
            }
        }
        button(MenuLayout.back(viewport.getWorldWidth()),BORDER,false);
    }
    private void levelText(CampaignProgress progress) {
        float left=MenuLayout.contentLeft(viewport.getWorldWidth());
        text("Campaign",left+45,668,52,WHITE);
        text(progress.completedCount()+" of "+CampaignLevel.values().length+" missions cleared",left+46,608,27,MUTED);
        for(CampaignLevel level:CampaignLevel.values()) {
            HudLayout.Area a=MenuLayout.card(level,viewport.getWorldWidth());float mid=a.centerX();
            boolean unlocked=progress.unlocked(level), cleared=progress.cleared(level);
            text(String.format(Locale.ROOT,"%02d",level.ordinal()+1),a.x()+15,a.y()+390,28,unlocked?MINT:MUTED);
            center(level.title(),mid,a.y()+342,28,unlocked?WHITE:MUTED);
            center(level.difficulty(),mid,a.y()+303,20,unlocked?MINT:MUTED);
            String small=cleared?"Best  "+formatTime(progress.bestTicks(level)):unlocked?"Ready to play":"Win previous level";
            center(small,mid,a.y()+106,20,MUTED);
            center(cleared?"Replay":unlocked?"Play":"Locked",unlocked?mid:mid+12,a.y()+52,unlocked?27:23,unlocked?INK:MUTED);
        }
        HudLayout.Area back=MenuLayout.back(viewport.getWorldWidth());
        center("Back",back.centerX(),back.centerY(),28,WHITE);
    }
    static String formatTime(long ticks) {
        long seconds=ticks/20;
        return String.format(Locale.ROOT,"%02d:%02d",seconds/60,seconds%60);
    }
    private void diagram(CampaignLevel level,float x,float y,float w,float h) {
        for(CampaignLevel.Nest n:level.nests()) {
            float px=x+n.x()/1100f*w,py=y+(n.y()-115)/475f*h;
            // Deliberately schematic: preview layout, not a second gameplay renderer.
            Color c=n.owner()==Faction.PLAYER?MINT:n.owner()==Faction.ENEMY?CORAL:LILAC;
            int sides=n.owner()==Faction.PLAYER?24:n.owner()==Faction.ENEMY?4:6;
            float radius=w>350?15:9;
            shapes.setColor(c);shapes.circle(px,py,radius,sides);
            shapes.setColor(INK);shapes.circle(px,py,radius-3,sides);
            shapes.setColor(c);shapes.circle(px,py,radius*.29f,12);
        }
    }
    private void button(HudLayout.Area a,Color color,boolean filled) {
        panel(a.x(),a.y(),a.width(),a.height(),color);
        if(!filled)panel(a.x()+2,a.y()+2,a.width()-4,a.height()-4,BOARD);
    }
    private void panel(float x,float y,float w,float h,Color color) {
        float r=Math.min(16,Math.min(w,h)/2);
        shapes.setColor(color);shapes.rect(x+r,y,w-2*r,h);shapes.rect(x,y+r,w,h-2*r);
        shapes.circle(x+r,y+r,r,20);shapes.circle(x+w-r,y+r,r,20);
        shapes.circle(x+r,y+h-r,r,20);shapes.circle(x+w-r,y+h-r,r,20);
    }
    private void text(String s,float x,float top,float size,Color color) {
        font.getData().setScale(size/40);font.setColor(color);font.draw(batch,s,x,top);
    }
    private void center(String s,float x,float y,float size,Color color) {
        font.getData().setScale(size/40);font.setColor(color);glyph.setText(font,s);
        font.draw(batch,glyph,x-glyph.width/2,y+glyph.height/2);
    }
    private void choose(MenuLayout.Choice choice) {
        switch(choice.action()) {
            case CONTINUE,LEVEL -> game.openBattle(choice.level());
            case SKIRMISH -> game.openBattle(null);
            case LEVELS -> page=MenuLayout.Page.LEVELS;
            case BACK -> page=MenuLayout.Page.HOME;
            case NONE -> {}
        }
    }
    @Override public void pause(){input.reset();}
    @Override public void hide(){
        input.reset();
        if(Gdx.input.getInputProcessor()==input){Gdx.input.setInputProcessor(null);Gdx.input.setCatchKey(Input.Keys.BACK,false);}
    }
    @Override public void dispose(){hide();font.dispose();batch.dispose();shapes.dispose();}
    private final class MenuInput extends InputAdapter {
        private final IntSet touches=new IntSet();
        private final Vector2 point=new Vector2(),origin=new Vector2();
        private int active=-1;
        private boolean cancelled;
        void reset(){touches.clear();active=-1;cancelled=false;}
        private boolean inside(int x,int y) {
            int by=Gdx.graphics.getHeight()-1-y;
            return x>=viewport.getScreenX()&&x<viewport.getScreenX()+viewport.getScreenWidth()
                &&by>=viewport.getScreenY()&&by<viewport.getScreenY()+viewport.getScreenHeight();
        }
        private void unproject(int x,int y){viewport.unproject(point.set(x,y));}
        @Override public boolean touchDown(int x,int y,int pointer,int button){
            if(button!=Input.Buttons.LEFT)return false;
            touches.add(pointer);
            if(touches.size>1||cancelled||!inside(x,y)){cancelled=true;active=-1;return true;}
            unproject(x,y);origin.set(point);active=pointer;return true;
        }
        @Override public boolean touchDragged(int x,int y,int pointer) {
            if(pointer==active){unproject(x,y);if(origin.dst(point)>22)cancelled=true;}
            return touches.contains(pointer);
        }
        @Override public boolean touchUp(int x,int y,int pointer,int button){
            if(button!=Input.Buttons.LEFT||!touches.remove(pointer))return false;
            if(pointer==active&&!cancelled&&inside(x,y)){
                unproject(x,y);
                MenuLayout.Choice a=MenuLayout.pick(page,origin.x,origin.y,campaign.progress(),viewport.getWorldWidth());
                MenuLayout.Choice b=MenuLayout.pick(page,point.x,point.y,campaign.progress(),viewport.getWorldWidth());
                if(origin.dst(point)<=22&&a.equals(b))choose(b);
            }
            if(touches.size==0)reset();return true;
        }
        @Override public boolean touchCancelled(int x,int y,int pointer,int button){
            touches.remove(pointer);active=-1;cancelled=touches.size!=0;return true;
        }
        @Override public boolean keyDown(int keycode){
            if(keycode==Input.Keys.BACK||keycode==Input.Keys.ESCAPE){
                if(page==MenuLayout.Page.LEVELS)page=MenuLayout.Page.HOME;
                else Gdx.app.exit();
                return true;
            }
            if(keycode==Input.Keys.ENTER&&page==MenuLayout.Page.HOME){game.openBattle(campaign.progress().continueLevel());return true;}
            return false;
        }
    }
}
