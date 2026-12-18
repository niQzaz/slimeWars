package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.match.LevelFactory;

/** One gameplay screen with a fixed design viewport and a replaceable match session. */
public final class GameScreen extends ScreenAdapter {
    private final FitViewport viewport = new FitViewport(LevelFactory.WORLD_WIDTH,
        LevelFactory.WORLD_HEIGHT, new OrthographicCamera());
    private final WorldRenderer renderer = new WorldRenderer();
    private BattleSession session = new BattleSession(LevelFactory.createPrototype());
    private final BattleInputController input = new BattleInputController(viewport, session,
        this::restart, this::onAction);
    private String feedback = "Select one of your green bases.";

    @Override
    public void show() {
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        Gdx.input.setInputProcessor(input);
    }

    @Override
    public void render(float delta) {
        boolean hadSelection = session.getSelectedBase() != null;
        session.update(delta);
        if (hadSelection && session.getSelectedBase() == null) {
            feedback = "Source lost. Select another green base.";
        }
        ScreenUtils.clear(0.026f, 0.050f, 0.064f, 1f);
        viewport.apply();
        renderer.render(viewport.getCamera(), session, feedback);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == input) {
            Gdx.input.setInputProcessor(null);
        }
    }

    @Override
    public void dispose() {
        hide();
        renderer.dispose();
    }

    private void restart() {
        session = new BattleSession(LevelFactory.createPrototype());
        input.setSession(session);
        feedback = "Select one of your green bases.";
    }

    private void onAction(BattleSession.Action action) {
        feedback = switch (action) {
            case SELECTED -> "Click a different base to dispatch.";
            case SENT -> "Army dispatched. Select another source.";
            case NO_UNITS -> "No slimes available yet. Wait for production.";
            case NOT_OWNED -> "Only green bases can be selected as sources.";
            case NO_BASE, CANCELLED -> "Select one of your green bases.";
            case MATCH_OVER -> "Match finished. Restart to play again.";
        };
    }
}
