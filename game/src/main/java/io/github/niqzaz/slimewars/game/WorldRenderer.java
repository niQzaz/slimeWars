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
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import io.github.niqzaz.slimewars.campaign.TutorialGuide;
import io.github.niqzaz.slimewars.model.*;

import java.util.Locale;
import java.util.HashMap;
import java.util.Map;

/** Original "gel garden" geometry and a single readable bitmap-font atlas. State is read-only. */
final class WorldRenderer implements Disposable {
    private static final Color BG = Color.valueOf("101A27");
    private static final Color PANEL = Color.valueOf("1C2A3A");
    private static final Color BOARD = Color.valueOf("142331");
    private static final Color BORDER = Color.valueOf("34485A");
    private static final Color GRID = Color.valueOf("1B2C3B");
    private static final Color WHITE = Color.valueOf("F3F7F9");
    private static final Color FADED = Color.valueOf("A9BDC8");
    private static final Color PLAYER = Color.valueOf("73E9BA");
    private static final Color ENEMY = Color.valueOf("FF9588");
    private static final Color NEUTRAL = Color.valueOf("B8B8D3");
    private static final Color INK = Color.valueOf("122733");
    private static final Color SHADOW = Color.valueOf("0C1722");

    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont(Gdx.files.classpath("ui/slime-ui.fnt"),
        Gdx.files.classpath("ui/slime-ui.png"), false);
    private final GlyphLayout layout = new GlyphLayout();
    private final SwarmRenderer swarms = new SwarmRenderer();
    private final TrailRenderer trails = new TrailRenderer();
    private static final DispatchShare[] SHARES = DispatchShare.values();
    private final Map<Integer, Pulse> pulses = new HashMap<>();
    private GameWorld lastWorld;
    private record Pulse(long serial, double time, Faction faction) {}

    WorldRenderer() {
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
    }

