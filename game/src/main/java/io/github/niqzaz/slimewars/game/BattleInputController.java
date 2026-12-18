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
import io.github.niqzaz.slimewars.model.Position;

import java.util.function.Consumer;
import java.util.function.BooleanSupplier;

/** Single-finger drag/release or tap/tap. Multi-touch cancels until all fingers are lifted. */
final class BattleInputController extends InputAdapter {
    private final Viewport viewport;
    private final Runnable restart;
    private final Runnable switchMode;
    private final Runnable exit;
    private final Runnable resultPrimary;
    private final BooleanSupplier hasNext;
    private final Consumer<BattleSession.Action> actionFeedback;
    private final Vector2 worldPointer = new Vector2();
    private final IntSet pointers = new IntSet();
    private final ShareMenu shareMenu = new ShareMenu();
    private BattleSession session;
    private DispatchGesture gesture;
    private Position origin;
    private int activePointer = -1;
    private boolean menuGesture, cancelled;

    BattleInputController(Viewport viewport, BattleSession session, Runnable restart,
                          Runnable switchMode, Runnable exit, Runnable resultPrimary, BooleanSupplier hasNext, Consumer<BattleSession.Action> actionFeedback) {
        this.viewport = viewport;
        this.session = session;
        this.restart = restart;
        this.switchMode = switchMode;
        this.exit=exit;
        this.resultPrimary=resultPrimary;
        this.hasNext=hasNext;
        this.actionFeedback = actionFeedback;
    }

    void setSession(BattleSession session) {
        this.session = session;
        resetGesture();
    }

    DispatchGesture getGesture() { return gesture; }
    ShareMenu getShareMenu() { return shareMenu; }

    void advanceMenu(float delta) {
        if (!playing()) shareMenu.reset();
        else shareMenu.update(delta);
    }

    void resetGesture() {
        pointers.clear();
        shareMenu.reset();
        clearActive();
        cancelled = false;
    }

    private void clearActive() {
        activePointer = -1;
        gesture = null;
        origin = null;
        menuGesture = false;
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
            menuGesture = shareMenu.intercepts((float)origin.x(), (float)origin.y(), viewport.getWorldWidth());
            if (!menuGesture && DispatchGesture.onBoard(origin)) {
                gesture = new DispatchGesture(session, origin);
            }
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
            if (menuGesture && playing()) {
                if (origin != null && origin.distanceTo(point) <= DispatchGesture.DRAG_SLOP) {
                    if (HudLayout.pause(viewport.getWorldWidth()).contains((float)point.x(), (float)point.y())) {
                        shareMenu.reset();
                        session.pause();
                    } else {
                        DispatchShare picked = shareMenu.tap((float)point.x(), (float)point.y(), viewport.getWorldWidth());
                        if (picked != null) session.setShare(picked);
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
            if (HudLayout.RESUME.contains(x, y)) resultPrimary.run();
            else if (HudLayout.RESTART.contains(x,y)) exit.run();
            else if (hasNext.getAsBoolean()&&HudLayout.MODE_RESTART.contains(x,y)) restart.run();
            return;
        }
        if (session.isPaused()) {
            if (HudLayout.RESUME.contains(x, y)) session.resume();
            else if (HudLayout.RESTART.contains(x, y)) restart.run();
            else if (switchMode==null && HudLayout.MODE_RESTART.contains(x,y)) exit.run();
            else if (switchMode!=null && HudLayout.MODE_HALF.contains(x,y)) switchMode.run();
            else if (switchMode!=null && HudLayout.MENU_HALF.contains(x,y)) exit.run();
            return;
        }
        if (HudLayout.pause(viewport.getWorldWidth()).expanded(8, 9).contains(x, y)) {
            shareMenu.reset();
            session.pause();
        }
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.BACK) {
            boolean menuWasOpen = shareMenu.isOpen();
            resetGesture();
            if (menuWasOpen) return true;
            if(session.getState()!=MatchState.RUNNING){exit.run();return true;}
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
        // Optional desktop shortcuts; one collapsed percentage button on mobile.
        return switch (keycode) {
            case Input.Keys.NUM_1, Input.Keys.NUMPAD_1 -> { session.setShare(DispatchShare.QUARTER); yield true; }
            case Input.Keys.NUM_2, Input.Keys.NUMPAD_2 -> { session.setShare(DispatchShare.HALF); yield true; }
            case Input.Keys.NUM_3, Input.Keys.NUMPAD_3 -> { session.setShare(DispatchShare.THREE_QUARTERS); yield true; }
            case Input.Keys.NUM_4, Input.Keys.NUMPAD_4 -> { session.setShare(DispatchShare.ALL); yield true; }
            default -> false;
        };
    }

    private void cancel() {
        if (!playing()) return;
        shareMenu.close();
        session.cancelSelection();
        actionFeedback.accept(BattleSession.Action.CANCELLED);
    }
}
