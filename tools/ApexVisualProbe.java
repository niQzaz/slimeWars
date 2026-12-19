package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.utils.*;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.evolution.EvolutionRules;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;

/** Real GL renderer; fixed-tick legal reference orders, no synthetic boss phase injection. */
public class ApexVisualProbe extends ApplicationAdapter {
    private final ExtendViewport viewport=new ExtendViewport(1100,700,0,700,new OrthographicCamera());
    private final BattleFx fx=new BattleFx();
    private GelArt art;
    private WorldRenderer renderer;
    private BattleSession session;
    private BattleInputController input;
    private int kind,iteration;
    private boolean unsealing,exposed,restored;
    private boolean capturedInitial;
    private String prefix;
    private static final int[][] SIZES={{1100,700},{1280,720},{1440,720},{1560,720},{1440,648},{1024,768},{800,450},{1600,686}};
    private int screenshotSize=-1;
    private int framesWait;
    private boolean done;

    public static void main(String[] args){
        var config=new Lwjgl3ApplicationConfiguration();
        config.setTitle("Apex reference renderer");config.setWindowedMode(1100,700);config.disableAudio(true);
        config.setForegroundFPS(120);config.useVsync(false);
        new Lwjgl3Application(new ApexVisualProbe(),config);
    }
    @Override public void create(){art=new GelArt();start();}
    private void start(){
        if(renderer!=null)renderer.dispose();
        renderer=new WorldRenderer(art,kind==1?UiText.EN:UiText.RU,Difficulty.EASY);
        ExpeditionObjective objective=kind==0?ExpeditionObjective.APEX_SYMBIONT:ExpeditionObjective.APEX_PULSAR;
        prefix=kind==0?"symbiont":"pulsar";
        session=new Expedition(9).newSession(Difficulty.EASY,EvolutionRules.NONE,5,5,false,BiomeRule.FOREST,objective);
        input=new BattleInputController(viewport,session,()->{},null,()->{},()->{},()->false,a->{});
        fx.reset(session.getWorld());iteration=0;unsealing=false;exposed=false;restored=false;capturedInitial=false;
        resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
    }
    @Override public void resize(int width,int height){
        viewport.update(width,height,true);viewport.getCamera().position.set(550,350,0);viewport.apply();
        if(renderer!=null)renderer.resize(viewport,width,height);
    }
    private void renderWorld(){
        ScreenUtils.clear(.035f,.055f,.082f,1);viewport.apply();
        input.advanceMenu(.05f);
        renderer.render(viewport,session,"",null,input.getShareMenu(),null,null,false,"",fx,true,GraphicsQuality.HIGH,2,"",input);
    }
    private void capture(String name){
        renderWorld();Gdx.gl.glFinish();
        Pixmap pix=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
        PixmapIO.writePNG(Gdx.files.local("visual-evidence/apex-"+prefix+"-"+name+".png"),pix,-1,true);
        pix.dispose();
        System.out.printf("CAPTURE %s %s tick=%d phase=%s %dx%d%n",prefix,name,session.getTick(),session.getWorld().apex().phase(),Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
    }
    @Override public void render(){
        if(done)return;
        if(!capturedInitial){capture("shielded");capturedInitial=true;return;}
        if(screenshotSize>=0){
            if(framesWait-->0){renderWorld();return;}
            int[] size=SIZES[screenshotSize];
            if(Gdx.graphics.getWidth()!=size[0]||Gdx.graphics.getHeight()!=size[1]){
                throw new IllegalStateException("Window did not resize");
            }
            capture("exposed-"+size[0]+"x"+size[1]);
            if(++screenshotSize==SIZES.length){
                screenshotSize=-1;Gdx.graphics.setWindowedMode(1100,700);framesWait=3;
            }else{
                size=SIZES[screenshotSize];Gdx.graphics.setWindowedMode(size[0],size[1]);framesWait=3;
            }
            return;
        }
        if(framesWait-->0){renderWorld();return;}
        for(int j=0;j<8&&session.getState()==MatchState.RUNNING;j++){
            if(iteration++%8==0)ApexBattleProbe.order(session);
            session.update(.05);fx.observe(session.getWorld(),session.getTick()*.05);
            ApexColony a=session.getWorld().apex();
            if(!unsealing&&a.phase()==ApexColony.Phase.UNSEALING&&a.chargeTicks()>=10){
                capture("unsealing");unsealing=true;return;
            }
            if(!exposed&&a.phase()==ApexColony.Phase.EXPOSED){
                capture("exposed");exposed=true;
                screenshotSize=0;framesWait=3;Gdx.graphics.setWindowedMode(SIZES[0][0],SIZES[0][1]);return;
            }
            if(exposed&&!restored&&a.phase()==ApexColony.Phase.SHIELDED){
                capture("restored");restored=true;return;
            }
        }
        renderWorld();
        if(session.getState()!=MatchState.RUNNING){
            if(session.getState()!=MatchState.VICTORY||!unsealing||!exposed)throw new IllegalStateException("Reference did not win through boss phases: "+prefix);
            capture("victory");
            if(kind++==0){start();return;}
            done=true;Gdx.app.exit();
        }
        if(iteration>5400)throw new IllegalStateException("Reference stalled");
    }
    @Override public void dispose(){if(renderer!=null)renderer.dispose();if(art!=null)art.dispose();}
}
