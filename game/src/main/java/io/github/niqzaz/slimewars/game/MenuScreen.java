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
import io.github.niqzaz.slimewars.match.FrontMap;
import io.github.niqzaz.slimewars.challenge.*;
import java.time.*;
import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.mastery.*;
import io.github.niqzaz.slimewars.model.BiomeRule;

import java.util.Locale;
import java.util.ArrayList;
import java.util.List;

/** Original landscape campaign front end; hit targets are the actual rendered cards. */
final class MenuScreen extends ScreenAdapter {
    private static final Color PANEL=UiTheme.PANEL, BOARD=UiTheme.BOARD, BORDER=UiTheme.BORDER,
        WHITE=UiTheme.WHITE, MUTED=UiTheme.MUTED, MINT=UiTheme.MINT, CORAL=UiTheme.CORAL,
        INK=UiTheme.INK, GOLD=UiTheme.GOLD, DARK_GLASS=UiTheme.DARK_PANEL;
    private static final Difficulty[] DIFFICULTIES=Difficulty.values();
    private final SlimeWarsGame game;
    private final CampaignController campaign;
    private final GelArt art;
    private final Atmosphere atmosphere;
    private float pageAge,clock,sectorAge;
    private MenuLayout.Page lastPage;
    private int lastLevelPage=-1;
    private final ExtendViewport viewport=new ExtendViewport(1100,700,0,700,new OrthographicCamera());
    private final ShapeRenderer shapes=new ShapeRenderer();
    private final UiSurface surface=new UiSurface(shapes);
    private final UiIcons icons=new UiIcons(shapes);
    private final SpriteBatch batch=new SpriteBatch();
    private final UiTypography typography=new UiTypography();
    private final MenuInput input=new MenuInput();
    private MenuLayout.Page page;
    private int levelPage,sector,activePage;
    private boolean rematches;
    MenuScreen(SlimeWarsGame game,CampaignController campaign,CampaignLevel level,boolean rematches){
        this(game,campaign,level);
        this.rematches=rematches;
    }
    private boolean practiceFromWorld;
    private List<PlayerJourney.Active> activeRuns=List.of();
    private int masteryTab;
    private ChallengeSpec challenge, selectedChallenge;
    private boolean challengeHistory;
    private int challengeHistoryPage;
    private boolean dateDialog,desktopDateEdit;
    private String dateValue="";

    private Starter starter=Starter.BALANCED;
    private Expedition expedition;
    private GameWorld expeditionPreview;
    private String toolsStatus="";
    private boolean toolsError;
    private int leftInset,rightInset,topInset,bottomInset;
    MenuScreen(SlimeWarsGame game,CampaignController campaign,MenuLayout.Page page) {
        this(game,campaign,page,campaign.progress().expeditions().frontier());
    }
    MenuScreen(SlimeWarsGame game,CampaignController campaign,MenuLayout.Page page,boolean fromWorld){
        this(game,campaign,page);
        practiceFromWorld=fromWorld;
    }
    MenuScreen(SlimeWarsGame game,CampaignController campaign,MenuLayout.Page page,int sector) {
        this.game=game;this.campaign=campaign;this.page=page;this.art=game.art();this.atmosphere=new Atmosphere(art);this.levelPage=MenuLayout.pageOf(campaign.progress().continueLevel());
        selectSector(Math.min(sector,campaign.progress().expeditions().frontier()));
        refreshActiveRuns();
    }

