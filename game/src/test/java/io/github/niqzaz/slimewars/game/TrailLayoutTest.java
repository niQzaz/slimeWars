package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class TrailLayoutTest {
    @Test
    void reverseDirectionUsesOppositeOffsetAndArrowOrientation() {
        Position a=new Position(100,300), b=new Position(500,300);
        TrailLayout.Segment forward=TrailLayout.segment(a,b), reverse=TrailLayout.segment(b,a);
        assertNotNull(forward);
        assertNotNull(reverse);
        assertEquals(1f,forward.ux());
        assertEquals(-1f,reverse.ux());
        assertEquals(309f,forward.at(.5f,0).y());
        assertEquals(291f,reverse.at(.5f,0).y());
        assertEquals(304f,forward.length());
    }

    @Test
    void degenerateAndTooShortRoutesDoNotDrawThroughNests() {
        assertNull(TrailLayout.segment(new Position(0,0),new Position(0,0)));
        assertNull(TrailLayout.segment(new Position(0,0),new Position(80,0)));
    }

    @Test
    void labelsAvoidBasesOtherLabelsAndFooter() {
        Base b=new Base(1,new Position(200,350),Faction.PLAYER,5);
        assertFalse(TrailLayout.labelClear(new TrailLayout.Point(200,350),List.of(b),List.of()));
        assertFalse(TrailLayout.labelClear(new TrailLayout.Point(500,115),List.of(b),List.of()));
        assertFalse(TrailLayout.labelClear(new TrailLayout.Point(500,350),List.of(b),List.of(new TrailLayout.Point(510,353))));
        assertTrue(TrailLayout.labelClear(new TrailLayout.Point(500,350),List.of(b),List.of()));
    }
}
