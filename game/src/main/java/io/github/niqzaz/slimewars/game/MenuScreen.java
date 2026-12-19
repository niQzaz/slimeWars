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
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.model.Faction;
import io.github.niqzaz.slimewars.model.GameWorld;
import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.match.Expedition;

import java.util.Locale;

/** Original landscape campaign front end; hit targets are the actual rendered cards. */
final class MenuScreen extends ScreenAdapter {
    private static final Color BG=Color.valueOf("0C1C24"), PANEL=Color.valueOf("162D36"), BOARD=Color.valueOf("10272E"),
        BORDER=Color.valueOf("35555B"), WHITE=Color.valueOf("F3F7F9"), MUTED=Color.valueOf("A9BDC8"),
        MINT=Color.valueOf("83F1C0"), CORAL=Color.valueOf("FF9C88"), LILAC=Color.valueOf("C5BFE3"), INK=Color.valueOf("122733");
    private final SlimeWarsGame game;
    private final CampaignController campaign;
    private final GelArt art;
    private final Atmosphere atmosphere;
    private static final Color DEEP=Color.valueOf("0B1828"), GLASS=Color.valueOf("243E4A"),
        SHINE=Color.valueOf("527D7E"), MINT_TOP=Color.valueOf("C2FFE1"), MINT_BOTTOM=Color.valueOf("55C9A1"),
        GOLD=Color.valueOf("FFE3A0"), DARK_GLASS=new Color(.025f,.055f,.09f,.88f);
    private float pageAge,clock;
    private MenuLayout.Page lastPage;
    private int lastLevelPage=-1;
    private final ExtendViewport viewport=new ExtendViewport(1100,700,0,700,new OrthographicCamera());
    private final ShapeRenderer shapes=new ShapeRenderer();
    private final SpriteBatch batch=new SpriteBatch();
    private final BitmapFont font=new BitmapFont(Gdx.files.classpath("ui/slime-ui.fnt"),Gdx.files.classpath("ui/slime-ui.png"),false);
    private final GlyphLayout glyph=new GlyphLayout();
    private final MenuInput input=new MenuInput();
    private MenuLayout.Page page;
    private int levelPage,sector;
    private Expedition expedition;
    private GameWorld expeditionPreview;
    private String toolsStatus="";
    private boolean toolsError;
    private int leftInset,rightInset,topInset,bottomInset;
    MenuScreen(SlimeWarsGame game,CampaignController campaign,MenuLayout.Page page) {
        this(game,campaign,page,campaign.progress().expeditions().frontier());
    }
    MenuScreen(SlimeWarsGame game,CampaignController campaign,MenuLayout.Page page,int sector) {
        this.game=game;this.campaign=campaign;this.page=page;this.art=game.art();this.atmosphere=new Atmosphere(art);this.levelPage=MenuLayout.pageOf(campaign.progress().continueLevel());
        selectSector(Math.min(sector,campaign.progress().expeditions().frontier()));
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
        boolean reduced=game.settings().reducedMotion();
        float step=Math.max(0,Math.min(delta,.075f));
        clock=(clock+step)%3600;
        if(page!=lastPage||levelPage!=lastLevelPage){pageAge=0;lastPage=page;lastLevelPage=levelPage;}
        pageAge=Math.min(1,pageAge+step);
        float width=viewport.getWorldWidth(),left=HudLayout.left(width);
        batch.begin();
        batch.setColor(page==MenuLayout.Page.HOME?.86f:.36f,page==MenuLayout.Page.HOME?.86f:.41f,page==MenuLayout.Page.HOME?.86f:.48f,1);
        art.hero(batch,left,0,width,700);
        batch.setColor(1,1,1,1);
        atmosphere.draw(batch,Biome.FOREST,game.settings().quality(),reduced,clock,left,0,width,700);
        batch.end();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA,GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        if(page!=MenuLayout.Page.HOME){
            shapes.setColor(.02f,.045f,.075f,.68f);shapes.rect(left,0,width,700);
        }
        switch(page){
            case HOME->homeShapes(progress);
            case LEVELS->levelShapes(progress);
            case SETTINGS->settingsShapes();
            case TOOLS->toolsShapes();
            case EXPEDITIONS->expeditionShapes();
        }
        shapes.end();
        batch.begin();batch.setColor(Color.WHITE);
        switch(page){
            case HOME->{
                float bob=reduced?0:(float)Math.abs(Math.sin(clock*3.2));
                batch.draw(art.slime(Faction.PLAYER,1),66,507+bob*8,72-bob*7,72+bob*6);
                batch.draw(art.slime(Faction.PLAYER,3),146,515-bob*5,50+bob*4,50-bob*4);
                homeText(progress);
            }
            case LEVELS->{levelArt();levelText(progress);}
            case SETTINGS->settingsText();
            case TOOLS->toolsText(progress);
            case EXPEDITIONS->expeditionText(progress.expeditions());
        }
        if(!campaign.warning().isEmpty()&&page==MenuLayout.Page.LEVELS)
            centerFit(t(campaign.warning()),550,119,19,900,CORAL);
        else if(!campaign.warning().isEmpty()&&page==MenuLayout.Page.HOME)
            fit(t(campaign.warning()),562,81,18,465,CORAL);
        batch.end();
        if(!reduced&&pageAge<.24f){
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA,GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapes.begin(ShapeRenderer.ShapeType.Filled);
            shapes.setColor(.025f,.055f,.09f,.5f*(1-VisualMotion.ease(pageAge/.24f)));
            shapes.rect(left,0,width,700);shapes.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }
    }
    private void homeShapes(CampaignProgress progress) {
        panel(42,8,481,684,DARK_GLASS);
        panel(548,97,489,247,DARK_GLASS);
        shapes.setColor(SHINE);shapes.rect(568,338,449,2);
        button(MenuLayout.CONTINUE,MINT,true);
        button(MenuLayout.LEVELS,BORDER,false);
        button(MenuLayout.SKIRMISH,BORDER,false);
        button(MenuLayout.SETTINGS,BORDER,false);
        button(MenuLayout.EXPEDITIONS,MINT,true);
        float fraction=progress.completedCount()/(float)CampaignLevel.values().length;
        panel(578,155,429,11,BORDER);
        if(fraction>0){shapes.setColor(MINT);shapes.rect(578,155,429*fraction,11);}
    }
    private void homeText(CampaignProgress progress) {
        text("SLIMEWARS",68,644,64,INK);
        text("SLIME",65,649,64,WHITE);
        glyph.setText(font,"SLIME");
        text("WARS",65+glyph.width,649,64,MINT);
        fit(t("Capture. Connect. Conquer."),65,492,28,435,MINT);
        text(t("Offline colony strategy"),65,448,25,MUTED);
        centerFit(t(progress.completedCount()==0?"Start campaign":progress.completedCount()==CampaignLevel.values().length?"Replay final mission":"Continue campaign"),
            MenuLayout.CONTINUE.centerX(),MenuLayout.CONTINUE.centerY(),34,410,INK);
        center(t("Choose level"),MenuLayout.LEVELS.centerX(),MenuLayout.LEVELS.centerY(),31,WHITE);
        centerFit(t("Skirmish")+" / "+ui().difficulty(game.settings().difficulty()),MenuLayout.SKIRMISH.centerX(),MenuLayout.SKIRMISH.centerY(),31,405,WHITE);
        centerFit(t("Expeditions")+" / "+progress.expeditions().cleared()+" / "+Expedition.COUNT,MenuLayout.EXPEDITIONS.centerX(),MenuLayout.EXPEDITIONS.centerY(),28,455,INK);
        center(t("Settings"),MenuLayout.SETTINGS.centerX(),MenuLayout.SETTINGS.centerY(),26,WHITE);
        fit(t(progress.completedCount()==CampaignLevel.values().length?"CAMPAIGN COMPLETE":"NEXT MISSION"),578,325,20,280,MINT);
        centerFit(progress.continueLevel().isTutorial()?t("TRAINING"):ui().difficulty(game.settings().difficulty()),952,315,19,135,MUTED);
        fit(t(progress.continueLevel().title()),578,294,39,429,WHITE);
        fit(t(progress.continueLevel().description()),578,245,21,429,MUTED);
        text(progress.completedCount()+" / "+CampaignLevel.values().length+" "+t("missions cleared"),578,199,25,WHITE);
        fit(t("Best times saved on this device"),578,131,21,429,MUTED);
    }
    private void selectSector(int n){
        sector=Math.max(1,Math.min(n,campaign.progress().expeditions().frontier()));
        expedition=new Expedition(sector);
        expeditionPreview=expedition.newWorld();
    }
    private void expeditionShapes(){
        panel(65,151,540,390,DARK_GLASS);
        panel(624,151,411,390,DARK_GLASS);
        button(MenuLayout.BACK,BORDER,false);
        if(sector>1)button(MenuLayout.EXP_PREV,BORDER,false);
        if(sector<campaign.progress().expeditions().frontier())button(MenuLayout.EXP_NEXT,BORDER,false);
        button(MenuLayout.EXP_PLAY,MINT,true);
        for(Difficulty d:Difficulty.values())button(MenuLayout.difficulty(d,1100),
            game.settings().difficulty()==d?MINT:BORDER,game.settings().difficulty()==d);
    }
    private void expeditionText(ExpeditionProgress progress){
        text(t("Expeditions"),65,665,49,WHITE);
        fit(t("Sectors cleared")+" "+progress.cleared()+"/"+Expedition.COUNT+"   "+t("Medals")+" "+progress.medals(game.settings().difficulty())+"/"+(Expedition.COUNT*3),
            66,605,27,485,MINT);
        for(Difficulty d:Difficulty.values()){
            HudLayout.Area a=MenuLayout.difficulty(d,1100);
            centerFit(ui().difficulty(d),a.centerX(),a.centerY(),23,a.width()-12,game.settings().difficulty()==d?INK:WHITE);
        }
        fit(t("Sector")+" "+sector+" / "+Expedition.COUNT+"   "+t(switch(expedition.layout()){
            case CROSSING->"Crossing";case FLANKS->"Twin fronts";case SIEGE->"Shell siege";}),83,520,30,502,WHITE);
        Biome biome=Biome.values()[expedition.biomeIndex()];
        art.floor(batch,biome,82,202,506,270);
        for(Base base:expeditionPreview.getBases()){
            float x=82+(float)base.getPosition().x()/1100*506;
            float y=202+((float)base.getPosition().y()-115)/475*270;
            if(expedition.control()&&base.getId()==expedition.targetId()){
                batch.setColor(GOLD);
                batch.draw(art.nest(Faction.NEUTRAL,1),x-24,y-24,48,48);
                batch.setColor(Color.WHITE);
            }
            batch.draw(art.nest(base.getOwner(),1),x-17,y-17,34,34);
        }
        fit(t(biome.title),84,185,23,500,MUTED);
        fit(t(expedition.control()?"Hold the relay":"Total conquest"),642,520,31,375,WHITE);
        fit(t(expedition.control()?"Hold the golden relay for 20 seconds.":"Eliminate all enemy bases and armies."),642,470,24,375,MUTED);
        if(expedition.control())fit(t("Both sides can win by holding it."),642,437,22,375,MUTED);
        var record=progress.record(sector,game.settings().difficulty());
        int bits=record==null?0:record.medals();
        medalLine("Win the battle",1,bits,380);
        medalLine(t("Win within")+" "+expedition.speedSeconds()+" "+t("sec"),2,bits,334,true);
        medalLine("Build a level II trail and win",4,bits,288);
        fit(t("Best time")+": "+(record==null?t("No record"):preciseTime(record.ticks())),
            642,228,27,375,GOLD);
        fit(t("Medals improve your record, not your army."),642,185,20,375,MUTED);
        center(t("Home"),MenuLayout.BACK.centerX(),72,28,WHITE);
        if(sector>1)centerFit(t("Previous"),MenuLayout.EXP_PREV.centerX(),72,25,155,WHITE);
        if(sector<progress.frontier())centerFit(t("Next"),MenuLayout.EXP_NEXT.centerX(),72,25,155,WHITE);
        center(t(record==null?"Play":"Replay"),MenuLayout.EXP_PLAY.centerX(),72,31,INK);
        if(!campaign.warning().isEmpty())centerFit(t(campaign.warning()),550,127,18,900,CORAL);
    }
    private void medalLine(String label,int flag,int bits,float y){medalLine(label,flag,bits,y,false);}
    private void medalLine(String label,int flag,int bits,float y,boolean translated){
        boolean earned=(bits&flag)!=0;
        text(earned?"★":"☆",642,y,30,earned?GOLD:MUTED);
        fit(translated?label:t(label),679,y,24,336,earned?WHITE:MUTED);
    }
    private void levelShapes(CampaignProgress progress) {
        for(CampaignLevel level:CampaignLevel.values()) {
            if(MenuLayout.pageOf(level)!=levelPage)continue;
            HudLayout.Area a=MenuLayout.card(level,viewport.getWorldWidth());
            boolean unlocked=progress.unlocked(level), cleared=progress.cleared(level);
            panel(a.x(),a.y(),a.width(),a.height(),cleared?MINT:unlocked?BORDER:BOARD);
            panel(a.x()+2,a.y()+2,a.width()-4,a.height()-4,PANEL);
            panel(a.x()+12,a.y()+125,a.width()-24,155,BOARD);
            HudLayout.Area status=new HudLayout.Area(a.x()+12,a.y()+13,a.width()-24,78);
            button(status,unlocked?MINT:BORDER,unlocked);
            if(!unlocked) {
                float cx=a.x()+27,cy=a.y()+52;
                shapes.setColor(MUTED);shapes.rect(cx-9,cy-9,18,14);
                shapes.rect(cx-7,cy+4,3,9);shapes.rect(cx+4,cy+4,3,9);
                shapes.rect(cx-7,cy+10,14,3);
            }
        }
        float width=viewport.getWorldWidth();
        button(MenuLayout.back(width),BORDER,false);
        if(levelPage>0)button(MenuLayout.previous(width),BORDER,false);
        if(levelPage<MenuLayout.pageCount()-1)button(MenuLayout.next(width),BORDER,false);
        for(Difficulty d:Difficulty.values())button(MenuLayout.difficulty(d,width),
            game.settings().difficulty()==d?MINT:BORDER,game.settings().difficulty()==d);
    }
    private void levelText(CampaignProgress progress) {
        float left=MenuLayout.contentLeft(viewport.getWorldWidth());
        text(t("Campaign"),left+45,668,52,WHITE);
        text(progress.completedCount()+" / "+CampaignLevel.values().length+" "+t("missions cleared"),left+46,608,27,MUTED);
        float width=viewport.getWorldWidth();
        text(t("Difficulty"),MenuLayout.difficulty(Difficulty.EASY,width).x(),682,19,MUTED);
        for(Difficulty d:Difficulty.values()){
            HudLayout.Area a=MenuLayout.difficulty(d,width);
            centerFit(ui().difficulty(d),a.centerX(),a.centerY(),23,a.width()-12,game.settings().difficulty()==d?INK:WHITE);
        }
        for(CampaignLevel level:CampaignLevel.values()) {
            if(MenuLayout.pageOf(level)!=levelPage)continue;
            HudLayout.Area a=MenuLayout.card(level,viewport.getWorldWidth());float mid=a.centerX();
            boolean unlocked=progress.unlocked(level), cleared=progress.cleared(level);
            text(String.format(Locale.ROOT,"%02d",level.ordinal()+1),a.x()+15,a.y()+390,28,unlocked?MINT:MUTED);
            centerFit(t(level.title()),mid,a.y()+342,28,a.width()-20,unlocked?WHITE:MUTED);
            centerFit(t(level.hasSpecializations()?level.difficulty():Biome.forLevel(level).title),mid,a.y()+303,21,a.width()-20,unlocked?MINT:MUTED);
            Long best=progress.bestTicks(level,game.settings().difficulty());
            int stars=progress.stars(level,game.settings().difficulty());
            String small=best!=null?UiText.stars(stars)+"  "+preciseTime(best)
                :unlocked?"3★ ≤ "+formatTime(level.goldSeconds()*20L):t("Win previous level");
            centerFit(small,mid,a.y()+106,20,a.width()-18,best!=null?GOLD:MUTED);
            centerFit(t(cleared?"Replay":unlocked?"Play":"Locked"),unlocked?mid:mid+9,a.y()+52,unlocked?27:23,a.width()-56,unlocked?INK:MUTED);
        }
        HudLayout.Area back=MenuLayout.back(viewport.getWorldWidth());
        center(t("Home"),back.centerX(),back.centerY(),28,WHITE);
        if(levelPage>0)centerFit(t("Previous"),MenuLayout.previous(width).centerX(),72,25,145,WHITE);
        if(levelPage<MenuLayout.pageCount()-1)centerFit(t("Next"),MenuLayout.next(width).centerX(),72,25,145,WHITE);
        center((levelPage+1)+" / "+MenuLayout.pageCount(),550,72,25,MUTED);
    }
    static String formatTime(long ticks) {
        long seconds=ticks/20;
        return String.format(Locale.ROOT,"%02d:%02d",seconds/60,seconds%60);
    }
    static String preciseTime(long ticks) {
        return formatTime(ticks)+String.format(Locale.ROOT,".%02d",(ticks%20)*5);
    }
    private void levelArt(){
        for(CampaignLevel level:CampaignLevel.values()){
            if(MenuLayout.pageOf(level)!=levelPage)continue;
            HudLayout.Area a=MenuLayout.card(level,viewport.getWorldWidth());
            float x=a.x()+15,y=a.y()+129,w=a.width()-30,h=147;
            batch.setColor(1,1,1,campaign.progress().unlocked(level)?1:.67f);
            art.floor(batch,Biome.forLevel(level),x,y,w,h);
            batch.setColor(1,1,1,1);
            float symbol=Math.min(33,w/7);
            for(CampaignLevel.Nest n:level.nests()) {
                float px=x+12+n.x()/1100f*(w-24),py=y+8+(n.y()-115)/475f*(h-16);
                batch.draw(art.nest(n.owner(),1),px-symbol/2,py-symbol/2,symbol,symbol);
            }
        }
    }
    private void settingsShapes(){
        PresentationSettings options=game.settings();
        settingsRow(MenuLayout.MUSIC,options.music());
        settingsRow(MenuLayout.EFFECTS,options.effects());
        settingsRow(MenuLayout.MOTION,options.reducedMotion());
        settingsRow(MenuLayout.LANGUAGE,true);
        settingsRow(MenuLayout.QUALITY,true);
        button(MenuLayout.TOOLS,BORDER,false);
        button(MenuLayout.BACK,BORDER,false);
    }
    private void settingsRow(HudLayout.Area a,boolean on){
        panel(a.x(),a.y(),a.width(),a.height(),BORDER);
        panel(a.x()+2,a.y()+2,a.width()-4,a.height()-4,PANEL);
        panel(a.x()+a.width()-160,a.y()+13,136,60,on?MINT:BOARD);
    }
    private void settingsText(){
        text(t("Settings"),65,659,52,WHITE);
        text(t("Sound, motion and language"),65,605,27,MUTED);
        PresentationSettings options=game.settings();
        settingsRowText(MenuLayout.MUSIC,"Music","Ambient Gel Garden soundtrack",options.music());
        settingsRowText(MenuLayout.EFFECTS,"Sound effects","Dispatch, impact, capture and victory cues",options.effects());
        settingsRowText(MenuLayout.MOTION,"Reduced motion","Less bounce and particles; instant share menu",options.reducedMotion());
        settingsRowText(MenuLayout.LANGUAGE,"Language","Interface language",true,options.language()==UiText.RU?"RU":"EN");
        text(t("Graphics quality"),MenuLayout.QUALITY.x()+25,MenuLayout.QUALITY.y()+54,28,WHITE);
        centerFit(t(options.quality().label()),MenuLayout.QUALITY.x()+MenuLayout.QUALITY.width()-92,
            MenuLayout.QUALITY.centerY(),25,125,INK);
        centerFit(t("Beta tools"),MenuLayout.TOOLS.centerX(),MenuLayout.TOOLS.centerY(),26,MenuLayout.TOOLS.width()-22,WHITE);
        center(t("Back"),MenuLayout.BACK.centerX(),MenuLayout.BACK.centerY(),28,WHITE);
        if(!game.settingsWarning().isEmpty())fit(t(game.settingsWarning()),285,580,19,740,CORAL);
    }
    private void toolsShapes(){
        button(MenuLayout.COPY_PROGRESS,MINT,true);
        button(MenuLayout.IMPORT_PROGRESS,BORDER,false);
        settingsRow(MenuLayout.DIAGNOSTICS,game.settings().diagnostics());
        button(MenuLayout.BACK,BORDER,false);
    }
    private void toolsText(CampaignProgress progress){
        fit(t("Progress and diagnostics"),65,659,50,970,WHITE);
        text(progress.completedCount()+" / "+CampaignLevel.values().length+" "+t("missions cleared"),65,580,28,MINT);
        fit(t("Copy the code to a safe place before reinstalling."),65,530,25,970,MUTED);
        fit(t("Import adds progress and keeps the best records."),65,493,25,970,MUTED);
        centerFit(t("Copy save code"),MenuLayout.COPY_PROGRESS.centerX(),MenuLayout.COPY_PROGRESS.centerY(),30,430,INK);
        centerFit(t("Import from clipboard"),MenuLayout.IMPORT_PROGRESS.centerX(),MenuLayout.IMPORT_PROGRESS.centerY(),30,430,WHITE);
        if(!toolsStatus.isEmpty())fit(t(toolsStatus),65,320,25,970,toolsError?CORAL:MINT);
        if(!campaign.warning().isEmpty())fit(t(campaign.warning()),65,278,20,970,CORAL);
        settingsRowText(MenuLayout.DIAGNOSTICS,"Frame diagnostics","Show FPS / p95 frame time in battle",game.settings().diagnostics());
        if(!game.settingsWarning().isEmpty())fit(t(game.settingsWarning()),285,123,19,740,CORAL);
        center(t("Back"),MenuLayout.BACK.centerX(),MenuLayout.BACK.centerY(),28,WHITE);
    }
    private void copyProgress(){
        try {
            String code=campaign.exportCode();
            if(code==null){toolsStatus="Save unavailable for transfer.";toolsError=true;return;}
            Gdx.app.getClipboard().setContents(code);
            toolsStatus="Code copied. Save it outside the game.";toolsError=false;
        } catch(RuntimeException failure){toolsStatus="Clipboard unavailable.";toolsError=true;}
    }
    private void importProgress(){
        try {
            CampaignController.ImportResult result=campaign.importCode(Gdx.app.getClipboard().getContents());
            toolsError=result!=CampaignController.ImportResult.IMPORTED&&result!=CampaignController.ImportResult.UNCHANGED;
            toolsStatus=switch(result){
                case IMPORTED->"Progress merged and saved.";
                case UNCHANGED->"No new records to import.";
                case INVALID->"Invalid or incomplete save code.";
                case INCOMPATIBLE->"This code needs a newer game version.";
                case UNAVAILABLE->"Save unavailable for transfer.";
                case WRITE_FAILED->"Import could not be saved. Try again.";
            };
        } catch(RuntimeException failure){toolsStatus="Clipboard unavailable.";toolsError=true;}
    }
    private void settingsRowText(HudLayout.Area a,String title,String description,boolean on){
        settingsRowText(a,title,description,on,t(on?"ON":"OFF"));
    }
    private void settingsRowText(HudLayout.Area a,String title,String description,boolean on,String value){
        text(t(title),a.x()+25,a.y()+72,30,WHITE);
        fit(t(description),a.x()+25,a.y()+32,22,a.width()-210,MUTED);
        center(value,a.x()+a.width()-92,a.centerY(),28,on?INK:WHITE);
    }
    private void button(HudLayout.Area a,Color color,boolean filled) {
        panel(a.x(),a.y()-3,a.width(),a.height(),INK);
        panel(a.x(),a.y(),a.width(),a.height(),color);
        if(!filled){
            panel(a.x()+2,a.y()+2,a.width()-4,a.height()-4,DEEP);
            shapes.rect(a.x()+11,a.y()+4,a.width()-22,a.height()-8,DEEP,DEEP,GLASS,GLASS);
        } else {
            panel(a.x()+2,a.y()+2,a.width()-4,a.height()-4,MINT_BOTTOM);
            shapes.rect(a.x()+11,a.y()+4,a.width()-22,a.height()-8,MINT_BOTTOM,MINT_BOTTOM,MINT_TOP,MINT_TOP);
        }
        shapes.setColor(filled?MINT_TOP:SHINE);
        boolean pressed=input.active>=0&&!input.cancelled&&a.contains(input.origin.x,input.origin.y);
        float highlight=game.settings().reducedMotion()?1:.88f+.12f*(float)Math.sin(clock*2.6);
        if(pressed){shapes.setColor(.02f,.06f,.09f,.27f);shapes.rect(a.x()+9,a.y()+7,a.width()-18,a.height()-14);shapes.setColor(filled?MINT_TOP:SHINE);}
        shapes.rect(a.x()+17,a.y()+a.height()-5,(a.width()-34)*highlight,1.5f);
    }
    private void panel(float x,float y,float w,float h,Color color) {
        float r=Math.min(16,Math.min(w,h)/2);
        shapes.setColor(color);shapes.rect(x+r,y,w-2*r,h);
        shapes.rect(x,y+r,r,h-2*r);shapes.rect(x+w-r,y+r,r,h-2*r);
        shapes.arc(x+r,y+r,r,180,90,8);shapes.arc(x+w-r,y+r,r,270,90,8);
        shapes.arc(x+r,y+h-r,r,90,90,8);shapes.arc(x+w-r,y+h-r,r,0,90,8);
    }
    private UiText ui(){return game.settings().language();}
    private String t(String english){return ui().t(english);}
    private float fitted(String s,float size,float width){
        font.getData().setScale(size/40);glyph.setText(font,s);
        return glyph.width>width?size*width/glyph.width:size;
    }
    private void fit(String s,float x,float y,float size,float width,Color color){text(s,x,y,fitted(s,size,width),color);}
    private void centerFit(String s,float x,float y,float size,float width,Color color){center(s,x,y,fitted(s,size,width),color);}
    private void text(String s,float x,float top,float size,Color color) {
        font.getData().setScale(size/40);font.setColor(color);font.draw(batch,s,x,top);
    }
    private void center(String s,float x,float y,float size,Color color) {
        font.getData().setScale(size/40);font.setColor(color);glyph.setText(font,s);
        font.draw(batch,glyph,x-glyph.width/2,y+glyph.height/2);
    }
    private void choose(MenuLayout.Choice choice) {
        if(choice.action()!=MenuLayout.Action.NONE)game.audio().play(SoundCue.SELECT);
        switch(choice.action()) {
            case CONTINUE,LEVEL -> game.openBattle(choice.level());
            case SKIRMISH -> game.openBattle(null);
            case EXPEDITIONS -> {selectSector(campaign.progress().expeditions().frontier());page=MenuLayout.Page.EXPEDITIONS;}
            case EXP_PLAY -> game.openExpedition(expedition);
            case EXP_PREV -> selectSector(sector-1);
            case EXP_NEXT -> selectSector(sector+1);
            case LEVELS -> {page=MenuLayout.Page.LEVELS;levelPage=MenuLayout.pageOf(campaign.progress().continueLevel());}
            case SETTINGS -> page=MenuLayout.Page.SETTINGS;
            case MUSIC -> game.changeSettings(game.settings().toggleMusic());
            case EFFECTS -> game.changeSettings(game.settings().toggleEffects());
            case MOTION -> game.changeSettings(game.settings().toggleMotion());
            case LANGUAGE -> game.changeSettings(game.settings().toggleLanguage());
            case QUALITY -> game.changeSettings(game.settings().cycleQuality());
            case TOOLS -> {page=MenuLayout.Page.TOOLS;toolsStatus="";}
            case COPY_PROGRESS -> copyProgress();
            case IMPORT_PROGRESS -> importProgress();
            case DIAGNOSTICS -> game.changeSettings(game.settings().toggleDiagnostics());
            case DIFFICULTY -> game.changeSettings(game.settings().withDifficulty(choice.difficulty()));
            case PREVIOUS -> levelPage=Math.max(0,levelPage-1);
            case NEXT -> levelPage=Math.min(MenuLayout.pageCount()-1,levelPage+1);
            case BACK -> page=page==MenuLayout.Page.TOOLS?MenuLayout.Page.SETTINGS:MenuLayout.Page.HOME;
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
                MenuLayout.Choice a=MenuLayout.pick(page,origin.x,origin.y,campaign.progress(),viewport.getWorldWidth(),levelPage,sector);
                MenuLayout.Choice b=MenuLayout.pick(page,point.x,point.y,campaign.progress(),viewport.getWorldWidth(),levelPage,sector);
                if(origin.dst(point)<=22&&a.equals(b))choose(b);
            }
            if(touches.size==0)reset();return true;
        }
        @Override public boolean touchCancelled(int x,int y,int pointer,int button){
            touches.remove(pointer);active=-1;cancelled=touches.size!=0;return true;
        }
        @Override public boolean keyDown(int keycode){
            if(keycode==Input.Keys.BACK||keycode==Input.Keys.ESCAPE){
                if(page==MenuLayout.Page.TOOLS)page=MenuLayout.Page.SETTINGS;
                else if(page!=MenuLayout.Page.HOME)page=MenuLayout.Page.HOME;
                else Gdx.app.exit();
                return true;
            }
            if(keycode==Input.Keys.ENTER&&page==MenuLayout.Page.HOME){game.openBattle(campaign.progress().continueLevel());return true;}
            return false;
        }
    }
}
