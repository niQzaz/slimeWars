package io.github.niqzaz.slimewars.game;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class TransitionGuardTest {
    @Test void onlyNearbyRepeatsAreBlocked() {
        var g=new TransitionGuard();
        assertFalse(g.blocks(305,306,0));
        g.arm(305,306,0);
        assertTrue(g.blocks(305,306,10_000_000L));
        assertTrue(g.blocks(325,307,349_999_999L));
        assertFalse(g.blocks(305,306,350_000_000L));
        g.arm(836,72,0);
        assertTrue(g.blocks(848,72,90_000_000L));
        assertFalse(g.blocks(305,306,100_000_000L));
    }
}
