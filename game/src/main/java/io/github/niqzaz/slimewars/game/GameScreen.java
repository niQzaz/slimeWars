package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.match.FrontMap;
import io.github.niqzaz.slimewars.match.LevelFactory;
import io.github.niqzaz.slimewars.match.Expedition;
import io.github.niqzaz.slimewars.match.MatchState;
import io.github.niqzaz.slimewars.campaign.*;
import io.github.niqzaz.slimewars.evolution.RunBattle;
import io.github.niqzaz.slimewars.evolution.RouteRun;
import io.github.niqzaz.slimewars.challenge.ChallengeSpec;

/** A single match screen, with safe-area fit, explicit pause and a fresh opponent on restart. */
public final class GameScreen extends ScreenAdapter {
    private final ExtendViewport viewport = new ExtendViewport(LevelFactory.WORLD_WIDTH,
        LevelFactory.WORLD_HEIGHT, 0, LevelFactory.WORLD_HEIGHT, new OrthographicCamera());
    private final WorldRenderer renderer;
    private final BattleFx fx=new BattleFx();
    private final SlimeWarsGame game;
    private final CampaignController campaign;
    private final Difficulty difficulty;
    private final Expedition expedition;
    private final RunBattle evolution;
    private final ChallengeSpec challenge;
    private final CampaignLevel level; // null = specialized skirmish
    private final boolean rematch;
    private final com.badlogic.gdx.Preferences journal=ReplayJournal.open();
    private String recordWarning="";
    GameScreen(SlimeWarsGame game,CampaignController campaign,CampaignLevel level,boolean rematch){
        this(game,campaign,level,null,null,null,true,null,rematch);
    }
    private boolean livingTrails = true;
    private BattleSession session;
    private final FrontMap front;
    private TutorialGuide tutorial;
    private boolean tutorialVisible=true;
    private final BattleInputController input;
    private boolean resultRecorded;
    private long feedbackUntilTick;
    private String feedback = "Drag from a mint base to a target.";
    private boolean discardNextDelta = true;
    private boolean wasPaused;
    private float overlayAge;
    private int safeLeft, safeRight, safeTop, safeBottom;

    GameScreen(SlimeWarsGame game, CampaignController campaign, CampaignLevel level) {
        this(game,campaign,level,null);
    }
    GameScreen(SlimeWarsGame game, CampaignController campaign, CampaignLevel level, Expedition expedition) {
        this(game,campaign,level,expedition,null);
    }
    GameScreen(SlimeWarsGame game, CampaignController campaign, CampaignLevel level, Expedition expedition,RunBattle evolution) {
        this(game,campaign,level,expedition,evolution,null);
    }
    GameScreen(SlimeWarsGame game,CampaignController campaign,CampaignLevel level,Expedition expedition,RunBattle evolution,ChallengeSpec challenge) {
        this(game,campaign,level,expedition,evolution,challenge,true);
    }
    GameScreen(SlimeWarsGame game,CampaignController campaign,CampaignLevel level,Expedition expedition,RunBattle evolution,ChallengeSpec challenge,boolean livingTrails) {
        this(game,campaign,level,expedition,evolution,challenge,livingTrails,null);
    }
    GameScreen(SlimeWarsGame game, CampaignController campaign, CampaignLevel level,
               Expedition expedition, RunBattle evolution, ChallengeSpec challenge, boolean livingTrails,
               FrontMap front) {
        this(game,campaign,level,expedition,evolution,challenge,livingTrails,front,false);
    }
    private GameScreen(SlimeWarsGame game,CampaignController campaign,CampaignLevel level,Expedition expedition,
                       RunBattle evolution,ChallengeSpec challenge,boolean livingTrails,FrontMap front,boolean rematch){
        this.rematch=rematch;
        this.front=front;
        this.game=game;
        this.livingTrails=livingTrails;
        this.challenge=challenge;
        this.evolution=evolution;
        this.expedition=expedition;
        this.campaign=campaign;
        this.level=level;
        this.difficulty=evolution==null?game.settings().difficulty():evolution.difficulty();
        renderer=new WorldRenderer(game.art(),game.settings().language(),difficulty,challenge);
        session=newMatch();
        fx.reset(session.getWorld());
        tutorial=!rematch&&TutorialGuide.supports(level)?new TutorialGuide(level):null;
        input=new BattleInputController(viewport,session,this::restart,
            level==null&&expedition==null?this::restartWithOtherRules:null,this::exit,this::resultPrimary,this::hasNext,this::onAction);
        if(level!=null&&!rematch)input.setRematch(()->game.openRematch(level),()->campaign.progress().cleared(level));
        if(tutorial!=null)input.setTutorialToggle(()->tutorialVisible=!tutorialVisible,()->tutorialVisible);
    }

