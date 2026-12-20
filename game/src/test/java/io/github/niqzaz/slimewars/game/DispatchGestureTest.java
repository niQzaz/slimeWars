package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.match.DispatchShare;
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
        session.setShare(DispatchShare.QUARTER);
        assertEquals(SENT, gesture(2).release(at(5)));
        assertEquals(45, session.getWorld().getBase(1).getGarrison());
        assertEquals(7, session.getWorld().getArmy(1).getSize());
    }

    @Test
    void selectedPercentageAppliesToDragAndPersistsAfterSending() {
        assertEquals(SELECTED, gesture(1).release(at(1)));
        session.setShare(DispatchShare.THREE_QUARTERS);
        assertEquals(SENT, gesture(1).release(at(2)));
        assertEquals(33, session.getWorld().getArmy(1).getSize());
        assertEquals(SELECTED, gesture(1).release(at(1)));
        assertEquals(9, session.getSelectedSendSize());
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
    void percentageAlwaysUsesTheCurrentGarrison() {
        session.clickBase(1);
        session.setShare(DispatchShare.ALL);
        session.getWorld().getBase(1).addUnits(10);
        assertEquals(55, session.getSelectedSendSize());
        session.getWorld().getBase(1).removeUnits(50);
        assertEquals(5, session.getSelectedSendSize());
        assertEquals(SENT, gesture(1).release(at(5)));
        assertEquals(5, session.getWorld().getArmy(1).getSize());
    }
    @Test
    void sweepsAlliesThenAttacksInSameTickUsingSharePerBase(){
        DispatchGesture drag=gesture(1);
        drag.move(at(2));
        drag.move(at(7));
        assertEquals(37,drag.totalSendSize());
        assertEquals(2,drag.sendingCount());
        assertTrue(session.getWorld().getArmies().isEmpty());
        long tick=session.getTick();
        assertEquals(GROUP_SENT,drag.release(at(7)));
        assertEquals(tick,session.getTick());
        assertEquals(2,session.getWorld().getArmies().size());
        assertEquals(22,session.getWorld().getArmy(1).getSize());
        assertEquals(15,session.getWorld().getArmy(2).getSize());
        assertEquals(1,session.getWorld().getArmy(1).getSourceBaseId());
        assertEquals(2,session.getWorld().getArmy(2).getSourceBaseId());
        assertEquals(7,session.getWorld().getArmy(1).getTargetBaseId());
        assertEquals(7,session.getWorld().getArmy(2).getTargetBaseId());
        assertEquals(23,session.getWorld().getBase(1).getGarrison());
        assertEquals(15,session.getWorld().getBase(2).getGarrison());
        assertEquals(CANCELLED,drag.release(at(7)));
        assertEquals(2,session.getWorld().getArmies().size());
    }

    @Test
    void friendlyDestinationIsNotASourceButPreviouslySweptAlliesAre(){
        session.getWorld().getBase(5).capture(Faction.PLAYER,20);
        DispatchGesture drag=gesture(1);
        drag.move(at(2));
        drag.move(at(5));
        assertEquals(37,drag.totalSendSize());
        assertEquals(GROUP_SENT,drag.release(at(5)));
        assertEquals(20,session.getWorld().getBase(5).getGarrison());
        assertTrue(session.getWorld().getArmies().stream().allMatch(a->a.getTargetBaseId()==5));
    }

    @Test
    void crossingSameAllyRepeatedlyNeverSendsTwice(){
        DispatchGesture drag=gesture(1);
        drag.move(at(2));drag.move(at(8));drag.move(at(2));drag.move(at(7));
        assertEquals(2,drag.sendingCount());
        assertEquals(GROUP_SENT,drag.release(at(7)));
        assertEquals(2,session.getWorld().getArmies().size());
    }

    @Test
    void sparseMotionSamplesEnrollAnAllyAlongTheSegment(){
        io.github.niqzaz.slimewars.model.GameWorld w=new io.github.niqzaz.slimewars.model.GameWorld(true);
        w.addBase(new io.github.niqzaz.slimewars.model.Base(1,new Position(150,350),Faction.PLAYER,20));
        w.addBase(new io.github.niqzaz.slimewars.model.Base(2,new Position(350,350),Faction.PLAYER,20));
        w.addBase(new io.github.niqzaz.slimewars.model.Base(3,new Position(550,350),Faction.ENEMY,20));
        session=new BattleSession(w);
        DispatchGesture drag=gesture(1);
        drag.move(at(3));
        assertEquals(2,drag.sendingCount());
        assertEquals(GROUP_SENT,drag.release(at(3)));
        assertEquals(2,w.getArmies().size());
    }

    @Test
    void grazingAnAllyOutsideJoinRadiusDoesNotAddIt(){
        io.github.niqzaz.slimewars.model.GameWorld w=new io.github.niqzaz.slimewars.model.GameWorld(true);
        w.addBase(new io.github.niqzaz.slimewars.model.Base(1,new Position(150,350),Faction.PLAYER,20));
        w.addBase(new io.github.niqzaz.slimewars.model.Base(2,new Position(350,395),Faction.PLAYER,20));
        w.addBase(new io.github.niqzaz.slimewars.model.Base(3,new Position(550,350),Faction.ENEMY,20));
        session=new BattleSession(w);
        assertEquals(SENT,gesture(1).release(at(3)));
        assertEquals(20,w.getBase(2).getGarrison());
    }

    @Test
    void capturedAndRecapturedMemberIsExcludedAndEmptyMemberDoesNotSend(){
        DispatchGesture drag=gesture(1);
        drag.move(at(2));
        session.getWorld().getBase(2).capture(Faction.ENEMY,5);
        session.getWorld().getBase(2).capture(Faction.PLAYER,40);
        drag.move(at(7));
        assertEquals(1,drag.sendingCount());
        assertEquals(SENT,drag.release(at(7)));
        assertEquals(40,session.getWorld().getBase(2).getGarrison());
        drag=gesture(1);drag.move(at(2));
        session.getWorld().getBase(2).removeUnits(40);
        assertEquals(SENT,drag.release(at(7)));
        assertEquals(0,session.getWorld().getBase(2).getGarrison());
        assertEquals(2,session.getWorld().getArmies().size());
    }

    @Test
    void groupCancelledOnEmptyDropOrOriginalTowerOrLostOrigin(){
        DispatchGesture drag=gesture(1);drag.move(at(2));
        assertEquals(CANCELLED,drag.release(new Position(30,180)));
        drag=gesture(1);drag.move(at(2));
        assertEquals(CANCELLED,drag.release(at(1)));
        drag=gesture(1);drag.move(at(2));
        session.getWorld().getBase(1).capture(Faction.ENEMY,9);
        assertEquals(CANCELLED,drag.release(at(7)));
        assertTrue(session.getWorld().getArmies().isEmpty());
    }

    @Test
    void eachSourceUsesCurrentGarrisonAndGlobalShare(){
        DispatchGesture drag=gesture(1);drag.move(at(2));drag.move(at(7));
        session.setShare(DispatchShare.QUARTER);
        session.getWorld().getBase(1).addUnits(3);
        session.getWorld().getBase(2).removeUnits(10);
        assertEquals(17,drag.totalSendSize());
        assertEquals(GROUP_SENT,drag.release(at(7)));
        assertEquals(12,session.getWorld().getArmy(1).getSize());
        assertEquals(5,session.getWorld().getArmy(2).getSize());
    }
}