    void render(Camera camera, BattleSession session, String feedback, DispatchGesture gesture, ShareMenu menu,
                CampaignLevel level, TutorialGuide.Hint hint, boolean hasNext, String warning) {
        shapes.setProjectionMatrix(camera.combined);
        batch.setProjectionMatrix(camera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        float worldWidth = camera.viewportWidth;
        drawBackground(session, worldWidth);
        if (lastWorld != session.getWorld()) {
            pulses.clear();
            lastWorld = session.getWorld();
        }
        double clock = session.getTick() * .05 + session.getRenderOffsetSeconds();
        Base selected = session.getSelectedBase();
        boolean dragging = gesture != null && gesture.isDragging();
        Base source = dragging ? gesture.source() : selected;
        Base hover = dragging ? gesture.hover() : null;
        trails.prepare(session.getWorld(), source, hover);
        trails.draw(shapes, PLAYER, ENEMY, BOARD, clock);
        for (Army army : session.getWorld().getArmies()) drawRoute(army);
        boolean boosted = source != null && hover != null
            && session.getWorld().hasTrail(Faction.PLAYER, source.getId(), hover.getId());
        if (hint!=null && !dragging && session.getState()==MatchState.RUNNING && !session.isPaused())
            drawTutorialCue(session,hint,clock);
        if (dragging) drawGesture(gesture, worldWidth, boosted);
        for (Base base : session.getWorld().getBases()) {
            drawArrivalPulse(base, clock);
            drawBase(base, source != null && base.getId() == source.getId(),
                hover != null && hover.getId() == base.getId());
        }
        drawShareMenuShapes(session, menu, worldWidth);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        batch.begin();
        swarms.draw(batch, session);
        drawHeader(session, worldWidth, level);
        for (Base base : session.getWorld().getBases()) {
            Position p = base.getPosition();
            String number = Integer.toString(base.getGarrison());
            centered(number, (float)p.x(), (float)p.y() - 5, number.length() > 3 ? 22 : number.length() == 3 ? 31 : 40, WHITE);
            centered(switch (base.getOwner()) {
                case PLAYER -> "P";
                case ENEMY -> "E";
                case NEUTRAL -> "N";
            } + base.getId() + (base.getOwner() == Faction.NEUTRAL ? "" : "  L" + base.getLevel().getNumber()),
                (float)p.x(), (float)p.y() - 54, 22, FADED);
        }
        for (TrailRenderer.Visual v : trails.visuals()) {
            if (v.label() != null) {
                centered("+25% " + v.secondsLeft()+"s", v.label().x(), v.label().y()+1,
                    19, v.highlighted() ? WHITE : factionColor(v.trail().owner()));
            }
        }
        drawFooter(session, feedback, worldWidth, dragging ? gesture : null, menu, boosted, hint);
        drawShareMenuText(session, menu, worldWidth);
        batch.end();
        if (session.isPaused() || session.getState() != MatchState.RUNNING) drawOverlay(session, worldWidth, level, hasNext, warning);
    }

    private void drawTutorialCue(BattleSession session,TutorialGuide.Hint hint,double clock) {
        Base from=session.getWorld().getBase(hint.sourceId()),to=session.getWorld().getBase(hint.targetId());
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
        rounded(PANEL, left+12, 598, worldWidth-24, 94, 15);
        rounded(PANEL, left+12, 8, worldWidth-24, 99, 15);
        rounded(BORDER, left+12, HudLayout.BOARD_BOTTOM, worldWidth-24, 475, 15);
        rounded(BOARD, left+14, HudLayout.BOARD_BOTTOM + 2, worldWidth-28, 471, 13);
        // Faint, low-density grid. No per-frame textures or particle emitters.
        for (float x = left+43; x < right-30; x += 56) {
            for (int y = 139; y < 570; y += 56) {
                shapes.setColor(GRID);
                shapes.circle(x, y, 1.8f, 8);
            }
        }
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

    private void drawArrivalPulse(Base base, double clock) {
        long serial = base.getArrivalSerial();
        if (serial == 0) return;
        Pulse pulse = pulses.get(base.getId());
        if (pulse == null || serial != pulse.serial()) {
            pulse = new Pulse(serial, clock, base.getLastArrivalFaction());
            pulses.put(base.getId(), pulse);
        }
        float t = (float)((clock - pulse.time()) / .32);
        if (t < 0 || t >= 1) return;
        Color color = factionColor(pulse.faction());
        shapes.setColor(color.r, color.g, color.b, .28f * (1-t));
        shapes.circle((float)base.getPosition().x(), (float)base.getPosition().y(), 49 + 21*t, 40);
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
                }
            }
        }
        shapes.setColor(PLAYER.r, PLAYER.g, PLAYER.b, .16f);
        shapes.circle(main.x(), main.y(), main.radius()+5, 40);
        shapes.setColor(PLAYER);
        shapes.circle(main.x(), main.y(), main.radius(), 40);
        shapes.setColor(menu.isOpen() ? BOARD : INK);
        shapes.circle(main.x(), main.y(), main.radius()-3.5f, 40);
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
        centered("SEND", main.x(), main.y()+17, 15, PLAYER);
        centered(session.getShare().getPercent()+"%", main.x(), main.y()-9, 29, WHITE);
    }

    private void drawBase(Base base, boolean selected, boolean hovered) {
        float x = (float)base.getPosition().x(), y = (float)base.getPosition().y();
        Color faction = factionColor(base.getOwner());
        int sides = switch (base.getOwner()) {
            case PLAYER -> 36;
            case ENEMY -> 4;
            case NEUTRAL -> 6;
        };
        int level = base.getLevel().getNumber();
        shapes.setColor(faction.r, faction.g, faction.b, selected || hovered ? 0.25f : 0.09f);
        shapes.circle(x, y, 49, sides);
        // Additional outline segments make upgrades visible without relying on color alone.
        if (base.getOwner() != Faction.NEUTRAL) {
            for (int i = 1; i < level; i++) {
                shapes.setColor(faction);
                shapes.circle(x, y, 42 + i*2.7f, sides);
                shapes.setColor(BOARD);
                shapes.circle(x, y, 40.7f + i*2.7f, sides);
            }
        }
        shapes.setColor(SHADOW);
        shapes.circle(x, y-3, 43, sides);
        if (selected || hovered) {
            shapes.setColor(WHITE);
            shapes.circle(x, y, 44, sides);
            shapes.setColor(BOARD);
            shapes.circle(x, y, 40, sides);
        }
        shapes.setColor(faction);
        shapes.circle(x, y, 37, sides);
        shapes.setColor(INK);
        shapes.circle(x, y, 33, sides);
        shapes.setColor(faction.r, faction.g, faction.b, 0.19f);
        shapes.circle(x, y, 30, sides);
        shapes.setColor(faction);
        shapes.ellipse(x-14, y+14, 9, 6, 16);
        shapes.ellipse(x+5, y+14, 9, 6, 16);
        if (base.getOwner() != Faction.NEUTRAL) {
            for (int i = 0; i < level; i++) {
                shapes.circle(x + (i-(level-1)/2f)*9, y-24, 2.5f, 10);
            }
        }
    }

    private void drawHeader(BattleSession session, float worldWidth, CampaignLevel level) {
        float left = HudLayout.left(worldWidth), right = HudLayout.right(worldWidth);
        left("SLIMEWARS", left+29, 664, 34, WHITE);
        left(level!=null?String.format(Locale.ROOT,"%02d / %s",level.ordinal()+1,level.difficulty())
            :session.getWorld().isLivingTrailsEnabled() ? "TRAILS  /  VS AI" : "CLASSIC  /  VS AI",
            left+30, 629, 22, FADED);
        counter("YOU", countBases(session, Faction.PLAYER), left+worldWidth*.273f+18, PLAYER);
        counter("RIVAL", countBases(session, Faction.ENEMY), left+worldWidth*.445f+18, ENEMY);
        counter("FREE", countBases(session, Faction.NEUTRAL), left+worldWidth*.618f+18, NEUTRAL);
        long seconds = session.getTick()/20;
        centered(String.format(Locale.ROOT, "%02d:%02d", seconds/60, seconds%60), right-230, 647, 29, WHITE);
        centered("TIME", right-230, 622, 20, FADED);
        HudLayout.Area pause = HudLayout.pause(worldWidth);
        centered("PAUSE", pause.centerX(), pause.centerY(), 28, WHITE);
    }

    private void counter(String name, int count, float x, Color color) {
        left(name, x, 667, 22, color);
        left(count + (count == 1 ? " base" : " bases"), x, 637, 28, WHITE);
    }

    private void drawFooter(BattleSession session, String feedback, float worldWidth,
                            DispatchGesture gesture, ShareMenu menu, boolean boosted, TutorialGuide.Hint tutorial) {
        float left = HudLayout.left(worldWidth), right = HudLayout.right(worldWidth);
        Base selected = session.getSelectedBase();
        Base source = gesture == null ? selected : gesture.source();
        if (source != null) {
            left("Base " + source.getId() + "  -  L" + source.getLevel().getNumber()
                + "  /  " + source.getGarrison() + " slimes", left+30, 80, 31, WHITE);
            BaseLevel next = source.getLevel().next();
            String rate = String.format(Locale.ROOT, "%s/s", source.getProductionRate());
            left("+" + rate + (next == null ? "  |  Max level" : "  |  Next level: " + next.getThreshold()),
                left+30, 39, 25, PLAYER);
            if (!menu.isVisible()) {
                String amount = (gesture != null ? "Release to send " : "Send ") + session.sendSizeFrom(source);
                centered(amount, right-250, boosted ? 73 : 58, 28, WHITE);
                if (boosted) centered("TRAIL +25% SPEED", right-250, 37, 20, PLAYER);
            }
        } else {
            left(tutorial==null?feedback:tutorial.title(), left+30, 80, 30, WHITE);
            String hint = menu.isOpen() ? "Choose how much to send"
                : tutorial!=null? tutorial.detail()
                : trails.hasPlayerTrail() ? "Gel trail: send again for +25% speed"
                : "Tap the send circle to change the share";
            left(hint, left+30, 39, tutorial==null?25:22, FADED);
        }
    }

    private void drawOverlay(BattleSession session, float worldWidth, CampaignLevel level, boolean hasNext, String warning) {
        MatchState state=session.getState();
        boolean paused=state==MatchState.RUNNING && session.isPaused(), sandbox=level==null;
        Color color=paused?WHITE:state==MatchState.VICTORY?PLAYER:state==MatchState.DEFEAT?ENEMY:NEUTRAL;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(.025f,.045f,.07f,.83f);
        shapes.rect(HudLayout.left(worldWidth),0,worldWidth,700);
        rounded(BORDER,280,149,540,347,24);
        rounded(PANEL,283,152,534,341,21);
        button(HudLayout.RESUME,paused?PLAYER:color,true);
        button(HudLayout.RESTART,BORDER,false);
        if(paused && sandbox) {
            button(HudLayout.MODE_HALF,BORDER,false);
            button(HudLayout.MENU_HALF,BORDER,false);
        } else if(paused || hasNext) button(HudLayout.MODE_RESTART,BORDER,false);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        batch.begin();
        centered(paused?"Paused":state==MatchState.VICTORY?"Victory":state==MatchState.DEFEAT?"Defeat":"Draw",550,444,49,color);
        String description=paused?(sandbox?"Skirmish":level.title())
            : state==MatchState.VICTORY && !sandbox
                ? (level.next()==null?"Campaign complete!":"Mission cleared. Next level unlocked.")
                : switch(state){case VICTORY->"Enemy forces eliminated";case DEFEAT->"You lost your last base and army";case DRAW->"Both factions eliminated";default->"";};
        centered(description,550,397,23,FADED);
        if(paused){
            centered("Resume",HudLayout.RESUME.centerX(),HudLayout.RESUME.centerY(),29,INK);
            centered("Restart",HudLayout.RESTART.centerX(),HudLayout.RESTART.centerY(),29,WHITE);
            if(sandbox) {
                centered(session.getWorld().isLivingTrailsEnabled()?"Restart: Classic":"Restart: Trails",HudLayout.MODE_HALF.centerX(),HudLayout.MODE_HALF.centerY(),23,WHITE);
                centered("Home",HudLayout.MENU_HALF.centerX(),HudLayout.MENU_HALF.centerY(),25,WHITE);
            } else centered("Level select",HudLayout.MODE_RESTART.centerX(),HudLayout.MODE_RESTART.centerY(),27,WHITE);
        }else{
            centered(hasNext?"Next level":state==MatchState.VICTORY?"Replay":"Retry",HudLayout.RESUME.centerX(),HudLayout.RESUME.centerY(),29,INK);
            centered(sandbox?"Home":"Levels",HudLayout.RESTART.centerX(),HudLayout.RESTART.centerY(),29,WHITE);
            if(hasNext)centered("Replay mission",HudLayout.MODE_RESTART.centerX(),HudLayout.MODE_RESTART.centerY(),25,WHITE);
            else centered("Time  "+MenuScreen.formatTime(session.getTick()),550,218,25,FADED);
            if(!sandbox&&!warning.isEmpty())centered(warning,550,169,18,ENEMY);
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
        swarms.dispose();
        font.dispose();
        batch.dispose();
        shapes.dispose();
    }
}
