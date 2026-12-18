package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.match.DispatchShare;
import io.github.niqzaz.slimewars.match.MatchState;
import io.github.niqzaz.slimewars.model.Position;

import java.util.function.Consumer;

/** Maps desktop input through the viewport to the headless match controller. */
final class BattleInputController extends InputAdapter {
    private final Viewport viewport;
    private final Runnable restart;
    private final Consumer<BattleSession.Action> actionFeedback;
    private final Vector2 worldPointer = new Vector2();
    private BattleSession session;

    BattleInputController(Viewport viewport, BattleSession session, Runnable restart,
                          Consumer<BattleSession.Action> actionFeedback) {
        this.viewport = viewport;
        this.session = session;
        this.restart = restart;
        this.actionFeedback = actionFeedback;
    }

    void setSession(BattleSession session) {
        this.session = session;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        if (pointer != 0) {
            return false;
        }
        if (button == Input.Buttons.RIGHT) {
            cancel();
            return true;
        }
        if (button != Input.Buttons.LEFT) {
            return false;
        }
        int bottomY = Gdx.graphics.getHeight() - 1 - screenY;
        if (screenX < viewport.getScreenX() || screenX >= viewport.getScreenX() + viewport.getScreenWidth()
            || bottomY < viewport.getScreenY() || bottomY >= viewport.getScreenY() + viewport.getScreenHeight()) {
            return false; // Ignore the letterbox outside the fitted world.
        }
        viewport.unproject(worldPointer.set(screenX, screenY));
        if (HudLayout.RESTART.contains(worldPointer.x, worldPointer.y)
            || (session.getState() != MatchState.RUNNING
                && HudLayout.PLAY_AGAIN.contains(worldPointer.x, worldPointer.y))) {
            restart.run();
            return true;
        }
        if (session.getState() != MatchState.RUNNING) {
            return true;
        }
        for (DispatchShare share : DispatchShare.values()) {
            if (HudLayout.shareButton(share).contains(worldPointer.x, worldPointer.y)) {
                session.setShare(share);
                return true;
            }
        }
        // HUD is not part of the map; only board clicks affect selection.
        if (worldPointer.y < 115 || worldPointer.y > 606) {
            return true;
        }
        actionFeedback.accept(session.clickAt(new Position(worldPointer.x, worldPointer.y)));
        return true;
    }

    @Override
    public boolean keyDown(int keycode) {
        return switch (keycode) {
            case Input.Keys.ESCAPE -> { cancel(); yield true; }
            case Input.Keys.R -> { restart.run(); yield true; }
            case Input.Keys.NUM_1, Input.Keys.NUMPAD_1 -> { session.setShare(DispatchShare.QUARTER); yield true; }
            case Input.Keys.NUM_2, Input.Keys.NUMPAD_2 -> { session.setShare(DispatchShare.HALF); yield true; }
            case Input.Keys.NUM_3, Input.Keys.NUMPAD_3 -> { session.setShare(DispatchShare.ALL); yield true; }
            default -> false;
        };
    }

    private void cancel() {
        session.cancelSelection();
        actionFeedback.accept(BattleSession.Action.CANCELLED);
    }
}
