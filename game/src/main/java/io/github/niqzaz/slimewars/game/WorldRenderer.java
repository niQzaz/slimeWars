package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.badlogic.gdx.utils.Disposable;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import io.github.niqzaz.slimewars.campaign.CampaignRegion;
import io.github.niqzaz.slimewars.campaign.TutorialGuide;
import io.github.niqzaz.slimewars.model.*;

import java.util.Locale;

/** Original "gel garden" geometry and a single readable bitmap-font atlas. State is read-only. */
final class WorldRenderer implements Disposable {
    private static final Color BOARD=UiTheme.BOARD,
        WHITE=UiTheme.WHITE,FADED=UiTheme.MUTED,PLAYER=UiTheme.MINT,ENEMY=UiTheme.CORAL,
        NEUTRAL=UiTheme.LILAC,INK=UiTheme.INK,NURSERY=UiTheme.GOLD,FORTRESS=UiTheme.FORTRESS,RELAY=UiTheme.RELAY,
        GOLD=UiTheme.GOLD;


    private static final Color NAME_PLATE = Color.valueOf("0B1C22CF");
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final UiSurface surface=new UiSurface(shapes);
    private final UiIcons icons=new UiIcons(shapes);
    private final SpriteBatch batch = new SpriteBatch();
    private final Matrix4 backdropProjection = new Matrix4();
    private BackdropLayout backdrop;
    private final UiTypography typography=new UiTypography();
    private final GarrisonTypography garrisonTypography=new GarrisonTypography();
    private final GelArt art;
    int replayResult;
    boolean firstReplay;
    private final UiText ui;
    private final Difficulty difficulty;
    private final io.github.niqzaz.slimewars.challenge.ChallengeSpec challenge;
    private final SwarmRenderer swarms;
    private final BattleFxRenderer fxRenderer;
    private final Atmosphere atmosphere;
    private final TrailRenderer trails = new TrailRenderer();
    private static final DispatchShare[] SHARES = DispatchShare.values();

    WorldRenderer(GelArt art,UiText ui,Difficulty difficulty) {
        this(art,ui,difficulty,null);
    }
    WorldRenderer(GelArt art,UiText ui,Difficulty difficulty,io.github.niqzaz.slimewars.challenge.ChallengeSpec challenge) {
        this.challenge=challenge;
        this.ui=ui;this.difficulty=difficulty;this.art=art; swarms=new SwarmRenderer(art);atmosphere=new Atmosphere(art);fxRenderer=new BattleFxRenderer(art);
    }

    private String runTitle(BattleSession session){
        if(challenge!=null)return switch(challenge.kind()){
            case DAILY->"Daily challenge";case WEEKLY->"Weekly challenge";default->"Code challenge";
        };
        return session.evolutionStages()>3?"Long expedition":"Short expedition";
    }
    private String runBack(BattleSession session){return challenge!=null?"Challenge preview":"Run preview";}
    void resize(Viewport viewport, int displayWidth, int displayHeight) {
        Camera camera=viewport.getCamera();
        backdrop=BackdropLayout.fullWindow(camera.position.x-camera.viewportWidth/2,
            camera.position.y-camera.viewportHeight/2,camera.viewportWidth,camera.viewportHeight,
            viewport.getScreenX(),viewport.getScreenY(),viewport.getScreenWidth(),viewport.getScreenHeight(),
            Math.max(1,displayWidth),Math.max(1,displayHeight));
        backdropProjection.setToOrtho2D(backdrop.x(),backdrop.y(),backdrop.width(),backdrop.height());
    }

