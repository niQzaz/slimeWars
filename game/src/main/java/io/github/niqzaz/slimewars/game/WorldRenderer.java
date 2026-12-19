package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Disposable;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import io.github.niqzaz.slimewars.campaign.TutorialGuide;
import io.github.niqzaz.slimewars.model.*;

import java.util.Locale;

/** Original "gel garden" geometry and a single readable bitmap-font atlas. State is read-only. */
final class WorldRenderer implements Disposable {
    private static final Color BG = Color.valueOf("0C1C24");
    private static final Color PANEL = Color.valueOf("162D36");
    private static final Color BOARD = Color.valueOf("10272E");
    private static final Color BORDER = Color.valueOf("35555B");
    private static final Color WHITE = Color.valueOf("F3F7F9");
    private static final Color FADED = Color.valueOf("A9BDC8");
    private static final Color PLAYER = Color.valueOf("83F1C0");
    private static final Color ENEMY = Color.valueOf("FF9C88");
    private static final Color NEUTRAL = Color.valueOf("C5BFE3");
    private static final Color INK = Color.valueOf("122733");
    private static final Color NURSERY=Color.valueOf("FFE4A6"), FORTRESS=Color.valueOf("D7C8FF"), RELAY=Color.valueOf("9EE6F2");

    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont(Gdx.files.classpath("ui/slime-ui.fnt"),
        Gdx.files.classpath("ui/slime-ui.png"), false);
    private final GlyphLayout layout = new GlyphLayout();
    private final GelArt art;
    private final UiText ui;
    private final Difficulty difficulty;
    private final SwarmRenderer swarms;
    private final BattleFxRenderer fxRenderer;
    private final Atmosphere atmosphere;
    private static final Color PANEL_TOP=Color.valueOf("2C464C"), PANEL_BOTTOM=Color.valueOf("0C1928");
    private static final Color PANEL_GLOW=Color.valueOf("476B6D"), GOLD=Color.valueOf("FFE4A6");
    private final TrailRenderer trails = new TrailRenderer();
    private static final DispatchShare[] SHARES = DispatchShare.values();

    WorldRenderer(GelArt art,UiText ui,Difficulty difficulty) {
        this.ui=ui;this.difficulty=difficulty;this.art=art; swarms=new SwarmRenderer(art);atmosphere=new Atmosphere(art);fxRenderer=new BattleFxRenderer(art);
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
    }

