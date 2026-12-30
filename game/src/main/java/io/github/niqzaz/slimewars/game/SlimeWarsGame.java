package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.Screen;
import io.github.niqzaz.slimewars.campaign.*;
import java.util.function.Supplier;
import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.challenge.*;
import io.github.niqzaz.slimewars.mastery.*;
import io.github.niqzaz.slimewars.match.MatchState;
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.match.FrontMap;
import java.nio.file.Path;
import io.github.niqzaz.slimewars.match.Expedition;

/** Owns navigation and the one local progression snapshot; old screens are disposed. */
public final class SlimeWarsGame extends Game {
    private final boolean lab;
    public SlimeWarsGame() { this(false); }
    public SlimeWarsGame(boolean lab) { this.lab=lab; }
    boolean lab() { return lab; }

    RematchRecords rematches;
    private CampaignController campaign;
    void openRematch(CampaignLevel level){
        if(campaign.progress().cleared(level))navigate(()->new GameScreen(this,campaign,level,true));
    }
    void openRematches(CampaignLevel level){
        navigate(()->new MenuScreen(this,campaign,level,true));
    }
    private EvolutionStore evolution;
    private RouteStore route;
    private MasteryStore mastery;
    private ChallengeStore challenges;
    private boolean transitionPending;
    private GelArt art;
    private AudioDirector audio;
    private PresentationSettings settings=PresentationSettings.DEFAULT;
    private String settingsWarning="";
    private final boolean logFrames=Boolean.getBoolean("slimewars.frameProbe");
    private final FrameProbe frameProbe=new FrameProbe();
    GelArt art(){return art;}
    AudioDirector audio(){return audio;}
    PresentationSettings settings(){return settings;}
    String settingsWarning(){return settingsWarning;}
    String frameSummary(){return lab&&settings.diagnostics()?frameProbe.summary():"";}
    void resetFrameProbe(){frameProbe.reset();}
    void changeSettings(PresentationSettings next){
        if(settings.diagnostics()!=next.diagnostics())frameProbe.reset();
        settings=next;
        audio.apply(next);
        try{
            Preferences p=Gdx.app.getPreferences("slimewars-presentation");
            p.putString("snapshot",next.encode());p.flush();settingsWarning="";
        }catch(RuntimeException failure){settingsWarning="Settings could not be saved.";}
    }
    @Override public void create() {
        try{settings=PresentationSettings.decode(Gdx.app.getPreferences("slimewars-presentation").getString("snapshot",""));}
        catch(RuntimeException failure){settingsWarning="Settings unavailable. Defaults loaded.";}
        art=new GelArt();audio=new AudioDirector();audio.apply(settings);
        Path checkpoint=Gdx.app.getType()==com.badlogic.gdx.Application.ApplicationType.Desktop
            ?java.nio.file.Paths.get(System.getProperty("user.home"),".slimewars","evolution-v1")
            :Gdx.files.local("evolution-v1").file().toPath();
        rematches=new RematchRecords(checkpoint.resolveSibling("profile-v2"));
        campaign=new CampaignController(rematches);
        evolution=new EvolutionStore(checkpoint);
        route=new RouteStore(checkpoint.resolveSibling("route-v1"));
        mastery=new MasteryStore(checkpoint.resolveSibling("mastery-v1"));
        challenges=new ChallengeStore(checkpoint.resolveSibling("challenges-v1"));
        refreshMastery();
        setScreen(new MenuScreen(this,campaign,MenuLayout.Page.HOME));
    }
    ChallengeStore challenges(){return challenges;}
    void openChallenge(ChallengeSpec spec){
        navigate(()->new MenuScreen(this,campaign,spec));
    }
    boolean startChallenge(ChallengeSpec spec){
        if(transitionPending||challenges.blocked(spec))return false;
        ChallengeAttempt attempt=challenges.get(spec);
        if(attempt!=null&&!attempt.finished())return true;
        return challenges.save(attempt==null?ChallengeAttempt.start(spec):attempt.retry());
    }
    void continueChallenge(ChallengeSpec spec){
        if(transitionPending)return;
        ChallengeAttempt current=challenges.get(spec);
        if(current==null||current.finished())return;
        ChallengeAttempt next=current.begin();
        if(challenges.save(next)){
            RunBattle battle=next.run();
            Expedition expedition=battle instanceof EvolutionRun e?e.expedition():((RouteRun)battle).expedition();
            navigate(()->new GameScreen(this,campaign,null,expedition,battle,spec));
        }
    }
    void chooseChallenge(ChallengeSpec spec,Mutation mutation){
        ChallengeAttempt a=challenges.get(spec);
        if(!transitionPending&&a!=null)challenges.save(a.choose(mutation));
    }
    void branchChallenge(ChallengeSpec spec,int branch){
        ChallengeAttempt a=challenges.get(spec);
        if(!transitionPending&&a!=null)challenges.save(a.branch(branch));
    }
    void eventChallenge(ChallengeSpec spec,RouteRun.Event event){
        ChallengeAttempt a=challenges.get(spec);
        if(!transitionPending&&a!=null)challenges.save(a.event(event));
    }
    boolean finishChallenge(ChallengeSpec spec,RunBattle battle,BattleSession session){
        ChallengeAttempt current=challenges.get(spec);
        if(current==null)return false;
        if(!current.run().equals(battle)){
            RunBattle expected=battle instanceof EvolutionRun e?e.finish(session):((RouteRun)battle).finish(session);
            return current.run().equals(expected);
        }
        return challenges.save(current.finish(session));
    }
    MasteryStore mastery(){return mastery;}
    void refreshMastery(){
        mastery.observe(mastery.profile().migrate(campaign.progress().expeditions()).checkpoint(evolution.run(),0).checkpoint(route.run(),0));
    }
    void observeExpedition(BattleSession session){mastery.observe(mastery.profile().observe(session));refreshMastery();}
    EvolutionStore evolution(){return evolution;}
    void openEvolution(){navigate(()->new MenuScreen(this,campaign,MenuLayout.Page.EVOLUTION));}
    void startEvolution(){
        if(transitionPending)return;
        EvolutionRun run=evolution.run();
        if(run==null||run.finished())
            evolution.save(EvolutionRun.start(new java.util.Random().nextLong(),settings.difficulty()));
    }
    void continueEvolution(){
        if(transitionPending)return;
        EvolutionRun run=evolution.run();
        if(run==null||run.finished()||run.phase()==EvolutionRun.Phase.REWARD)return;
        EvolutionRun next=run.begin();
        if(evolution.save(next))navigate(()->new GameScreen(this,campaign,null,next.expedition(),next));
    }
    void chooseEvolution(Mutation mutation){
        EvolutionRun run=evolution.run();
        if(!transitionPending&&run!=null&&run.phase()==EvolutionRun.Phase.REWARD&&evolution.save(run.choose(mutation)))refreshMastery();
    }
    boolean finishEvolution(EvolutionRun battle,BattleSession session){
        EvolutionRun current=evolution.run();
        if(current==null)return false;
        if(!current.equals(battle))return current.equals(battle.finish(session));
        EvolutionRun next=battle.finish(session);
        if(!evolution.save(next))return false;
        mastery.observe(mastery.profile().observe(session).checkpoint(next,session.getState()==MatchState.VICTORY?session.getTick():0));
        return true;
    }
    RouteStore route(){return route;}
    void openRoute(){navigate(()->new MenuScreen(this,campaign,MenuLayout.Page.ROUTE));}
    void startRoute(Starter starter){
        if(transitionPending)return;
        RouteRun run=route.run();
        if((run==null||run.finished())&&mastery.profile().unlocked(starter)&&route.save(RouteRun.startApex(new java.util.Random().nextLong(),settings.difficulty(),starter)))refreshMastery();
    }
    void continueRoute(){
        if(transitionPending)return;
        RouteRun run=route.run();
        if(run==null||run.phase()!=RouteRun.Phase.READY&&run.phase()!=RouteRun.Phase.BATTLE)return;
        RouteRun next=run.begin();
        if(route.save(next))navigate(()->new GameScreen(this,campaign,null,next.expedition(),next));
    }
    void chooseRoute(Mutation mutation){
        RouteRun run=route.run();
        if(!transitionPending&&run!=null&&run.phase()==RouteRun.Phase.REWARD&&route.save(run.choose(mutation)))refreshMastery();
    }
    void branchRoute(int index){
        RouteRun run=route.run();
        if(!transitionPending&&run!=null&&run.phase()==RouteRun.Phase.ROUTE)route.save(run.branch(index));
    }
    void eventRoute(RouteRun.Event event){
        RouteRun run=route.run();
        if(!transitionPending&&run!=null&&run.phase()==RouteRun.Phase.EVENT&&route.save(run.event(event)))refreshMastery();
    }
    boolean finishRoute(RouteRun battle,BattleSession session){
        RouteRun current=route.run();
        if(current==null)return false;
        if(!current.equals(battle))return current.equals(battle.finish(session));
        RouteRun next=battle.finish(session);
        if(!route.save(next))return false;
        mastery.observe(mastery.profile().observe(session).checkpoint(next,session.getState()==MatchState.VICTORY?session.getTick():0));
        return true;
    }
    boolean finishRun(RunBattle battle,BattleSession session){
        return battle instanceof RouteRun r?finishRoute(r,session):finishEvolution((EvolutionRun)battle,session);
    }
    String runWarning(RunBattle battle){
        return battle instanceof RouteRun?route.warning():evolution.warning();
    }
    private boolean practiceFromWorld;
    void practiceOrigin(boolean fromWorld){practiceFromWorld=fromWorld;}
    void openWorld(){navigate(()->new MenuScreen(this,campaign,MenuLayout.Page.CAMPAIGN_HUB));}
    void openColony(){refreshMastery();navigate(()->new MenuScreen(this,campaign,MenuLayout.Page.MASTERY));}
    void openFront(FrontMap map) {
        navigate(()->new GameScreen(this,campaign,null,null,null,null,true,map));
    }
    void openPractice(boolean trails){
        navigate(()->new GameScreen(this,campaign,null,null,null,null,trails));
    }
    void openPracticeMenu(){navigate(()->new MenuScreen(this,campaign,MenuLayout.Page.PRACTICE,practiceFromWorld));}
    void openBattle(CampaignLevel level) {
        if(level!=null&&!campaign.progress().unlocked(level))return;
        navigate(()->new GameScreen(this,campaign,level));
    }
    void openExpedition(Expedition sector){
        if(!campaign.progress().expeditions().unlocked(sector.number()))return;
        navigate(()->new GameScreen(this,campaign,null,sector));
    }
    void openExpeditions(int sector){
        navigate(()->new MenuScreen(this,campaign,MenuLayout.Page.EXPEDITIONS,sector));
    }
    void openMissions(CampaignLevel level) {
        navigate(()->new MenuScreen(this,campaign,level));
    }
    private void navigate(Supplier<Screen> factory) {
        if(transitionPending)return;
        transitionPending=true;
        Gdx.app.postRunnable(()->{
            Screen old=getScreen();
            try {frameProbe.reset();setScreen(factory.get());if(old!=null)old.dispose();}
            finally {transitionPending=false;}
        });
    }
    @Override public void render(){
        if(!logFrames&&(!lab||!settings.diagnostics())){super.render();return;}
        Screen screen=getScreen();
        long start=System.nanoTime();
        super.render();
        frameProbe.sample(screen,Gdx.graphics.getDeltaTime(),System.nanoTime()-start);
    }
    @Override public void pause(){frameProbe.reset();super.pause();if(audio!=null)audio.pause();}
    @Override public void resume(){frameProbe.reset();super.resume();if(audio!=null)audio.resume();}
    @Override public void dispose() {
        if(getScreen()!=null)getScreen().dispose();
        if(audio!=null)audio.dispose();
        if(art!=null)art.dispose();
    }
}
