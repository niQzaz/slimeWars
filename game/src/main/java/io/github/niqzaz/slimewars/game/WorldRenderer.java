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
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.match.DispatchShare;
import io.github.niqzaz.slimewars.match.LevelFactory;
import io.github.niqzaz.slimewars.match.MatchState;
import io.github.niqzaz.slimewars.model.Army;
import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.Faction;
import io.github.niqzaz.slimewars.model.Position;

import java.util.Locale;

/** Original geometric debug art. This layer only reads simulation state. */
final class WorldRenderer implements Disposable {
    private static final Color BG = Color.valueOf("0C161D");
    private static final Color PANEL = Color.valueOf("15252D");
    private static final Color BOARD = Color.valueOf("101F27");
    private static final Color BORDER = Color.valueOf("2C414B");
    private static final Color GRID = Color.valueOf("172B34");
    private static final Color WHITE = Color.valueOf("F0F6F5");
    private static final Color FADED = Color.valueOf("9CB1B7");
    private static final Color PLAYER = Color.valueOf("65DBA5");
    private static final Color ENEMY = Color.valueOf("F98A78");
    private static final Color NEUTRAL = Color.valueOf("9DADB9");
    private static final Color SELECTED = Color.valueOf("E7F5E9");
    private static final Color INK = Color.valueOf("102329");
    private static final float BASE_RADIUS = (float) LevelFactory.BASE_RADIUS;

    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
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
        drawBackground(session);
        for (Army army : session.getWorld().getArmies()) {
            drawRoute(army);
        }
        Base selected = session.getSelectedBase();
        for (Base base : session.getWorld().getBases()) {
            drawBase(base, selected != null && base.getId() == selected.getId());
        }
        for (Army army : session.getWorld().getArmies()) {
            drawArmy(army);
        }
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.begin();
        drawHeaderText(session);
        for (Base base : session.getWorld().getBases()) {
            Position position = base.getPosition();
            centered(Integer.toString(base.getGarrison()), (float) position.x(), (float) position.y() + 1,
                1.65f, WHITE);
            centered("B" + base.getId(), (float) position.x(), (float) position.y() - BASE_RADIUS - 12,
                0.88f, FADED);
        }
        for (Army army : session.getWorld().getArmies()) {
            Position position = army.getPosition();
            centered(Integer.toString(army.getSize()), (float) position.x(), (float) position.y(), 1.02f, INK);
        }
        drawFooterText(session, feedback);
        batch.end();

