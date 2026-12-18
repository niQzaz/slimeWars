package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.match.DispatchShare;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ShareMenuTest {
    @Test
    void closedCircleOpensAndAllFourBubblesCanBeChosen() {
        for (float width : new float[]{1100,1555}) {
            for (DispatchShare share : DispatchShare.values()) {
                ShareMenu menu = new ShareMenu();
                HudLayout.Circle main=HudLayout.shareToggle(width);
                assertTrue(menu.intercepts(main.x(),main.y(),width));
                assertNull(menu.tap(main.x(),main.y(),width));
                assertTrue(menu.isOpen());
                menu.update(.3f);
                assertEquals(1f,menu.easedProgress());
                HudLayout.Circle option=HudLayout.shareOption(width,share.ordinal(),1);
                assertEquals(share,menu.tap(option.x(),option.y(),width));
                assertFalse(menu.isOpen());
                menu.update(.2f);
                assertFalse(menu.isVisible());
            }
        }
    }

    @Test
    void animationAndHitBoundsStayWithinFooter() {
        ShareMenu menu = new ShareMenu();
        HudLayout.Circle main=HudLayout.shareToggle(1100);
        menu.tap(main.x(),main.y(),1100);
        menu.update(.1f);
        assertTrue(menu.easedProgress()>0 && menu.easedProgress()<1);
        for (DispatchShare share : DispatchShare.values()) {
            HudLayout.Circle option=HudLayout.shareOption(1100,share.ordinal(),menu.easedProgress());
            assertTrue(option.y()+option.radius()<HudLayout.BOARD_BOTTOM);
            assertTrue(option.y()-option.radius()>=0);
        }
        menu.reset();
        assertFalse(menu.isOpen());
        assertFalse(menu.isVisible());
    }

    @Test
    void outsideTapDismissesInsteadOfLeakingToBoard() {
        ShareMenu menu = new ShareMenu();
        HudLayout.Circle main=HudLayout.shareToggle(1100);
        menu.tap(main.x(),main.y(),1100);
        menu.update(.3f);
        assertTrue(menu.intercepts(150,378,1100));
        assertNull(menu.tap(150,378,1100));
        assertFalse(menu.isOpen());
        assertFalse(menu.intercepts(150,378,1100));
    }

    @Test
    void earlyTapCannotChooseAnOverlappingOption() {
        ShareMenu menu = new ShareMenu();
        HudLayout.Circle main=HudLayout.shareToggle(1100);
        menu.tap(main.x(),main.y(),1100);
        menu.update(.01f);
        assertNull(menu.tap(main.x()-70,main.y(),1100));
        assertFalse(menu.isOpen());
    }

    @Test
    void visualBudgetAndFourProportionsAreBounded() {
        assertEquals(1, SwarmLayout.samples(1));
        assertEquals(8, SwarmLayout.samples(Integer.MAX_VALUE));
        assertEquals(1, SwarmLayout.stride(900));
        assertEquals(2, SwarmLayout.stride(901));
        assertEquals(3, SwarmLayout.stride(2700));
        assertEquals(25,DispatchShare.QUARTER.unitsFrom(101));
        assertEquals(50,DispatchShare.HALF.unitsFrom(101));
        assertEquals(75,DispatchShare.THREE_QUARTERS.unitsFrom(101));
        assertEquals(101,DispatchShare.ALL.unitsFrom(101));
    }
}