    MenuScreen(SlimeWarsGame game,CampaignController campaign,CampaignLevel level){
        this(game,campaign,MenuLayout.Page.LEVELS);
        levelPage=MenuLayout.pageOf(level);
    }
    MenuScreen(SlimeWarsGame game,CampaignController campaign,ChallengeSpec spec){
        this(game,campaign,spec.shortRun()?MenuLayout.Page.EVOLUTION:MenuLayout.Page.ROUTE);
        selectedChallenge=spec;challenge=spec;
    }
    private EvolutionRun evolutionRun(){
        if(challenge==null)return game.evolution().run();
        ChallengeAttempt a=game.challenges().get(challenge);
        return a==null?null:(EvolutionRun)a.run();
    }
    private RouteRun routeRun(){
        if(challenge==null)return game.route().run();
        ChallengeAttempt a=game.challenges().get(challenge);
        return a==null?null:(RouteRun)a.run();
    }
    private boolean evolutionBlocked(){return challenge==null?game.evolution().blocked():game.challenges().blocked(challenge);}
    private boolean routeBlocked(){return challenge==null?game.route().blocked():game.challenges().blocked(challenge);}
    private String evolutionWarning(){return challenge==null?game.evolution().warning():game.challenges().warning();}
    private String routeWarning(){return challenge==null?game.route().warning():game.challenges().warning();}
    private void chooseEvolution(Mutation m){if(challenge==null)game.chooseEvolution(m);else game.chooseChallenge(challenge,m);}
    private void chooseRoute(Mutation m){if(challenge==null)game.chooseRoute(m);else game.chooseChallenge(challenge,m);}
    private void branchRoute(int i){if(challenge==null)game.branchRoute(i);else game.branchChallenge(challenge,i);}
    private void eventRoute(RouteRun.Event e){if(challenge==null)game.eventRoute(e);else game.eventChallenge(challenge,e);}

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
        input.update(step);
        if(page!=lastPage||levelPage!=lastLevelPage){pageAge=0;lastPage=page;lastLevelPage=levelPage;}
        pageAge=Math.min(1,pageAge+step);
        sectorAge=Math.min(1,sectorAge+step);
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
            case CAMPAIGN_HUB, EXPEDITION_HUB, ACTIVE_RUNS, PRACTICE->hubShapes();
            case LEVELS->levelShapes(progress);
            case SETTINGS->settingsShapes();
            case TOOLS->toolsShapes();
            case EXPEDITIONS->expeditionShapes();
            case EVOLUTION->evolutionShapes();
            case ROUTE->routeShapes();
            case MASTERY->masteryShapes();
            case STARTER->starterShapes();
            case CHALLENGES->challengeShapes();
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
            case CAMPAIGN_HUB, EXPEDITION_HUB, ACTIVE_RUNS, PRACTICE->hubText(progress);
            case LEVELS->{levelArt();levelText(progress);}
            case SETTINGS->settingsText();
            case TOOLS->toolsText(progress);
            case EXPEDITIONS->expeditionText(progress.expeditions());
            case EVOLUTION->evolutionText();
            case ROUTE->routeText();
            case MASTERY->masteryText();
            case STARTER->starterText();
            case CHALLENGES->challengeText();
        }
        if(!campaign.warning().isEmpty()&&page==MenuLayout.Page.LEVELS)
            centerFit(t(campaign.warning()),550,119,19,900,CORAL);
        else if(!campaign.warning().isEmpty()&&page==MenuLayout.Page.HOME)
            fit(t(campaign.warning()),65,81,19,435,CORAL);
        batch.end();
        if(!reduced&&pageAge<.18f){
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA,GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapes.begin(ShapeRenderer.ShapeType.Filled);
            shapes.setColor(.025f,.055f,.09f,.34f*(1-VisualMotion.ease(pageAge/.18f)));
            shapes.rect(left,0,width,700);shapes.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }
    }
    private void refreshActiveRuns(){
        activeRuns=PlayerJourney.activeRuns(game.evolution().run(),game.route().run(),game.challenges());
        activePage=0;
    }
    private void homeShapes(CampaignProgress progress) {
        panel(42,25,481,650,DARK_GLASS);
        button(MenuLayout.CONTINUE,UiSurface.Role.PRIMARY);
        button(MenuLayout.HOME_CAMPAIGN,UiSurface.Role.SECONDARY);
        button(MenuLayout.HOME_EXPEDITIONS,UiSurface.Role.SECONDARY);
        button(MenuLayout.MASTERY,UiSurface.Role.SECONDARY);
        button(MenuLayout.SETTINGS,UiSurface.Role.SECONDARY);
        float fraction=progress.completedCount()/(float)CampaignLevel.values().length;
        if (game.lab()) button(MenuLayout.FRONT_PICK,UiSurface.Role.SECONDARY);
        else surface.progress(65,125,435,11,fraction,MINT);
    }
    private void homeText(CampaignProgress progress) {
        float logo=UiTypography.DISPLAY;
        heading("SLIME",65,649,logo,435,WHITE);
        heading("WARS",65+typography.width("SLIME",logo,true),649,logo,435,MINT);
        fit(game.lab()?"SLIMEWARS LAB  /  0.25.5":t("Capture. Connect. Conquer."),65,492,27,435,MINT);
        PlayerJourney.Target target=PlayerJourney.target(progress,activeRuns);
        String title,detail,cta;
        switch(target){
            case RESUME -> {
                var run=activeRuns.get(0);
                title=t(run.title());detail=run.status(ui())+(run.identity().isEmpty()?"":" / "+run.identity());cta=t("Continue");
            }
            case CHOOSE -> {title=t("Saved expeditions");detail=t("Active runs")+": "+activeRuns.size();cta=t("Continue");}
            case SHORT -> {
                var next=nextRematch();
                if(next==null){
                    title=t("Short expedition");detail=t("Three battles with mutations");cta=t("Explore");
                }else{
                    title=t(next.title());
                    detail=t(io.github.niqzaz.slimewars.match.Rematch.route(next).size()>1?"Moving target":"Hold the base")+" / "+ui().difficulty(game.settings().difficulty());
                    cta=t("Rematch");
                }
            }
            default -> {title=t(progress.continueLevel().title());detail=progress.completedCount()==0?t("Learn the basics in battle"):t(CampaignRegion.of(progress.continueLevel()).title())+" / "+ui().difficulty(game.settings().difficulty());cta=t(progress.completedCount()==0?"Start training":"Continue campaign");}
        }
        heading(title,65,410,36,435,WHITE);
        fit(detail,65,359,24,435,MUTED);
        action(cta,MenuLayout.CONTINUE.centerX(),MenuLayout.CONTINUE.centerY(),33,395,INK);
        if (game.lab())
            centerFit(ui()==UiText.RU?"Все 4 карты фронта":"All 4 front maps",MenuLayout.FRONT_PICK.centerX(),MenuLayout.FRONT_PICK.centerY(),28,395,WHITE);
        else fit(t("Campaign")+"  "+progress.completedCount()+"/"+CampaignLevel.values().length,65,175,25,435,WHITE);
        navText(MenuLayout.HOME_CAMPAIGN,"World map","Conquer four regions",CampaignRegion.conqueredCount(progress)+"/"+CampaignRegion.values().length+" "+t("regions conquered"),WHITE);
        navText(MenuLayout.HOME_EXPEDITIONS,"Expeditions","Runs of 3 or 5 battles","",WHITE);
        centerFit(t("Colony"),MenuLayout.MASTERY.centerX(),MenuLayout.MASTERY.centerY(),27,205,WHITE);
        centerFit(t("Settings"),MenuLayout.SETTINGS.centerX(),MenuLayout.SETTINGS.centerY(),27,205,WHITE);
    }
    private void navText(HudLayout.Area a,String title,String description,String status,Color color){
        heading(t(title),a.x()+23,a.y()+a.height()-22,32,a.width()-46,color);
        fit(t(description),a.x()+23,a.y()+a.height()-70,23,a.width()-46,MUTED);
        if(!status.isEmpty())fit(status,a.x()+23,a.y()+37,23,a.width()-46,MINT);
    }
    private void hubShapes(){
        button(MenuLayout.BACK,UiSurface.Role.SECONDARY);
        switch(page){
            case CAMPAIGN_HUB -> {
                var progress=campaign.progress();
                shapes.setColor(BORDER);
                shapes.rectLine(MenuLayout.region(CampaignRegion.VERDANT).centerX(),393,
                    MenuLayout.region(CampaignRegion.BORDERLANDS).centerX(),393,6);
                for(CampaignRegion region:CampaignRegion.values()){
                    var a=MenuLayout.region(region);
                    var status=region.status(progress);
                    button(a,region==CampaignRegion.of(progress.continueLevel())&&!status.conquered()?UiSurface.Role.ACCENT:UiSurface.Role.SECONDARY);
                    for(int i=0;i<CampaignRegion.MISSIONS;i++){
                        float x=a.x()+30+i*57;
                        shapes.setColor(i<status.wins()?MINT:BORDER);shapes.circle(x,a.y()+144,10,20);
                        if(i>=status.wins()){shapes.setColor(PANEL);shapes.circle(x,a.y()+144,6,16);}
                    }
                }
                for(var a:List.of(MenuLayout.EXPEDITIONS,MenuLayout.SKIRMISH,MenuLayout.WORLD_RUNS,MenuLayout.WORLD_COLONY))
                    button(a,UiSurface.Role.SECONDARY);
            }
            case EXPEDITION_HUB -> {
                button(MenuLayout.EVOLUTION,UiSurface.Role.SECONDARY);
                button(MenuLayout.ROUTE,UiSurface.Role.SECONDARY);
                button(MenuLayout.CHALLENGES,UiSurface.Role.SECONDARY);
                journeyNodes(MenuLayout.EVOLUTION,3,game.evolution().run()==null?0:game.evolution().run().wins());
                journeyNodes(MenuLayout.ROUTE,5,game.route().run()==null?0:game.route().run().wins());
            }
            case PRACTICE -> {
                button(MenuLayout.PRACTICE_TRAILS,UiSurface.Role.SECONDARY);button(MenuLayout.PRACTICE_CLASSIC,UiSurface.Role.SECONDARY);
                button(MenuLayout.TRAINING,UiSurface.Role.SECONDARY);
                shapes.setColor(MINT);shapes.rectLine(316,388,446,388,9);
                shapes.setColor(MUTED);for(int i=0;i<5;i++)shapes.circle(808+i*32,388,4);
                for(int i=0;i<4;i++)button(MenuLayout.front(i),UiSurface.Role.SECONDARY);
                for(Difficulty d:DIFFICULTIES)difficultyButton(d,1100);
            }
            case ACTIVE_RUNS -> {
                for(int i=0;i<4&&activePage*4+i<activeRuns.size();i++)button(MenuLayout.activeRow(i),UiSurface.Role.SECONDARY);
                if(activePage>0)button(MenuLayout.EXP_PREV,UiSurface.Role.SECONDARY);
                if((activePage+1)*4<activeRuns.size())button(MenuLayout.EXP_NEXT,UiSurface.Role.SECONDARY);
            }
            default -> {}
        }
    }
    private void journeyNodes(HudLayout.Area area,int count,int wins){
        float from=area.x()+32, spacing=50;
        shapes.setColor(BORDER);shapes.rectLine(from,344,from+(count-1)*spacing,344,4);
        for(int i=0;i<count;i++){
            shapes.setColor(i<wins?MINT:BORDER);shapes.circle(from+i*spacing,344,11);
            if(i>=wins){shapes.setColor(PANEL);shapes.circle(from+i*spacing,344,7);}
        }
    }
    private void practicePreview(float x,boolean trails){
        batch.draw(art.nest(Faction.PLAYER,2),x,356,64,64);
        batch.draw(art.nest(trails?Faction.PLAYER:Faction.NEUTRAL,1),x+142,356,64,64);
    }
    private String runStatus(RunBattle run){
        PlayerJourney.Active active=PlayerJourney.active(run,null);
        return active!=null?active.status(ui()):t(run==null?"Not started":"New run");
    }
    private void hubText(CampaignProgress progress){
        centerFit(t(page==MenuLayout.Page.PRACTICE && (!game.lab()||practiceFromWorld)?"World map":"Home"),MenuLayout.BACK.centerX(),72,27,188,WHITE);
        if(page==MenuLayout.Page.CAMPAIGN_HUB){
            heading(t("World map"),65,665,UiTypography.TITLE,970,WHITE);
            fit(CampaignRegion.conqueredCount(progress)+"/4 "+t("regions conquered")+"  ·  "+
                CampaignRegion.masteredCount(progress)+"/4 "+t("mastery seals"),65,604,27,970,MUTED);
            for(CampaignRegion region:CampaignRegion.values()){
                var a=MenuLayout.region(region);var status=region.status(progress);
                float mid=a.centerX();Color color=status.unlocked()?WHITE:MUTED;
                centerFit(t(region.title()),mid,a.y()+312,27,a.width()-35,color);
                centerFit(t(region.focus()),mid,a.y()+275,20,a.width()-20,MUTED);
                batch.setColor(1,1,1,status.unlocked()?1:.45f);
                art.floor(batch,Biome.forLevel(region.last()),a.x()+12,a.y()+164,a.width()-24,94);
                batch.setColor(Color.WHITE);
                centerFit(t("Missions")+" "+status.wins()+"/4  ·  "+status.stars()+"/12★",mid,a.y()+111,21,a.width()-18,color);
                centerFit(t("Sectors")+" "+status.sectors()+"/6  ·  "+t("Medals")+" "+status.medals()+"/18",mid,a.y()+79,19,a.width()-16,MUTED);
                String label=status.mastered()?"Mastered":status.conquered()?"Conquered":status.unlocked()?"Explore region":"Locked";
                String access=status.unlocked()?t(label):
                    (ui()==UiText.RU?"Пройди миссию ":"Clear mission ")+region.first().ordinal();
                centerFit(access,mid,a.y()+34,23,a.width()-20,status.mastered()?GOLD:status.unlocked()?MINT:MUTED);
            }
            centerFit(t("Sectors")+" "+progress.expeditions().cleared()+"/"+Expedition.COUNT,MenuLayout.EXPEDITIONS.centerX(),164,24,216,WHITE);
            centerFit(t("Practice"),MenuLayout.SKIRMISH.centerX(),164,24,216,WHITE);
            centerFit(t("Expeditions"),MenuLayout.WORLD_RUNS.centerX(),164,24,216,WHITE);
            centerFit(t("Colony"),MenuLayout.WORLD_COLONY.centerX(),164,24,216,WHITE);
            fit(progress.completedCount()==CampaignLevel.values().length?t("CAMPAIGN COMPLETE"):
                t("NEXT MISSION")+"  ·  "+t(progress.continueLevel().title()),280,91,24,740,MINT);
            fit(t("Earn seals with 3 stars and 3 medals per map."),280,56,20,740,MUTED);
        }else if(page==MenuLayout.Page.EXPEDITION_HUB){
            heading(t("Expeditions"),65,665,UiTypography.TITLE,970,WHITE);
            fit(t("Several battles, one colony. Mutations change your next battles."),65,604,27,970,MUTED);
            expeditionHubCard(MenuLayout.EVOLUTION,"Short expedition","3 battles","Two mutation choices",game.evolution().run(),game.evolution().blocked());
            expeditionHubCard(MenuLayout.ROUTE,"Long expedition","5 battles","Paths, mutations and a final boss",game.route().run(),game.route().blocked());
            HudLayout.Area a=MenuLayout.CHALLENGES;
            heading(t("Calendar and codes"),a.x()+23,a.y()+a.height()-13,28,650,WHITE);
            fit(t("Fixed conditions · separate personal records"),a.x()+23,a.y()+35,22,760,MUTED);
            centerFit(t("Open"),a.x()+a.width()-100,a.centerY(),26,142,MINT);
        }else if(page==MenuLayout.Page.PRACTICE){
            heading(t("Practice"),65,665,UiTypography.TITLE,490,WHITE);
            fit(t("Practice your tactics"),65,604,27,490,MUTED);
            for(Difficulty d:DIFFICULTIES){
                var a=MenuLayout.difficulty(d,1100);
                centerFit(ui().difficulty(d),a.centerX(),a.centerY()-(game.settings().difficulty()==d?8:0),22,a.width()-16,game.settings().difficulty()==d?INK:WHITE);
            }
            navText(MenuLayout.PRACTICE_TRAILS,"Living trails","Boost armies with repeated routes.",t("Play"),WHITE);
            navText(MenuLayout.PRACTICE_CLASSIC,"Classic battle","Capture bases without trail bonuses.",t("Play"),WHITE);
            practicePreview(280,true);practicePreview(768,false);
            fit(ui()==UiText.RU?"Живой фронт":"Living Front",65,304,29,450,GOLD);
            for(FrontMap map:FrontMap.values()) {
                var a=MenuLayout.front(map.ordinal());
                centerFit(FrontText.name(map,ui()),a.centerX(),a.centerY()+19,25,a.width()-20,WHITE);
                centerFit(FrontText.task(map,ui()),a.centerX(),a.centerY()-20,20,a.width()-20,MINT);
            }
            centerFit((ui()==UiText.RU?"Обучение идёт в зачёт кампании":"Training counts toward campaign progress"),522,72,22,505,MUTED);
            centerFit(t("Training mission"),MenuLayout.TRAINING.centerX(),72,26,212,WHITE);
        }else{
            heading(t("Saved expeditions"),65,665,UiTypography.TITLE,970,WHITE);
            fit(t("Pick up where you left off."),65,602,27,970,MUTED);
            for(int i=0;i<4&&activePage*4+i<activeRuns.size();i++){
                var r=activeRuns.get(activePage*4+i);var a=MenuLayout.activeRow(i);
                fit(t(r.title())+(r.identity().isEmpty()?"":" · "+r.identity()),a.x()+20,a.y()+63,27,890,WHITE);
                fit(r.status(ui()),a.x()+20,a.y()+29,22,890,MINT);
            }
            if(activePage>0)centerFit(t("Previous"),MenuLayout.EXP_PREV.centerX(),72,25,155,WHITE);
            if((activePage+1)*4<activeRuns.size())centerFit(t("Next"),MenuLayout.EXP_NEXT.centerX(),72,25,155,WHITE);
            centerFit((activePage+1)+"/"+Math.max(1,(activeRuns.size()+3)/4),850,72,24,300,MUTED);
        }
    }
    private void expeditionHubCard(HudLayout.Area a,String title,String length,String feature,RunBattle run,boolean blocked){
        heading(t(title),a.x()+23,506,35,a.width()-46,WHITE);
        heading(t(length),a.x()+23,451,42,a.width()-46,MINT);
        fit(t(feature),a.x()+23,393,24,a.width()-46,WHITE);
        fit(blocked?t("Run save unavailable; original preserved."):runStatus(run),a.x()+23,294,25,a.width()-46,blocked?CORAL:MINT);
    }
    private void openActive(PlayerJourney.Active run){
        toolsStatus="";challenge=run.challenge();selectedChallenge=challenge;
        page=run.shortRun()?MenuLayout.Page.EVOLUTION:MenuLayout.Page.ROUTE;
    }
    // Only after a completed short run. Do not divert a saved expedition.
    private CampaignLevel nextRematch(){
        var run=game.evolution().run();
        if(run==null || !run.finished() || run.wins()!=3)return null;
        for(var level:CampaignLevel.values()){
            if(game.rematches.best(level,game.settings().difficulty())==0)return level;
        }
        return null;
    }
    private void recommended(){
        refreshActiveRuns();
        switch(PlayerJourney.target(campaign.progress(),activeRuns)){
            case MISSION -> game.openBattle(campaign.progress().continueLevel());
            case RESUME -> openActive(activeRuns.get(0));
            case CHOOSE -> page=MenuLayout.Page.ACTIVE_RUNS;
            case SHORT -> {
                var next=nextRematch();
                if(next!=null)game.openRematch(next);
                else {challenge=null;page=MenuLayout.Page.EVOLUTION;}
            }
        }
    }
    private void selectSector(int n){
        sector=Math.max(1,Math.min(n,campaign.progress().expeditions().frontier()));
        expedition=new Expedition(sector);
        expeditionPreview=expedition.newWorld();
        sectorAge=0;
    }
    private void expeditionShapes(){
        panel(65,151,540,390,DARK_GLASS);
        panel(624,151,411,390,DARK_GLASS);
        button(MenuLayout.BACK,UiSurface.Role.SECONDARY);
        if(sector>1)button(MenuLayout.EXP_PREV,UiSurface.Role.SECONDARY);
        if(sector<campaign.progress().expeditions().frontier())button(MenuLayout.EXP_NEXT,UiSurface.Role.SECONDARY);
        button(MenuLayout.EXP_PLAY,UiSurface.Role.PRIMARY);
        for(Difficulty d:DIFFICULTIES)difficultyButton(d,1100);
    }
    private void expeditionText(ExpeditionProgress progress){
        heading(t("Sectors"),65,665,UiTypography.TITLE,490,WHITE);
        fit(t("Sectors cleared")+" "+progress.cleared()+"/"+Expedition.COUNT+"   "+t("Medals")+" "+progress.medals(game.settings().difficulty())+"/"+(Expedition.COUNT*3),
            66,605,27,485,MINT);
        text(t("Difficulty"),MenuLayout.difficulty(Difficulty.EASY,1100).x(),682,19,MUTED);
        for(Difficulty d:DIFFICULTIES){
            HudLayout.Area a=MenuLayout.difficulty(d,1100);
            centerFit(ui().difficulty(d),a.centerX(),a.centerY()-(game.settings().difficulty()==d?8:0),22,a.width()-16,game.settings().difficulty()==d?INK:WHITE);
        }
        fit(t("Sector")+" "+sector+" / "+Expedition.COUNT+"   "+t(switch(expedition.layout()){
            case CROSSING->"Crossing";case FLANKS->"Twin fronts";case SIEGE->"Shell siege";}),83,520,30,502,WHITE);
        Biome biome=Biome.values()[expedition.biomeIndex()];
        float entrance=game.settings().reducedMotion()?1:.82f+.18f*VisualMotion.ease(sectorAge/.16f);
        batch.setColor(entrance,entrance,entrance,1);
        art.floor(batch,biome,82,202,506,270);
        batch.setColor(Color.WHITE);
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
        fit(t(CampaignRegion.forSector(sector).title())+" · "+t(biome.title),84,185,23,500,MUTED);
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
        fit(t("Single battle · permanent medals"),642,181,22,375,MUTED);
        centerFit(t("World map"),MenuLayout.BACK.centerX(),72,27,188,WHITE);
        if(sector>1)centerFit(t("Previous"),MenuLayout.EXP_PREV.centerX(),72,25,155,WHITE);
        if(sector<progress.frontier())centerFit(t("Next"),MenuLayout.EXP_NEXT.centerX(),72,25,155,WHITE);
        action(t(record==null?"Play":"Replay"),MenuLayout.EXP_PLAY.centerX(),72,UiTypography.ACTION,335,INK);
        if(!campaign.warning().isEmpty())centerFit(t(campaign.warning()),550,127,18,900,CORAL);
    }
    private List<HudLayout.Area> evolutionAreas(){
        List<HudLayout.Area> areas=new ArrayList<>();
        EvolutionRun run=evolutionRun();
        areas.add(MenuLayout.BACK);
        if(evolutionBlocked())return areas;
        if(run==null||run.finished()){
            if(challenge==null)for(Difficulty d:DIFFICULTIES)areas.add(MenuLayout.difficulty(d,1100));
            areas.add(MenuLayout.EV_PRIMARY);if(run!=null)areas.add(MenuLayout.CH_RUN_COPY);
        }else if(run.phase()==EvolutionRun.Phase.REWARD){
            for(int i=0;i<run.offers().size();i++)areas.add(MenuLayout.mutation(i));
            areas.add(MenuLayout.EV_SKIP);
        }else {areas.add(MenuLayout.EV_PRIMARY);areas.add(MenuLayout.CH_RUN_COPY);}
        return areas;
    }
    private void evolutionShapes(){
        EvolutionRun run=evolutionRun();
        button(MenuLayout.BACK,UiSurface.Role.SECONDARY);
        if(evolutionBlocked())return;
        if(run!=null&&run.phase()==EvolutionRun.Phase.REWARD){
            for(int i=0;i<run.offers().size();i++)button(MenuLayout.mutation(i),UiSurface.Role.SECONDARY);
            button(MenuLayout.EV_SKIP,UiSurface.Role.SECONDARY);
        }else{
            for(int i=0;i<3;i++){
                float x=65+i*333;
                panel(x,280,315,235,DARK_GLASS);
                if(run!=null&&i<run.wins())surface.progress(x+20,298,275,9,1,MINT);
                else if(run!=null&&!run.finished()&&i==run.stage())surface.progress(x+20,298,275,9,1,GOLD);
            }
            panel(65,142,981,120,DARK_GLASS);
            button(MenuLayout.EV_PRIMARY,UiSurface.Role.PRIMARY);
            if(run!=null)button(MenuLayout.CH_RUN_COPY,UiSurface.Role.SECONDARY);
            if(challenge==null&&(run==null||run.finished()))for(Difficulty d:DIFFICULTIES)difficultyButton(d,1100);
        }
    }
    private void evolutionText(){
        EvolutionRun run=evolutionRun();
        heading(t(challenge==null?"Short expedition":challengeTitle()),65,665,UiTypography.TITLE,490,WHITE);
        centerFit(t(challenge==null?"Expeditions":"Challenges"),MenuLayout.BACK.centerX(),72,26,188,WHITE);
        if(evolutionBlocked()){
            fit(t(evolutionWarning()),65,540,28,970,CORAL);return;
        }
        if(run!=null&&run.phase()==EvolutionRun.Phase.REWARD){
            fit(t("Choose one mutation for the next battles."),65,597,31,970,MINT);
            fit(t("Every benefit has a cost. Tap a card to confirm."),65,555,24,970,MUTED);
            for(int i=0;i<run.offers().size();i++){
                Mutation mutation=run.offers().get(i);HudLayout.Area a=MenuLayout.mutation(i);
                float x=a.x()+18,w=a.width()-36;
                mutationLines(MutationPresentation.name(mutation,ui()),x,495,30,w,WHITE,true);
                fit(t("Benefit"),x,417,23,w,MINT);
                mutationLines(MutationPresentation.plus(mutation,ui()),x,381,25,w,WHITE,false);
                fit(t("Trade-off"),x,319,23,w,CORAL);
                mutationLines(MutationPresentation.minus(mutation,ui()),x,283,25,w,WHITE,false);
                action(t("Choose"),a.centerX(),211,28,w,MINT);
            }
            fit(t("Active")+": "+MutationPresentation.names(run.mutations(),ui()),65,145,23,970,MUTED);
            centerFit(t("Skip mutation"),MenuLayout.EV_SKIP.centerX(),72,28,360,WHITE);
        }else{
            if(challenge==null&&(run==null||run.finished())){
                for(Difficulty d:DIFFICULTIES){
                    HudLayout.Area a=MenuLayout.difficulty(d,1100);
                    centerFit(ui().difficulty(d),a.centerX(),a.centerY()-(game.settings().difficulty()==d?8:0),22,a.width()-16,game.settings().difficulty()==d?INK:WHITE);
                }
            }else fit(ui().difficulty(challenge!=null?challenge.difficulty():run.difficulty()),765,650,29,270,MUTED);
            String subtitle=run==null?t("Three battles. Two choices. One colony."):run.finished()
                ?t(run.phase()==EvolutionRun.Phase.COMPLETE?"Expedition complete":"Run ended")+"  "+run.wins()+"/3":t("Battle")+" "+(run.stage()+1)+"/3";
            fit(subtitle+(run!=null&&run.finished()?" / "+ui().difficulty(run.difficulty()):""),65,565,30,975,MINT);
            for(int i=0;i<3;i++){
                float x=85+i*333;
                heading(t("Battle")+" "+(i+1),x,487,30,275,WHITE);
                fit(t(i==1?"Hold the relay":i==2?"Shell siege":"Total conquest"),x,441,26,275,MUTED);
                if(run!=null){
                    Expedition e=new Expedition(EvolutionRun.sector(run.seed(),i));
                    fit(t(Biome.values()[e.biomeIndex()].title)+" / "+t("Sector")+" "+e.number(),x,393,22,275,MUTED);
                    fit(t(i<run.wins()?"Cleared":run.stage()==i&&run.phase()==EvolutionRun.Phase.FAILED?"Battle lost":!run.finished()&&run.stage()==i?"Current battle":"Upcoming"),x,342,22,275,i<run.wins()?MINT:WHITE);
                }
            }
            fit(t("Active")+": "+(run==null?t("No mutations yet"):MutationPresentation.names(run.mutations(),ui())),85,242,26,940,WHITE);
            fit(run==null?t("Win a battle to evolve. Garrisons reset between battles."):challenge!=null&&run.finished()?t("Personal best")+": "+challengeBest(challenge,game.challenges().get(challenge)):t("Earlier battles and choices are saved."),85,198,22,950,MUTED);
            if(run==null)fit(t("Leaving a battle restarts that battle."),280,89,21,360,MUTED);else {centerFit(t("Copy challenge code"),MenuLayout.CH_RUN_COPY.centerX(),72,25,330,WHITE);if(!run.finished())fit(t("Leaving a battle restarts that battle."),85,168,18,940,MUTED);}
            action(t(run==null||run.finished()?"New run":run.phase()==EvolutionRun.Phase.BATTLE?"Continue run":"Start battle"),MenuLayout.EV_PRIMARY.centerX(),72,29,345,INK);
        }
        if(!evolutionWarning().isEmpty())fit(t(evolutionWarning()),65,133,20,950,CORAL);
        else if(!toolsStatus.isEmpty())centerFit(t(toolsStatus),550,12,19,950,toolsError?CORAL:MINT);
    }
    /** Two deliberate lines rather than a tiny single line on long localized cards. */
    private void mutationLines(String value,float x,float top,float size,float width,Color color,boolean bold){
        if(typography.width(value,size,bold)<=width){
            typography.left(batch,value,x,top,size,width,color,bold);return;
        }
        int split=-1;float best=Float.MAX_VALUE;
        for(int i=1;i<value.length()-1;i++)if(value.charAt(i)==' '){
            float a=typography.width(value.substring(0,i),size,bold);
            float b=typography.width(value.substring(i+1),size,bold);
            float score=Math.max(a,b);
            if(score<best){best=score;split=i;}
        }
        if(split<0){typography.left(batch,value,x,top,size,width,color,bold);return;}
        typography.left(batch,value.substring(0,split),x,top,size,width,color,bold);
        typography.left(batch,value.substring(split+1),x,top-size-4,size,width,color,bold);
    }
    private MenuLayout.Choice pick(float x,float y){
        if(!game.lab()&&page==MenuLayout.Page.TOOLS&&MenuLayout.DIAGNOSTICS.contains(x,y))
            return new MenuLayout.Choice(MenuLayout.Action.NONE,null);
        if(page==MenuLayout.Page.LEVELS){
            float width=viewport.getWorldWidth();
            if(MenuLayout.rematchToggle(width).contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.TOGGLE_REMATCH,null);
            if(rematches)for(CampaignLevel l:CampaignRegion.values()[levelPage].levels())
                if(MenuLayout.card(l,width).contains(x,y))
                    return campaign.progress().cleared(l)?new MenuLayout.Choice(MenuLayout.Action.REMATCH,l):new MenuLayout.Choice(MenuLayout.Action.NONE,null);
        }
        if(page==MenuLayout.Page.HOME && game.lab() && MenuLayout.FRONT_PICK.contains(x,y))
            return new MenuLayout.Choice(MenuLayout.Action.SKIRMISH,null);
        if(page==MenuLayout.Page.ACTIVE_RUNS){
            if(MenuLayout.BACK.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.BACK,null);
            if(activePage>0&&MenuLayout.EXP_PREV.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.ACTIVE_PREV,null);
            if((activePage+1)*4<activeRuns.size()&&MenuLayout.EXP_NEXT.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.ACTIVE_NEXT,null);
            for(int i=0;i<4&&activePage*4+i<activeRuns.size();i++)if(MenuLayout.activeRow(i).contains(x,y))
                return new MenuLayout.Choice(MenuLayout.Action.values()[MenuLayout.Action.ACTIVE_0.ordinal()+i],null);
            return new MenuLayout.Choice(MenuLayout.Action.NONE,null);
        }
        if(page==MenuLayout.Page.CHALLENGES)return challengePick(x,y);
        if(page==MenuLayout.Page.ROUTE)return routePick(x,y);
        if(page==MenuLayout.Page.MASTERY)return masteryPick(x,y);
        if(page==MenuLayout.Page.STARTER)return starterPick(x,y);
        if(page!=MenuLayout.Page.EVOLUTION)return MenuLayout.pick(page,x,y,campaign.progress(),viewport.getWorldWidth(),levelPage,sector);
        if(MenuLayout.BACK.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.BACK,null);
        EvolutionRun run=evolutionRun();
        if(!evolutionBlocked()){
            if(run!=null&&run.phase()!=EvolutionRun.Phase.REWARD&&MenuLayout.CH_RUN_COPY.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.CH_RUN_COPY,null);
            if(run==null||run.finished()){
                if(challenge==null)for(Difficulty d:DIFFICULTIES)if(MenuLayout.difficulty(d,1100).contains(x,y))
                    return new MenuLayout.Choice(MenuLayout.Action.DIFFICULTY,null,d);
                if(MenuLayout.EV_PRIMARY.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.EV_START,null);
            }else if(run.phase()==EvolutionRun.Phase.REWARD){
                for(int i=0;i<run.offers().size();i++)if(MenuLayout.mutation(i).contains(x,y))
                    return new MenuLayout.Choice(MenuLayout.Action.values()[MenuLayout.Action.EV_REWARD_0.ordinal()+i],null);
                if(MenuLayout.EV_SKIP.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.EV_SKIP,null);
            }else if(MenuLayout.EV_PRIMARY.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.EV_CONTINUE,null);
        }
        return new MenuLayout.Choice(MenuLayout.Action.NONE,null);
    }
    private int routeCardCount(RouteRun run){
        if(run==null||routeBlocked())return 0;
        return switch(run.phase()){
            case REWARD->run.offers().size();case ROUTE->2;case EVENT->run.mutations().isEmpty()?2:3;default->0;
        };
    }
    private List<HudLayout.Area> routeAreas(){
        List<HudLayout.Area> areas=new ArrayList<>();
        areas.add(MenuLayout.BACK);
        if(routeBlocked())return areas;
        RouteRun run=routeRun();
        if(run==null||run.finished()){
            if(challenge==null)for(Difficulty d:DIFFICULTIES)areas.add(MenuLayout.difficulty(d,1100));
            areas.add(MenuLayout.EV_PRIMARY);
            if(challenge==null){areas.add(MenuLayout.STARTER);if(run!=null)areas.add(MenuLayout.CH_TERMINAL_COPY);}else if(run!=null)areas.add(MenuLayout.CH_RUN_COPY);
        }else if(run.phase()==RouteRun.Phase.READY||run.phase()==RouteRun.Phase.BATTLE){areas.add(MenuLayout.EV_PRIMARY);areas.add(MenuLayout.CH_RUN_COPY);}
        else{
            int count=routeCardCount(run);
            for(int i=0;i<count;i++)areas.add(MenuLayout.routeCard(i,count));
            if(run.phase()==RouteRun.Phase.REWARD)areas.add(MenuLayout.EV_SKIP);
        }
        return areas;
    }
    private MenuLayout.Choice routePick(float x,float y){
        if(MenuLayout.BACK.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.BACK,null);
        RouteRun run=routeRun();
        if(!routeBlocked()){
            if(challenge==null&&run!=null&&run.finished()&&MenuLayout.CH_TERMINAL_COPY.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.CH_RUN_COPY,null);
            if(run!=null&&(run.phase()==RouteRun.Phase.READY||run.phase()==RouteRun.Phase.BATTLE||challenge!=null&&run.finished())&&MenuLayout.CH_RUN_COPY.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.CH_RUN_COPY,null);
            if(run==null||run.finished()){
                if(challenge==null)for(Difficulty d:DIFFICULTIES)if(MenuLayout.difficulty(d,1100).contains(x,y))
                    return new MenuLayout.Choice(MenuLayout.Action.DIFFICULTY,null,d);
                if(MenuLayout.EV_PRIMARY.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.RT_START,null);
                if(challenge==null&&MenuLayout.STARTER.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.STARTER,null);
            }else if(run.phase()==RouteRun.Phase.READY||run.phase()==RouteRun.Phase.BATTLE){
                if(MenuLayout.EV_PRIMARY.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.RT_CONTINUE,null);
            }else{
                int count=routeCardCount(run);
                MenuLayout.Action first=switch(run.phase()){
                    case REWARD->MenuLayout.Action.RT_REWARD_0;case ROUTE->MenuLayout.Action.RT_BRANCH_0;
                    case EVENT->MenuLayout.Action.RT_KEEP;default->throw new IllegalStateException();
                };
                for(int i=0;i<count;i++)if(MenuLayout.routeCard(i,count).contains(x,y))
                    return new MenuLayout.Choice(MenuLayout.Action.values()[first.ordinal()+i],null);
                if(run.phase()==RouteRun.Phase.REWARD&&MenuLayout.EV_SKIP.contains(x,y))
                    return new MenuLayout.Choice(MenuLayout.Action.RT_SKIP,null);
            }
        }
        return new MenuLayout.Choice(MenuLayout.Action.NONE,null);
    }
    private void routeShapes(){
        RouteRun run=routeRun();
        button(MenuLayout.BACK,UiSurface.Role.SECONDARY);
        if(routeBlocked())return;
        for(int i=0;i<RouteRun.STAGES;i++){
            float x=65+i*198;
            panel(x,452,182,82,DARK_GLASS);
            if(run!=null&&i<run.wins())surface.progress(x+10,459,162,6,1,MINT);
            else if(run!=null&&i==run.stage()&&!run.finished())surface.progress(x+10,459,162,6,1,GOLD);
        }
        int count=routeCardCount(run);
        if(count>0){
            for(int i=0;i<count;i++)button(MenuLayout.routeCard(i,count),UiSurface.Role.SECONDARY);
            if(run.phase()==RouteRun.Phase.REWARD)button(MenuLayout.EV_SKIP,UiSurface.Role.SECONDARY);
        }else{
            panel(65,180,970,252,DARK_GLASS);
            button(MenuLayout.EV_PRIMARY,UiSurface.Role.PRIMARY);
            if(run!=null&&(!run.finished()||challenge!=null))button(MenuLayout.CH_RUN_COPY,UiSurface.Role.SECONDARY);
            if(challenge==null&&(run==null||run.finished())){
                for(Difficulty d:DIFFICULTIES)difficultyButton(d,1100);
                button(MenuLayout.STARTER,UiSurface.Role.SECONDARY);
                if(run!=null)button(MenuLayout.CH_TERMINAL_COPY,UiSurface.Role.SECONDARY);
            }
        }
    }
    private String routeLayout(Expedition e){return t(switch(e.layout()){
        case CROSSING->"Crossing";case FLANKS->"Twin fronts";case SIEGE->"Shell siege";
    });}
    private void routeText(){
        RouteRun run=routeRun();
        heading(t(challenge==null?"Long expedition":challengeTitle()),65,665,UiTypography.TITLE,490,WHITE);
        centerFit(t(challenge==null?"Expeditions":"Challenges"),MenuLayout.BACK.centerX(),72,25,188,WHITE);
        if(routeBlocked()){fit(t(routeWarning()),65,540,28,970,CORAL);return;}
        if(challenge==null&&(run==null||run.finished())){
            for(Difficulty d:DIFFICULTIES){
                HudLayout.Area a=MenuLayout.difficulty(d,1100);
                centerFit(ui().difficulty(d),a.centerX(),a.centerY()-(game.settings().difficulty()==d?8:0),22,a.width()-16,game.settings().difficulty()==d?INK:WHITE);
            }
        }else fit(ui().difficulty(challenge!=null?challenge.difficulty():run.difficulty()),765,650,29,270,MUTED);
        String subtitle=run==null?t("Five battles. Choose your path."):run.finished()
            ?t(run.phase()==RouteRun.Phase.COMPLETE?"Expedition complete":"Run ended")+"  "+run.wins()+"/5"
            :switch(run.phase()){
                case ROUTE->t("Choose the next battle.");
                case REWARD->t("Choose one mutation for the next battles.");
                case EVENT->t("Recovery chamber");
                default->t("Battle")+" "+(run.stage()+1)+"/5";
            };
        fit(subtitle,65,566,30,970,MINT);
        for(int i=0;i<RouteRun.STAGES;i++){
            float x=77+i*198;
            RouteRun.Node n=run!=null&&i<run.nodes().size()?run.nodes().get(i):null;
            String label=i==4?t("Finale"):t("Battle")+" "+(i+1);
            fit(label,x,525,22,157,WHITE);
            String node=i==4&&(run==null||run.hasApex())?(run==null?t("Apex colony"):ApexPresentation.name(run.finale(),ui())):n==null?t(i==4?"Shell siege":i==0?"Crossing":"Branch"):
                (n.elite()?t("Elite"):t("Standard"))+" / "+n.expedition().number();
            fit(node,x,495,20,157,n!=null&&n.elite()?GOLD:MUTED);
        }
        int count=routeCardCount(run);
        if(count>0&&run.phase()==RouteRun.Phase.ROUTE){
            for(int i=0;i<2;i++){
                RouteRun.Node n=run.branches().get(i);Expedition e=n.expedition();HudLayout.Area a=MenuLayout.routeCard(i,count);
                float x=a.x()+22,w=a.width()-44;
                heading(t(n.elite()?"Elite battle":"Standard battle"),x,410,32,w,n.elite()?GOLD:MINT);
                fit(routeLayout(e)+" / "+t("Sector")+" "+e.number(),x,365,25,w,WHITE);
                fit(BiomePresentation.objective(run.objective(run.stage()+1,n),ui()),x,334,24,w,WHITE);
                fit(BiomePresentation.cardPreview(e,run.biome(n),ui()),x,302,22,w,GOLD);
                fit(t(n.elite()?"Faster enemy decisions":"Regular enemy decisions"),x,272,21,w,n.elite()?CORAL:MUTED);
                fit(t("Mutation options")+": "+(n.elite()?3:2),x,242,22,w,MINT);
                action(t("Choose"),a.centerX(),209,27,w,WHITE);
            }
        }else if(count>0&&run.phase()==RouteRun.Phase.REWARD){
            for(int i=0;i<count;i++){
                Mutation m=run.offers().get(i);HudLayout.Area a=MenuLayout.routeCard(i,count);
                float x=a.x()+18,w=a.width()-36;
                mutationLines(MutationPresentation.name(m,ui()),x,414,30,w,WHITE,true);
                fit(t("Benefit"),x,350,21,w,MINT);
                mutationLines(MutationPresentation.plus(m,ui()),x,321,22,w,WHITE,false);
                fit(t("Trade-off"),x,270,21,w,CORAL);
                mutationLines(MutationPresentation.minus(m,ui()),x,241,22,w,WHITE,false);
            }
            centerFit(t("Skip mutation"),MenuLayout.EV_SKIP.centerX(),72,28,360,WHITE);
        }else if(count>0&&run.phase()==RouteRun.Phase.EVENT){
            for(int i=0;i<count;i++){
                HudLayout.Area a=MenuLayout.routeCard(i,count);float x=a.x()+18,w=a.width()-36;
                heading(t(i==0?"Stabilize":i==1?"Adapt":"Purge"),x,414,30,w,WHITE);
                if(i==0){
                    mutationLines(t("Keep your current mutations."),x,352,25,w,MUTED,false);
                }else if(i==1){
                    Mutation m=run.eventMutation();
                    fit(t(run.mutations().isEmpty()?"Gain mutation":"Replace oldest mutation"),x,374,22,w,GOLD);
                    mutationLines(MutationPresentation.name(m,ui()),x,341,25,w,WHITE,true);
                    mutationLines(MutationPresentation.plus(m,ui()),x,280,22,w,MINT,false);
                    mutationLines(MutationPresentation.minus(m,ui()),x,230,22,w,CORAL,false);
                }else{
                    fit(t("Remove oldest mutation"),x,374,22,w,GOLD);
                    mutationLines(MutationPresentation.name(run.mutations().get(0),ui()),x,341,25,w,WHITE,true);
                    mutationLines(t("Lose its benefit and cost."),x,264,23,w,MUTED,false);
                }
            }
        }else{
            String title,info;
            if(run==null){
                title=t("Choose between standard and elite battles.");
                info=t("Fight an Apex colony in the finale.");
            }else if(run.finished()){
                title=t(run.phase()==RouteRun.Phase.COMPLETE?"All five battles won!":"Your colony can try a new route.");
                info=t("Earlier battles and choices are saved.");
            }else{
                RouteRun.Node n=run.node();Expedition e=n.expedition();
                title=run.objective().apex()?t("Apex colony")+": "+ApexPresentation.name(run.objective(),ui()):routeLayout(e)+" / "+t("Sector")+" "+e.number()+" / "+t(n.elite()?"Elite":"Standard");
                info=run.objective().apex()?ApexPresentation.instruction(run.objective(),ui()):BiomePresentation.objective(run.objective(),ui())+(n.elite()?" / "+t("Faster enemy decisions"):"");
            }
            heading(title,85,404,32,930,WHITE);
            fit(info,85,349,26,930,MUTED);
            if(run==null){
                fit(t("After battle 3, visit the recovery chamber."),85,299,24,930,MINT);
                fit(t("Leaving a battle restarts that battle."),85,244,22,930,MUTED);
            }else if(!run.finished()){
                fit(BiomePresentation.preview(run.expedition(),run.biome(),ui())+" / "+t("Both factions"),85,309,24,930,GOLD);
                fit(run.objective().apex()?t("After 2 seconds the shield opens. Keep the condition active."):run.objective()==io.github.niqzaz.slimewars.match.ExpeditionObjective.DUAL_RELAY
                    ?BiomePresentation.instruction(run.objective(),ui()):t("Leaving a battle restarts that battle."),85,263,23,930,MUTED);
                if(run.objective().apex()||run.objective()==io.github.niqzaz.slimewars.match.ExpeditionObjective.DUAL_RELAY)
                    fit(t("Leaving a battle restarts that battle."),85,223,20,930,MUTED);
            }else if(challenge!=null){
                ChallengeAttempt a=game.challenges().get(challenge);
                fit(t("Personal best")+": "+challengeBest(challenge,a)+"  /  "+t("Attempts")+" "+a.attempts(),85,294,24,930,MINT);
            }else{
                fit(t("Two active mutations maximum."),85,294,24,930,MINT);
                centerFit(t("Copy challenge code"),MenuLayout.CH_TERMINAL_COPY.centerX(),MenuLayout.CH_TERMINAL_COPY.centerY(),25,305,WHITE);
            }
            if(run!=null&&(!run.finished()||challenge!=null))centerFit(t("Copy challenge code"),MenuLayout.CH_RUN_COPY.centerX(),72,25,330,WHITE);
            if(challenge==null&&(run==null||run.finished())){
                centerFit(t("Starting colony"),MenuLayout.STARTER.centerX(),87,23,342,MUTED);
                action(starterName(starter),MenuLayout.STARTER.centerX(),58,27,342,WHITE);
            }
            action(t(run==null||run.finished()?"New run":run.phase()==RouteRun.Phase.BATTLE?"Continue run":"Start battle"),MenuLayout.EV_PRIMARY.centerX(),72,29,345,INK);
        }
        fit(t("Active")+": "+(run==null?t("No mutations yet"):MutationPresentation.names(run.mutations(),ui())),65,161,24,970,WHITE);
        if(run!=null&&run.phase()==RouteRun.Phase.REWARD&&run.replacement()!=null)
            fit(t("Choosing replaces")+": "+MutationPresentation.name(run.replacement(),ui()),65,129,22,970,GOLD);
        else if(run!=null&&run.phase()==RouteRun.Phase.EVENT&&!run.mutations().isEmpty())
            fit(t("Oldest mutation")+": "+MutationPresentation.name(run.mutations().get(0),ui()),65,129,22,970,GOLD);
        if(!routeWarning().isEmpty())centerFit(t(routeWarning()),550,12,20,950,CORAL);
        else if(!toolsStatus.isEmpty())centerFit(t(toolsStatus),550,12,19,950,toolsError?CORAL:MINT);
    }
    private String achievementName(Achievement a){return t(switch(a){
        case FIRST_WIN->"First conquest";case TRAIL->"Living network";case RELAY->"Relay guardian";
        case DUAL->"Two fronts";case EVOLUTION->"Evolution complete";case ROUTE->"Master colony";
    });}
    private String achievementGoal(Achievement a){return t(switch(a){
        case FIRST_WIN->"Win any expedition battle.";case TRAIL->"Build a level II trail and win";
        case RELAY->"Win by holding a relay.";case DUAL->"Win by capturing both relays.";
        case EVOLUTION->"Complete the three-battle run.";case ROUTE->"Complete the five-battle route.";
    });}
    private String achievementReward(Achievement a){return switch(a){
        case TRAIL->t("Unlocks Network colony");case RELAY->t("Unlocks Vanguard colony");
        case ROUTE->t("Golden profile emblem");default->"";
    };}
    private String starterName(Starter s){return t(switch(s){case BALANCED->"Balanced";case NETWORK->"Network colony";case VANGUARD->"Vanguard colony";});}
    private List<HudLayout.Area> masteryAreas(){
        List<HudLayout.Area> list=new ArrayList<>();list.add(MenuLayout.BACK);list.add(MenuLayout.COLONY_WORLD);
        for(int i=0;i<4;i++)list.add(MenuLayout.masteryTab(i));
        if(masteryTab==3&&!game.mastery().blocked()){list.add(MenuLayout.MASTER_COPY);list.add(MenuLayout.MASTER_IMPORT);}return list;
    }
    private MenuLayout.Choice masteryPick(float x,float y){
        if(MenuLayout.COLONY_WORLD.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.CAMPAIGN_HUB,null);
        if(MenuLayout.BACK.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.BACK,null);
        for(int i=0;i<4;i++)if(MenuLayout.masteryTab(i).contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.values()[MenuLayout.Action.MASTER_ACH.ordinal()+i],null);
        if(masteryTab==3&&!game.mastery().blocked()){
            if(MenuLayout.MASTER_COPY.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.MASTER_COPY,null);
            if(MenuLayout.MASTER_IMPORT.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.MASTER_IMPORT,null);
        }
        return new MenuLayout.Choice(MenuLayout.Action.NONE,null);
    }
    private void masteryShapes(){
        MasteryProfile p=game.mastery().profile();
        button(MenuLayout.BACK,UiSurface.Role.SECONDARY);button(MenuLayout.COLONY_WORLD,UiSurface.Role.SECONDARY);
        for(int i=0;i<4;i++)button(MenuLayout.masteryTab(i),i==masteryTab?UiSurface.Role.SELECTED:UiSurface.Role.SECONDARY);
        if(masteryTab==3){
            panel(65,145,970,330,DARK_GLASS);
            if(!game.mastery().blocked()){button(MenuLayout.MASTER_COPY,UiSurface.Role.SECONDARY);button(MenuLayout.MASTER_IMPORT,UiSurface.Role.SECONDARY);}
        }else{
            int columns=masteryTab==2?4:3;
            int n=masteryTab==2?8:6;
            for(int i=0;i<n;i++){
                HudLayout.Area a=MenuLayout.masteryCard(i,columns);
                boolean seen=switch(masteryTab){case 0->p.earned(Achievement.values()[i]);case 1->p.discovered(Mutation.values()[i]);default->p.discoveredBiome(i);};
                surface.card(a,seen?MINT:BORDER,seen?PANEL:UiTheme.DISABLED,false);
                icons.draw(seen?UiIcons.Kind.CHECK:UiIcons.Kind.LOCK,a.x()+a.width()-25,a.y()+a.height()-24,20,seen?MINT:MUTED);
            }
        }
        icons.draw(UiIcons.Kind.FLAG,1000,649,44,p.earned(Achievement.ROUTE)?GOLD:MINT);
    }
    private void masteryText(){
        MasteryProfile p=game.mastery().profile();
        heading(t("Colony profile"),65,665,40,720,WHITE);
        var progress=campaign.progress();
        fit(CampaignRegion.conqueredCount(progress)+"/4 "+t("regions conquered")+"  ·  "+CampaignRegion.masteredCount(progress)+"/4 "+t("mastery seals"),65,613,25,700,MUTED);
        centerFit(t("World map"),MenuLayout.COLONY_WORLD.centerX(),MenuLayout.COLONY_WORLD.centerY(),24,210,WHITE);
        String[] tabs={"Achievements","Mutations","Biomes","Records"};
        for(int i=0;i<tabs.length;i++){HudLayout.Area a=MenuLayout.masteryTab(i);String count=switch(i){case 0->" "+p.achievements()+"/6";case 1->" "+p.mutations()+"/6";case 2->" "+p.biomes()+"/8";default->"";};centerFit(t(tabs[i])+count,a.centerX(),a.centerY(),25,a.width()-22,i==masteryTab?INK:WHITE);}
        centerFit(t("Home"),MenuLayout.BACK.centerX(),72,28,190,WHITE);
        if(masteryTab==0){
            for(Achievement a:Achievement.values()){
                HudLayout.Area r=MenuLayout.masteryCard(a.ordinal(),3);float x=r.x()+16,w=r.width()-32;
                boolean earned=p.earned(a);
                heading(achievementName(a),x,r.y()+137,25,w-27,earned?WHITE:MUTED);
                mutationLines(achievementGoal(a),x,r.y()+97,22,w,WHITE,false);
                fit(achievementReward(a).isEmpty()?t(earned?"Earned":"Not earned"):achievementReward(a),x,r.y()+31,20,w,earned?MINT:GOLD);
            }
        }else if(masteryTab==1){
            for(Mutation m:Mutation.values()){
                HudLayout.Area r=MenuLayout.masteryCard(m.ordinal(),3);float x=r.x()+16,w=r.width()-32;
                boolean seen=p.discovered(m);
                heading(seen?MutationPresentation.name(m,ui()):t("Unknown mutation"),x,r.y()+137,25,w-29,seen?WHITE:MUTED);
                if(seen){
                    mutationLines(MutationPresentation.plus(m,ui()),x,r.y()+96,21,w,MINT,false);
                    mutationLines(MutationPresentation.minus(m,ui()),x,r.y()+47,20,w,CORAL,false);
                }else mutationLines(t("Choose this mutation in a run to discover it."),x,r.y()+91,21,w,MUTED,false);
            }
        }else if(masteryTab==2){
            for(int i=0;i<8;i++){
                HudLayout.Area r=MenuLayout.masteryCard(i,4);float x=r.x()+12,w=r.width()-24;
                boolean seen=p.discoveredBiome(i);
                if(seen){art.floor(batch,Biome.values()[i],x,r.y()+77,w,48);batch.setColor(Color.WHITE);}
                heading(seen?t(Biome.values()[i].title):t("Unknown biome"),x,r.y()+146,23,w-24,seen?WHITE:MUTED);
                mutationLines(seen?BiomePresentation.effect(BiomeRule.forSectorIndex(i),ui()):t("Finish a battle in this biome."),x,r.y()+65,20,w,seen?GOLD:MUTED,false);
            }
            fit(t("Biome effects apply only in new long routes."),65,130,20,970,MUTED);
        }else{
            heading(t("Difficulty"),85,451,25,250,WHITE);
            heading(t("Evolution")+" / 3",372,451,26,290,WHITE);
            heading(t("Long expedition")+" / 5",713,451,26,297,WHITE);
            for(Difficulty d:DIFFICULTIES){float y=392-d.ordinal()*81;
                fit(ui().difficulty(d),85,y,27,250,WHITE);
                for(MasteryProfile.Mode m:MasteryProfile.Mode.values()){float x=m==MasteryProfile.Mode.EVOLUTION?372:713;
                    var r=p.record(m,d);
                    fit(r.wins()+"/"+m.stages+"  /  "+(r.fastestBattleTicks()==0?"—":preciseTime(r.fastestBattleTicks())),x,y,27,295,r.wins()==m.stages?GOLD:MINT);
                    fit(t("Best wins / fastest battle"),x,y-34,18,295,MUTED);
                }
            }
            centerFit(t("Copy profile code"),MenuLayout.MASTER_COPY.centerX(),72,23,215,WHITE);
            centerFit(t("Import profile"),MenuLayout.MASTER_IMPORT.centerX(),72,23,210,WHITE);
            if(!toolsStatus.isEmpty())fit(t(toolsStatus),65,132,20,970,toolsError?CORAL:MINT);
            else fit(t("Profile code is separate from campaign saves."),65,132,20,970,MUTED);
        }
        if(!game.mastery().warning().isEmpty())centerFit(t(game.mastery().warning()),550,14,18,970,CORAL);
    }
    private List<HudLayout.Area> starterAreas(){
        List<HudLayout.Area> list=new ArrayList<>();list.add(MenuLayout.BACK);
        for(Starter s:Starter.values())if(game.mastery().profile().unlocked(s))list.add(MenuLayout.starterCard(s.ordinal()));
        return list;
    }
    private MenuLayout.Choice starterPick(float x,float y){
        if(MenuLayout.BACK.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.BACK,null);
        for(Starter s:Starter.values())if(game.mastery().profile().unlocked(s)&&MenuLayout.starterCard(s.ordinal()).contains(x,y))
            return new MenuLayout.Choice(MenuLayout.Action.values()[MenuLayout.Action.STARTER_0.ordinal()+s.ordinal()],null);
        return new MenuLayout.Choice(MenuLayout.Action.NONE,null);
    }
    private void starterShapes(){
        button(MenuLayout.BACK,UiSurface.Role.SECONDARY);
        for(Starter s:Starter.values()){HudLayout.Area r=MenuLayout.starterCard(s.ordinal());
            boolean open=game.mastery().profile().unlocked(s);
            button(r,open?(starter==s?UiSurface.Role.SELECTED:UiSurface.Role.SECONDARY):UiSurface.Role.DISABLED);
            if(!open)icons.draw(UiIcons.Kind.LOCK,r.centerX(),r.y()+48,34,MUTED);
        }
    }
    private void starterText(){
        heading(t("Starting colony"),65,665,40,970,WHITE);
        fit(t("Choose a style, not permanent power."),65,603,28,970,MINT);
        fit(t("One starting mutation uses a normal mutation slot."),65,560,24,970,MUTED);
        for(Starter s:Starter.values()){HudLayout.Area r=MenuLayout.starterCard(s.ordinal());float x=r.x()+18,w=r.width()-36;
            boolean open=game.mastery().profile().unlocked(s);boolean selected=starter==s&&open;
            Color foreground=selected?INK:WHITE, subtle=selected?INK:MUTED;
            heading(starterName(s),x,r.y()+315,30,w,foreground);
            if(s.mutation==null){mutationLines(t("No starting mutation."),x,r.y()+251,25,w,foreground,false);mutationLines(t("Original route rules."),x,r.y()+180,23,w,subtle,false);}
            else{
                fit(MutationPresentation.name(s.mutation,ui()),x,r.y()+260,25,w,foreground);
                mutationLines(MutationPresentation.plus(s.mutation,ui()),x,r.y()+210,24,w,selected?INK:MINT,false);
                mutationLines(MutationPresentation.minus(s.mutation,ui()),x,r.y()+142,24,w,selected?INK:CORAL,false);
                if(!open)mutationLines(achievementGoal(s.requirement),x,r.y()+90,20,w,MUTED,false);
            }
            if(open)action(t(selected?"Selected":"Choose"),r.centerX(),r.y()+45,26,w,foreground);
        }
        centerFit(t("Back"),MenuLayout.BACK.centerX(),72,28,188,WHITE);
    }
    private LocalDate challengeToday(){return ChallengeSpec.today(Clock.systemUTC());}
    private void openChallengeHub(){
        page=MenuLayout.Page.CHALLENGES;challenge=null;
        if(selectedChallenge==null)selectedChallenge=ChallengeSpec.daily(challengeToday());
        challengeHistory=false;toolsStatus="";game.challenges().clearWarning();
    }
    private void backPage(){
        if(challenge!=null&&(page==MenuLayout.Page.ROUTE||page==MenuLayout.Page.EVOLUTION)){
            selectedChallenge=challenge;openChallengeHub();return;
        }
        page=game.lab() && page==MenuLayout.Page.PRACTICE && !practiceFromWorld ? MenuLayout.Page.HOME : MenuLayout.parent(page,false);
        if(page==MenuLayout.Page.HOME||page==MenuLayout.Page.EXPEDITION_HUB)refreshActiveRuns();
        toolsStatus="";
    }
    private void selectCalendar(boolean weekly){
        selectedChallenge=weekly?ChallengeSpec.weekly(challengeToday()):ChallengeSpec.daily(challengeToday());
        challengeHistory=false;toolsStatus="";game.challenges().clearWarning();
    }
    private boolean canMoveChallenge(int direction){
        if(challengeHistory){
            int n=game.challenges().recent().size();
            return direction<0?challengeHistoryPage>0:(challengeHistoryPage+1)*4<n;
        }
        if(selectedChallenge==null||!selectedChallenge.calendar())return false;
        LocalDate date=selectedChallenge.date();
        if(direction<0)return selectedChallenge.kind()==ChallengeSpec.Kind.WEEKLY?
            date.isAfter(ChallengeSpec.weekly(ChallengeSpec.MIN_DATE).date()):date.isAfter(ChallengeSpec.MIN_DATE);
        LocalDate today=challengeToday();
        return date.isBefore(selectedChallenge.kind()==ChallengeSpec.Kind.WEEKLY?ChallengeSpec.weekly(today).date():today);
    }
    private void moveChallenge(int direction){
        if(!canMoveChallenge(direction))return;
        if(challengeHistory){challengeHistoryPage+=direction;return;}
        boolean weekly=selectedChallenge.kind()==ChallengeSpec.Kind.WEEKLY;
        LocalDate date=selectedChallenge.date().plusDays(direction*(weekly?7:1));
        if(date.isBefore(ChallengeSpec.MIN_DATE))date=ChallengeSpec.MIN_DATE;
        selectedChallenge=weekly?ChallengeSpec.weekly(date):ChallengeSpec.daily(date);
        toolsStatus="";game.challenges().clearWarning();
    }
    private void acceptDate(String value,boolean weekly){
        try{
            LocalDate date=LocalDate.parse(value.trim());
            if(date.isAfter(challengeToday()))throw new IllegalArgumentException();
            selectedChallenge=weekly?ChallengeSpec.weekly(date):ChallengeSpec.daily(date);
            challengeHistory=false;toolsStatus="";game.challenges().clearWarning();
        }catch(RuntimeException e){toolsError=true;toolsStatus="Enter a valid past or current date (YYYY-MM-DD).";}
    }
    private void enterChallengeDate(){
        if(dateDialog||selectedChallenge==null||!selectedChallenge.calendar())return;
        boolean weekly=selectedChallenge.kind()==ChallengeSpec.Kind.WEEKLY;
        // LWJGL3 DefaultLwjgl3Input immediately cancels getTextInput; provide a real
        // keyboard editor instead. Android uses its normal native text input.
        if(Gdx.app.getType()==Application.ApplicationType.Desktop){
            desktopDateEdit=true;dateValue="";toolsStatus="";return;
        }
        dateDialog=true;
        try{
            Gdx.input.getTextInput(new Input.TextInputListener(){
                public void input(String value){Gdx.app.postRunnable(()->{
                    dateDialog=false;
                    if(game.getScreen()!=MenuScreen.this||page!=MenuLayout.Page.CHALLENGES)return;
                    acceptDate(value,weekly);
                });}
                public void canceled(){Gdx.app.postRunnable(()->dateDialog=false);}
            },t("Choose date (UTC)"),selectedChallenge.date().toString(),"YYYY-MM-DD");
        }catch(RuntimeException e){dateDialog=false;toolsError=true;toolsStatus="Date input unavailable. Use the arrows.";}
    }
    private void copyChallenge(ChallengeSpec spec){
        if(spec==null)return;
        try{Gdx.app.getClipboard().setContents(spec.code());toolsError=false;toolsStatus="Challenge code copied.";}
        catch(RuntimeException e){toolsError=true;toolsStatus="Clipboard unavailable.";}
    }
    private void pasteChallenge(){
        String code;
        try{code=Gdx.app.getClipboard().getContents();}
        catch(RuntimeException e){toolsError=true;toolsStatus="Clipboard unavailable.";return;}
        try{
            selectedChallenge=ChallengeSpec.decode(code);challengeHistory=false;
            game.challenges().clearWarning();toolsError=false;toolsStatus="Challenge loaded. Start when ready.";
        }catch(RuntimeException e){toolsError=true;toolsStatus="Invalid or unsupported challenge code.";}
    }
    private void playChallenge(){
        if(selectedChallenge==null||challengeHistory||game.challenges().blocked(selectedChallenge))return;
        ChallengeAttempt a=game.challenges().get(selectedChallenge);
        if(a==null&&!game.startChallenge(selectedChallenge)){toolsError=true;toolsStatus=game.challenges().warning();return;}
        challenge=selectedChallenge;
        page=challenge.shortRun()?MenuLayout.Page.EVOLUTION:MenuLayout.Page.ROUTE;
        toolsStatus="";
    }
    private void selectHistory(int row){
        List<ChallengeSpec> history=game.challenges().recent();int i=challengeHistoryPage*4+row;
        if(i<history.size()){selectedChallenge=history.get(i);challengeHistory=false;toolsStatus="";game.challenges().clearWarning();}
    }
    private List<HudLayout.Area> challengeAreas(){
        List<HudLayout.Area> a=new ArrayList<>();
        if(desktopDateEdit)return a;
        for(int i=0;i<3;i++)a.add(MenuLayout.challengeTab(i));
        a.add(MenuLayout.BACK);a.add(MenuLayout.CH_PASTE);
        if(canMoveChallenge(-1))a.add(MenuLayout.CH_PREV);
        if(canMoveChallenge(1))a.add(MenuLayout.CH_NEXT);
        if(challengeHistory){
            for(int i=0;i<4&&challengeHistoryPage*4+i<game.challenges().recent().size();i++)a.add(MenuLayout.challengeRow(i));
        }else if(selectedChallenge!=null){
            if(selectedChallenge.calendar()){a.add(MenuLayout.CH_DATE);a.add(MenuLayout.CH_TODAY);}
            a.add(MenuLayout.CH_COPY);
            if(!game.challenges().blocked(selectedChallenge))a.add(MenuLayout.CH_PLAY);
        }
        return a;
    }
    private MenuLayout.Choice challengePick(float x,float y){
        if(desktopDateEdit)return new MenuLayout.Choice(MenuLayout.Action.NONE,null);
        for(int i=0;i<3;i++)if(MenuLayout.challengeTab(i).contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.values()[MenuLayout.Action.CH_DAILY.ordinal()+i],null);
        if(MenuLayout.BACK.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.BACK,null);
        if(MenuLayout.CH_PASTE.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.CH_PASTE,null);
        if(canMoveChallenge(-1)&&MenuLayout.CH_PREV.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.CH_PREV,null);
        if(canMoveChallenge(1)&&MenuLayout.CH_NEXT.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.CH_NEXT,null);
        if(challengeHistory){
            for(int i=0;i<4&&challengeHistoryPage*4+i<game.challenges().recent().size();i++)
                if(MenuLayout.challengeRow(i).contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.values()[MenuLayout.Action.CH_ROW_0.ordinal()+i],null);
        }else if(selectedChallenge!=null){
            if(selectedChallenge.calendar()){
                if(MenuLayout.CH_DATE.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.CH_DATE,null);
                if(MenuLayout.CH_TODAY.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.CH_TODAY,null);
            }
            if(MenuLayout.CH_COPY.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.CH_COPY,null);
            if(!game.challenges().blocked(selectedChallenge)&&MenuLayout.CH_PLAY.contains(x,y))return new MenuLayout.Choice(MenuLayout.Action.CH_PLAY,null);
        }
        return new MenuLayout.Choice(MenuLayout.Action.NONE,null);
    }
    private int challengeTab(){
        return challengeHistory?2:selectedChallenge.kind()==ChallengeSpec.Kind.DAILY?0:selectedChallenge.kind()==ChallengeSpec.Kind.WEEKLY?1:-1;
    }
    private void challengeShapes(){
        for(int i=0;i<3;i++)button(MenuLayout.challengeTab(i),challengeTab()==i?UiSurface.Role.SELECTED:UiSurface.Role.SECONDARY);
        button(MenuLayout.BACK,UiSurface.Role.SECONDARY);button(MenuLayout.CH_PASTE,UiSurface.Role.SECONDARY);
        if(challengeHistory||selectedChallenge.calendar()){
            button(MenuLayout.CH_PREV,canMoveChallenge(-1)?UiSurface.Role.SECONDARY:UiSurface.Role.DISABLED);
            button(MenuLayout.CH_NEXT,canMoveChallenge(1)?UiSurface.Role.SECONDARY:UiSurface.Role.DISABLED);
        }
        if(challengeHistory){
            for(int i=0;i<4&&challengeHistoryPage*4+i<game.challenges().recent().size();i++)button(MenuLayout.challengeRow(i),UiSurface.Role.SECONDARY);
        }else{
            if(selectedChallenge.calendar()){button(MenuLayout.CH_DATE,UiSurface.Role.SECONDARY);button(MenuLayout.CH_TODAY,UiSurface.Role.SECONDARY);}
            else panel(65,434,970,70,DARK_GLASS);
            panel(65,145,548,263,DARK_GLASS);panel(625,145,410,263,DARK_GLASS);
            button(MenuLayout.CH_COPY,UiSurface.Role.SECONDARY);
            button(MenuLayout.CH_PLAY,game.challenges().blocked(selectedChallenge)?UiSurface.Role.DISABLED:UiSurface.Role.PRIMARY);
        }
    }
    private String challengeTitle(){return switch(challenge.kind()){case DAILY->"Daily challenge";case WEEKLY->"Weekly challenge";default->"Code challenge";};}
    private String challengeName(ChallengeSpec spec){
        return t(switch(spec.kind()){case DAILY->"Daily";case WEEKLY->"Weekly";case ROUTE,SHORT->"Shared challenge";});
    }
    private String challengeDate(ChallengeSpec spec){
        return spec.kind()==ChallengeSpec.Kind.WEEKLY?spec.date()+" — "+spec.date().plusDays(6):spec.date().toString();
    }
    private String challengeBest(ChallengeSpec spec,ChallengeAttempt a){
        return a==null||a.bestWins()==0?"0/"+spec.stages():a.bestWins()+"/"+spec.stages()+"  /  "+preciseTime(a.bestTicks());
    }
    private void challengeText(){
        heading(t("Calendar and codes"),65,665,UiTypography.TITLE,710,WHITE);
        fit(t("Offline · UTC"),790,655,23,245,MUTED);
        String[] tabs={"Daily","Weekly","History"};
        for(int i=0;i<3;i++){HudLayout.Area a=MenuLayout.challengeTab(i);action(t(tabs[i]),a.centerX(),a.centerY(),28,a.width()-20,challengeTab()==i?INK:WHITE);}
        centerFit(t("Expeditions"),MenuLayout.BACK.centerX(),72,27,188,WHITE);
        centerFit(t("Paste code"),MenuLayout.CH_PASTE.centerX(),72,24,165,WHITE);
        if(challengeHistory||selectedChallenge.calendar()){
            centerFit(t("Previous"),MenuLayout.CH_PREV.centerX(),469,20,78,canMoveChallenge(-1)?WHITE:MUTED);
            centerFit(t("Next"),MenuLayout.CH_NEXT.centerX(),469,20,78,canMoveChallenge(1)?WHITE:MUTED);
        }
        if(challengeHistory){
            List<ChallengeSpec> history=game.challenges().recent();int pages=Math.max(1,(history.size()+3)/4);
            centerFit(t("Played challenges")+"  "+(challengeHistoryPage+1)+"/"+pages,MenuLayout.CH_DATE.centerX(),469,24,420,WHITE);
            if(history.isEmpty())fit(t("No attempts yet. Play any date to start your history."),65,388,27,970,MUTED);
            for(int i=0;i<4&&challengeHistoryPage*4+i<history.size();i++){
                ChallengeSpec spec=history.get(challengeHistoryPage*4+i);
                ChallengeAttempt a=game.challenges().get(spec);HudLayout.Area r=MenuLayout.challengeRow(i);
                fit(challengeName(spec)+"  "+(spec.calendar()?challengeDate(spec):spec.code()),r.x()+18,r.y()+57,24,600,WHITE);
                fit(a==null?t("Save unavailable for transfer."):t(a.finished()?"Finished":"In progress")+"  /  "+t("Attempts")+" "+a.attempts(),r.x()+18,r.y()+27,19,600,MUTED);
                centerFit(challengeBest(spec,a),r.x()+r.width()-162,r.centerY(),23,292,MINT);
            }
        }else{
            ChallengeSpec spec=selectedChallenge;ChallengeAttempt a=game.challenges().get(spec);
            if(spec.calendar()){
                centerFit(desktopDateEdit?(dateValue.isEmpty()?"YYYY-MM-DD":dateValue+"|"):challengeDate(spec),MenuLayout.CH_DATE.centerX(),481,26,420,WHITE);
                centerFit(t(desktopDateEdit?"Enter to apply / Esc to cancel":"Choose date"),MenuLayout.CH_DATE.centerX(),452,18,420,MUTED);
                centerFit(t("Current period"),MenuLayout.CH_TODAY.centerX(),469,25,280,WHITE);
            }else centerFit(spec.code(),550,469,29,930,MINT);
            heading(challengeName(spec)+"  /  "+spec.stages()+" "+t("Battles"),85,386,31,510,WHITE);
            fit(ui().difficulty(spec.difficulty())+"  /  "+starterName(spec.starter()),85,338,25,510,MINT);
            fit(t(spec.shortRun()?"Three battles. Two choices. One colony.":"Five battles. Choose your path."),85,294,23,510,WHITE);
            fit(spec.code(),85,251,22,510,MUTED);
            fit(t("Same code, same rules. No expiry."),85,204,23,510,MUTED);
            heading(t("Personal best"),645,386,29,370,WHITE);
            heading(challengeBest(spec,a),645,333,36,370,GOLD);
            fit(t("Attempts")+": "+(a==null?0:a.attempts()),645,274,25,370,MUTED);
            fit(a==null?t("Not started"):t(a.finished()?"Finished":"In progress")+"  "+a.wins()+"/"+spec.stages(),645,225,24,370,MINT);
            centerFit(t("Copy code"),MenuLayout.CH_COPY.centerX(),72,25,165,WHITE);
            centerFit(t(a==null?"Start challenge":a.finished()?"View result":"Continue run"),MenuLayout.CH_PLAY.centerX(),72,29,350,game.challenges().blocked(spec)?MUTED:INK);
            if(game.challenges().blocked(spec))centerFit(t("Challenge save unavailable; original preserved."),550,129,21,950,CORAL);
        }
        if(!toolsStatus.isEmpty())centerFit(t(toolsStatus),550,12,20,950,toolsError?CORAL:MINT);
        else if(!challengeHistory&&!game.challenges().warning().isEmpty())centerFit(t(game.challenges().warning()),550,12,19,950,CORAL);
    }
    private void copyMastery(){
        try{String code=game.mastery().exportCode();if(code==null){toolsError=true;toolsStatus="Save unavailable for transfer.";return;}
            Gdx.app.getClipboard().setContents(code);toolsError=false;toolsStatus="Code copied. Save it outside the game.";
        }catch(RuntimeException e){toolsError=true;toolsStatus="Clipboard unavailable.";}
    }
    private void importMastery(){
        try{MasteryStore.ImportResult result=game.mastery().importCode(Gdx.app.getClipboard().getContents());
            toolsError=result!=MasteryStore.ImportResult.IMPORTED&&result!=MasteryStore.ImportResult.UNCHANGED;
            toolsStatus=switch(result){case IMPORTED->"Progress merged and saved.";case UNCHANGED->"No new records to import.";
                case INVALID->"Invalid or incomplete profile code.";case UNAVAILABLE->"Save unavailable for transfer.";case WRITE_FAILED->"Import could not be saved. Try again.";};
        }catch(RuntimeException e){toolsError=true;toolsStatus="Clipboard unavailable.";}
    }
    private void medalLine(String label,int flag,int bits,float y){medalLine(label,flag,bits,y,false);}
    private void medalLine(String label,int flag,int bits,float y,boolean translated){
        boolean earned=(bits&flag)!=0;
        text(earned?"★":"☆",642,y,30,earned?GOLD:MUTED);
        fit(translated?label:t(label),679,y,24,336,earned?WHITE:MUTED);
    }
    private void levelShapes(CampaignProgress progress) {
        button(MenuLayout.rematchToggle(viewport.getWorldWidth()),rematches?UiSurface.Role.SELECTED:UiSurface.Role.SECONDARY);
        for(CampaignLevel level:CampaignLevel.values()) {
            if(MenuLayout.pageOf(level)!=levelPage)continue;
            HudLayout.Area a=MenuLayout.card(level,viewport.getWorldWidth());
            boolean cleared=progress.cleared(level), unlocked=rematches?cleared:progress.unlocked(level);
            Color edge=rematches&&cleared?GOLD:cleared?MINT:unlocked?BORDER:UiTheme.DISABLED_BORDER;
            surface.card(a,edge,unlocked?PANEL:UiTheme.DISABLED,input.focused(a));
            panel(a.x()+12,a.y()+125,a.width()-24,155,BOARD);
            HudLayout.Area status=new HudLayout.Area(a.x()+12,a.y()+13,a.width()-24,78);
            surface.button(status,unlocked?UiSurface.Role.PRIMARY:UiSurface.Role.DISABLED,
                unlocked&&input.hovered(a),unlocked?input.press(a):0,false);
            if(!unlocked)icons.draw(UiIcons.Kind.LOCK,a.x()+32,a.y()+52,25,MUTED);

        }
        float width=viewport.getWorldWidth();
        button(MenuLayout.back(width),UiSurface.Role.SECONDARY);
        if(levelPage>0)button(MenuLayout.previous(width),UiSurface.Role.SECONDARY);
        if(levelPage<MenuLayout.pageCount()-1)button(MenuLayout.next(width),UiSurface.Role.SECONDARY);
        button(MenuLayout.REGION_SECTORS,CampaignRegion.values()[levelPage].sectorsAvailable(progress)?UiSurface.Role.SECONDARY:UiSurface.Role.DISABLED);
        for(Difficulty d:DIFFICULTIES)difficultyButton(d,width);
    }
    private final java.util.EnumMap<CampaignLevel,Integer> replayStages=new java.util.EnumMap<>(CampaignLevel.class);
    private void levelText(CampaignProgress progress) {
        float left=MenuLayout.contentLeft(viewport.getWorldWidth());
        var region=CampaignRegion.values()[levelPage];
        heading(t(region.title()),left+45,665,36,282,WHITE);
        var toggle=MenuLayout.rematchToggle(viewport.getWorldWidth());
        centerFit(t(rematches?"Missions":"Rematches"),toggle.centerX(),toggle.centerY(),26,200,rematches?INK:WHITE);
        int won=0;
        for(var l:region.levels())if(game.rematches.best(l,game.settings().difficulty())>0)won++;
        fit(rematches?t("Rematches")+" "+won+"/4":region.status(progress).wins()+" / 4 "+t("missions cleared"),left+46,609,23,282,rematches?GOLD:MUTED);
        float width=viewport.getWorldWidth();
        text(t("Difficulty"),MenuLayout.difficulty(Difficulty.EASY,width).x(),682,19,MUTED);
        for(Difficulty d:DIFFICULTIES){
            HudLayout.Area a=MenuLayout.difficulty(d,width);
            centerFit(ui().difficulty(d),a.centerX(),a.centerY()-(game.settings().difficulty()==d?8:0),22,a.width()-16,game.settings().difficulty()==d?INK:WHITE);
        }
        for(CampaignLevel level:CampaignLevel.values()) {
            if(MenuLayout.pageOf(level)!=levelPage)continue;
            HudLayout.Area a=MenuLayout.card(level,viewport.getWorldWidth());float mid=a.centerX();
            boolean cleared=progress.cleared(level), unlocked=rematches?cleared:progress.unlocked(level);
            text(String.format(Locale.ROOT,"%02d",level.ordinal()+1),a.x()+15,a.y()+390,28,unlocked?MINT:MUTED);
            centerFit(t(level.title()),mid,a.y()+342,28,a.width()-20,unlocked?WHITE:MUTED);
            if(rematches){
                boolean moving=io.github.niqzaz.slimewars.match.Rematch.route(level).size()>1;
                centerFit(t(moving?"Moving target":"Hold the base"),mid,a.y()+303,23,a.width()-16,GOLD);
                long best=game.rematches.best(level,game.settings().difficulty());
                centerFit(!cleared?t("Clear this mission"):best>0?t("Best")+" "+preciseTime(best):t(moving?"25 s total":"20 s straight"),mid,a.y()+106,21,a.width()-16,best>0?GOLD:MUTED);
                centerFit(t(cleared?"Rematch":"Locked"),cleared?mid:mid+14,a.y()+52,25,a.width()-56,cleared?INK:MUTED);
                continue;
            }
            int stage=cleared && io.github.niqzaz.slimewars.match.ReplayGoal.forStage(level,0)!=null
                ?replayStages.computeIfAbsent(level,l->ReplayJournal.stage(ReplayJournal.open(),l)):-1;
            if(stage>=0)centerFit((ui()==UiText.RU?"Цели ":"Goals ")+stage+"/2",mid+20,a.y()+382,21,a.width()-75,GOLD);
            var goal=io.github.niqzaz.slimewars.match.ReplayGoal.forStage(level,stage);
            String subtitle=goal!=null?ReplayJournal.label(goal,ui()):t(level.hasSpecializations()?level.difficulty():Biome.forLevel(level).title);
            centerFit(subtitle,mid,a.y()+303,21,a.width()-20,goal!=null?GOLD:unlocked?MINT:MUTED);
            Long best=progress.bestTicks(level,game.settings().difficulty());
            int stars=progress.stars(level,game.settings().difficulty());
            String small=best!=null?UiText.stars(stars)+"  "+preciseTime(best)
                :unlocked?"3★ ≤ "+formatTime(level.goldSeconds()*20L):(ui()==UiText.RU?"Пройди миссию ":"Clear mission ")+level.ordinal();
            centerFit(small,mid,a.y()+106,20,a.width()-18,best!=null?GOLD:MUTED);
            centerFit(t(cleared?"Replay":unlocked?"Play":"Locked"),unlocked?mid:mid+14,a.y()+52,unlocked?27:23,a.width()-60,unlocked?INK:MUTED);
        }
        HudLayout.Area back=MenuLayout.back(viewport.getWorldWidth());
        centerFit(t("World map"),back.centerX(),back.centerY(),28,188,WHITE);
        if(levelPage>0)centerFit(t("Previous"),MenuLayout.previous(width).centerX(),72,25,145,WHITE);
        if(levelPage<MenuLayout.pageCount()-1)centerFit(t("Next"),MenuLayout.next(width).centerX(),72,25,145,WHITE);
        center((levelPage+1)+" / "+MenuLayout.pageCount(),550,72,25,MUTED);
        centerFit(t(region.sectorsAvailable(progress)?"Region sectors":"Sectors locked"),MenuLayout.REGION_SECTORS.centerX(),72,23,230,region.sectorsAvailable(progress)?WHITE:MUTED);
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
        button(MenuLayout.TOOLS,UiSurface.Role.SECONDARY);
        button(MenuLayout.BACK,UiSurface.Role.SECONDARY);
    }
    private void settingsRow(HudLayout.Area a,boolean on){
        surface.button(a,UiSurface.Role.SECONDARY,input.hovered(a),input.press(a),input.focused(a));
        surface.control(a.x()+a.width()-160,a.y()+13,136,60,UiTheme.RADIUS,
            on?UiSurface.Role.SELECTED:UiSurface.Role.SECONDARY,false,0,false);
    }
    private void settingsText(){
        heading(t("Settings"),65,659,UiTypography.TITLE,680,WHITE);
        text(t("Sound, motion and language"),65,605,27,MUTED);
        PresentationSettings options=game.settings();
        settingsRowText(MenuLayout.MUSIC,"Music","Ambient Gel Garden soundtrack",options.music());
        settingsRowText(MenuLayout.EFFECTS,"Sound effects","Dispatch, impact, capture and victory cues",options.effects());
        settingsRowText(MenuLayout.MOTION,"Reduced motion","Less bounce and particles; instant share menu",options.reducedMotion());
        settingsRowText(MenuLayout.LANGUAGE,"Language","Interface language",true,options.language()==UiText.RU?"RU":"EN");
        text(t("Graphics quality"),MenuLayout.QUALITY.x()+25,MenuLayout.QUALITY.y()+54,28,WHITE);
        centerFit(t(options.quality().label()),MenuLayout.QUALITY.x()+MenuLayout.QUALITY.width()-92,
            MenuLayout.QUALITY.centerY(),25,125,INK);
        centerFit(game.lab()?t("Beta tools"):t("Save transfer"),MenuLayout.TOOLS.centerX(),MenuLayout.TOOLS.centerY(),26,MenuLayout.TOOLS.width()-22,WHITE);
        center(t("Back"),MenuLayout.BACK.centerX(),MenuLayout.BACK.centerY(),28,WHITE);
        if(!game.settingsWarning().isEmpty())fit(t(game.settingsWarning()),285,580,19,740,CORAL);
    }
    private void toolsShapes(){
        button(MenuLayout.COPY_PROGRESS,UiSurface.Role.PRIMARY);
        button(MenuLayout.IMPORT_PROGRESS,UiSurface.Role.SECONDARY);
        if(game.lab())settingsRow(MenuLayout.DIAGNOSTICS,game.settings().diagnostics());
        button(MenuLayout.BACK,UiSurface.Role.SECONDARY);
    }
    private void toolsText(CampaignProgress progress){
        heading(game.lab()?t("Progress and diagnostics"):t("Save transfer"),65,659,UiTypography.TITLE,970,WHITE);
        text(progress.completedCount()+" / "+CampaignLevel.values().length+" "+t("missions cleared"),65,580,28,MINT);
        fit(t("Campaign, sector medals and times, rematch bests by difficulty."),65,530,25,970,MUTED);
        fit(t("Local only: runs, challenges and settings. Colony has a separate code."),65,493,25,970,MUTED);
        centerFit(t("Copy save code"),MenuLayout.COPY_PROGRESS.centerX(),MenuLayout.COPY_PROGRESS.centerY(),30,430,INK);
        centerFit(t("Import from clipboard"),MenuLayout.IMPORT_PROGRESS.centerX(),MenuLayout.IMPORT_PROGRESS.centerY(),30,430,WHITE);
        if(!toolsStatus.isEmpty())fit(t(toolsStatus),65,320,25,970,toolsError?CORAL:MINT);
        if(!campaign.warning().isEmpty())fit(t(campaign.warning()),65,278,20,970,CORAL);
        if(game.lab())settingsRowText(MenuLayout.DIAGNOSTICS,"Frame diagnostics","Show FPS / p95 frame time in battle",game.settings().diagnostics());
        if(!game.settingsWarning().isEmpty())fit(t(game.settingsWarning()),285,123,19,740,CORAL);
        center(t("Back"),MenuLayout.BACK.centerX(),MenuLayout.BACK.centerY(),28,WHITE);
    }
    private void copyProgress(){
        try {
            String code=campaign.exportCode();
            if(code==null){toolsStatus="Save unavailable for transfer.";toolsError=true;return;}
            TransferClipboard.copy(Gdx.app.getClipboard(),code);
            toolsStatus="Code copied. Save it outside the game.";toolsError=false;
        } catch(RuntimeException failure){toolsStatus="Clipboard unavailable.";toolsError=true;}
    }
    private void importProgress(){
        try {
            CampaignController.ImportResult result=campaign.importCode(TransferClipboard.read(Gdx.app.getClipboard()));
            toolsError=result!=CampaignController.ImportResult.IMPORTED&&result!=CampaignController.ImportResult.UNCHANGED;
            if(result==CampaignController.ImportResult.IMPORTED)game.refreshMastery();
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
    private void difficultyButton(Difficulty d,float width){
        HudLayout.Area a=MenuLayout.difficulty(d,width);
        boolean selected=game.settings().difficulty()==d;
        surface.button(a,selected?UiSurface.Role.SELECTED:UiSurface.Role.SECONDARY,
            input.hovered(a),input.press(a),input.focused(a));
        if(selected)icons.draw(UiIcons.Kind.CHECK,a.centerX(),a.centerY()+16,19,INK);
    }
    private void button(HudLayout.Area a,UiSurface.Role role) {
        surface.button(a,role,
            input.hovered(a),input.press(a),input.focused(a));
    }
    private void panel(float x,float y,float w,float h,Color color) {
        surface.fill(x,y,w,h,UiTheme.RADIUS,color);
    }
    private UiText ui(){return game.settings().language();}
    private String t(String english){return ui().t(english);}
    private void fit(String s,float x,float y,float size,float width,Color color){
        typography.left(batch,s,x,y,size,width,color,false);
    }
    private void centerFit(String s,float x,float y,float size,float width,Color color){
        typography.center(batch,s,x,y,size,width,color,false);
    }
    private void text(String s,float x,float top,float size,Color color){
        fit(s,x,top,size,Float.MAX_VALUE,color);
    }
    private void center(String s,float x,float y,float size,Color color){
        centerFit(s,x,y,size,Float.MAX_VALUE,color);
    }
    private void heading(String s,float x,float y,float size,float width,Color color){
        typography.left(batch,s,x,y,size,width,color,true);
    }
    private void action(String s,float x,float y,float size,float width,Color color){
        typography.center(batch,s,x,y,size,width,color,true);
    }
    private void choose(MenuLayout.Choice choice) {
        if(choice.action()!=MenuLayout.Action.NONE)game.audio().play(SoundCue.SELECT);
        switch(choice.action()) {
            case CONTINUE -> recommended();
            case LEVEL -> game.openBattle(choice.level());
            case TOGGLE_REMATCH -> rematches=!rematches;
            case REMATCH -> game.openRematch(choice.level());
            case CAMPAIGN_HUB -> page=MenuLayout.Page.CAMPAIGN_HUB;
            case REGION -> {rematches=false;page=MenuLayout.Page.LEVELS;levelPage=MenuLayout.pageOf(choice.level());}
            case REGION_SECTORS -> {selectSector(CampaignRegion.of(choice.level()).recommendedSector(campaign.progress()));page=MenuLayout.Page.EXPEDITIONS;}
            case EXPEDITION_HUB -> {refreshActiveRuns();page=MenuLayout.Page.EXPEDITION_HUB;}
            case ACTIVE_0,ACTIVE_1,ACTIVE_2,ACTIVE_3 -> openActive(activeRuns.get(activePage*4+choice.action().ordinal()-MenuLayout.Action.ACTIVE_0.ordinal()));
            case ACTIVE_PREV -> activePage--;
            case ACTIVE_NEXT -> activePage++;
            case SKIRMISH -> {practiceFromWorld=page==MenuLayout.Page.CAMPAIGN_HUB;page=MenuLayout.Page.PRACTICE;}
            case FRONT_1,FRONT_2,FRONT_3,FRONT_4 -> {
                game.practiceOrigin(practiceFromWorld);
                game.openFront(FrontMap.values()[choice.action().ordinal()-MenuLayout.Action.FRONT_1.ordinal()]);
            }
            case TRAINING -> game.openBattle(CampaignLevel.FIRST_CONTACT);
            case PRACTICE_TRAILS -> {game.practiceOrigin(practiceFromWorld);game.openPractice(true);}
            case PRACTICE_CLASSIC -> {game.practiceOrigin(practiceFromWorld);game.openPractice(false);}
            case CHALLENGES -> {openChallengeHub();}
            case CH_DAILY -> selectCalendar(false);
            case CH_WEEKLY -> selectCalendar(true);
            case CH_HISTORY -> {challengeHistory=true;challengeHistoryPage=0;toolsStatus="";}
            case CH_PREV -> moveChallenge(-1);
            case CH_NEXT -> moveChallenge(1);
            case CH_DATE -> enterChallengeDate();
            case CH_TODAY -> selectCalendar(selectedChallenge.kind()==ChallengeSpec.Kind.WEEKLY);
            case CH_COPY -> copyChallenge(selectedChallenge);
            case CH_PASTE -> pasteChallenge();
            case CH_PLAY -> playChallenge();
            case CH_ROW_0,CH_ROW_1,CH_ROW_2,CH_ROW_3 -> selectHistory(choice.action().ordinal()-MenuLayout.Action.CH_ROW_0.ordinal());
            case CH_RUN_COPY -> copyChallenge(challenge!=null?challenge:page==MenuLayout.Page.ROUTE?ChallengeSpec.from(routeRun()):ChallengeSpec.from(evolutionRun()));
            case EXPEDITIONS -> {selectSector(campaign.progress().expeditions().frontier());page=MenuLayout.Page.EXPEDITIONS;}
            case EXP_PLAY -> game.openExpedition(expedition);
            case EVOLUTION -> {challenge=null;page=MenuLayout.Page.EVOLUTION;toolsStatus="";}
            case ROUTE -> {challenge=null;page=MenuLayout.Page.ROUTE;starter=Starter.BALANCED;toolsStatus="";}
            case MASTERY -> {game.refreshMastery();page=MenuLayout.Page.MASTERY;masteryTab=0;toolsStatus="";}
            case MASTER_ACH,MASTER_MUT,MASTER_BIO,MASTER_REC -> {masteryTab=choice.action().ordinal()-MenuLayout.Action.MASTER_ACH.ordinal();toolsStatus="";}
            case MASTER_COPY -> copyMastery();
            case MASTER_IMPORT -> importMastery();
            case STARTER -> page=MenuLayout.Page.STARTER;
            case STARTER_0,STARTER_1,STARTER_2 -> {Starter chosen=Starter.values()[choice.action().ordinal()-MenuLayout.Action.STARTER_0.ordinal()];if(game.mastery().profile().unlocked(chosen)){starter=chosen;page=MenuLayout.Page.ROUTE;}}
            case RT_START -> {if(challenge==null)game.startRoute(starter);else game.startChallenge(challenge);}
            case RT_CONTINUE -> {if(challenge==null)game.continueRoute();else game.continueChallenge(challenge);}
            case RT_BRANCH_0,RT_BRANCH_1 -> branchRoute(choice.action().ordinal()-MenuLayout.Action.RT_BRANCH_0.ordinal());
            case RT_REWARD_0,RT_REWARD_1,RT_REWARD_2 -> chooseRoute(routeRun().offers().get(choice.action().ordinal()-MenuLayout.Action.RT_REWARD_0.ordinal()));
            case RT_SKIP -> chooseRoute(null);
            case RT_KEEP -> eventRoute(RouteRun.Event.KEEP);
            case RT_ADAPT -> eventRoute(RouteRun.Event.ADAPT);
            case RT_REMOVE -> eventRoute(RouteRun.Event.REMOVE);
            case EV_START -> {if(challenge==null)game.startEvolution();else game.startChallenge(challenge);}
            case EV_CONTINUE -> {if(challenge==null)game.continueEvolution();else game.continueChallenge(challenge);}
            case EV_REWARD_0,EV_REWARD_1,EV_REWARD_2 -> chooseEvolution(evolutionRun().offers().get(choice.action().ordinal()-MenuLayout.Action.EV_REWARD_0.ordinal()));
            case EV_SKIP -> chooseEvolution(null);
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
            case DIAGNOSTICS -> {if(game.lab())game.changeSettings(game.settings().toggleDiagnostics());}
            case DIFFICULTY -> game.changeSettings(game.settings().withDifficulty(choice.difficulty()));
            case PREVIOUS -> levelPage=Math.max(0,levelPage-1);
            case NEXT -> levelPage=Math.min(MenuLayout.pageCount()-1,levelPage+1);
            case BACK -> backPage();
            case NONE -> {}
        }
    }
    @Override public void pause(){input.reset();desktopDateEdit=false;}
    @Override public void hide(){
        input.reset();
        if(Gdx.input.getInputProcessor()==input){Gdx.input.setInputProcessor(null);Gdx.input.setCatchKey(Input.Keys.BACK,false);}
    }
    @Override public void dispose(){hide();typography.dispose();batch.dispose();shapes.dispose();}
    private final class MenuInput extends InputAdapter {
        private final IntSet touches=new IntSet();
        private final TransitionGuard guard=new TransitionGuard();
        private final Vector2 point=new Vector2(),origin=new Vector2(),hover=new Vector2();
        private HudLayout.Area focus;
        private boolean hoverValid;
        private float pressAge;
        private int active=-1;
        private boolean cancelled;
        void reset(){touches.clear();active=-1;cancelled=false;pressAge=0;focus=null;hoverValid=false;}
        void update(float step){
            pressAge=active>=0?Math.min(UiTheme.PRESS_SECONDS,pressAge+step):0;
            hoverValid=Gdx.app.getType()==Application.ApplicationType.Desktop&&inside(Gdx.input.getX(),Gdx.input.getY());
            if(hoverValid)viewport.unproject(hover.set(Gdx.input.getX(),Gdx.input.getY()));
        }
        boolean hovered(HudLayout.Area a){return hoverValid&&active<0&&a.contains(hover.x,hover.y);}
        boolean focused(HudLayout.Area a){return a.equals(focus);}
        float press(HudLayout.Area a){
            return active>=0&&!cancelled&&a.contains(origin.x,origin.y)
                ? (game.settings().reducedMotion()?1:.35f+.65f*VisualMotion.ease(pressAge/UiTheme.PRESS_SECONDS)):0;
        }
        private List<HudLayout.Area> focusAreas(){
            List<HudLayout.Area> candidates=new ArrayList<>();
            float width=viewport.getWorldWidth();
            switch(page){
                case HOME -> {
                    candidates.add(MenuLayout.CONTINUE);
                    if (game.lab()) candidates.add(MenuLayout.FRONT_PICK);
                    candidates.addAll(List.of(MenuLayout.HOME_CAMPAIGN,MenuLayout.HOME_EXPEDITIONS,MenuLayout.MASTERY,MenuLayout.SETTINGS));
                }
                case CAMPAIGN_HUB -> {
                    for(CampaignRegion r:CampaignRegion.values())candidates.add(MenuLayout.region(r));
                    candidates.addAll(List.of(MenuLayout.EXPEDITIONS,MenuLayout.SKIRMISH,MenuLayout.WORLD_RUNS,MenuLayout.WORLD_COLONY,MenuLayout.BACK));
                }
                case EXPEDITION_HUB -> candidates.addAll(List.of(MenuLayout.EVOLUTION,MenuLayout.ROUTE,MenuLayout.CHALLENGES,MenuLayout.BACK));
                case PRACTICE -> {
                    for(Difficulty d:DIFFICULTIES)candidates.add(MenuLayout.difficulty(d,1100));
                    candidates.addAll(List.of(MenuLayout.PRACTICE_TRAILS,MenuLayout.PRACTICE_CLASSIC,MenuLayout.TRAINING));
                    for(int i=0;i<4;i++)candidates.add(MenuLayout.front(i));
                    candidates.add(MenuLayout.BACK);
                }
                case ACTIVE_RUNS -> {
                    for(int i=0;i<4&&activePage*4+i<activeRuns.size();i++)candidates.add(MenuLayout.activeRow(i));
                    if(activePage>0)candidates.add(MenuLayout.EXP_PREV);
                    if((activePage+1)*4<activeRuns.size())candidates.add(MenuLayout.EXP_NEXT);
                    candidates.add(MenuLayout.BACK);
                }
                case LEVELS -> {
                    candidates.add(MenuLayout.rematchToggle(width));
                    for(Difficulty d:DIFFICULTIES)candidates.add(MenuLayout.difficulty(d,width));
                    for(CampaignLevel l:CampaignLevel.values())if(MenuLayout.pageOf(l)==levelPage&&(rematches?campaign.progress().cleared(l):campaign.progress().unlocked(l)))
                        candidates.add(MenuLayout.card(l,width));
                    candidates.add(MenuLayout.back(width));
                    if(levelPage>0)candidates.add(MenuLayout.previous(width));
                    if(levelPage<MenuLayout.pageCount()-1)candidates.add(MenuLayout.next(width));
                    if(CampaignRegion.values()[levelPage].sectorsAvailable(campaign.progress()))candidates.add(MenuLayout.REGION_SECTORS);
                }
                case SETTINGS -> {candidates.add(MenuLayout.MUSIC);candidates.add(MenuLayout.EFFECTS);
                    candidates.add(MenuLayout.MOTION);candidates.add(MenuLayout.LANGUAGE);candidates.add(MenuLayout.QUALITY);
                    candidates.add(MenuLayout.TOOLS);candidates.add(MenuLayout.BACK);}
                case TOOLS -> {candidates.add(MenuLayout.COPY_PROGRESS);candidates.add(MenuLayout.IMPORT_PROGRESS);
                    if(game.lab())candidates.add(MenuLayout.DIAGNOSTICS);candidates.add(MenuLayout.BACK);}
                case EXPEDITIONS -> {
                    for(Difficulty d:DIFFICULTIES)candidates.add(MenuLayout.difficulty(d,1100));
                    candidates.add(MenuLayout.BACK);
                    if(sector>1)candidates.add(MenuLayout.EXP_PREV);
                    if(sector<campaign.progress().expeditions().frontier())candidates.add(MenuLayout.EXP_NEXT);
                    candidates.add(MenuLayout.EXP_PLAY);
                }
                case EVOLUTION -> candidates.addAll(evolutionAreas());
                case ROUTE -> candidates.addAll(routeAreas());
                case MASTERY -> candidates.addAll(masteryAreas());
                case STARTER -> candidates.addAll(starterAreas());
                case CHALLENGES -> candidates.addAll(challengeAreas());
            }
            return candidates;
        }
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
            unproject(x,y);
            if(guard.blocks(point.x,point.y,System.nanoTime())){cancelled=true;active=-1;return true;}
            origin.set(point);active=pointer;focus=null;pressAge=0;return true;
        }
        @Override public boolean touchDragged(int x,int y,int pointer) {
            if(pointer==active){unproject(x,y);if(origin.dst(point)>22)cancelled=true;}
            return touches.contains(pointer);
        }
        @Override public boolean touchUp(int x,int y,int pointer,int button){
            if(button!=Input.Buttons.LEFT||!touches.remove(pointer))return false;
            if(pointer==active&&!cancelled&&inside(x,y)){
                unproject(x,y);
                MenuLayout.Choice a=pick(origin.x,origin.y);
                MenuLayout.Choice b=pick(point.x,point.y);
                if(origin.dst(point)<=22&&a.equals(b)){
                    switch(b.action()){
                        case SETTINGS, EV_SKIP, RT_SKIP, RT_REWARD_0, RT_REWARD_1, RT_REWARD_2 ->
                            guard.arm(point.x,point.y,System.nanoTime());
                        default -> {}
                    }
                    choose(b);
                }
            }
            if(touches.size==0)reset();return true;
        }
        @Override public boolean touchCancelled(int x,int y,int pointer,int button){
            touches.remove(pointer);active=-1;cancelled=touches.size!=0;return true;
        }
        @Override public boolean keyTyped(char character){
            if(!desktopDateEdit)return false;
            if((character>='0'&&character<='9'||character=='-')&&dateValue.length()<10)dateValue+=character;
            return true;
        }
        @Override public boolean keyDown(int keycode){
            if(desktopDateEdit){
                if(keycode==Input.Keys.BACKSPACE&&dateValue.length()>0)dateValue=dateValue.substring(0,dateValue.length()-1);
                else if(keycode==Input.Keys.ESCAPE||keycode==Input.Keys.BACK){desktopDateEdit=false;dateValue="";}
                else if(keycode==Input.Keys.ENTER){desktopDateEdit=false;acceptDate(dateValue,selectedChallenge.kind()==ChallengeSpec.Kind.WEEKLY);}
                return true;
            }
            if(keycode==Input.Keys.TAB){
                List<HudLayout.Area> areas=focusAreas();
                if(areas.isEmpty())return true;
                boolean previous=Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)||Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);
                int index=areas.indexOf(focus);
                focus=areas.get(index<0?(previous?areas.size()-1:0):Math.floorMod(index+(previous?-1:1),areas.size()));
                return true;
            }
            if((keycode==Input.Keys.ENTER||keycode==Input.Keys.SPACE)&&focus!=null){
                MenuLayout.Choice choice=pick(focus.centerX(),focus.centerY());
                focus=null;choose(choice);return true;
            }
            if(keycode==Input.Keys.BACK||keycode==Input.Keys.ESCAPE){
                focus=null;
                if(page!=MenuLayout.Page.HOME)backPage();else Gdx.app.exit();
                return true;
            }
            if(keycode==Input.Keys.ENTER&&page==MenuLayout.Page.HOME){recommended();return true;}
            return false;
        }
    }
}