        if (session.getState() != MatchState.RUNNING) {
            drawOutcome(session.getState());
        }
    }

    private void drawBackground(BattleSession session) {
        rect(BG, 0, 0, LevelFactory.WORLD_WIDTH, LevelFactory.WORLD_HEIGHT);
        panel(24, 616, 1052, 70);
        panel(24, 16, 1052, 82);
        rect(BORDER, 24, 114, 1052, 492);
        rect(BOARD, 25, 115, 1050, 490);

        // A quiet coordinate grid; all bases remain freely connected.
        for (int x = 48; x < 1075; x += 32) {
            rect(GRID, x, 115, 1, 490);
        }
        for (int y = 132; y < 605; y += 32) {
            rect(GRID, 25, y, 1050, 1);
        }

        button(HudLayout.RESTART, BORDER, false);
        for (DispatchShare share : DispatchShare.values()) {
            button(HudLayout.shareButton(share), PLAYER, share == session.getShare());
        }

        rect(PLAYER, 322, 641, 9, 20);
        rect(ENEMY, 470, 641, 9, 20);
        rect(NEUTRAL, 618, 641, 9, 20);
    }

    private void drawRoute(Army army) {
        Position from = army.getPosition();
        Position to = army.getTargetPosition();
        float x1 = (float) from.x();
        float y1 = (float) from.y();
        float dx = (float) (to.x() - from.x());
        float dy = (float) (to.y() - from.y());
        float distance = (float) Math.hypot(dx, dy);
        if (distance < 1f) {
            return;
        }
        Color color = factionColor(army.getOwner());
        shapes.setColor(color.r, color.g, color.b, 0.33f);
        for (float d = 0; d < distance; d += 19f) {
            float end = Math.min(d + 9f, distance);
            shapes.rectLine(x1 + dx * d / distance, y1 + dy * d / distance,
                x1 + dx * end / distance, y1 + dy * end / distance, 2f);
        }
    }

    private void drawBase(Base base, boolean selected) {
        float x = (float) base.getPosition().x();
        float y = (float) base.getPosition().y();
        Color faction = factionColor(base.getOwner());
        shapes.setColor(faction.r, faction.g, faction.b, selected ? 0.18f : 0.09f);
        shapes.circle(x, y, BASE_RADIUS + 13, 48);
        if (selected) {
            shapes.setColor(SELECTED);
            shapes.circle(x, y, BASE_RADIUS + 5, 48);
            shapes.setColor(BOARD);
            shapes.circle(x, y, BASE_RADIUS + 2, 48);
        }
        shapes.setColor(faction);
        shapes.circle(x, y, BASE_RADIUS, 48);
        shapes.setColor(INK);
        shapes.circle(x, y, BASE_RADIUS - 4, 48);
        shapes.setColor(faction.r, faction.g, faction.b, 0.16f);
        shapes.circle(x, y, BASE_RADIUS - 8, 48);

        // Small colored lip makes the ring read as a slime base, without a sprite dependency.
        shapes.setColor(faction);
        shapes.circle(x - 9, y + 22, 3.2f, 16);
        shapes.circle(x + 9, y + 22, 3.2f, 16);
    }

    private void drawArmy(Army army) {
        float x = (float) army.getPosition().x();
        float y = (float) army.getPosition().y();
        Color faction = factionColor(army.getOwner());
        shapes.setColor(INK);
        shapes.circle(x, y, 18, 30);
        shapes.setColor(faction);
        shapes.circle(x, y, 15, 30);
    }

    private void drawHeaderText(BattleSession session) {
        left("SLIMEWARS", 41, 669, 1.72f, WHITE);
        left("Eliminate enemy forces", 41, 639, 0.98f, FADED);

        int playerBases = countBases(session, Faction.PLAYER);
        int enemyBases = countBases(session, Faction.ENEMY);
        int neutralBases = countBases(session, Faction.NEUTRAL);
        left("PLAYER", 342, 666, 0.92f, PLAYER);
        left(baseCountLabel(playerBases), 342, 644, 1.08f, WHITE);
        left("ENEMY", 490, 666, 0.92f, ENEMY);
        left(baseCountLabel(enemyBases), 490, 644, 1.08f, WHITE);
        left("NEUTRAL", 638, 666, 0.92f, NEUTRAL);
        left(baseCountLabel(neutralBases), 638, 644, 1.08f, WHITE);

        long seconds = session.getTick() / 20;
        left(String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60), 816, 663, 1.32f, WHITE);
        left("MATCH TIME", 816, 639, 0.78f, FADED);
        centered("Restart [R]", HudLayout.RESTART.centerX(), HudLayout.RESTART.centerY(), 1.0f, WHITE);
    }

    private void drawFooterText(BattleSession session, String feedback) {
        Base selected = session.getSelectedBase();
        if (selected != null) {
            left("Base " + selected.getId() + " selected   |   " + selected.getGarrison() + " slimes",
                41, 82, 1.25f, WHITE);
            String prompt = selected.getGarrison() == 0 ? "Wait for production."
                : "Click another base to send " + session.getSelectedSendSize() + " slimes.";
            left(prompt + "   Esc / right-click cancels.", 41, 48, 0.96f, FADED);
        } else {
            left(feedback, 41, 82, 1.18f, WHITE);
            left("Left click: source, then target.   Esc / right-click: cancel.", 41, 48, 0.96f, FADED);
        }

        left("Send share", 681, 82, 1.05f, WHITE);
        left("Keys 1 / 2 / 3", 681, 48, 0.84f, FADED);
        for (DispatchShare share : DispatchShare.values()) {
            HudLayout.Area area = HudLayout.shareButton(share);
            centered(share.getPercent() + "%", area.centerX(), area.centerY(), 1.18f,
                share == session.getShare() ? INK : WHITE);
        }
    }

    private void drawOutcome(MatchState state) {
        Color color = state == MatchState.VICTORY ? PLAYER : state == MatchState.DEFEAT ? ENEMY : NEUTRAL;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.015f, 0.033f, 0.043f, 0.75f);
        shapes.rect(0, 0, LevelFactory.WORLD_WIDTH, LevelFactory.WORLD_HEIGHT);
        panel(325, 250, 450, 200);
        rect(color, 325, 447, 450, 3);
        button(HudLayout.PLAY_AGAIN, color, true);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.begin();
        centered(state.name(), 550, 405, 2.45f, color);
        String description = switch (state) {
            case VICTORY -> "All enemy forces have been eliminated.";
            case DEFEAT -> "You have no bases or armies remaining.";
            case DRAW -> "Both factions have been eliminated.";
            default -> "";
        };
        centered(description, 550, 365, 1.0f, WHITE);
        centered("Play again [R]", HudLayout.PLAY_AGAIN.centerX(), HudLayout.PLAY_AGAIN.centerY(), 1.12f, INK);
        batch.end();
    }

    private static int countBases(BattleSession session, Faction faction) {
        return (int) session.getWorld().getBases().stream()
            .filter(base -> base.getOwner() == faction).count();
    }

    private static String baseCountLabel(int count) {
        return count + (count == 1 ? " base" : " bases");
    }

    private static Color factionColor(Faction faction) {
        return switch (faction) {
            case PLAYER -> PLAYER;
            case ENEMY -> ENEMY;
            case NEUTRAL -> NEUTRAL;
        };
    }

    private void panel(float x, float y, float width, float height) {
        rect(BORDER, x, y, width, height);
        rect(PANEL, x + 1, y + 1, width - 2, height - 2);
    }

    private void button(HudLayout.Area area, Color color, boolean filled) {
        rect(color, area.x(), area.y(), area.width(), area.height());
        if (!filled) {
            rect(BOARD, area.x() + 1, area.y() + 1, area.width() - 2, area.height() - 2);
        }
    }

    private void rect(Color color, float x, float y, float width, float height) {
        shapes.setColor(color);
        shapes.rect(x, y, width, height);
    }

    private void left(String text, float x, float top, float scale, Color color) {
        font.getData().setScale(scale);
        font.setColor(color);
        font.draw(batch, text, x, top);
    }

    private void centered(String text, float centerX, float centerY, float scale, Color color) {
        font.getData().setScale(scale);
        font.setColor(color);
        layout.setText(font, text);
        font.draw(batch, layout, centerX - layout.width / 2, centerY + layout.height / 2);
    }

    @Override
    public void dispose() {
        font.dispose();
        batch.dispose();
        shapes.dispose();
    }
}