    private boolean finishRun(){return challenge==null?game.finishRun(evolution,session):game.finishChallenge(challenge,evolution,session);}
    private boolean hasNext() {
        if(rematch)return false;
        if(evolution!=null)return false;
        if(session.getState()!=MatchState.VICTORY)return false;
        if(expedition!=null)return expedition.number()==Expedition.COUNT
            ? campaign.progress().expeditions().cleared()==Expedition.COUNT
            : campaign.progress().expeditions().unlocked(expedition.number()+1);
        return level!=null && (level.next()==null?campaign.progress().cleared(level):campaign.progress().unlocked(level.next()));
    }
    private void exit() {
        if(rematch){game.openRematches(level);return;}
        if(evolution!=null){
            if(session.getState()!=MatchState.RUNNING&&!finishRun())return;
            if(challenge!=null)game.openChallenge(challenge);else if(evolution instanceof RouteRun)game.openRoute();else game.openEvolution();return;
        }
        if(expedition!=null)game.openExpeditions(expedition.number());else if(level==null)game.openPracticeMenu();else game.openMissions(level); }
    private void resultPrimary() {
        if(evolution!=null){exit();return;}
        if(!hasNext()){restart();return;}
        if(expedition!=null){
            if(expedition.number()==Expedition.COUNT)game.openColony();
            else game.openExpedition(new Expedition(expedition.number()+1));
        }else if(level.next()==null)game.openWorld();
        else game.openBattle(level.next());
    }

    @Override
    public void show() {
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
        Gdx.input.setInputProcessor(input);
    }

    @Override
    public void render(float delta) {
        // Insets can settle after immersive bars appear/disappear without a resize callback.
        if (insetsChanged()) resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        var rule=session.rematch();
        int previousTarget=rule==null?0:rule.active();
        boolean hadSelection = session.getSelectedBase() != null;
        if (!discardNextDelta && !(wasPaused && !session.isPaused())) {
            // A long OS interruption must not simulate seconds of unseen battle in one render.
            session.update(Math.min(delta, 0.25f));
        }
        discardNextDelta = false;
        wasPaused = session.isPaused();
        if (hadSelection && session.getSelectedBase() == null) {
            feedback = "Source lost. Select another mint base.";
        }
        if(feedbackUntilTick>0&&session.getTick()>=feedbackUntilTick){
            feedback="Drag from a mint base to a target.";feedbackUntilTick=0;
        }
        double clock=session.getTick()*.05+session.getRenderOffsetSeconds();
        SoundCue cue=fx.observe(session.getWorld(),clock);
        if(rule!=null && previousTarget!=rule.active() &&
            (cue==null || cue.priority<SoundCue.ROTATE.priority))cue=SoundCue.ROTATE;
        if (!resultRecorded && session.getState()!=MatchState.RUNNING) {
            cue=session.getState()==MatchState.VICTORY?SoundCue.VICTORY:SoundCue.DEFEAT;
            // A finger still down in battle must not activate a result button.
            input.resetGesture();
            resultRecorded=true;
            if(evolution!=null)finishRun();
            else if(rematch){
                if(session.getState()==MatchState.VICTORY)
                    recordWarning=game.rematches.win(level,difficulty,session.getTick());
            }else if(level!=null){
                campaign.recordResult(level,difficulty,session);
                renderer.replayResult=ReplayJournal.record(journal,level,session);
            }
            else if(expedition!=null){campaign.recordExpedition(difficulty,session);game.observeExpedition(session);}
        }
        game.audio().play(cue);
        if(session.isPaused()||session.getState()!=MatchState.RUNNING)overlayAge=Math.min(2,overlayAge+Math.max(0,Math.min(delta,.1f)));
        else overlayAge=0;
        ScreenUtils.clear(0.035f, 0.055f, 0.082f, 1f);
        viewport.apply();
        input.advanceMenu(game.settings().reducedMotion()?1f:Math.min(delta,.1f));
        TutorialGuide.Hint lesson=tutorial==null?null:tutorial.hint(session);
        renderer.render(viewport, session, feedback, input.getGesture(), input.getShareMenu(),
            level, tutorial!=null?(tutorialVisible?lesson:null):!rematch&&level!=null&&level.hasSpecializations()?AdvancedMissionGuide.hint(level,session.getWorld()):null, hasNext(), rematch?recordWarning:evolution==null?campaign.warning():challenge!=null?game.challenges().warning():game.runWarning(evolution),fx,game.settings().reducedMotion(),game.settings().quality(),overlayAge,game.frameSummary(),input);
    }