    void render(Camera camera, BattleSession session, String feedback, DispatchGesture gesture, ShareMenu menu,
                CampaignLevel level, TutorialGuide.Hint hint, boolean hasNext, String warning, BattleFx fx, boolean reducedMotion,GraphicsQuality quality,float resultAge,String frameSummary) {
        shapes.setProjectionMatrix(camera.combined);
        batch.setProjectionMatrix(camera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        float worldWidth = camera.viewportWidth;
        drawBackground(session, worldWidth);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        batch.begin();
        batch.setColor(Color.WHITE);
        Biome biome=session.expedition()==null?Biome.forLevel(level):Biome.values()[session.expedition().biomeIndex()];
        float boardLeft=HudLayout.left(worldWidth)+17;
        double clock = session.getTick() * .05 + session.getRenderOffsetSeconds();
        batch.setColor(.83f,.83f,.87f,1);
        art.floor(batch,biome,boardLeft,HudLayout.BOARD_BOTTOM+4,worldWidth-34,467);
        batch.setColor(1,1,1,1);
        atmosphere.draw(batch,biome,quality,reducedMotion,clock,boardLeft,HudLayout.BOARD_BOTTOM+4,worldWidth-34,467);
        batch.end();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        Base selected = session.getSelectedBase();
        boolean dragging = gesture != null && gesture.isDragging();
        Base source = dragging ? gesture.source() : selected;
        Base hover = dragging ? gesture.hover() : null;
        trails.prepare(session.getWorld(), source, hover, clock, reducedMotion);
        trails.draw(shapes, PLAYER, ENEMY, BOARD, clock, reducedMotion, quality);
        for (Army army : session.getWorld().getArmies()) drawRoute(army);
        LivingTrail preview = source != null && hover != null
            ? session.getWorld().getTrail(source.getId(), hover.getId()) : null;
        int bonus = preview != null && preview.owner() == Faction.PLAYER ? preview.speedBonusPercent() : 0;
        boolean boosted = bonus > 0;
        if (hint!=null && !dragging && session.getState()==MatchState.RUNNING && !session.isPaused())
            drawTutorialCue(session,hint,reducedMotion?0:clock);
        if (dragging) drawGesture(gesture, worldWidth, boosted);
        for (Base base : session.getWorld().getBases())
            drawBaseSelection(base,source!=null && base.getId()==source.getId(),hover!=null&&hover.getId()==base.getId());
        if(session.expedition()!=null&&session.expedition().control()){
            Position p=session.getWorld().getBase(session.expedition().targetId()).getPosition();
            float x=(float)p.x(),y=(float)p.y();
            shapes.setColor(GOLD);
            for(int dx=-1;dx<=1;dx+=2)for(int dy=-1;dy<=1;dy+=2){
                shapes.rect(x+dx*54-(dx>0?14:0),y+dy*54-2,14,4);
                shapes.rect(x+dx*54-2,y+dy*54-(dy>0?14:0),4,14);
            }
            shapes.setColor(BOARD);shapes.rect(x-48,y+60,96,7);
            shapes.setColor(factionColor(session.expeditionHolder()));
            shapes.rect(x-48,y+60,96*session.expeditionHeldTicks()/(float)Expedition.HOLD_TICKS,7);
        }
        drawShareMenuShapes(session, menu, worldWidth);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        batch.begin();
        batch.setColor(Color.WHITE);
        fxRenderer.draw(batch,fx,clock,reducedMotion,quality);
        for(Base base:session.getWorld().getBases())drawBaseGlow(base,clock,reducedMotion);
        batch.setColor(1,1,1,1);
        for(Base base:session.getWorld().getBases())drawBaseSprite(base,fx,clock,reducedMotion);
        swarms.draw(batch, session,reducedMotion,quality);
        if(!reducedMotion)for(Base base:session.getWorld().getBases())drawProduction(base);
        batch.setColor(1,1,1,1);
        // All role badges are drawn in one bounded pass, above the faction sprites.
        if(level==null || level.hasSpecializations()) {
            batch.end();
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapes.begin(ShapeRenderer.ShapeType.Filled);
            for(Base base:session.getWorld().getBases())drawRoleBadge(base);
            shapes.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
            batch.begin();
            batch.setColor(1,1,1,1);
        }
        drawHeader(session, worldWidth, level,fx,clock,reducedMotion,frameSummary);
        for (Base base : session.getWorld().getBases()) {
            Position p = base.getPosition();
            String number = Integer.toString(base.getGarrison());
            centered(number, (float)p.x(), (float)p.y() - 1, number.length() > 6 ? 14 : number.length()>4?19:number.length()>3?23:number.length()==3?29:36, WHITE);
            centered(switch (base.getOwner()) {
                case PLAYER -> ui==UiText.RU?"С":"P";
                case ENEMY -> ui==UiText.RU?"В":"E";
                case NEUTRAL -> ui==UiText.RU?"Н":"N";
            } + base.getId() + (base.getOwner() == Faction.NEUTRAL ? "" : (ui==UiText.RU?"  У":"  L") + base.getLevel().getNumber()),
                (float)p.x(), (float)p.y() - 54, 22, FADED);
            if(base.getRole()!=BaseRole.STANDARD)
                fitCenter(BaseRolePresentation.name(base.getRole(),ui),(float)p.x(),(float)p.y()-77,18,142,roleColor(base.getRole()));
        }
        for (TrailRenderer.Visual v : trails.visuals()) {
            if (v.label() != null) {
                centered("+"+v.trail().speedBonusPercent()+"% " + v.secondsLeft()+(ui==UiText.RU?"с":"s"), v.label().x(), v.label().y()+1,
                    19, v.highlighted() ? WHITE : factionColor(v.trail().owner()));
            }
        }
        drawFooter(session, feedback, worldWidth, dragging ? gesture : null, menu, bonus, hint,level==null || level.hasSpecializations());
        drawShareMenuText(session, menu, worldWidth);
        batch.end();
        if (session.isPaused() || session.getState() != MatchState.RUNNING) drawOverlay(session, worldWidth, level, hasNext, warning,resultAge,reducedMotion);
    }

    private void drawTutorialCue(BattleSession session,TutorialGuide.Hint hint,double clock) {
        Base from=session.getWorld().getBase(hint.sourceId()),to=session.getWorld().getBase(hint.targetId());
        if(from==null||to==null||from==to||from.getOwner()!=Faction.PLAYER)return;
        Position a=from.getPosition(),b=to.getPosition();
        float dx=(float)(b.x()-a.x()),dy=(float)(b.y()-a.y()),len=(float)Math.hypot(dx,dy);
        if(len<112)return;
        float ux=dx/len,uy=dy/len;
        float pulse=(float)(.6+.25*Math.sin(clock*4));
        shapes.setColor(PLAYER.r,PLAYER.g,PLAYER.b,pulse);
        for(float d=62;d<len-65;d+=33) {
            float x=(float)a.x()+ux*d,y=(float)a.y()+uy*d;
            shapes.triangle(x+ux*7,y+uy*7,x-ux*5-uy*5,y-uy*5+ux*5,x-ux*5+uy*5,y-uy*5-ux*5);
        }
        for(Base base:new Base[]{from,to}) {
            float x=(float)base.getPosition().x(),y=(float)base.getPosition().y();
            for(int i=0;i<4;i++) {
                double ang=Math.toRadians(i*90+45);
                float cx=(float)Math.cos(ang),cy=(float)Math.sin(ang);
                shapes.rectLine(x+cx*50-cy*8,y+cy*50+cx*8,x+cx*58,y+cy*58,3);
                shapes.rectLine(x+cx*58,y+cy*58,x+cx*50+cy*8,y+cy*50-cx*8,3);
            }
        }
    }

    private void drawBackground(BattleSession session, float worldWidth) {
        float left = HudLayout.left(worldWidth), right = HudLayout.right(worldWidth);
        rect(BG, left, 0, worldWidth, 700);
        glass(left+12,598,worldWidth-24,94);
        glass(left+12,8,worldWidth-24,99);
        rounded(BORDER, left+12, HudLayout.BOARD_BOTTOM, worldWidth-24, 475, 15);
        rounded(BOARD, left+14, HudLayout.BOARD_BOTTOM + 2, worldWidth-28, 471, 13);
        // A thin panel highlight is separate from the subdued floor texture.
        rect(BORDER,left+30,687,worldWidth-60,1.2f);
        rect(BORDER,left+30,103,worldWidth-60,1.2f);
        button(HudLayout.pause(worldWidth), BORDER, false);
        rounded(PLAYER, left+worldWidth*.273f, 625, 7, 45, 3);
        rounded(ENEMY, left+worldWidth*.445f, 625, 7, 45, 3);
        rounded(NEUTRAL, left+worldWidth*.618f, 625, 7, 45, 3);
    }

    private void drawRoute(Army army) {
        Position from = army.getPosition(), to = army.getTargetPosition();
        float x = (float)from.x(), y = (float)from.y();
        float dx = (float)(to.x()-x), dy = (float)(to.y()-y);
        float distance = (float)Math.hypot(dx, dy);
        if (distance < 1f) return;
        Color color = factionColor(army.getOwner());
        shapes.setColor(color.r, color.g, color.b, 0.15f);
        for (float d = 0; d < distance; d += 24f) {
            float end = Math.min(d+10f, distance);
            shapes.rectLine(x+dx*d/distance, y+dy*d/distance,
                x+dx*end/distance, y+dy*end/distance, 1.6f);
        }
    }

    private void drawGesture(DispatchGesture gesture, float worldWidth, boolean boosted) {
        Position start = gesture.source().getPosition();
        Base target = gesture.hover();
        Position end = target == null ? gesture.cursor() : target.getPosition();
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

    private void drawShareMenuShapes(BattleSession session, ShareMenu menu, float width) {
        if (session.getState() != MatchState.RUNNING || session.isPaused()) return;
        HudLayout.Circle main = HudLayout.shareToggle(width);
        float eased = menu.easedProgress();
        if (menu.isVisible()) {
            shapes.setColor(PLAYER.r, PLAYER.g, PLAYER.b, .13f * eased);
            shapes.rectLine(main.x()-420*eased, main.y(), main.x(), main.y(), 9);
            for (DispatchShare share : SHARES) {
                HudLayout.Circle c = HudLayout.shareOption(width, share.ordinal(), eased);
                shapes.setColor(PLAYER.r, PLAYER.g, PLAYER.b, .18f);
                shapes.circle(c.x(), c.y(), c.radius()+4, 36);
                shapes.setColor(PLAYER);
                shapes.circle(c.x(), c.y(), c.radius(), 36);
                if (share != session.getShare()) {
                    shapes.setColor(BOARD);
                    shapes.circle(c.x(), c.y(), c.radius()-2.5f, 36);
                    shapes.setColor(PLAYER.r,PLAYER.g,PLAYER.b,.14f);shapes.circle(c.x(),c.y()+4,c.radius()-7,24);
                }
            }
        }
        shapes.setColor(PLAYER.r, PLAYER.g, PLAYER.b, .16f);
        shapes.circle(main.x(), main.y(), main.radius()+5, 40);
        shapes.setColor(PLAYER);
        shapes.circle(main.x(), main.y(), main.radius(), 40);
        shapes.setColor(menu.isOpen() ? BOARD : INK);
        shapes.circle(main.x(), main.y(), main.radius()-3.5f, 40);
        shapes.setColor(PLAYER.r,PLAYER.g,PLAYER.b,.15f);shapes.circle(main.x(),main.y()+7,main.radius()-9,32);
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
        centered(t("SEND"), main.x(), main.y()+17, 15, PLAYER);
        centered(session.getShare().getPercent()+"%", main.x(), main.y()-9, 29, WHITE);
    }

    private void drawBaseSelection(Base base,boolean selected,boolean hovered) {
        if(!selected&&!hovered)return;
        float x=(float)base.getPosition().x(),y=(float)base.getPosition().y();
        Color faction=factionColor(base.getOwner());
        shapes.setColor(faction.r,faction.g,faction.b,.18f);
        shapes.circle(x,y,56,40);
        shapes.setColor(WHITE.r,WHITE.g,WHITE.b,.88f);
        for(int i=0;i<32;i++){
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

    private void drawBaseGlow(Base base,double clock,boolean reduced) {
        Color color=factionColor(base.getOwner());
        float size=VisualMotion.colonySize(base.getLevel().getNumber())*1.35f;
        batch.setColor(color.r,color.g,color.b,.28f*VisualMotion.pulse(clock,base.getId(),reduced));
        batch.draw(art.glow(),(float)base.getPosition().x()-size/2,(float)base.getPosition().y()-size/2,size,size);
    }
    private void drawBaseSprite(Base base,BattleFx fx,double clock,boolean reduced) {
        Position p=base.getPosition();
        float size=VisualMotion.colonySize(base.getLevel().getNumber());
        float scale=VisualMotion.pulse(clock,base.getId(),reduced),w=scale,h=scale;
        BattleFx.Cue cue=fx.cueFor(base.getId());
        if(cue!=null&&!reduced){
            float t=(float)cue.progress(clock);
            float impact=(float)Math.sin(t*Math.PI)*(1-t);
            if(cue.kind()==BattleFx.Kind.IMPACT){w+=impact*.19f;h-=impact*.16f;}
            else{w+=impact*.15f;h+=impact*.20f;}
        }
        batch.draw(art.nest(base.getOwner(),base.getLevel().getNumber()),(float)p.x()-size*w/2,(float)p.y()-size*h/2,size*w,size*h);
    }
    private void drawProduction(Base base){
        if(base.getProductionRate()<=0)return;
        float progress=(float)base.getProductionProgress();
        float emerge=VisualMotion.ease(progress);
        float size=11+10*emerge;
        batch.setColor(1,1,1,.18f+.65f*emerge);
        float angle=base.getId()*1.8f;
        batch.draw(art.slime(base.getOwner(),base.getId()),(float)base.getPosition().x()+(float)Math.cos(angle)*39-size/2,
            (float)base.getPosition().y()+24+emerge*13-size/2,size,size);
    }

    private void drawHeader(BattleSession session, float worldWidth, CampaignLevel level,BattleFx fx,double clock,boolean reduced,String frameSummary) {
        float left = HudLayout.left(worldWidth), right = HudLayout.right(worldWidth);
        Expedition sector=session.expedition();
        fitLeft(sector!=null?t("Sector")+" "+sector.number():level==null?"SLIMEWARS":t(Biome.forLevel(level).title),left+29,664,30,worldWidth*.273f-42,WHITE);
        String subtitle=level!=null?String.format(Locale.ROOT,"%02d / %s",level.ordinal()+1,level.isTutorial()?t("TRAINING"):ui.difficulty(difficulty))
            :t(session.getWorld().isLivingTrailsEnabled()?"TRAILS":"CLASSIC")+" / "+ui.difficulty(difficulty);
        if(sector!=null){
            subtitle=sector.control()?t("Relay")+": "+(session.expeditionHolder()==Faction.PLAYER?t("YOU"):session.expeditionHolder()==Faction.ENEMY?t("RIVAL"):t("FREE"))
                +" "+session.expeditionHeldTicks()/20+"/20 "+t("sec"):
                t("Total conquest")+" / "+ui.difficulty(difficulty);
        }
        fitLeft(subtitle,left+30,629,22,worldWidth*.273f-45,sector!=null&&sector.control()?GOLD:FADED);
        counter(t("YOU"), countBases(session, Faction.PLAYER), left+worldWidth*.273f+18, PLAYER,counterPulse(fx,Faction.PLAYER,clock,reduced));
        counter(t("RIVAL"), countBases(session, Faction.ENEMY), left+worldWidth*.445f+18, ENEMY,counterPulse(fx,Faction.ENEMY,clock,reduced));
        counter(t("FREE"), countBases(session, Faction.NEUTRAL), left+worldWidth*.618f+18, NEUTRAL,counterPulse(fx,Faction.NEUTRAL,clock,reduced));
        long seconds = session.getTick()/20;
        centered(String.format(Locale.ROOT, "%02d:%02d", seconds/60, seconds%60), right-230, 647, 29, WHITE);
        fitCenter(frameSummary.isEmpty()?t("TIME"):frameSummary,right-230,622,20,145,FADED);
        HudLayout.Area pause = HudLayout.pause(worldWidth);
        centered(t("PAUSE"), pause.centerX(), pause.centerY(), 28, WHITE);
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

    private void drawFooter(BattleSession session, String feedback, float worldWidth,
                            DispatchGesture gesture, ShareMenu menu, int bonus, TutorialGuide.Hint tutorial,boolean specialized) {
        float left = HudLayout.left(worldWidth), right = HudLayout.right(worldWidth);
        Base selected = session.getSelectedBase();
        Base source = gesture == null ? selected : gesture.source();
        if (source != null) {
            fitLeft((specialized?BaseRolePresentation.name(source.getRole(),ui):t("Base"))+" "+source.getId()+(ui==UiText.RU?"  -  У":"  -  L")+source.getLevel().getNumber()
                +"  /  "+source.getGarrison()+" "+t("slimes"),left+30,80,31,worldWidth-445,WHITE);
            BaseLevel next = source.getLevel().next();
            String rate = String.format(Locale.ROOT, "%.2f/%s", source.getProductionRate(),ui==UiText.RU?"с":"s");
            Base info=gesture!=null&&gesture.hover()!=null?gesture.hover():source;
            String detail="+"+rate+"  |  "+(next==null?t("Max level"):t("Next level: ")+next.getThreshold());
            if(specialized&&info.getRole()!=BaseRole.STANDARD)
                detail=BaseRolePresentation.effect(info.getRole(),ui,session.getWorld().isLivingTrailsEnabled())+"  |  "+detail;
            fitLeft(detail,left+30,39,25,worldWidth-445,PLAYER);
            if (!menu.isVisible()) {
                String amount=t(gesture!=null?"Release to send ":"Send ")+session.sendSizeFrom(source);
                fitCenter(amount,right-250,bonus>0?73:58,28,225,WHITE);
                if (bonus>0) fitCenter((ui==UiText.RU?"ТРОПА +":"TRAIL +")+bonus+"%", right-250, 37, 20, 225, PLAYER);
            }
        } else {
            fitLeft(t(session.expedition()!=null?(session.expedition().control()?"Hold the golden relay for 20 seconds.":"Eliminate all enemy bases and armies."):tutorial==null?feedback:tutorial.title()), left+30, 80, 30, worldWidth-(menu.isVisible()?555:150),WHITE);
            String hint = menu.isOpen() ? "Choose how much to send"
                : tutorial!=null? tutorial.detail()
                : trails.hasPlayerTrail() ? "Gel trail: send 6+ slimes again to upgrade"
                : "Tap the send circle to change the share";
            if(specialized&&tutorial==null&&!menu.isVisible()&&!trails.hasPlayerTrail())
                hint=BaseRolePresentation.legend(ui,session.getWorld().isLivingTrailsEnabled());
            if(session.expedition()!=null&&!menu.isVisible())
                hint=session.expeditionTrailMastered()?"Trail medal ready: win to claim":"Build a level II trail and win";
            fitLeft(t(hint),left+30,39,tutorial==null?25:22,worldWidth-(menu.isVisible()?555:150),FADED);
        }
    }

    private void drawOverlay(BattleSession session, float worldWidth, CampaignLevel level, boolean hasNext, String warning,float age,boolean reduced) {
        MatchState state=session.getState();
        Expedition sector=session.expedition();
        boolean paused=state==MatchState.RUNNING && session.isPaused(), sandbox=level==null&&sector==null;
        Color color=paused?WHITE:state==MatchState.VICTORY?PLAYER:state==MatchState.DEFEAT?ENEMY:NEUTRAL;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(.025f,.045f,.07f,.83f);
        shapes.rect(HudLayout.left(worldWidth),0,worldWidth,700);
        rounded(BORDER,280,149,540,347,24);
        glass(283,152,534,341);
        button(HudLayout.RESUME,paused?PLAYER:color,true);
        button(HudLayout.RESTART,BORDER,false);
        if(paused && sandbox) {
            button(HudLayout.MODE_HALF,BORDER,false);
            button(HudLayout.MENU_HALF,BORDER,false);
        } else if(paused || hasNext) button(HudLayout.MODE_RESTART,BORDER,false);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        batch.begin();
        boolean rated=state==MatchState.VICTORY&&!sandbox;
        centered(t(paused?"Paused":state==MatchState.VICTORY?"Victory":state==MatchState.DEFEAT?"Defeat":"Draw"),550,(rated?462:444)+(paused||reduced?0:12*(1-VisualMotion.ease(age/.3f))),49,color);
        if(rated){
            int stars=VisualMotion.revealedStars(sector!=null?Integer.bitCount(sector.medals(session)):level.stars(session.getTick()),age,reduced);
            centered(UiText.stars(stars),490,420,35,GOLD);
            centered(MenuScreen.preciseTime(VisualMotion.displayedTime(session.getTick(),age,reduced)),642,420,30,WHITE);
        }
        String description=sector!=null?(paused?(sector.control()?"Hold the relay":"Total conquest"):state==MatchState.VICTORY?"Sector cleared":state==MatchState.DEFEAT?(sector.control()&&session.expeditionHeldTicks()==Expedition.HOLD_TICKS?"Rival held the relay":"Battle lost"):"Both factions eliminated"):paused?(sandbox?"Skirmish":level.title())
            : state==MatchState.VICTORY && !sandbox
                ? (level.next()==null?"Campaign complete!":"Mission cleared.")
                : switch(state){case VICTORY->"Enemy forces eliminated";case DEFEAT->"You lost your last base and army";case DRAW->"Both factions eliminated";default->"";};
        if(rated&&sector!=null){
            int medals=sector.medals(session);
            String result=(medals&2)!=0?t("Speed medal earned"):t("Win within")+" "+sector.speedSeconds()+" "+t("sec");
            result+=" / "+((medals&4)!=0?t("Trail medal earned"):t("Build a level II trail and win"));
            fitCenter(result,550,384,21,496,FADED);
        }else if(rated&&level.stars(session.getTick())<3)
            fitCenter(t("3-star goal")+" ≤ "+MenuScreen.formatTime(level.goldSeconds()*20L),550,384,23,496,FADED);
        else fitCenter(t(description),550,rated?384:397,23,496,FADED);
        if(paused){
            centered(t("Resume"),HudLayout.RESUME.centerX(),HudLayout.RESUME.centerY(),29,INK);
            centered(t("Restart"),HudLayout.RESTART.centerX(),HudLayout.RESTART.centerY(),29,WHITE);
            if(sandbox) {
                centered(t(session.getWorld().isLivingTrailsEnabled()?"Restart: Classic":"Restart: Trails"),HudLayout.MODE_HALF.centerX(),HudLayout.MODE_HALF.centerY(),23,WHITE);
                centered(t("Home"),HudLayout.MENU_HALF.centerX(),HudLayout.MENU_HALF.centerY(),25,WHITE);
            } else centered(t(sector!=null?"Expeditions":"Level select"),HudLayout.MODE_RESTART.centerX(),HudLayout.MODE_RESTART.centerY(),27,WHITE);
        }else{
            centered(t(hasNext?"Next level":state==MatchState.VICTORY?"Replay":"Retry"),HudLayout.RESUME.centerX(),HudLayout.RESUME.centerY(),29,INK);
            centered(t(sector!=null?"Expeditions":sandbox?"Home":"Levels"),HudLayout.RESTART.centerX(),HudLayout.RESTART.centerY(),29,WHITE);
            if(hasNext)centered(t("Replay mission"),HudLayout.MODE_RESTART.centerX(),HudLayout.MODE_RESTART.centerY(),25,WHITE);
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

    private void glass(float x,float y,float w,float h){
        rounded(BORDER,x,y,w,h,14);
        rounded(PANEL_BOTTOM,x+2,y+2,w-4,h-4,12);
        shapes.rect(x+11,y+4,w-22,h-8,PANEL_BOTTOM,PANEL_BOTTOM,PANEL_TOP,PANEL_TOP);
        rect(PANEL_GLOW,x+17,y+h-5,w-34,1.3f);
    }

    private void button(HudLayout.Area a, Color color, boolean filled) {
        rounded(color, a.x(), a.y(), a.width(), a.height(), 14);
        if (!filled) rounded(BOARD, a.x()+2, a.y()+2, a.width()-4, a.height()-4, 12);
    }

    private void rounded(Color color, float x, float y, float w, float h, float radius) {
        shapes.setColor(color);
        shapes.rect(x+radius,y,w-radius*2,h);
        shapes.rect(x,y+radius,w,h-radius*2);
        shapes.circle(x+radius,y+radius,radius,20);
        shapes.circle(x+w-radius,y+radius,radius,20);
        shapes.circle(x+radius,y+h-radius,radius,20);
        shapes.circle(x+w-radius,y+h-radius,radius,20);
    }

    private void rect(Color color,float x,float y,float w,float h) {
        shapes.setColor(color);
        shapes.rect(x,y,w,h);
    }

    private String t(String en){return ui.t(en);}
    private float fitted(String s,float size,float width){
        font.getData().setScale(size/40f);layout.setText(font,s);
        return layout.width>width?size*width/layout.width:size;
    }
    private void fitLeft(String s,float x,float y,float size,float width,Color color){left(s,x,y,fitted(s,size,width),color);}
    private void fitCenter(String s,float x,float y,float size,float width,Color color){centered(s,x,y,fitted(s,size,width),color);}
    private void left(String text,float x,float top,float size,Color color) {
        font.getData().setScale(size/40f);
        font.setColor(color);
        font.draw(batch,text,x,top);
    }

    private void centered(String text,float x,float y,float size,Color color) {
        font.getData().setScale(size/40f);
        font.setColor(color);
        layout.setText(font,text);
        font.draw(batch,layout,x-layout.width/2,y+layout.height/2);
    }

    @Override
    public void dispose() {
        font.dispose();
        batch.dispose();
        shapes.dispose();
    }
}
