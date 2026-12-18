package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.match.LevelFactory;
import io.github.niqzaz.slimewars.model.Faction;
import io.github.niqzaz.slimewars.model.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.github.niqzaz.slimewars.match.BattleSession.Action.*;
import static org.junit.jupiter.api.Assertions.*;

class DispatchGestureTest {
    private BattleSession session;

    @BeforeEach
    void start() { session = new BattleSession(LevelFactory.createPrototype()); }

    private Position at(int id) { return session.getWorld().getBase(id).getPosition(); }
    private DispatchGesture gesture(int id) { return new DispatchGesture(session, at(id)); }

    @Test
    void draggingOnlyPreviewsUntilReleaseThenSendsHalfOnce() {
        DispatchGesture drag = gesture(1);
        drag.move(at(5));
        assertTrue(drag.isDragging());
        assertEquals(5, drag.hover().getId());
        assertTrue(session.getWorld().getArmies().isEmpty());
        assertEquals(SENT, drag.release(at(5)));
        assertEquals(1, session.getWorld().getArmies().size());
        assertEquals(22, session.getWorld().getArmy(1).getSize());
        assertEquals(23, session.getWorld().getBase(1).getGarrison());
    }

    @Test
    void dragStartsFromTouchedBaseEvenIfAnotherBaseWasSelected() {
        session.clickBase(1);
        session.setSelectedSendSize(7);
        assertEquals(SENT, gesture(2).release(at(5)));
        assertEquals(45, session.getWorld().getBase(1).getGarrison());
        assertEquals(15, session.getWorld().getArmy(1).getSize());
    }

    @Test
    void selectedAmountAppliesToDragAndIsResetAfterSending() {
        assertEquals(SELECTED, gesture(1).release(at(1)));
        session.setSelectedSendSize(13);
        assertEquals(SENT, gesture(1).release(at(2)));
        assertEquals(13, session.getWorld().getArmy(1).getSize());
        assertEquals(SELECTED, gesture(1).release(at(1)));
        assertEquals(16, session.getSelectedSendSize());
    }

    @Test
    void tapThenTapIsStillAvailable() {
        assertEquals(SELECTED, gesture(1).release(at(1)));
        assertEquals(SENT, gesture(5).release(at(5)));
        assertEquals(22, session.getWorld().getArmy(1).getSize());
    }

    @Test
    void invalidDropsAndHostileOriginsDoNotDispatch() {
        assertEquals(CANCELLED, gesture(1).release(new Position(30, 180)));
        assertEquals(CANCELLED, gesture(1).release(new Position(600, 50)));
        assertEquals(CANCELLED, gesture(3).release(at(5)));
        assertEquals(CANCELLED, new DispatchGesture(session, new Position(30, 180)).release(at(5)));
        DispatchGesture loop = gesture(1);
        loop.move(at(5));
        assertEquals(CANCELLED, loop.release(at(1)));
        assertTrue(session.getWorld().getArmies().isEmpty());
    }

    @Test
    void pausedOrLostSourceCannotDispatch() {
        DispatchGesture drag = gesture(1);
        session.pause();
        assertEquals(PAUSED, drag.release(at(5)));
        session.resume();
        drag = gesture(1);
        session.getWorld().getBase(1).capture(Faction.ENEMY, 10);
        assertEquals(CANCELLED, drag.release(at(5)));
        assertTrue(session.getWorld().getArmies().isEmpty());
    }

    @Test
    void exactAmountClampsAfterLossAndDoesNotGrowWithProduction() {
        session.clickBase(1);
        session.setSelectedSendSize(30);
        session.getWorld().getBase(1).addUnits(10);
        assertEquals(30, session.getSelectedSendSize());
        session.getWorld().getBase(1).removeUnits(50);
        assertEquals(5, session.getSelectedSendSize());
        assertEquals(SENT, gesture(1).release(at(5)));
        assertEquals(5, session.getWorld().getArmy(1).getSize());
    }

    @Test
    void sliderMapsEntireGarrisonIncludingTinyAndMaximumCounts() {
        HudLayout.Area a = HudLayout.amountSlider(1100);
        assertEquals(1, HudLayout.sliderUnits(a,a.x(),45));
        assertEquals(23, HudLayout.sliderUnits(a,a.centerX(),45));
        assertEquals(45, HudLayout.sliderUnits(a,a.x()+a.width(),45));
        assertEquals(1, HudLayout.sliderUnits(a,a.centerX(),1));
        assertEquals(0, HudLayout.sliderUnits(a,a.centerX(),0));
        assertEquals(Integer.MAX_VALUE,HudLayout.sliderUnits(a,a.x()+a.width(),Integer.MAX_VALUE));
    }
}