    private boolean insetsChanged() {
        return safeLeft != Gdx.graphics.getSafeInsetLeft() || safeRight != Gdx.graphics.getSafeInsetRight()
            || safeTop != Gdx.graphics.getSafeInsetTop() || safeBottom != Gdx.graphics.getSafeInsetBottom();
    }

    @Override
    public void resize(int width, int height) {
        safeLeft = Gdx.graphics.getSafeInsetLeft();
        safeRight = Gdx.graphics.getSafeInsetRight();
        safeTop = Gdx.graphics.getSafeInsetTop();
        safeBottom = Gdx.graphics.getSafeInsetBottom();
        viewport.update(Math.max(1, width - safeLeft - safeRight),
            Math.max(1, height - safeTop - safeBottom), true);
        viewport.setScreenPosition(viewport.getScreenX() + safeLeft, viewport.getScreenY() + safeBottom);
        // Keep the original map centered; wide phones gain usable space beside it, not stretched bases.
        viewport.getCamera().position.set(LevelFactory.WORLD_WIDTH / 2f, LevelFactory.WORLD_HEIGHT / 2f, 0);
        viewport.apply();
        renderer.resize(viewport,width,height);
        input.resetGesture();
    }

    @Override
    public void pause() {
        session.pause();
        input.onBackground();
        discardNextDelta = true;
    }

    @Override
    public void resume() {
        // Remain visibly paused until the player taps Resume; never catch up background time.
        discardNextDelta = true;
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == input) {
            Gdx.input.setInputProcessor(null);
            Gdx.input.setCatchKey(Input.Keys.BACK, false);
        }
        input.resetGesture();
    }

    @Override
    public void dispose() {
        hide();
        renderer.dispose();
    }

    private BattleSession newMatch() {
        renderer.replayResult=0;
        renderer.firstReplay=level!=null && !rematch && ReplayJournal.stage(journal,level)==0;
        if(rematch)return io.github.niqzaz.slimewars.match.Rematch.start(level,difficulty);
        if(front!=null)return front.start(difficulty,livingTrails);
        if(evolution!=null)return evolution.newSession();
        if(expedition!=null)return expedition.newSession(difficulty);
        if(level==null)return LevelFactory.newSkirmish(livingTrails,difficulty);
        var battle=level.newSession(difficulty);
        if(campaign.progress().cleared(level)){
            var goal=io.github.niqzaz.slimewars.match.ReplayGoal.forStage(level,ReplayJournal.stage(journal,level));
            if(goal!=null)battle.startReplayGoal(goal);
        }
        return battle;
    }

    private void restartWithOtherRules() {
        livingTrails = !livingTrails;
        restart();
    }

    private void restart() {
        if(evolution!=null&&session.getState()!=MatchState.RUNNING){exit();return;}
        game.resetFrameProbe();
        session = newMatch();
        fx.reset(session.getWorld());
        tutorial=!rematch&&TutorialGuide.supports(level)?new TutorialGuide(level):null;
        resultRecorded=false;recordWarning="";
        overlayAge=0;
        input.setSession(session);
        feedback = "Drag from a mint base to a target.";
        feedbackUntilTick=0;
        discardNextDelta = true;
    }

    private void onAction(BattleSession.Action action) {
        if(tutorial!=null)tutorial.onAction(action,session);
        game.audio().play(switch(action){
            case SELECTED->SoundCue.SELECT;
            case SENT,GROUP_SENT->SoundCue.DISPATCH;
            case SENT_BOOSTED,GROUP_SENT_BOOSTED->SoundCue.BOOST;
            default->null;
        });
        feedbackUntilTick=switch(action){
            case BLOCKED,UPGRADE_STARTED,UPGRADE_IN_PROGRESS,UPGRADE_TOO_EXPENSIVE,MAX_LEVEL,GROUP_SENT,GROUP_SENT_BOOSTED->session.getTick()+45;
            default->0;
        };
        feedback = switch (action) {
            case SELECTED -> "Drag or tap a target to send.";
            case SENT -> "Army dispatched";
            case SENT_BOOSTED -> "Trail boost: army dispatched";
            case GROUP_SENT -> "Group dispatched";
            case GROUP_SENT_BOOSTED -> "Group dispatched: trail boost";
            case UPGRADE_STARTED -> "Construction started";
            case UPGRADE_IN_PROGRESS -> "Already building";
            case UPGRADE_TOO_EXPENSIVE -> "Not enough slimes to upgrade";
            case MAX_LEVEL -> "Max level";
            case BLOCKED -> "Wall blocks this order";
            case NO_UNITS -> "Wait for production.";
            case NOT_OWNED -> "Choose a mint base you own.";
            case NO_BASE, CANCELLED -> "Drag from a mint base to a target.";
            case MATCH_OVER -> "Match finished.";
            case PAUSED -> "Match paused.";
        };
    }
}

