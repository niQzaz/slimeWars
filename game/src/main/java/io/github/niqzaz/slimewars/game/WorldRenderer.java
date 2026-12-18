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
import io.github.niqzaz.slimewars.model.*;

import java.util.Locale;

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

    WorldRenderer() {
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
    }

    void render(Camera camera, BattleSession session, String feedback) {
        shapes.setProjectionMatrix(camera.combined);
        batch.setProjectionMatrix(camera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        float worldWidth = camera.viewportWidth;
        drawBackground(session, worldWidth);
        for (Army army : session.getWorld().getArmies()) drawRoute(army);
        Base selected = session.getSelectedBase();
        for (Base base : session.getWorld().getBases()) {
            drawBase(base, selected != null && base.getId() == selected.getId());
        }
        for (Army army : session.getWorld().getArmies()) drawArmy(army);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        batch.begin();
        drawHeader(session, worldWidth);
        for (Base base : session.getWorld().getBases()) {
            Position p = base.getPosition();
            String number = Integer.toString(base.getGarrison());
            centered(number, (float)p.x(), (float)p.y() - 5, number.length() > 3 ? 22 : number.length() == 3 ? 31 : 40, WHITE);
            centered(switch (base.getOwner()) {
                case PLAYER -> "P";
                case ENEMY -> "E";
                case NEUTRAL -> "N";
            } + base.getId(), (float)p.x(), (float)p.y() - 51, 22, FADED);
        }
        for (Army army : session.getWorld().getArmies()) {
            Position p = army.getPosition();
            String number = Integer.toString(army.getSize());
            centered(number, (float)p.x(), (float)p.y(), number.length() > 2 ? 19 : 29, INK);
        }
        drawFooter(session, feedback, worldWidth);
        batch.end();
        if (session.isPaused() || session.getState() != MatchState.RUNNING) drawOverlay(session, worldWidth);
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
        for (DispatchShare share : DispatchShare.values()) {
            button(HudLayout.shareButton(share, worldWidth), PLAYER, share == session.getShare());
        }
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
        shapes.setColor(color.r, color.g, color.b, 0.38f);
        for (float d = 0; d < distance; d += 24f) {
            float end = Math.min(d+10f, distance);
            shapes.rectLine(x+dx*d/distance, y+dy*d/distance,
                x+dx*end/distance, y+dy*end/distance, 2.5f);
        }
    }

    private void drawBase(Base base, boolean selected) {
        float x = (float)base.getPosition().x(), y = (float)base.getPosition().y();
        Color faction = factionColor(base.getOwner());
        int sides = switch (base.getOwner()) {
            case PLAYER -> 36;
            case ENEMY -> 4;
            case NEUTRAL -> 6;
        };
        shapes.setColor(faction.r, faction.g, faction.b, selected ? 0.2f : 0.09f);
        shapes.circle(x, y, 49, sides);
        shapes.setColor(SHADOW);
        shapes.circle(x, y-3, 43, sides);
        if (selected) {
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
    }

    private void drawArmy(Army army) {
        Position p = army.getPosition();
        float x = (float)p.x(), y = (float)p.y();
        Color faction = factionColor(army.getOwner());
        shapes.setColor(SHADOW);
        shapes.circle(x, y-2, 20, 24);
        shapes.setColor(faction);
        shapes.circle(x, y, 18, army.getOwner() == Faction.ENEMY ? 4 : 24);
        shapes.setColor(faction.r, faction.g, faction.b, 0.8f);
        shapes.circle(x, y+8, 11, 18);
    }

    private void drawHeader(BattleSession session, float worldWidth) {
        float left = HudLayout.left(worldWidth), right = HudLayout.right(worldWidth);
        left("SLIMEWARS", left+29, 664, 34, WHITE);
        left("OFFLINE  /  VS AI", left+30, 629, 22, FADED);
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

    private void drawFooter(BattleSession session, String feedback, float worldWidth) {
        float left = HudLayout.left(worldWidth), right = HudLayout.right(worldWidth);
        Base selected = session.getSelectedBase();
        if (selected != null) {
            left("Base " + selected.getId() + "  -  " + selected.getGarrison() + " slimes", left+30, 80, 31, WHITE);
            left(selected.getGarrison() == 0 ? "Wait for production"
                : "Tap a target to send " + session.getSelectedSendSize(), left+30, 39, 26, PLAYER);
        } else {
            left(feedback, left+30, 80, 28, WHITE);
            left("Tap your base, then a target", left+30, 39, 25, FADED);
        }
        centered("SEND", right-430, 62, 22, FADED);
        for (DispatchShare share : DispatchShare.values()) {
            HudLayout.Area area = HudLayout.shareButton(share, worldWidth);
            centered(share.getPercent()+"%", area.centerX(), area.centerY(), 35,
                share == session.getShare() ? INK : WHITE);
        }
    }

    private void drawOverlay(BattleSession session, float worldWidth) {
        MatchState state = session.getState();
        boolean paused = state == MatchState.RUNNING && session.isPaused();
        Color color = paused ? WHITE : state == MatchState.VICTORY ? PLAYER
            : state == MatchState.DEFEAT ? ENEMY : NEUTRAL;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.025f, 0.045f, 0.07f, 0.83f);
        shapes.rect(HudLayout.left(worldWidth),0,worldWidth,700);
        rounded(BORDER, 280, 220, 540, 276, 24);
        rounded(PANEL, 283, 223, 534, 270, 21);
        if (paused) {
            button(HudLayout.RESUME, PLAYER, true);
            button(HudLayout.RESTART, BORDER, false);
        } else {
            button(HudLayout.PLAY_AGAIN, color, true);
        }
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        batch.begin();
        centered(paused ? "Paused" : state.name(), 550, 444, 49, color);
        String description = paused ? "The battlefield is frozen."
            : switch (state) {
                case VICTORY -> "Enemy forces eliminated";
                case DEFEAT -> "You lost your last base and army";
                case DRAW -> "Both factions eliminated";
                default -> "";
            };
        centered(description, 550, 397, 23, FADED);
        if (paused) {
            centered("Resume", HudLayout.RESUME.centerX(), HudLayout.RESUME.centerY(), 29, INK);
            centered("Restart", HudLayout.RESTART.centerX(), HudLayout.RESTART.centerY(), 29, WHITE);
        } else {
            centered("Play again", HudLayout.PLAY_AGAIN.centerX(), HudLayout.PLAY_AGAIN.centerY(), 29, INK);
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
        font.dispose();
        batch.dispose();
        shapes.dispose();
    }
}
