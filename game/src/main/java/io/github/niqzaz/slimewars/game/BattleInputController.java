package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Application;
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
import java.util.ArrayList;
import java.util.List;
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
    private final Vector2 hoverPoint = new Vector2(), pressPoint=new Vector2();
    private boolean pressValid;
    private boolean hoverValid;
    private float pressAge;
    private HudLayout.Area focus;
    private final IntSet pointers = new IntSet();
    private final ShareMenu shareMenu = new ShareMenu();
    private BattleSession session;
    private DispatchGesture gesture;
    private Position origin;
    private int activePointer = -1;
    private boolean menuGesture, cancelled;
    enum Pending { NONE, RESTART, EXIT, RULES }
    private Pending pending=Pending.NONE;
    private Runnable rematch;
    private BooleanSupplier unlocked;
    void setRematch(Runnable action,BooleanSupplier allowed){rematch=action;unlocked=allowed;}
    boolean offersRematch(){return rematch!=null&&session.getState()==MatchState.VICTORY&&unlocked.getAsBoolean();}
    private Runnable tutorialToggle;
    private BooleanSupplier tutorialShown;
    void setTutorialToggle(Runnable toggle,BooleanSupplier shown){tutorialToggle=toggle;tutorialShown=shown;}
    boolean hasTutorialToggle(){return tutorialToggle!=null;}
    boolean tutorialShown(){return tutorialShown!=null&&tutorialShown.getAsBoolean();}

    Pending pending(){return pending;}
    private void confirm(){
        Pending choice=pending;pending=Pending.NONE;
        switch(choice){case RESTART->restart.run();case EXIT->exit.run();case RULES->switchMode.run();default->{}}
    }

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
        pending=Pending.NONE;
        shareMenu.reset();
        resetGesture();
    }

    DispatchGesture getGesture() { return gesture; }
    ShareMenu getShareMenu() { return shareMenu; }

    void advanceMenu(float delta) {
        pressAge=activePointer>=0?Math.min(UiTheme.PRESS_SECONDS,pressAge+delta):0;
        hoverValid=Gdx.app.getType()==Application.ApplicationType.Desktop&&insideViewport(Gdx.input.getX(),Gdx.input.getY());
        if(hoverValid)viewport.unproject(hoverPoint.set(Gdx.input.getX(),Gdx.input.getY()));
        pressValid=activePointer>=0&&!cancelled&&origin!=null;
        if(pressValid){
            int x=Gdx.input.getX(activePointer),y=Gdx.input.getY(activePointer);
            pressValid=insideViewport(x,y);
            if(pressValid){
                viewport.unproject(pressPoint.set(x,y));
                pressValid=Math.hypot(pressPoint.x-origin.x(),pressPoint.y-origin.y())<=DispatchGesture.DRAG_SLOP;
            }
        }
        if(focus!=null&&!currentFocusArea(focus))focus=null;
        if (session.getState()!=MatchState.RUNNING) shareMenu.reset();
        else if(!session.isPaused()) shareMenu.update(delta);
    }

    /** A destructive confirmation must be requested again after losing the app. */
    void onBackground() {
        pending = Pending.NONE;
        shareMenu.reset();
        resetGesture();
    }

    void resetGesture() {
        pointers.clear();
        focus=null;hoverValid=false;
        clearActive();
        cancelled = false;
    }

    private void clearActive() {
        activePointer = -1;
        pressAge=0;pressValid=false;
        gesture = null;
        origin = null;
        menuGesture = false;
    }

    private boolean playing() { return session.getState() == MatchState.RUNNING && !session.isPaused(); }

    boolean hovered(HudLayout.Area a){return hoverValid&&activePointer<0&&a.contains(hoverPoint.x,hoverPoint.y);}
    boolean hovered(HudLayout.Circle c){return hoverValid&&activePointer<0&&c.contains(hoverPoint.x,hoverPoint.y);}
    float press(HudLayout.Area a,boolean reduced){
        return pressValid&&origin!=null&&a.contains((float)origin.x(),(float)origin.y())?pressAmount(reduced):0;
    }
    float press(HudLayout.Circle c,boolean reduced){
        return pressValid&&origin!=null&&c.contains((float)origin.x(),(float)origin.y())?pressAmount(reduced):0;
    }
    private float pressAmount(boolean reduced){return reduced?1:.35f+.65f*VisualMotion.ease(pressAge/UiTheme.PRESS_SECONDS);}
    boolean focused(HudLayout.Area a){return a.equals(focus);}
    private boolean currentFocusArea(HudLayout.Area a){
        if(offersRematch()&&a.equals(HudLayout.REMATCH))return true;
        if(playing())return a.equals(HudLayout.pause(viewport.getWorldWidth()));
        if(a.equals(HudLayout.RESUME)||a.equals(HudLayout.RESTART))return true;
        if(pending!=Pending.NONE)return false;
        if(session.isPaused()&&hasTutorialToggle()&&a.equals(HudLayout.TUTORIAL_HINTS))return true;
        if(session.isPaused())return switchMode==null?a.equals(HudLayout.MODE_RESTART):a.equals(HudLayout.MODE_HALF)||a.equals(HudLayout.MENU_HALF);
        return hasNext.getAsBoolean()&&a.equals(HudLayout.MODE_RESTART);
    }
    private List<HudLayout.Area> focusAreas(){
        List<HudLayout.Area> a=new ArrayList<>();
        if(playing())a.add(HudLayout.pause(viewport.getWorldWidth()));
        else{
            a.add(HudLayout.RESUME);a.add(HudLayout.RESTART);
            if(pending!=Pending.NONE)return a;
            if(session.isPaused()&&switchMode!=null){a.add(HudLayout.MODE_HALF);a.add(HudLayout.MENU_HALF);}
            else if(session.isPaused()||hasNext.getAsBoolean())a.add(HudLayout.MODE_RESTART);
            if(offersRematch())a.add(HudLayout.REMATCH);
            if(session.isPaused()&&hasTutorialToggle())a.add(HudLayout.TUTORIAL_HINTS);
        }
        return a;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        if (button == Input.Buttons.RIGHT) {
            session.cancelSelection();
            clearActive();
            cancelled = true;
            cancel();
            return true;
        }
        if (button != Input.Buttons.LEFT) return false;
        pointers.add(pointer);
        if (pointers.size > 1 || cancelled) {
            session.cancelSelection();
            clearActive();
            cancelled = true;
            return true;
        }
        if (!insideViewport(screenX, screenY)) {
            session.cancelSelection();
            cancelled = true;
            return true;
        }
        activePointer = pointer;
        focus=null;pressAge=0;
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
        if (pointer == activePointer && gesture != null) {
            gesture.move(position(screenX, screenY));
        }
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
                    DispatchShare picked = shareMenu.tap((float)point.x(), (float)point.y(), viewport.getWorldWidth());
                    if (picked != null) session.setShare(picked);
                }
            } else if (gesture != null) {
                if (playing()) actionFeedback.accept(gesture.release(point));
            } else if (origin != null && origin.distanceTo(point) <= DispatchGesture.DRAG_SLOP) {
                handleTap((float)point.x(), (float)point.y());
            }
        }
        if(!insideViewport(screenX,screenY))session.cancelSelection();
        clearActive();
        if (pointers.size == 0) cancelled = false;
        return true;
    }

    @Override
    public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
        pointers.remove(pointer);
        session.cancelSelection();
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
            if(offersRematch()&&HudLayout.REMATCH.contains(x,y))rematch.run();
            else if (HudLayout.RESUME.contains(x, y)) resultPrimary.run();
            else if (HudLayout.RESTART.contains(x,y)) exit.run();
            else if (hasNext.getAsBoolean()&&HudLayout.MODE_RESTART.contains(x,y)) restart.run();
            return;
        }
        if (session.isPaused()) {
            if(pending!=Pending.NONE){
                // A second tap in the restart area cancels instead of destroying the battle.
                if(HudLayout.RESTART.contains(x,y))pending=Pending.NONE;
                else if(HudLayout.RESUME.contains(x,y))confirm();
                return;
            }
            if (HudLayout.RESUME.contains(x, y)) session.resume();
            else if (HudLayout.RESTART.contains(x, y)) pending=Pending.RESTART;
            else if (switchMode==null && HudLayout.MODE_RESTART.contains(x,y)) pending=Pending.EXIT;
            else if (switchMode!=null && HudLayout.MODE_HALF.contains(x,y)) pending=Pending.RULES;
            else if (switchMode!=null && HudLayout.MENU_HALF.contains(x,y)) pending=Pending.EXIT;
            else if (hasTutorialToggle()&&HudLayout.TUTORIAL_HINTS.contains(x,y))tutorialToggle.run();
            return;
        }
        if (HudLayout.pause(viewport.getWorldWidth()).expanded(8, 9).contains(x, y)) {
            session.pause();
        }
    }

    @Override
    public boolean keyDown(int keycode) {
        if(keycode==Input.Keys.TAB){
            List<HudLayout.Area> areas=focusAreas();
            boolean previous=Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)||Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);
            int i=areas.indexOf(focus);
            focus=areas.get(i<0?(previous?areas.size()-1:0):Math.floorMod(i+(previous?-1:1),areas.size()));
            return true;
        }
        if((keycode==Input.Keys.ENTER||keycode==Input.Keys.SPACE)&&focus!=null&&currentFocusArea(focus)){
            HudLayout.Area chosen=focus;resetGesture();handleTap(chosen.centerX(),chosen.centerY());return true;
        }
        if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.BACK) {
            boolean menuWasOpen = playing() && shareMenu.isOpen();
            resetGesture();
            if (menuWasOpen) { shareMenu.close(); return true; }
            if(pending!=Pending.NONE){pending=Pending.NONE;return true;}
            if(session.getState()!=MatchState.RUNNING){exit.run();return true;}
            if (session.getSelectedBase() != null) cancel();
            else if (session.isPaused()) session.resume();
            else session.pause();
            return true;
        }
        if (keycode == Input.Keys.R && (session.isPaused() || session.getState() != MatchState.RUNNING)) {
            resetGesture();
            if(session.getState()==MatchState.RUNNING){if(pending==Pending.NONE)pending=Pending.RESTART;}else restart.run();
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
        session.cancelSelection();
        actionFeedback.accept(BattleSession.Action.CANCELLED);
    }
}