    void render(Viewport viewport, BattleSession session, String feedback, DispatchGesture gesture, ShareMenu menu,
                CampaignLevel level, TutorialGuide.Hint hint, boolean hasNext, String warning, BattleFx fx, boolean reducedMotion,GraphicsQuality quality,float resultAge,String frameSummary,BattleInputController input) {
        Camera camera=viewport.getCamera();
        float worldWidth=camera.viewportWidth;
        Biome biome=session.expedition()==null?Biome.forLevel(level):Biome.values()[session.expedition().biomeIndex()];
        double clock=session.getTick()*.05+session.getRenderOffsetSeconds();
        // Full-window environment is purely visual; the safe viewport is restored
        // before any game geometry, labels or hit targets are drawn.
        drawEnvironment(viewport,biome,quality,reducedMotion,clock);
        shapes.setProjectionMatrix(camera.combined);
        batch.setProjectionMatrix(camera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        drawHudControls(session,worldWidth,input,reducedMotion);
        Base selected = session.getSelectedBase();
        boolean dragging = gesture != null && gesture.isDragging();
        Base source = dragging ? gesture.source() : selected;
        Base hover = dragging ? gesture.hover() : null;
        trails.prepare(session.getWorld(), source, hover, clock, reducedMotion);
        if(session.getWorld().apex()!=null)drawApex(shapes,session.getWorld());
        RidgeRenderer.draw(shapes,session.getWorld(),session.front()==FrontMap.NURSERY_PASS,
            dragging && gesture.blocked() ? null : source);
        trails.draw(shapes,surface, PLAYER, ENEMY, BOARD, clock, reducedMotion, quality);
        for (Army army : session.getWorld().getArmies()) drawRoute(army);
        LivingTrail preview = source != null && hover != null
            ? session.getWorld().getTrail(source.getId(), hover.getId()) : null;
        int bonus = preview != null && preview.owner() == Faction.PLAYER ? preview.speedBonusPercent() : 0;
        if (hint!=null && !dragging && session.getState()==MatchState.RUNNING && !session.isPaused())
            drawTutorialCue(session,hint,reducedMotion?0:clock);
        if (dragging) drawGesture(gesture, session, worldWidth);
        for (Base base : session.getWorld().getBases())
            drawBaseSelection(base,dragging?gesture.isSelected(base):source!=null&&base.getId()==source.getId(),hover!=null&&hover.getId()==base.getId()&&!gesture.blocked());
        for(int targetId:session.objectiveTargets()){
            Position p=session.getWorld().getBase(targetId).getPosition();
            float x=(float)p.x(),y=(float)p.y();
            // Side brackets stay clear of role badges above and garrison identifiers below.
            shapes.setColor(GOLD);
            for(int side=-1;side<=1;side+=2){
                float outer=x+side*58,inner=x+side*50;
                shapes.rectLine(inner,y-23,outer,y-15,3.5f);
                shapes.rectLine(outer,y-15,outer,y+15,3.5f);
                shapes.rectLine(outer,y+15,inner,y+23,3.5f);
            }
            if(session.requiredHoldTicks()>0)
                surface.progress(x-48,y+60,96,7,session.expeditionHeldTicks()/(float)session.requiredHoldTicks(),
                    factionColor(session.expeditionHolder()));
        }
        Rematch rule=session.rematch();
        if(rule!=null&&rule.moving()){
            var p=session.getWorld().getBase(rule.next()).getPosition();
            float x=(float)p.x(),y=(float)p.y()+59;
            shapes.setColor(INK);
            shapes.triangle(x-13,y+13,x+13,y+13,x,y-3);
            shapes.setColor(WHITE);
            shapes.triangle(x-8,y+10,x+8,y+10,x,y);
            int remaining=VisualMotion.countdown(rule.untilSwitch());
            for(int i=1;i<=remaining;i++){
                shapes.setColor(INK);
                shapes.circle(x-12-9*i,y+7,5,12);
                shapes.setColor(GOLD);
                shapes.circle(x-12-9*i,y+7,3.5f,12);
            }
        }
        drawShareMenuShapes(session, menu, worldWidth,input,reducedMotion);
        if(hint!=null&&(hint.cue()==TutorialGuide.Cue.SHARE_QUARTER||hint.cue()==TutorialGuide.Cue.SHARE_ALL)&&!session.isPaused()&&session.getState()==MatchState.RUNNING)
            drawShareCue(menu,worldWidth,hint);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        batch.begin();
        batch.setColor(Color.WHITE);
        fxRenderer.draw(batch,fx,clock,reducedMotion,quality);
        for(Base base:session.getWorld().getBases())drawBaseGlow(base,clock,reducedMotion,session.getWorld().apex()!=null&&base.getId()==ApexColony.CORE);
        batch.setColor(1,1,1,1);
        for(Base base:session.getWorld().getBases())drawBaseSprite(base,fx,clock,reducedMotion,session.getWorld().apex()!=null&&base.getId()==ApexColony.CORE);
        // One atlas pass for role silhouettes. Keep the central portal clear.
        for(Base base:session.getWorld().getBases()){
            var wings=art.wings(base.getRole());
            if(wings==null)continue;
            float x=(float)base.getPosition().x(),y=(float)base.getPosition().y();
            float lift=reducedMotion||base.getRole()==BaseRole.FORTRESS?0:
                (float)Math.sin(clock*2.5+base.getId())*1.7f;
            batch.draw(wings,x-49,y-49+lift,98,98);
        }
        fxRenderer.drawConstruction(batch,session.getWorld(),reducedMotion,quality);
        swarms.draw(batch, session,reducedMotion,quality);
        if(!reducedMotion)for(Base base:session.getWorld().getBases())drawProduction(base);
        batch.setColor(1,1,1,1);
        // All role badges are drawn in one bounded pass, above the faction sprites.
        {
            batch.end();
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapes.begin(ShapeRenderer.ShapeType.Filled);
            for(Base base:session.getWorld().getBases()){
                if (session.front()!=null) {
                    float x=(float)base.getPosition().x(), y=(float)base.getPosition().y();
                    surface.fill(x-36,y-66,72,23,9,NAME_PLATE);
                    if (base.getOwner()==Faction.PLAYER) drawThreat(session.getWorld(),base,x,y+47);
                    if (base.getRole()!=BaseRole.STANDARD) {
                        float w=Math.min(142,typography.width(BaseRolePresentation.name(base.getRole(),ui),18,false))+10;
                        surface.fill(x-w*.5f,y-88,w,22,8,NAME_PLATE);
                    }
                }
                if(base.getRole()!=BaseRole.STANDARD)drawRoleBadge(base);
                drawUpgradeIndicator(base,session.getState()==MatchState.RUNNING);
            }
            shapes.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
            batch.begin();
            batch.setColor(1,1,1,1);
        }
        drawHeader(session, worldWidth, level,fx,clock,reducedMotion,frameSummary);
        for (Base base : session.getWorld().getBases()) {
            Position p = base.getPosition();
            String number = Integer.toString(base.getGarrison());
            garrisonTypography.draw(batch,number,(float)p.x(),(float)p.y()-18);
            if(session.getWorld().apex()==null||base.getId()!=ApexColony.CORE)centered(switch (base.getOwner()) {
                case PLAYER -> ui==UiText.RU?"С":"P";
                case ENEMY -> ui==UiText.RU?"В":"E";
                case NEUTRAL -> ui==UiText.RU?"Н":"N";
            } + base.getId() + (base.getOwner() == Faction.NEUTRAL ? "" : (ui==UiText.RU?"  У":"  L") + base.getLevel().getNumber()),
                (float)p.x(), (float)p.y() - 54, 22, FADED);
            if(base.getRole()!=BaseRole.STANDARD)
                fitCenter(BaseRolePresentation.name(base.getRole(),ui),(float)p.x(),(float)p.y()-77,18,142,roleColor(base.getRole()));
        }
        if(session.getWorld().apex()!=null){
            GameWorld world=session.getWorld();
            Base core=world.getBase(ApexColony.CORE);Position p=core.getPosition();
            centered(ApexPresentation.status(world,ui),(float)p.x(),(float)p.y()-82,20,core.isShielded()?GOLD:PLAYER);
        }
        for (TrailRenderer.Visual v : trails.visuals()) {
            if (v.label() != null) {
                centered("+"+v.trail().speedBonusPercent()+"% " + v.secondsLeft()+(ui==UiText.RU?"с":"s"), v.label().x(), v.label().y()+1,
                    19, v.highlighted() ? WHITE : factionColor(v.trail().owner()));
            }
        }
        drawFooter(session, feedback, worldWidth, dragging ? gesture : null, menu, bonus, hint,level==null || level.hasSpecializations() || (level==CampaignLevel.BLOOM_BASIN && session.rematch()==null),level);
        drawShareMenuText(session, menu, worldWidth);
        batch.end();
        if (session.isPaused() || session.getState() != MatchState.RUNNING) drawOverlay(viewport,session, worldWidth, level, hasNext, warning,resultAge,reducedMotion,input);
    }

    /** Static dashed supply links differ from earned movement trails. The ring is
     * keyed to the same authoritative phase shown in text, even in reduced motion. */
    private void drawApex(ShapeRenderer r,GameWorld world){
        ApexColony apex=world.apex();Base core=world.getBase(ApexColony.CORE);
        float x=(float)core.getPosition().x(),y=(float)core.getPosition().y();
        for(int id=ApexColony.FEEDER_A;id<=ApexColony.FEEDER_B;id++){
            Base feeder=world.getBase(id);
            float fx=(float)feeder.getPosition().x(),fy=(float)feeder.getPosition().y();
            float dx=x-fx,dy=y-fy,len=(float)Math.hypot(dx,dy),ux=dx/len,uy=dy/len;
            boolean live=feeder.getOwner()==Faction.ENEMY&&core.getOwner()==Faction.ENEMY;
            r.setColor(live?GOLD.r:PLAYER.r,live?GOLD.g:PLAYER.g,live?GOLD.b:PLAYER.b,live?.65f:.28f);
            for(float d=65;d<len-70;d+=22)r.rectLine(fx+ux*d,fy+uy*d,fx+ux*(d+11),fy+uy*(d+11),live?4:2);
        }
        float radius=64;
        if(core.isShielded()){
            r.setColor(.78f,.69f,1,.12f);r.circle(x,y,radius,40);
            r.setColor(GOLD);
            for(int i=0;i<40;i++){
                if(apex.phase()==ApexColony.Phase.UNSEALING&&i<apex.chargeTicks())continue;
                double a=i*Math.PI/20,b=(i+.78)*Math.PI/20;
                r.rectLine(x+radius*(float)Math.cos(a),y+radius*(float)Math.sin(a),x+radius*(float)Math.cos(b),y+radius*(float)Math.sin(b),5);
            }
        }else{
            r.setColor(PLAYER);
            for(int i=0;i<4;i++){
                double a=i*Math.PI/2+Math.PI/4;
                float dx=(float)Math.cos(a),dy=(float)Math.sin(a);
                r.rectLine(x+dx*53,y+dy*53,x+dx*69,y+dy*69,5);
            }
        }
    }
    private void drawTutorialCue(BattleSession session,TutorialGuide.Hint hint,double clock) {
        Base from=session.getWorld().getBase(hint.sourceId()),to=session.getWorld().getBase(hint.targetId());
        if(from==null||from.getOwner()!=Faction.PLAYER)return;
        float pulse=(float)(.75+.18*Math.sin(clock*4));
        shapes.setColor(GOLD.r,GOLD.g,GOLD.b,pulse);
        if(hint.cue()==TutorialGuide.Cue.BASE){cueBrackets(from);return;}
        if(to==null||from==to)return;
        if(hint.cue()==TutorialGuide.Cue.GROUP){
            Base via=session.getWorld().getBase(hint.viaId());
            if(via==null||via.getOwner()!=Faction.PLAYER)return;
            cueRoute(from,via);cueBrackets(via);cueRoute(via,to);
        }else cueRoute(from,to);
        cueBrackets(from);cueBrackets(to);
    }
    private void cueRoute(Base from,Base to){
        Position a=from.getPosition(),b=to.getPosition();
        float dx=(float)(b.x()-a.x()),dy=(float)(b.y()-a.y()),len=(float)Math.hypot(dx,dy);
        if(len<112)return;
        float ux=dx/len,uy=dy/len;
        for(float d=62;d<len-65;d+=33){
            float x=(float)a.x()+ux*d,y=(float)a.y()+uy*d;
            shapes.triangle(x+ux*7,y+uy*7,x-ux*5-uy*5,y-uy*5+ux*5,x-ux*5+uy*5,y-uy*5-ux*5);
        }
    }
    private void cueBrackets(Base base){
        float x=(float)base.getPosition().x(),y=(float)base.getPosition().y();
        for(int i=0;i<4;i++){
            double ang=Math.toRadians(i*90+45);
            float cx=(float)Math.cos(ang),cy=(float)Math.sin(ang);
            shapes.rectLine(x+cx*50-cy*8,y+cy*50+cx*8,x+cx*58,y+cy*58,3);
            shapes.rectLine(x+cx*58,y+cy*58,x+cx*50+cy*8,y+cy*50-cx*8,3);
        }
    }
    private void drawShareCue(ShareMenu menu,float width,TutorialGuide.Hint hint){
        HudLayout.Circle c=HudLayout.shareToggle(width);
        if(menu.optionsReady()){
            // Quarter is the first reinforcement lesson; the final assault allows any bigger share.
            int index=hint.cue()==TutorialGuide.Cue.SHARE_ALL?DispatchShare.ALL.ordinal():DispatchShare.QUARTER.ordinal();
            c=HudLayout.shareOption(width,index,menu.easedProgress());
        }
        shapes.setColor(GOLD);
        float r=c.radius()+5;
        for(int i=0;i<4;i++){
            double a=Math.toRadians(45+90*i);
            float x=c.x()+(float)Math.cos(a)*r,y=c.y()+(float)Math.sin(a)*r;
            shapes.circle(x,y,3.5f,12);
        }
    }

    /** Single biome, no board frame: aspect-preserving cover extends behind the HUD
     * and into any notch/letterbox area, without extending simulation or touch bounds. */
    private void drawEnvironment(Viewport viewport,Biome biome,GraphicsQuality quality,boolean reduced,double clock){
        HdpiUtils.glViewport(0,0,Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        batch.setProjectionMatrix(backdropProjection);
        batch.begin();
        batch.setColor(.83f,.83f,.87f,1);
        art.floor(batch,biome,backdrop.x(),backdrop.y(),backdrop.width(),backdrop.height());
        batch.setColor(Color.WHITE);
        atmosphere.draw(batch,biome,quality,reduced,clock,backdrop.x(),backdrop.y(),backdrop.width(),backdrop.height());
        batch.end();

        shapes.setProjectionMatrix(backdropProjection);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        Color shade=UiTheme.HUD_SHADE, clear=UiTheme.HUD_CLEAR;
        float x=backdrop.x(), y=backdrop.y(), width=backdrop.width(), top=y+backdrop.height();
        // Hold text contrast near the edges; fade beneath the central battlefield.
        // No opaque plate, stroke or gap interrupts the living background.
        shadeBand(x,y,width,BackdropLayout.FOOTER_SOLID,shade,shade);
        shadeBand(x,BackdropLayout.FOOTER_SOLID,width,BackdropLayout.FOOTER_FADE,shade,clear);
        shadeBand(x,BackdropLayout.HEADER_FADE,width,BackdropLayout.HEADER_SOLID,clear,shade);
        shadeBand(x,BackdropLayout.HEADER_SOLID,width,top,shade,shade);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        viewport.apply();
    }

    private void shadeBand(float x,float low,float width,float high,Color bottom,Color top){
        if(high>low)shapes.rect(x,low,width,high-low,bottom,bottom,top,top);
    }

    private void drawHudControls(BattleSession session, float worldWidth,BattleInputController input,boolean reduced) {
        float left=HudLayout.left(worldWidth);
        HudLayout.Area pause=HudLayout.pause(worldWidth);
        if(session.isPaused()||session.getState()!=MatchState.RUNNING)
            surface.button(pause,UiSurface.Role.SECONDARY,false,0,false);
        else button(pause,UiSurface.Role.SECONDARY,input,reduced);
        icons.draw(UiIcons.Kind.PAUSE,pause.centerX(),pause.centerY()+15,23,FADED);
        rounded(PLAYER, left+worldWidth*.273f, 625, 7, 45, 3);
        rounded(ENEMY, left+worldWidth*.445f, 625, 7, 45, 3);
        rounded(NEUTRAL, left+worldWidth*.618f, 625, 7, 45, 3);
    }

    private void drawRoute(Army army) {
        drawDash(army.getPosition(),army.getTargetPosition(),army.getOwner());
    }

    private void drawDash(Position from,Position to,Faction owner) {
        float x = (float)from.x(), y = (float)from.y();
        float dx = (float)(to.x()-x), dy = (float)(to.y()-y);
        float distance = (float)Math.hypot(dx, dy);
        if (distance < 1f) return;
        Color color = factionColor(owner);
        shapes.setColor(color.r, color.g, color.b, 0.15f);
        for (float d = 0; d < distance; d += 24f) {
            float end = Math.min(d+10f, distance);
            shapes.rectLine(x+dx*d/distance, y+dy*d/distance,
                x+dx*end/distance, y+dy*end/distance, 1.6f);
        }
    }

    private void drawGesture(DispatchGesture gesture,BattleSession session,float worldWidth) {
        Base target=gesture.hover();
        boolean blocked=gesture.blocked();
        GameWorld world=session.getWorld();
        Border wall=world.border();
        for (Base source:gesture.sendingSources()) {
            if (session.sendSizeFrom(source)==0) continue;
            Position from=source.getPosition(), end=target==null?gesture.cursor():target.getPosition();
            if (blocked || target==null && !wall.gates().isEmpty()) {
                double edge=wall.x()+Math.copySign(18,from.x()-wall.x());
                double dx=end.x()-from.x();
                double fraction=dx==0 ? 2 : (edge-from.x())/dx;
                if (fraction>0 && fraction<1) {
                    end=new Position(edge,from.y()+(end.y()-from.y())*fraction);
                }
                if (blocked) {
                    if (world.canMarch(source,target)) continue;
                    float x=(float)end.x(), y=(float)end.y();
                    shapes.setColor(ENEMY.r,ENEMY.g,ENEMY.b,.64f);
                    shapes.rectLine((float)from.x(),(float)from.y(),x,y,5);
                    shapes.setColor(INK);
                    shapes.circle(x,y,18,24);
                    shapes.setColor(ENEMY);
                    shapes.rectLine(x-9,y-9,x+9,y+9,5);
                    shapes.rectLine(x-9,y+9,x+9,y-9,5);
                    continue;
                }
            }
            LivingTrail trail=target==null?null:world.getTrail(source.getId(),target.getId());
            drawGestureArrow(from,end,target,worldWidth,trail!=null&&trail.owner()==Faction.PLAYER);
        }
    }
    private void drawGestureArrow(Position start,Position cursor,Base target,float worldWidth,boolean boosted) {
        Position end = target == null ? cursor : target.getPosition();
        float x = (float)start.x(), y = (float)start.y();
        float tx = Math.max(HudLayout.left(worldWidth)+15, Math.min(HudLayout.right(worldWidth)-15, (float)end.x()));
        float ty = Math.max(HudLayout.BOARD_BOTTOM+8, Math.min(HudLayout.BOARD_TOP-8, (float)end.y()));
        float dx = tx-x, dy = ty-y;
        float len = (float)Math.hypot(dx, dy);
        if (len < 1f) return;
        shapes.setColor(PLAYER.r,PLAYER.g,PLAYER.b,.17f);
        shapes.rectLine(x,y,tx,ty,boosted?19:13);
        shapes.setColor(PLAYER.r, PLAYER.g, PLAYER.b, target == null ? .38f : .85f);
        shapes.rectLine(x, y, tx, ty, boosted ? 7f : 5f);
        // Keep the arrowhead outside the target's body.
        if (target != null && len > 60) {
            float ux = dx / len, uy = dy / len;
            float ax = tx - ux*51, ay = ty - uy*51;
            shapes.triangle(ax, ay, ax-ux*17-uy*9, ay-uy*17+ux*9,
                ax-ux*17+uy*9, ay-uy*17-ux*9);
        }
    }

    private void drawShareMenuShapes(BattleSession session, ShareMenu menu, float width,BattleInputController input,boolean reduced) {
        if (session.getState() != MatchState.RUNNING || session.isPaused()) return;
        HudLayout.Circle main = HudLayout.shareToggle(width);
        float eased = menu.easedProgress();
        if (menu.isVisible()) {
            shapes.setColor(PLAYER.r, PLAYER.g, PLAYER.b, .13f * eased);
            shapes.rectLine(main.x()-420*eased, main.y(), main.x(), main.y(), 9);
            for (DispatchShare share : SHARES) {
                HudLayout.Circle c = HudLayout.shareOption(width, share.ordinal(), eased);
                surface.control(c.x()-c.radius(),c.y()-c.radius(),2*c.radius(),2*c.radius(),c.radius(),
                    share==session.getShare()?UiSurface.Role.SELECTED:UiSurface.Role.SECONDARY,
                    menu.optionsReady()&&input.hovered(c),menu.optionsReady()?input.press(c,reduced):0,false);

            }
        }
        surface.control(main.x()-main.radius(),main.y()-main.radius(),2*main.radius(),2*main.radius(),main.radius(),
            menu.isOpen()?UiSurface.Role.SECONDARY:UiSurface.Role.ACCENT,input.hovered(main),input.press(main,reduced),false);

    }

    private void drawShareMenuText(BattleSession session, ShareMenu menu, float width) {
        if (session.getState() != MatchState.RUNNING || session.isPaused()) return;
        float eased = menu.easedProgress();
        if (eased >= .64f) {
            for (DispatchShare share : SHARES) {
                HudLayout.Circle c = HudLayout.shareOption(width, share.ordinal(), eased);
                centered(share.getPercent()+"%", c.x(), c.y(), 25,
                    share == session.getShare() ? INK : WHITE);
            }
        }
        HudLayout.Circle main = HudLayout.shareToggle(width);
        if(menu.isOpen()){
            fitCenter(t("Back"),main.x(),main.y(),23,main.radius()*2-13,WHITE);
        }else{
            centered(t("SEND"), main.x(), main.y()+17, 15, PLAYER);
            centered(session.getShare().getPercent()+"%", main.x(), main.y()-9, 29, WHITE);
        }
    }

    private void drawBaseSelection(Base base,boolean selected,boolean hovered) {
        if(!selected&&!hovered)return;
        float x=(float)base.getPosition().x(),y=(float)base.getPosition().y();
        Color faction=factionColor(base.getOwner());
        shapes.setColor(faction.r,faction.g,faction.b,.18f);
        shapes.circle(x,y,56,40);
        Color ring=hovered?GOLD:selected?PLAYER:WHITE;
        shapes.setColor(ring.r,ring.g,ring.b,.94f);
        for(int i=0;i<32;i++){
            // Leave the bottom of the selection ring open for the identifier.
            if(i>=20&&i<=27)continue;
            double a=i*Math.PI*2/32,b=(i+1)*Math.PI*2/32;
            shapes.rectLine(x+(float)Math.cos(a)*52,y+(float)Math.sin(a)*52,
                x+(float)Math.cos(b)*52,y+(float)Math.sin(b)*52,2.4f);
        }
    }
    private static Color roleColor(BaseRole role) {
        return switch(role){case NURSERY->NURSERY;case FORTRESS->FORTRESS;case RELAY->RELAY;default->WHITE;};
    }

    /** Original, static non-color cues: buds, shield, and linked nodes. */
    private void drawRoleBadge(Base base) {
        BaseRole role=base.getRole();
        if(role==BaseRole.STANDARD)return;
        float x=(float)base.getPosition().x()+43,y=(float)base.getPosition().y()+37;
        Color accent=roleColor(role);
        shapes.setColor(INK);shapes.circle(x,y,17,28);
        shapes.setColor(accent);shapes.circle(x,y,15,28);
        shapes.setColor(INK);shapes.circle(x,y,13,28);
        shapes.setColor(accent);
        switch(role){
            case NURSERY -> {shapes.circle(x,y+5,4.2f,16);shapes.circle(x-5,y-4,4.2f,16);shapes.circle(x+5,y-4,4.2f,16);}
            case FORTRESS -> {shapes.rect(x-7,y,14,7);shapes.triangle(x-7,y,x+7,y,x,y-9);}
            case RELAY -> {
                shapes.rectLine(x-7,y-5,x+7,y+5,3);
                shapes.circle(x-7,y-5,4,16);shapes.circle(x+7,y+5,4,16);
            }
            default -> {}
        }
    }

    private void drawBaseGlow(Base base,double clock,boolean reduced,boolean apex) {
        Color color=factionColor(base.getOwner());
        float size=VisualMotion.colonySize(base.getLevel().getNumber())*1.35f*(apex?1.26f:1f);
        batch.setColor(color.r,color.g,color.b,.28f*VisualMotion.pulse(clock,base.getId(),reduced));
        batch.draw(art.glow(),(float)base.getPosition().x()-size/2,(float)base.getPosition().y()-size/2,size,size);
        if(base.canUpgrade(Faction.PLAYER)){
            float glow=size*1.15f;
            float alpha=reduced?.26f:(float)(.25+.065*Math.sin(clock*3+base.getId()));
            batch.setColor(GOLD.r,GOLD.g,GOLD.b,alpha);
            batch.draw(art.glow(),(float)base.getPosition().x()-glow/2,(float)base.getPosition().y()-glow/2,glow,glow);
        }

    }
    /** A stationary warning at each threatened friendly tower, even while aiming elsewhere. */
    private void drawThreat(GameWorld world, Base base, float x, float y) {
        boolean threatened=false;
        for (Army a:world.getArmies()) {
            if (a.getOwner()==Faction.ENEMY && a.getTargetBaseId()==base.getId()) {
                threatened=true;
                break;
            }
        }
        if (!threatened) return;
        shapes.setColor(INK);
        shapes.triangle(x-19,y-14,x+19,y-14,x,y+18);
        shapes.setColor(ENEMY);
        shapes.triangle(x-15,y-12,x+15,y-12,x,y+14);
        shapes.setColor(INK);
        shapes.rect(x-2,y-3,4,10);
        shapes.circle(x,y-7,2,10);
    }

    private void drawBaseSprite(Base base,BattleFx fx,double clock,boolean reduced,boolean apex) {
        Position p=base.getPosition();
        float size=VisualMotion.colonySize(base.getLevel().getNumber())*(apex?1.26f:1f);
        float scale=VisualMotion.pulse(clock,base.getId(),reduced),w=scale,h=scale;
        BattleFx.Cue cue=fx.cueFor(base.getId());
        if(cue!=null&&!reduced){
            float t=(float)cue.progress(clock);
            float impact=(float)Math.sin(t*Math.PI)*(1-t);
            if(cue.kind()==BattleFx.Kind.IMPACT){w+=impact*.19f;h-=impact*.16f;}
            else{w+=impact*.15f;h+=impact*.20f;}
        }
        int rank=base.getLevel().getNumber();
        if(base.isConstructing()&&!reduced){
            float build=VisualMotion.ease(VisualMotion.clamp(((float)base.getConstructionProgress()-.12f)/.88f));
            float x=(float)p.x(),y=(float)p.y();
            batch.setColor(1,1,1,1-build);
            batch.draw(art.nest(base.getOwner(),rank),x-size*w/2,y-size*h/2,size*w,size*h);
            float next=VisualMotion.colonySize(rank+1)*(apex?1.26f:1f);
            batch.setColor(1,1,1,build);
            batch.draw(art.nest(base.getOwner(),rank+1),x-next*w/2,y-next*h/2-13*(1-build),next*w,next*h);
            batch.setColor(1,1,1,1);
        }else batch.draw(art.nest(base.getOwner(),rank),(float)p.x()-size*w/2,(float)p.y()-size*h/2,size*w,size*h);
    }

    /** Distinct from tap selection: a static chevron signifies affordable investment;
     * a separate progress track means that the paid construction is in flight. */
    private void drawUpgradeIndicator(Base base,boolean running){
        if(!running)return;
        float x=(float)base.getPosition().x(),y=(float)base.getPosition().y();
        if(base.isConstructing()){
            surface.progress(x-35,y+70,70,7,(float)base.getConstructionProgress(),GOLD);
        }else if(base.canUpgrade(Faction.PLAYER)){
            x-=43;y+=39;
            shapes.setColor(INK);shapes.circle(x,y,14,24);
            shapes.setColor(GOLD);
            shapes.rectLine(x-6,y-2,x,y+4,3.2f);
            shapes.rectLine(x,y+4,x+6,y-2,3.2f);
        }
    }
    private void drawProduction(Base base){
        if(base.getProductionRate()<=0)return;
        float progress=(float)base.getProductionProgress();
        float emerge=VisualMotion.ease(progress);
        float size=11+10*emerge;
        batch.setColor(1,1,1,.18f+.65f*emerge);
        float angle=base.getId()*1.8f;
        batch.draw(art.slime(base.getOwner(),base.getId()),(float)base.getPosition().x()+(float)Math.cos(angle)*47-size/2,
            (float)base.getPosition().y()-24+emerge*13-size/2,size,size);
    }

    private void drawHeader(BattleSession session, float worldWidth, CampaignLevel level,BattleFx fx,double clock,boolean reduced,String frameSummary) {
        float left = HudLayout.left(worldWidth), right = HudLayout.right(worldWidth);
        Expedition sector=session.expedition();
        fitLeft(session.rematch()!=null?t(session.rematch().moving()?"Moving target":"Hold the base"):session.front()!=null?FrontText.name(session.front(),ui):session.objective().apex()?ApexPresentation.name(session.objective(),ui)+" 5/5":session.evolutionStage()>0?t(runTitle(session))+" "+session.evolutionStage()+"/"+session.evolutionStages():sector!=null?t("Sector")+" "+sector.number():level==null?t("Practice"):t(level.isFrontChapter()?level.title():Biome.forLevel(level).title),left+29,664,30,worldWidth*.273f-42,WHITE);
        String subtitle=level!=null?String.format(Locale.ROOT,"%02d / %s",level.ordinal()+1,level.isTutorial()?t("TRAINING"):ui.difficulty(difficulty))
            :t(session.getWorld().isLivingTrailsEnabled()?"TRAILS":"CLASSIC")+" / "+ui.difficulty(difficulty);
        if(session.rematch()!=null){
            Rematch r=session.rematch();
            subtitle=t("YOU")+" "+r.score(Faction.PLAYER)/20+"  /  "+t("RIVAL")+" "+r.score(Faction.ENEMY)/20+"  ·  "+r.goal()/20+" "+t("sec");
        }else if(sector!=null||session.front()!=null){
            subtitle=session.objective().apex()?ApexPresentation.status(session.getWorld(),ui):session.objective()==ExpeditionObjective.DUAL_RELAY?t("Relays")+": "+t("YOU")+" "+session.objectiveOwned(Faction.PLAYER)+"/2 / "+t("RIVAL")+" "+session.objectiveOwned(Faction.ENEMY)+"/2":
                session.objective()==ExpeditionObjective.RELAY_HOLD?t("Relay")+": "+(session.expeditionHolder()==Faction.PLAYER?t("YOU"):session.expeditionHolder()==Faction.ENEMY?t("RIVAL"):t("FREE"))
                +" "+session.expeditionHeldTicks()/20+"/20 "+t("sec"):
                t("Total conquest")+" / "+ui.difficulty(difficulty);
        }
        if(session.front()==FrontMap.WINGS && session.expeditionHolder()!=Faction.NEUTRAL) {
            subtitle=t(session.expeditionHolder()==Faction.PLAYER?"YOU":"RIVAL")+"  2/2  /  "
                +session.expeditionHeldTicks()/20+"/"+session.requiredHoldTicks()/20+" "+t("sec");
        }
        fitLeft(subtitle,left+30,629,22,worldWidth*.273f-45,session.rematch()!=null||(sector!=null||session.front()!=null)&&session.objective()!=ExpeditionObjective.CONQUEST?GOLD:FADED);
        counter(t("YOU"), countBases(session, Faction.PLAYER), left+worldWidth*.273f+18, PLAYER,counterPulse(fx,Faction.PLAYER,clock,reduced));
        counter(t("RIVAL"), countBases(session, Faction.ENEMY), left+worldWidth*.445f+18, ENEMY,counterPulse(fx,Faction.ENEMY,clock,reduced));
        counter(t("FREE"), countBases(session, Faction.NEUTRAL), left+worldWidth*.618f+18, NEUTRAL,counterPulse(fx,Faction.NEUTRAL,clock,reduced));
        long seconds = session.getTick()/20;
        centered(String.format(Locale.ROOT, "%02d:%02d", seconds/60, seconds%60), right-230, 647, 29, WHITE);
        fitCenter(frameSummary.isEmpty()?t("TIME"):frameSummary,right-230,622,20,145,FADED);
        HudLayout.Area pause = HudLayout.pause(worldWidth);
        fitCenter(t("PAUSE"), pause.centerX(), pause.centerY()-15, 24,pause.width()-16, WHITE);
    }

    private float counterPulse(BattleFx fx,Faction faction,double clock,boolean reduced){
        if(reduced)return 0;
        float pulse=0;
        for(BattleFx.Cue cue:fx.active())if(cue.kind()==BattleFx.Kind.CAPTURE&&cue.faction()==faction)
            pulse=Math.max(pulse,(float)Math.sin(Math.PI*cue.progress(clock)));
        return pulse;
    }
    private void counter(String name, int count, float x, Color color,float pulse) {
        left(name, x, 667, 22, color);
        left(ui.bases(count), x, 637, 28+4*pulse, WHITE);
    }

    private String time(long ticks) {
        long hundredths = ticks%20*5;
        return (ticks/20)+(ui==UiText.RU?",":".")+(hundredths<10?"0":"")+hundredths+(ui==UiText.RU?" с":" s");
    }

    private void drawTiming(MarchTiming m, BattleSession s, float x, float width, Base target) {
        boolean ru = ui == UiText.RU;
        String verb = target.getOwner()==Faction.PLAYER ? (ru?"Помощь":"Reinforce") : (ru?"Атака":"Attack");
        String heading = verb+"  "+m.units()+"  /  "+s.getShare().getPercent()+"%";
        if(m.gates()) heading += ru?"  /  через врата":"  /  via gates";
        fitLeft(heading,x,80,30,width,WHITE);
        boolean danger = m.danger()!=Long.MAX_VALUE;
        String detail = danger
            ? (ru?"Враг через ":"Enemy in ")+time(m.danger())+(ru?"  /  помощь через ":"  /  help in ")+time(m.first())
            : (ru?"Прибытие через ":"Arrival in ")+time(m.first())+(m.last()==m.first()?"":" - "+time(m.last()));
        if(m.saved()>0 && !danger)detail += (ru?"  /  тропа экономит ":"  /  trail saves ")+time(m.saved());
        fitLeft(detail,x,39,25,width,danger?GOLD:PLAYER);
    }

    private void drawFooter(BattleSession session, String feedback, float worldWidth,
                            DispatchGesture gesture, ShareMenu menu, int bonus, TutorialGuide.Hint tutorial,boolean specialized,CampaignLevel level) {
        float left = HudLayout.left(worldWidth), right = HudLayout.right(worldWidth);
        Base selected = session.getSelectedBase();
        Base source = gesture == null ? selected : gesture.source();
        boolean expanded=menu.isVisible()||menu.isOpen();
        float available=worldWidth-(expanded?585:445);
        if (gesture!=null && gesture.blocked() ||
                gesture==null && source==null && feedback.equals("Wall blocks this order")) {
            boolean ru=ui==UiText.RU;
            String title=gesture!=null ? (ru?"Стена на пути":"Wall in the way")
                : (ru?"Отряд остался на месте":"No troops sent");
            fitLeft(title,left+30,80,30,worldWidth-(expanded?585:150),ENEMY);
            fitLeft(FrontText.gateRule(session,ui),left+30,39,25,worldWidth-(expanded?585:150),GOLD);
            return;
        }
        if ((session.front()!=null || !session.getWorld().border().gates().isEmpty()) && gesture!=null && gesture.hover()!=null) {
            var timing = MarchTiming.forOrder(session,gesture.sendingSources(),gesture.hover());
            if (timing!=null) {
                drawTiming(timing, session, left+30, worldWidth-(expanded?585:150), gesture.hover());
                return;
            }
        }
        if(gesture!=null&&gesture.sendingSources().size()>1){
            Base target=gesture.hover();
            String heading=(ui==UiText.RU?"Отправить вместе: ":"Send together: ")+gesture.totalSendSize();
            String detail=(ui==UiText.RU?"Баз: ":"Bases: ")+gesture.sendingCount()+" | "+session.getShare().getPercent()+"%";
            if(target!=null){
                String type=target.getOwner()==Faction.PLAYER?(ui==UiText.RU?"Подкрепление":"Reinforce"):(ui==UiText.RU?"Атака":"Attack");
                detail+=" | "+type;
            }else detail+=ui==UiText.RU?" | Веди к цели":" | Drag to target";
            fitLeft(heading,left+30,80,31,worldWidth-(expanded?585:150),WHITE);
            fitLeft(detail,left+30,39,25,worldWidth-(expanded?585:150),PLAYER);
        } else if (source != null) {
            String heading=(specialized?BaseRolePresentation.name(source.getRole(),ui):t("Base"))+" "+source.getId()+(ui==UiText.RU?"  -  У":"  -  L")+source.getLevel().getNumber()
                +"  /  "+source.getGarrison()+" "+t("slimes");
            // Keep the exact outgoing unit count visible even while percentages stay expanded.
            if(expanded)heading=(specialized?BaseRolePresentation.name(source.getRole(),ui):t("Base"))+" "+source.getId()
                +" / "+source.getGarrison()+"  |  "+t("Send ")+session.sendSizeFrom(source);
            fitLeft(heading,left+30,80,31,available,WHITE);
            BaseLevel next = source.getLevel().next();
            String rate = String.format(Locale.ROOT, "%.2f/%s", source.getProductionRate(),ui==UiText.RU?"с":"s");
            Base info=gesture!=null&&gesture.hover()!=null?gesture.hover():source;
            String detail="+"+rate+"  |  "+(next==null?t("Max level"):
                t("Upgrade for ")+next.getUpgradeCost()+t(" slimes (tap again)"));
            Color detailColor=next!=null&&source.getGarrison()<next.getUpgradeCost()?FADED:PLAYER;
            if(info.isShielded())detail=t("Shield absorbs all hostile waves.");
            else if(specialized&&info.getRole()!=BaseRole.STANDARD){
                String effect=BaseRolePresentation.effect(info.getRole(),ui,session.getWorld().isLivingTrailsEnabled());
                if(session.evolutionStage()>0){
                    if(info.getRole()==BaseRole.FORTRESS&&info.armorPeriod()==2)
                        effect=t("Fortress blocks every second");
                    else if(info.getRole()==BaseRole.RELAY)
                        effect="+"+(session.getWorld().extraTrailTicks(info)/20)+" "+t("sec")+" "+t("trail life");
                    else if(info.getOwner()==Faction.PLAYER&&info.getRole()==BaseRole.NURSERY)
                        effect=BaseRolePresentation.name(info.getRole(),ui);
                }
                detail=effect+"  |  "+detail;
            }
            // While aiming, role details matter; when selected, the investment price takes priority.
            if(gesture==null&&next!=null&&!source.isShielded())detail="+"+rate+"  |  "+t("Upgrade for ")+next.getUpgradeCost()+t(" slimes (tap again)");
            if(source.isConstructing()){
                detail="+"+rate+"  |  "+t("Building level ")+source.getLevel().next().getNumber()+" · "
                    +(int)Math.ceil(source.getConstructionRemainingSeconds())+" "+t("sec");
                detailColor=GOLD;
            }
            if(expanded&&gesture!=null){
                if(bonus>0)detail=(ui==UiText.RU?"ТРОПА +":"TRAIL +")+bonus+"%  |  "+detail;
                else if(session.getWorld().biome()==BiomeRule.ICE)detail=BiomePresentation.effect(BiomeRule.ICE,ui)+"  |  "+detail;
            }
            fitLeft(detail,left+30,39,25,available,detailColor);
            if (!expanded) {
                String amount=t(gesture!=null?"Release to send ":"Send ")+session.sendSizeFrom(source);
                boolean cold=bonus==0&&session.getWorld().biome()==BiomeRule.ICE;
                fitCenter(amount,right-250,bonus>0||cold?73:58,28,225,WHITE);
                if (bonus>0) fitCenter((ui==UiText.RU?"ТРОПА +":"TRAIL +")+bonus+"%", right-250, 37, 20, 225, PLAYER);
                else if(cold)fitCenter(BiomePresentation.effect(BiomeRule.ICE,ui),right-250,37,20,225,GOLD);
            }
        } else {
            boolean upgradeNotice=feedback.equals("Construction started")||feedback.equals("Already building")
                ||feedback.equals("Not enough slimes to upgrade")||feedback.equals("Max level")
                ||feedback.equals("Group dispatched")||feedback.equals("Group dispatched: trail boost");
            String objective;
            if (upgradeNotice && (tutorial==null||feedback.equals("Not enough slimes to upgrade"))) objective=t(feedback);
            else if(session.rematch()!=null){
                var r=session.rematch();
                objective=ui==UiText.RU?"База "+r.active()+(r.moving()?" · набери 25 с контроля":" · удержи 20 с подряд"):
                    "Base "+r.active()+(r.moving()?" · collect 25 s of control":" · hold for 20 s straight");
            }
            else if (session.front()==FrontMap.WINGS)
                objective=ui==UiText.RU?"Удерживай оба узла 10 секунд подряд.":"Hold both relays for 10 consecutive seconds.";
            else if (session.expedition()!=null || session.front()!=null)
                objective=BiomePresentation.instruction(session.objective(),ui);
            else objective=t(tutorial==null?feedback:tutorial.title());
            fitLeft(objective,left+30,80,30,worldWidth-(expanded?585:150),upgradeNotice?GOLD:WHITE);
            String hint = tutorial!=null? tutorial.detail()
                : trails.hasPlayerTrail() ? "Gel trail: send 6+ slimes again to upgrade"
                : "Tap a selected tower again to upgrade.";
            if(specialized&&tutorial==null&&!trails.hasPlayerTrail())
                hint=BaseRolePresentation.legend(ui,session.getWorld().isLivingTrailsEnabled());
            if (session.getTick()<240 && session.rematch()==null && tutorial==null && level!=null
                    && session.expedition()==null && session.evolutionStage()==0 && session.front()==null) {
                boolean ru=ui==UiText.RU;
                if(level==CampaignLevel.LANTERN_RIDGE)
                    hint=ru?"База 4 в центре. Оставь резерв на верхнем фланге."
                           :"Base 4 is central. Keep a reserve on the upper flank.";
                if(level==CampaignLevel.TWIN_DELTA)
                    hint=ru?"Базы 3 и 4 прикрывают фланги. Поддержи тот, где идёт бой."
                           :"Bases 3 and 4 cover the flanks. Reinforce the one under fire.";
                if(level==CampaignLevel.SPORE_RING)
                    hint=ru?"Улучши базу 1 двойным нажатием, пока фланги держатся."
                           :"Double-tap base 1 to upgrade while your flanks hold.";
                if(level==CampaignLevel.HEART_OF_GEL)
                    hint=ru?"Оставь резерв у центра. Следи за атаками с базы 11."
                           :"Keep a central reserve. Watch for attacks from base 11.";
                if(level==CampaignLevel.BLOOM_BASIN)
                    hint=ru?"Крепость 9 гасит каждый третий удар. Начни с базы 3."
                           :"Fort 9 blocks every third hit. Start with base 3.";
                if(level==CampaignLevel.ROOTWORKS)
                    hint=ru?"Питомники 3 и 4 дают на 35% больше бойцов для осады."
                           :"Nurseries 3 and 4 produce 35% more troops for the siege.";
                if(level==CampaignLevel.MYCELIAL_SIEGE)
                    hint=ru?"Питомник 4 или тропа через узел 5? Следи за верхним флангом."
                           :"Nursery 4 or a trail through relay 5? Watch the upper flank.";
            }
            if(session.evolutionStage()>0){
                hint=MutationPresentation.names(session.getWorld().evolution().mutations(),ui);
                if(session.getWorld().biome()!=BiomeRule.NONE)
                    hint=BiomePresentation.effect(session.getWorld().biome(),ui)+" / "+hint;
            }
            else if(session.expedition()!=null)
                hint=session.expeditionTrailMastered()?"Trail medal ready: win to claim":"Build a level II trail and win";
            if(session.getWorld().apex()!=null)hint=ApexPresentation.detail(session.getWorld(),ui);
            if(session.rematch()!=null){
                Rematch r=session.rematch();
                int seconds=(r.untilSwitch()+19)/20;
                hint=r.moving()?(ui==UiText.RU?"Далее база "+r.next()+" через "+seconds+" с · белая метка":
                    "Next base "+r.next()+" in "+seconds+" s · white marker"):
                    (ui==UiText.RU?"Потеря базы сбросит отсчёт. Подводи подкрепления.":"Losing the base resets the timer. Send reinforcements.");
                hint=RematchAdvice.hint(session,ui,hint);
            }
            boolean campaignWarning=level!=null && tutorial==null && session.rematch()==null
                    && session.expedition()==null && session.evolutionStage()==0 && session.getWorld().apex()==null;
            if(session.replayGoal()!=null && tutorial==null && session.getTick()%200<110){
                hint=session.replayCount()==session.replayGoal().required
                    ?(ui==UiText.RU?"Условие выполнено. Победи, чтобы зачесть цель.":"Condition met. Win to earn the goal.")
                    :session.getTick()<110?ReplayJournal.advice(session.replayGoal(),ui)
                    :(ui==UiText.RU?"Цель повтора · ":"Replay goal · ")+ReplayJournal.progress(session,ui);
            }
            if (session.front()!=null || campaignWarning) {
                if (session.front()!=null) hint=FrontText.hint(session,ui);
                Army incoming = null;
                for (Army a : session.getWorld().getArmies()) {
                    if (a.getOwner()!=Faction.ENEMY ||
                        session.getWorld().getBase(a.getTargetBaseId()).getOwner()!=Faction.PLAYER) continue;
                    if (incoming==null || a.getSecondsUntilNextArrival()<incoming.getSecondsUntilNextArrival()) incoming=a;
                }
                if (incoming!=null) {
                    int attackers=0;
                    for (Army a:session.getWorld().getArmies())
                        if (a.getOwner()==Faction.ENEMY && a.getTargetBaseId()==incoming.getTargetBaseId()) attackers++;
                    String warning=ui==UiText.RU ? "Атака на С" : "Attack on P";
                    if (attackers>1) warning=ui==UiText.RU ? "Несколько отрядов идут на С" : "Multiple armies targeting P";
                    String eta=time(MarchTiming.tick(incoming.getSecondsUntilNextArrival()));
                    fitLeft(warning+incoming.getTargetBaseId()+(ui==UiText.RU?" через ":" in ")+eta,
                        left+30,39,25,worldWidth-(expanded?585:150),GOLD);
                    return;
                }
            }
            fitLeft(t(hint),left+30,39,tutorial==null?25:22,worldWidth-(expanded?585:150),FADED);
        }
    }

    private void drawOverlay(Viewport viewport,BattleSession session, float worldWidth, CampaignLevel level, boolean hasNext, String warning,float age,boolean reduced,BattleInputController input) {
        MatchState state=session.getState();
        Expedition sector=session.expedition();
        boolean paused=state==MatchState.RUNNING && session.isPaused(), sandbox=level==null&&sector==null;
        Color color=paused?WHITE:state==MatchState.VICTORY?PLAYER:state==MatchState.DEFEAT?ENEMY:NEUTRAL;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        // Dim the entire continuous background, including any safe-area margins.
        HdpiUtils.glViewport(0,0,Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        shapes.setProjectionMatrix(backdropProjection);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        float opacity=reduced?UiTheme.SCRIM.a:.60f+(UiTheme.SCRIM.a-.60f)*VisualMotion.ease(age/.16f);
        shapes.setColor(UiTheme.SCRIM.r,UiTheme.SCRIM.g,UiTheme.SCRIM.b,opacity);
        shapes.rect(backdrop.x(),backdrop.y(),backdrop.width(),backdrop.height());
        shapes.end();
        viewport.apply();
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        surface.fill(280,144,540,347,UiTheme.DIALOG_RADIUS,UiTheme.SHADOW);
        surface.panel(280,149,540,347,UiTheme.DIALOG_RADIUS);
        if(paused&&input.pending()!=BattleInputController.Pending.NONE){
            button(HudLayout.RESTART,UiSurface.Role.PRIMARY,input,reduced);
            button(HudLayout.RESUME,UiSurface.Role.DANGER,input,reduced);
            shapes.end();Gdx.gl.glDisable(GL20.GL_BLEND);batch.begin();
            centered(t(switch(input.pending()){case RESTART->"Restart battle?";case EXIT->"Leave battle?";case RULES->"Change rules?";default->"Paused";}),550,455,36,WHITE);
            fitCenter(t("Current battle progress will be lost."),550,411,25,496,FADED);
            if(session.evolutionStage()>0)fitCenter(t("Earlier battles and choices are saved."),550,384,21,496,FADED);
            centered(t("Cancel"),HudLayout.RESTART.centerX(),HudLayout.RESTART.centerY(),28,INK);
            fitCenter(t("Confirm"),HudLayout.RESUME.centerX(),HudLayout.RESUME.centerY(),28,188,INK);
            batch.end();return;
        }
        button(HudLayout.RESUME,paused||state==MatchState.VICTORY?UiSurface.Role.PRIMARY:
            state==MatchState.DEFEAT?UiSurface.Role.DANGER:UiSurface.Role.NEUTRAL,input,reduced);
        button(HudLayout.RESTART,UiSurface.Role.SECONDARY,input,reduced);
        if(paused && sandbox) {
            button(HudLayout.MODE_HALF,UiSurface.Role.SECONDARY,input,reduced);
            button(HudLayout.MENU_HALF,UiSurface.Role.SECONDARY,input,reduced);
        } else if(paused || hasNext) button(HudLayout.MODE_RESTART,UiSurface.Role.SECONDARY,input,reduced);
        if(input.offersRematch())button(HudLayout.REMATCH,UiSurface.Role.SECONDARY,input,reduced);
        if(paused&&input.hasTutorialToggle())button(HudLayout.TUTORIAL_HINTS,UiSurface.Role.SECONDARY,input,reduced);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        batch.begin();
        boolean evolution=session.evolutionStage()>0;
        boolean rated=session.rematch()==null&&state==MatchState.VICTORY&&!sandbox&&!evolution;
        typography.center(batch,t(paused?"Paused":state==MatchState.VICTORY?"Victory":state==MatchState.DEFEAT?"Defeat":"Draw"),
            550,(rated?462:paused&&evolution&&session.getWorld().biome()!=BiomeRule.NONE?453:444)+(paused||reduced?0:8*(1-VisualMotion.ease(age/.3f))),UiTypography.TITLE,496,color,true);
        if(rated){
            int stars=VisualMotion.revealedStars(sector!=null?Integer.bitCount(sector.medals(session)):level.stars(session.getTick()),age,reduced);
            centered(UiText.stars(stars),490,420,35,GOLD);
            centered(MenuScreen.preciseTime(VisualMotion.displayedTime(session.getTick(),age,reduced)),642,420,30,WHITE);
        }
        String description=sector!=null?(paused?BiomePresentation.objective(session.objective(),ui):state==MatchState.VICTORY?(session.objective().apex()?"Apex defeated":session.evolutionStage()>0||session.objective()==ExpeditionObjective.DUAL_RELAY?"Battle won":"Sector cleared"):state==MatchState.DEFEAT?(session.objective()==ExpeditionObjective.RELAY_HOLD&&session.expeditionHeldTicks()==Expedition.HOLD_TICKS?"Rival held the relay":"Battle lost"):"Both factions eliminated"):paused?(sandbox?"Practice":level.title())
            : state==MatchState.VICTORY && !sandbox
                ? (level.next()==null?"Campaign complete!":"Mission cleared.")
                : switch(state){case VICTORY->"Enemy forces eliminated";case DEFEAT->"You lost your last base and army";case DRAW->"Both factions eliminated";default->"";};
        if(session.front()!=null) description=FrontText.name(session.front(),ui)+"  /  "+FrontText.task(session.front(),ui);
        if(session.rematch()!=null){
            Rematch r=session.rematch();
            String scores=t("YOU")+" "+r.score(Faction.PLAYER)/20+" / "+t("RIVAL")+" "+r.score(Faction.ENEMY)/20+" "+t("sec");
            fitCenter(t(r.moving()?"Moving target":"Hold the base")+" · "+scores,550,397,23,496,GOLD);
        }else if(session.replayGoal()!=null){
            boolean ru=ui==UiText.RU;
            String line=ReplayJournal.progress(session,ui);
            if(replayResult<0)line=ru?"Цель выполнена, запись не удалась":"Goal met, could not save";
            else if(replayResult>0)line=(ru?"Цель выполнена  ":"Goal complete  ")+replayResult+"/2";
            else if(paused)line=(ru?"Для цели победи · ":"Win to earn · ")+line;
            else if(state!=MatchState.VICTORY)line=ru?"Для зачёта цели нужна победа":"Win to earn the goal";
            else line=(ru?"Ещё раз · ":"Try again · ")+line;
            fitCenter(line,550,rated?384:397,22,496,replayResult<0?ENEMY:GOLD);
        }else if(rated&&sector!=null){
            int medals=sector.medals(session);
            String result=(medals&2)!=0?t("Speed medal earned"):t("Win within")+" "+sector.speedSeconds()+" "+t("sec");
            result+=" / "+((medals&4)!=0?t("Trail medal earned"):t("Build a level II trail and win"));
            if(sector.number()==Expedition.COUNT&&hasNext)result=t("All 24 sectors cleared!");
            fitCenter(result,550,384,21,496,FADED);
         }else if(rated&&level!=null&&level==CampaignRegion.of(level).last()){
            String regionResult=t("Region conquered")+" · "+t(CampaignRegion.of(level).title());
            if(level.next()!=null)regionResult+=" / "+t("Next region")+" "+t(CampaignRegion.of(level.next()).title());
            else regionResult=t("Campaign complete!");
            fitCenter(regionResult,550,384,22,496,GOLD);
        }else if(rated&&level.stars(session.getTick())<3)
            fitCenter(t("3-star goal")+" ≤ "+MenuScreen.formatTime(level.goldSeconds()*20L),550,384,23,496,FADED);
        else if(evolution&&paused&&(session.getWorld().biome()!=BiomeRule.NONE||!session.getWorld().evolution().mutations().isEmpty())){
            boolean biomeActive=session.getWorld().biome()!=BiomeRule.NONE;
            float line=biomeActive?417:410;
            int lineStep=biomeActive?19:22;
            if(biomeActive){
                fitCenter(BiomePresentation.summary(session.getWorld().biome(),ui),550,line,20,496,GOLD);
                line-=lineStep;
            }
            for(var m:session.getWorld().evolution().mutations()){
                fitCenter(MutationPresentation.plus(m,ui)+" / "+MutationPresentation.minus(m,ui),550,line,20,496,FADED);
                line-=lineStep;
            }
        }else fitCenter(t(description),550,rated?384:397,23,496,FADED);
        if(paused){
            centered(t("Resume"),HudLayout.RESUME.centerX(),HudLayout.RESUME.centerY(),29,INK);
            centered(t("Restart"),HudLayout.RESTART.centerX(),HudLayout.RESTART.centerY(),29,WHITE);
            if(sandbox) {
                centered(t(session.getWorld().isLivingTrailsEnabled()?"Restart: Classic":"Restart: Trails"),HudLayout.MODE_HALF.centerX(),HudLayout.MODE_HALF.centerY(),23,WHITE);
                centered(t("Practice"),HudLayout.MENU_HALF.centerX(),HudLayout.MENU_HALF.centerY(),25,WHITE);
            } else centered(t(session.rematch()!=null?"Rematches":evolution?runBack(session):sector!=null?"Sectors":"Level select"),HudLayout.MODE_RESTART.centerX(),HudLayout.MODE_RESTART.centerY(),27,WHITE);
            if(input.hasTutorialToggle())fitCenter(t(input.tutorialShown()?"Hide tutorial hints":"Show tutorial hints"),HudLayout.TUTORIAL_HINTS.centerX(),HudLayout.TUTORIAL_HINTS.centerY(),27,425,WHITE);
        }else{
            String primary=evolution?t(state==MatchState.VICTORY&&session.evolutionStage()<session.evolutionStages()?"Next step":"Run summary"):
                hasNext?(sector!=null?(sector.number()==Expedition.COUNT?t("Colony"):t("Next sector")+" "+(sector.number()+1)):
                    level.next()==null?t("World map"):t("Next mission")):t(state==MatchState.VICTORY?"Replay":"Retry");
            if(hasNext&&level!=null&&level.next()!=null){
                fitCenter(primary,HudLayout.RESUME.centerX(),HudLayout.RESUME.centerY()+15,29,195,INK);
                fitCenter(t(level.next().title()),HudLayout.RESUME.centerX(),HudLayout.RESUME.centerY()-18,23,195,INK);
            }else fitCenter(primary,HudLayout.RESUME.centerX(),HudLayout.RESUME.centerY(),29,195,INK);
            centered(t(session.rematch()!=null?"Rematches":evolution?runBack(session):sector!=null?"Sectors":sandbox?"Practice":"Levels"),HudLayout.RESTART.centerX(),HudLayout.RESTART.centerY(),29,WHITE);
            if(input.offersRematch()){
                boolean moving=Rematch.route(level).size()>1;
                fitCenter(t(moving?"Rematch · moving target":"Rematch · hold the base"),550,94,26,421,GOLD);
            }
            if(hasNext){
                String replay=t(sector!=null?"Replay sector":"Replay mission");
                if(replayResult==1)replay=(ui==UiText.RU?"Повтор · ":"Replay · ")+ReplayJournal.label(ReplayGoal.forStage(level,1),ui);
                if(session.replayGoal()==null && level!=null && ReplayGoal.forStage(level,0)!=null
                        && firstReplay)
                    replay=(ui==UiText.RU?"Повтор · ":"Replay · ")+ReplayJournal.label(ReplayGoal.forStage(level,0),ui);
                fitCenter(replay,HudLayout.MODE_RESTART.centerX(),HudLayout.MODE_RESTART.centerY(),25,420,WHITE);
            }
            else if(!rated)centered(t("Time")+"  "+MenuScreen.formatTime(session.getTick()),550,218,25,FADED);
            if(!sandbox&&!warning.isEmpty())fitCenter(t(warning),550,169,18,500,ENEMY);
        }
        batch.end();
    }

    private static int countBases(BattleSession session, Faction faction) {
        int count = 0;
        for (Base base : session.getWorld().getBases()) if (base.getOwner() == faction) count++;
        return count;
    }

    private static Color factionColor(Faction faction) {
        return switch (faction) {
            case PLAYER -> PLAYER;
            case ENEMY -> ENEMY;
            case NEUTRAL -> NEUTRAL;
        };
    }

    private void button(HudLayout.Area a,UiSurface.Role role,BattleInputController input,boolean reduced) {
        surface.button(a,role,input.hovered(a),input.press(a,reduced),input.focused(a));
    }

    private void rounded(Color color,float x,float y,float w,float h,float radius){
        surface.fill(x,y,w,h,radius,color);
    }

    private String t(String en){return ui.t(en);}
    private void fitLeft(String s,float x,float y,float size,float width,Color color){
        typography.left(batch,s,x,y,size,width,color,false);
    }
    private void fitCenter(String s,float x,float y,float size,float width,Color color){
        typography.center(batch,s,x,y,size,width,color,false);
    }
    private void left(String s,float x,float top,float size,Color color){
        fitLeft(s,x,top,size,Float.MAX_VALUE,color);
    }
    private void centered(String s,float x,float y,float size,Color color){
        fitCenter(s,x,y,size,Float.MAX_VALUE,color);
    }

    @Override
    public void dispose() {
        typography.dispose();
        garrisonTypography.dispose();
        batch.dispose();
        shapes.dispose();
    }
}
