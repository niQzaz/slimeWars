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
    private boolean chapter,world,training,group,rematch,transfer,journey;
    private int journeyPhase,mission,sectorIndex=1,runIndex,routeIndex;
    private boolean branchCaptured;
    private String saved;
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
        smoke.journey=args.length>3&&args[3].equals("journey");
        smoke.transfer=args.length>3&&args[3].equals("transfer");
        smoke.chapter=args.length>3&&args[3].equals("chapter");
        smoke.rematch=args.length>3&&args[3].equals("rematch");
        smoke.world=args.length>3&&args[3].equals("world");
        smoke.training=args.length>3&&args[3].equals("training");
        smoke.group=args.length>3&&args[3].equals("group");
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
        if(group||rematch){
            CampaignProgress progress=new CampaignProgress().recordVictory(CampaignLevel.FIRST_CONTACT,200).recordVictory(CampaignLevel.CROSSROADS,400);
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
    private io.github.niqzaz.slimewars.match.BattleSession battle(){
        try{
            var f=GameScreen.class.getDeclaredField("session");f.setAccessible(true);
            return (io.github.niqzaz.slimewars.match.BattleSession)f.get(game.getScreen());
        }catch(ReflectiveOperationException failure){throw new AssertionError(failure);}
    }
    private TutorialGuide.Hint lesson(){
        try{
            var f=GameScreen.class.getDeclaredField("tutorial");f.setAccessible(true);
            return ((TutorialGuide)f.get(game.getScreen())).hint(battle());
        }catch(ReflectiveOperationException failure){throw new AssertionError(failure);}
    }
    private void waitFor(java.util.function.BooleanSupplier done){
        for(int i=0;i<450&&!done.getAsBoolean();i++)frames(1);
        if(!done.getAsBoolean())throw new AssertionError("Lesson timeout: "+lesson());
    }
    private void tapPoint(double px,double py){
        input().touchDown(x(px),y(py),0,0);input().touchUp(x(px),y(py),0,0);
    }
    private void pickShare(io.github.niqzaz.slimewars.match.DispatchShare share,boolean screenshot){
        float w=width*700f/height;
        var main=HudLayout.shareToggle(w);
        tapPoint(main.x(),main.y());frames(8);
        if(screenshot)shot("training-share");
        var c=HudLayout.shareOption(w,share.ordinal(),1);
        tapPoint(c.x(),c.y());
        tapPoint(main.x(),main.y());frames(5);
        if(battle().getShare()!=share)throw new AssertionError("Share touch not applied");
    }
    private void drag(double ax,double ay,double bx,double by){
        input().touchDown(x(ax),y(ay),0,0);input().touchDragged(x(bx),y(by),0);input().touchUp(x(bx),y(by),0,0);
    }
    private void trainingFrame(){
        switch(step++){
            case 0 -> {frames(8);shot("training-home");tap(MenuLayout.CONTINUE);}
            case 1 -> {
                checkBattle();
                if(!lesson().title().startsWith("1/4"))throw new AssertionError("Fresh start bypassed training");
                shot("training-capture");drag(270,375,535,375);
                waitFor(()->battle().getWorld().hasTrail(io.github.niqzaz.slimewars.model.Faction.PLAYER,1,2));
                if(lesson().cue()!=TutorialGuide.Cue.SHARE_QUARTER)throw new AssertionError("Missing size lesson");
                pickShare(io.github.niqzaz.slimewars.match.DispatchShare.QUARTER,true);
                shot("training-trail");drag(270,375,535,375);frames(2);
                if(!lesson().title().startsWith("3/4"))throw new AssertionError("Boost was not recorded");
                int source=lesson().sourceId();
                var p=battle().getWorld().getBase(source).getPosition();
                tapPoint(p.x(),p.y());tapPoint(p.x(),p.y());frames(2);
                if(!battle().getWorld().getBase(source).isConstructing())throw new AssertionError("Upgrade touch not applied");
                shot("training-upgrade");
                input().keyDown(Input.Keys.BACK);frames(4);shot("training-pause");
                tap(HudLayout.TUTORIAL_HINTS);
                if(((BattleInputController)input()).tutorialShown())throw new AssertionError("Hints still visible");
                tap(HudLayout.RESUME);
                waitFor(()->battle().getWorld().getBase(source).getLevel().getNumber()>1);
                input().keyDown(Input.Keys.BACK);tap(HudLayout.TUTORIAL_HINTS);tap(HudLayout.RESUME);frames(3);
                if(!lesson().title().startsWith("4/4"))throw new AssertionError("Lesson did not track hidden progression");
                pickShare(io.github.niqzaz.slimewars.match.DispatchShare.ALL,false);
                waitFor(()->lesson().cue()==TutorialGuide.Cue.ROUTE);
                var b=battle().getWorld().getBase(lesson().sourceId()).getPosition();
                drag(b.x(),b.y(),835,375);
                waitFor(()->battle().getState()==io.github.niqzaz.slimewars.match.MatchState.VICTORY);
                shot("training-victory");tap(HudLayout.RESUME);
            }
            case 2 -> {
                checkBattle();shot("training-next");
                if(!battle().getWorld().getBase(1).getPosition().equals(new io.github.niqzaz.slimewars.model.Position(155,370)))
                    throw new AssertionError("Next mission did not launch");
                var progress=ProgressCodec.decode(diskCampaign()).progress();
                if(!progress.cleared(CampaignLevel.FIRST_CONTACT))throw new AssertionError("Training victory not stored");
                Gdx.app.exit();
            }
        }
    }
    private void groupFrame(){
        switch(step++){
            case 0 -> {frames(5);tap(MenuLayout.CONTINUE);}
            case 1 -> {
                checkBattle();var hint=lesson();
                if(hint.cue()!=TutorialGuide.Cue.GROUP)throw new AssertionError("Expected group lesson");
                shot("training-group");
                var w=battle().getWorld();
                var a=w.getBase(hint.sourceId()).getPosition();var b=w.getBase(hint.viaId()).getPosition();
                var c=w.getBase(hint.targetId()).getPosition();
                input().touchDown(x(a.x()),y(a.y()),0,0);
                input().touchDragged(x(b.x()),y(b.y()),0);
                input().touchDragged(x(c.x()),y(c.y()),0);
                input().touchUp(x(c.x()),y(c.y()),0,0);frames(4);
                if(!lesson().title().equals("Group order successful"))throw new AssertionError("Group lesson not completed");
                shot("training-group-done");
                game.openPracticeMenu();
            }
            case 2 -> {frames(5);tap(MenuLayout.TRAINING);}
            case 3 -> {checkBattle();if(!lesson().title().startsWith("1/4"))throw new AssertionError("Replay not reset");Gdx.app.exit();}
        }
    }
    private void rematchFrame(){
        float w=width*700f/height;
        switch(step++){
            case 0 -> {frames(5);tap(MenuLayout.HOME_CAMPAIGN);frames(6);tap(MenuLayout.region(CampaignRegion.VERDANT));}
            case 1 -> {
                frames(6);tap(MenuLayout.card(CampaignLevel.FIRST_CONTACT,w));
            }
            case 2 -> {
                checkBattle();tapPoint(270,375);tapPoint(835,375);frames(200);
                if(!((BattleInputController)input()).offersRematch())throw new AssertionError("No victory shortcut");
                saved=diskCampaign();
                shot("replay-offer");tap(HudLayout.REMATCH);
            }
            case 3 -> {
                checkBattle();
                if(battle().rematch()==null||battle().rematch().moving())throw new AssertionError("Expected hold");
                for(int i=0;i<32&&battle().getState()==io.github.niqzaz.slimewars.match.MatchState.RUNNING;i++){
                    if(battle().getWorld().getBase(1).getGarrison()>=5)drag(270,375,535,375);
                    frames(30);
                    if(i==6)shot("replay-hold");
                }
                if(battle().getState()!=io.github.niqzaz.slimewars.match.MatchState.VICTORY)throw new AssertionError("Hold replay");
                if(!saved.equals(diskCampaign()))throw new AssertionError("Campaign modified");
                var records=new RematchRecords(java.nio.file.Paths.get(System.getProperty("user.home"),".slimewars","profile-v2"));records.read();
                if(records.best(CampaignLevel.FIRST_CONTACT,Difficulty.NORMAL)!=battle().getTick()||
                    records.best(CampaignLevel.FIRST_CONTACT,Difficulty.HARD)!=0)throw new AssertionError("Rematch record");
                shot("replay-win");tap(HudLayout.RESTART);
            }
            case 4 -> {
                frames(6);shot("replay-menu");tap(MenuLayout.card(CampaignLevel.SPLIT_STREAM,w));
            }
            case 5 -> {
                if(!(game.getScreen() instanceof MenuScreen))throw new AssertionError("Locked replay opened");
                tap(MenuLayout.rematchToggle(w));frames(3);tap(MenuLayout.rematchToggle(w));frames(3);
                tap(MenuLayout.card(CampaignLevel.CROSSROADS,w));
            }
            case 6 -> {
                checkBattle();var rule=battle().rematch();
                if(rule==null||!rule.moving())throw new AssertionError("Expected rotation");
                drag(155,370,370,470);frames(140);shot("replay-moving");
                game.pause();game.resume();int left=rule.untilSwitch();frames(5);
                if(rule.untilSwitch()!=left)throw new AssertionError("Paused clock");
                tap(HudLayout.RESUME);frames(left-50);shot("replay-countdown");frames(53);
                if(rule.active()!=4)throw new AssertionError("No point switch");
                shot("replay-switch");
                input().keyDown(Input.Keys.BACK);
                var pausedBattle=battle();
                tap(HudLayout.RESTART);tap(HudLayout.RESTART);
                if(battle()!=pausedBattle||!battle().isPaused())throw new AssertionError("Double tap reset battle");
                tap(HudLayout.RESTART);tap(HudLayout.RESUME);
                if(battle().rematch().active()!=2||battle().getTick()!=0)throw new AssertionError("Stale restart");
                // Restart deliberately discards the first frame delta. Align orders to simulation ticks.
                frames(1);
                for(int i=0;i<24;i++){
                    if(RematchAdvice.target(battle())!=null)throw new AssertionError("Premature advice");
                    if(battle().getWorld().getBase(1).getGarrison()>=5)drag(155,370,945,370);
                    frames(30);
                }
                if(battle().getTick()!=720 || RematchAdvice.target(battle())==null)
                    throw new AssertionError("Missing advice at tick "+battle().getTick());
                shot("replay-recovery");
                frames(145);
                if(RematchAdvice.target(battle())!=null)throw new AssertionError("Countdown obscured");
                Gdx.app.exit();
            }
        }
    }
    private String diskCampaign(){
        return new RematchRecords(java.nio.file.Paths.get(System.getProperty("user.home"),".slimewars","profile-v2")).read();
    }
    private void transferFrame(){
        frames(3);
        tap(MenuLayout.SETTINGS);frames(3);tap(MenuLayout.TOOLS);frames(3);
        var clipboard=Gdx.app.getClipboard();
        clipboard.setContents(ProgressTransfer.encode(new CampaignProgress().recordVictory(CampaignLevel.FIRST_CONTACT,321)));
        tap(MenuLayout.IMPORT_PROGRESS);frames(3);
        if(!ProgressCodec.decode(diskCampaign()).progress().cleared(CampaignLevel.FIRST_CONTACT))throw new AssertionError("Legacy import");
        shot("transfer-import");
        tap(MenuLayout.COPY_PROGRESS);frames(3);
        String code=clipboard.getContents();
        if(!code.startsWith(ProfileTransfer.PREFIX)||ProfileTransfer.decode(code).campaign().status()!=ProgressCodec.Status.READY)
            throw new AssertionError("Copy failed");
        shot("transfer-copy");
        Gdx.app.exit();
    }
    // Inject ownership changes only in this isolated desktop harness. The actual
    // battle evaluator, result screen, persistence and touch navigation are exercised.
    private void conclude(io.github.niqzaz.slimewars.model.Faction winner){
        checkBattle();frames(3);
        if(battle().getState()!=io.github.niqzaz.slimewars.match.MatchState.RUNNING)throw new AssertionError("Expected active battle");
        for(var base:battle().getWorld().getBases())if(base.getOwner()!=winner)base.capture(winner,100);
        for(var army:java.util.List.copyOf(battle().getWorld().getArmies()))battle().getWorld().removeArmy(army.getId());
        frames(3);
        var want=winner==io.github.niqzaz.slimewars.model.Faction.PLAYER?
            io.github.niqzaz.slimewars.match.MatchState.VICTORY:io.github.niqzaz.slimewars.match.MatchState.DEFEAT;
        if(battle().getState()!=want||battle().getTick()<=0)throw new AssertionError("Synthetic outcome not processed");
    }
    private void page(MenuLayout.Page expected){
        if(!(game.getScreen() instanceof MenuScreen))throw new AssertionError("Expected menu "+expected);
        try{
            var f=MenuScreen.class.getDeclaredField("page");f.setAccessible(true);
            if(f.get(game.getScreen())!=expected)throw new AssertionError("Expected "+expected+", got "+f.get(game.getScreen()));
        }catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    private CampaignProgress diskProgress(){return ProgressCodec.decode(diskCampaign()).progress();}
    private void journeyFrame(){
        var player=io.github.niqzaz.slimewars.model.Faction.PLAYER;
        var enemy=io.github.niqzaz.slimewars.model.Faction.ENEMY;
        switch(journeyPhase){
            case 0 -> {frames(3);page(MenuLayout.Page.HOME);tap(MenuLayout.CONTINUE);journeyPhase++;}
            case 1 -> {
                conclude(enemy);if(diskProgress().completedCount()!=0)throw new AssertionError("Loss unlocked a mission");
                shot("journey-loss");tap(HudLayout.RESUME);journeyPhase++;
            }
            case 2 -> {
                conclude(player);
                if(diskProgress().completedCount()!=++mission)throw new AssertionError("Campaign progress "+mission);
                if(mission==1)shot("journey-next");
                if(mission==CampaignLevel.values().length){shot("journey-campaign-complete");journeyPhase++;}
                tap(HudLayout.RESUME);
            }
            case 3 -> {frames(3);page(MenuLayout.Page.CAMPAIGN_HUB);tap(MenuLayout.EXPEDITIONS);journeyPhase++;}
            case 4 -> {frames(3);page(MenuLayout.Page.EXPEDITIONS);shot("journey-sector");tap(MenuLayout.EXP_PLAY);journeyPhase++;}
            case 5 -> {
                checkBattle();
                if(battle().expedition().number()!=sectorIndex)throw new AssertionError("Wrong next sector");
                conclude(player);
                if(diskProgress().expeditions().cleared()!=sectorIndex)throw new AssertionError("Sector progress "+sectorIndex);
                if(sectorIndex++==io.github.niqzaz.slimewars.match.Expedition.COUNT){shot("journey-sectors-complete");journeyPhase++;}
                tap(HudLayout.RESUME);
            }
            case 6 -> {frames(3);page(MenuLayout.Page.MASTERY);shot("journey-colony");tap(MenuLayout.BACK);journeyPhase++;}
            case 7 -> {frames(3);page(MenuLayout.Page.HOME);tap(MenuLayout.CONTINUE);journeyPhase++;}
            case 8 -> {frames(3);page(MenuLayout.Page.EVOLUTION);tap(MenuLayout.EV_PRIMARY);frames(3);tap(MenuLayout.EV_PRIMARY);journeyPhase++;}
            case 9 -> {
                conclude(player);runIndex++;tap(HudLayout.RESUME);journeyPhase++;
            }
            case 10 -> {
                frames(3);page(MenuLayout.Page.EVOLUTION);
                if(runIndex==3){
                    if(!game.evolution().run().finished()||game.evolution().run().wins()!=3)throw new AssertionError("Run not completed");
                    shot("journey-run-complete");tap(MenuLayout.BACK);journeyPhase++;
                }else{
                    if(game.evolution().run().phase()!=io.github.niqzaz.slimewars.evolution.EvolutionRun.Phase.REWARD)throw new AssertionError("Reward not available");
                    if(runIndex==1)shot("journey-reward");
                    tap(MenuLayout.EV_SKIP);tap(MenuLayout.EV_PRIMARY);
                    page(MenuLayout.Page.EVOLUTION);
                    java.util.concurrent.locks.LockSupport.parkNanos(400_000_000L);
                    tap(MenuLayout.EV_PRIMARY);journeyPhase=9;
                }
            }
            case 11 -> {frames(3);page(MenuLayout.Page.EXPEDITION_HUB);tap(MenuLayout.ROUTE);journeyPhase++;}
            case 12 -> {frames(3);page(MenuLayout.Page.ROUTE);tap(MenuLayout.EV_PRIMARY);frames(3);tap(MenuLayout.BACK);tap(MenuLayout.BACK);journeyPhase++;}
            case 13 -> {frames(3);page(MenuLayout.Page.HOME);tap(MenuLayout.CONTINUE);journeyPhase++;}
            case 14 -> {
                frames(3);page(MenuLayout.Page.ROUTE);
                var run=game.route().run();
                switch(run.phase()){
                    case READY,BATTLE -> {tap(MenuLayout.EV_PRIMARY);journeyPhase=15;}
                    case REWARD -> tap(MenuLayout.EV_SKIP);
                    case ROUTE -> {
                        if(!branchCaptured){shot("journey-route-branch");branchCaptured=true;}
                        tap(MenuLayout.routeCard(0,2));
                    }
                    case EVENT -> tap(MenuLayout.routeCard(0,run.mutations().isEmpty()?2:3));
                    case COMPLETE -> {
                        if(routeIndex!=5||!branchCaptured)throw new AssertionError("Long run not completed");
                        shot("journey-route-complete");tap(MenuLayout.BACK);journeyPhase=16;
                    }
                    default -> throw new AssertionError("Unexpected long run phase "+run.phase());
                }
            }
            case 15 -> {conclude(player);routeIndex++;tap(HudLayout.RESUME);journeyPhase=14;}
            case 16 -> {frames(3);page(MenuLayout.Page.EXPEDITION_HUB);tap(MenuLayout.BACK);journeyPhase++;}
            case 17 -> {frames(3);page(MenuLayout.Page.HOME);tap(MenuLayout.HOME_CAMPAIGN);journeyPhase++;}
            case 18 -> {frames(3);page(MenuLayout.Page.CAMPAIGN_HUB);tap(MenuLayout.SKIRMISH);journeyPhase++;}
            case 19 -> {frames(3);page(MenuLayout.Page.PRACTICE);tap(MenuLayout.PRACTICE_TRAILS);journeyPhase++;}
            case 20 -> {conclude(enemy);tap(HudLayout.RESTART);journeyPhase++;}
            case 21 -> {frames(3);page(MenuLayout.Page.PRACTICE);tap(MenuLayout.BACK);journeyPhase++;}
            case 22 -> {frames(3);page(MenuLayout.Page.CAMPAIGN_HUB);tap(MenuLayout.WORLD_COLONY);journeyPhase++;}
            case 23 -> {
                frames(3);page(MenuLayout.Page.MASTERY);
                if(diskProgress().completedCount()!=16||diskProgress().expeditions().cleared()!=24)throw new AssertionError("Run modified the campaign");
                Gdx.app.exit();
            }
        }
    }
    @Override public void render() {
        if(journey){journeyFrame();return;}
        if(transfer){transferFrame();return;}
        if(rematch){rematchFrame();return;}
        if(training){trainingFrame();return;}
        if(group){groupFrame();return;}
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
                tap(MenuLayout.FRONT_PICK);
                frames(8);tap(MenuLayout.front(io.github.niqzaz.slimewars.match.FrontMap.NURSERY_PASS.ordinal()));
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
                if (!diskCampaign().equals("v2"))
                    throw new AssertionError("Practice wrote campaign progress");
                Gdx.app.exit();
            }
        }
    }
    @Override public void dispose(){game.dispose();}
}
