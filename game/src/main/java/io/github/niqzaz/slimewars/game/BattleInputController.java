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

/** Tap on release; ignore drags, secondary touches, letterbox and input hidden behind dialogs. */
final class BattleInputController extends InputAdapter {
    private static final double BASE_TOUCH_RADIUS = 55;
    private static final float TAP_SLOP_WORLD = 22;
    private final Viewport viewport;
    private final Runnable restart;
    private final Consumer<BattleSession.Action> actionFeedback;
    private final Vector2 worldPointer = new Vector2();
    private BattleSession session;
    private int activePointer = -1;
    private int downX, downY;
    private boolean cancelledGesture;

    BattleInputController(Viewport viewport, BattleSession session, Runnable restart,
                          Consumer<BattleSession.Action> actionFeedback) {
        this.viewport = viewport;
        this.session = session;
        this.restart = restart;
        this.actionFeedback = actionFeedback;
    }

    void setSession(BattleSession session) {
        this.session = session;
        resetGesture();
    }

    void resetGesture() {
        activePointer = -1;
        cancelledGesture = false;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        if (button == Input.Buttons.RIGHT) {
            cancel();
            return true;
        }
        if (button != Input.Buttons.LEFT) return false;
        if (activePointer != -1) {
            cancelledGesture = true; // multitouch cannot accidentally send an army
            return true;
        }
        if (!insideViewport(screenX, screenY)) return false;
        activePointer = pointer;
        downX = screenX;
        downY = screenY;
        cancelledGesture = false;
        return true;
    }

    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        if (pointer == activePointer && movedTooFar(screenX, screenY)) {
            cancelledGesture = true;
        }
        return activePointer != -1;
    }

    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        if (pointer != activePointer || button != Input.Buttons.LEFT) return false;
        boolean tap = !cancelledGesture && !movedTooFar(screenX, screenY) && insideViewport(screenX, screenY);
        resetGesture();
        if (tap) {
            viewport.unproject(worldPointer.set(screenX, screenY));
            handleTap(worldPointer.x, worldPointer.y);
        }
        return true;
    }

    @Override
    public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
        if (pointer == activePointer) resetGesture();
        return true;
    }

    private boolean movedTooFar(int screenX, int screenY) {
        float slop = TAP_SLOP_WORLD * viewport.getScreenWidth() / viewport.getWorldWidth();
        return Math.hypot(screenX - downX, screenY - downY) > slop;
    }

    private boolean insideViewport(int screenX, int screenY) {
        int bottomY = Gdx.graphics.getHeight() - 1 - screenY;
        return screenX >= viewport.getScreenX() && screenX < viewport.getScreenX() + viewport.getScreenWidth()
            && bottomY >= viewport.getScreenY() && bottomY < viewport.getScreenY() + viewport.getScreenHeight();
    }

    private void handleTap(float x, float y) {
        if (session.getState() != MatchState.RUNNING) {
            if (HudLayout.PLAY_AGAIN.contains(x, y)) restart.run();
            return;
        }
        if (session.isPaused()) {
            if (HudLayout.RESUME.contains(x, y)) session.resume();
            else if (HudLayout.RESTART.contains(x, y)) restart.run();
            return;
        }
        if (HudLayout.pause(viewport.getWorldWidth()).expanded(8, 9).contains(x, y)) {
            session.pause();
            return;
        }
        for (DispatchShare share : DispatchShare.values()) {
            if (HudLayout.shareButton(share, viewport.getWorldWidth()).expanded(4, 8).contains(x, y)) {
                session.setShare(share);
                return;
            }
        }
        if (y >= HudLayout.BOARD_BOTTOM && y <= HudLayout.BOARD_TOP) {
            actionFeedback.accept(session.clickAt(new Position(x, y), BASE_TOUCH_RADIUS));
        }
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.BACK) {
            if (session.getSelectedBase() != null) cancel();
            else if (session.isPaused()) session.resume();
            else session.pause();
            return true;
        }
        if (keycode == Input.Keys.R && (session.isPaused() || session.getState() != MatchState.RUNNING)) {
            restart.run();
            return true;
        }
        if (session.getState() != MatchState.RUNNING || session.isPaused()) return false;
        return switch (keycode) {
            case Input.Keys.NUM_1, Input.Keys.NUMPAD_1 -> { session.setShare(DispatchShare.QUARTER); yield true; }
            case Input.Keys.NUM_2, Input.Keys.NUMPAD_2 -> { session.setShare(DispatchShare.HALF); yield true; }
            case Input.Keys.NUM_3, Input.Keys.NUMPAD_3 -> { session.setShare(DispatchShare.ALL); yield true; }
            default -> false;
        };
    }

    private void cancel() {
        if (session.isPaused() || session.getState() != MatchState.RUNNING) return;
        session.cancelSelection();
        actionFeedback.accept(BattleSession.Action.CANCELLED);
    }
}
