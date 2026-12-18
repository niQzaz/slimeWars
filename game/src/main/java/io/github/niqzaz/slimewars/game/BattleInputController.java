package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.IntSet;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.match.DispatchShare;
import io.github.niqzaz.slimewars.match.MatchState;
import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.Position;

import java.util.function.Consumer;

/** Single-finger drag/release or tap/tap. Multi-touch cancels until all fingers are lifted. */
final class BattleInputController extends InputAdapter {
    private final Viewport viewport;
    private final Runnable restart;
    private final Consumer<BattleSession.Action> actionFeedback;
    private final Vector2 worldPointer = new Vector2();
    private final IntSet pointers = new IntSet();
    private BattleSession session;
    private DispatchGesture gesture;
    private Position origin;
    private int activePointer = -1;
    private boolean sliderGesture, cancelled;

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

    DispatchGesture getGesture() { return gesture; }

    void resetGesture() {
        pointers.clear();
        clearActive();
        cancelled = false;
    }

    private void clearActive() {
        activePointer = -1;
        gesture = null;
        origin = null;
        sliderGesture = false;
    }

    private boolean playing() { return session.getState() == MatchState.RUNNING && !session.isPaused(); }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        if (button == Input.Buttons.RIGHT) {
            clearActive();
            cancelled = true;
            cancel();
            return true;
        }
        if (button != Input.Buttons.LEFT) return false;
        pointers.add(pointer);
        if (pointers.size > 1 || cancelled) {
            clearActive();
            cancelled = true;
            return true;
        }
        if (!insideViewport(screenX, screenY)) {
            cancelled = true;
            return true;
        }
        activePointer = pointer;
        origin = position(screenX, screenY);
        if (playing()) {
            if (DispatchGesture.onBoard(origin)) gesture = new DispatchGesture(session, origin);
            else sliderGesture = session.getSelectedBase() != null
                && HudLayout.amountSlider(viewport.getWorldWidth()).contains((float)origin.x(), (float)origin.y());
        }
        return true;
    }

    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        if (pointer == activePointer && gesture != null) gesture.move(position(screenX, screenY));
        return pointers.contains(pointer);
    }

    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        if (button == Input.Buttons.RIGHT) {
            if (pointers.size == 0) cancelled = false;
            return true;
        }
        if (button != Input.Buttons.LEFT || !pointers.remove(pointer)) return false;
        if (pointer == activePointer && !cancelled && insideViewport(screenX, screenY)) {
            Position point = position(screenX, screenY);
            if (sliderGesture && playing()) {
                Base selected = session.getSelectedBase();
                if (selected != null && selected.getGarrison() > 0) {
                    HudLayout.Area area = HudLayout.amountSlider(viewport.getWorldWidth());
                    // Releasing outside the slider cancels; no board dispatch is possible.
                    if (area.expanded(12, 12).contains((float)point.x(), (float)point.y())) {
                        session.setSelectedSendSize(HudLayout.sliderUnits(area, (float)point.x(), selected.getGarrison()));
                    }
                }
            } else if (gesture != null) {
                if (playing()) actionFeedback.accept(gesture.release(point));
            } else if (origin != null && origin.distanceTo(point) <= DispatchGesture.DRAG_SLOP) {
                handleTap((float)point.x(), (float)point.y());
            }
        }
        clearActive();
        if (pointers.size == 0) cancelled = false;
        return true;
    }

    @Override
    public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
        pointers.remove(pointer);
        clearActive();
        cancelled = pointers.size != 0;
        return true;
    }

    private Position position(int screenX, int screenY) {
        viewport.unproject(worldPointer.set(screenX, screenY));
        return new Position(worldPointer.x, worldPointer.y);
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
        if (HudLayout.pause(viewport.getWorldWidth()).expanded(8, 9).contains(x, y)) session.pause();
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.BACK) {
            resetGesture();
            if (session.getSelectedBase() != null) cancel();
            else if (session.isPaused()) session.resume();
            else session.pause();
            return true;
        }
        if (keycode == Input.Keys.R && (session.isPaused() || session.getState() != MatchState.RUNNING)) {
            restart.run();
            return true;
        }
        if (!playing()) return false;
        // Optional desktop shortcuts; no permanent proportion buttons on mobile.
        return switch (keycode) {
            case Input.Keys.NUM_1, Input.Keys.NUMPAD_1 -> { session.setShare(DispatchShare.QUARTER); yield true; }
            case Input.Keys.NUM_2, Input.Keys.NUMPAD_2 -> { session.setShare(DispatchShare.HALF); yield true; }
            case Input.Keys.NUM_3, Input.Keys.NUMPAD_3 -> { session.setShare(DispatchShare.ALL); yield true; }
            default -> false;
        };
    }

    private void cancel() {
        if (!playing()) return;
        session.cancelSelection();
        actionFeedback.accept(BattleSession.Action.CANCELLED);
    }
}
