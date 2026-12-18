package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.Faction;
import io.github.niqzaz.slimewars.model.GameWorld;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LevelFactoryTest {
    @Test
    void prototypeHasFreshIndependentBasesForAllThreeFactions() {
        GameWorld first = LevelFactory.createPrototype();
        GameWorld second = LevelFactory.createPrototype();
        assertEquals(9, first.getBases().size());
        assertEquals(2, count(first, Faction.PLAYER));
        assertEquals(2, count(first, Faction.ENEMY));
        assertEquals(5, count(first, Faction.NEUTRAL));
        assertEquals(MatchState.RUNNING, MatchState.evaluate(first));
        assertTrue(first.getArmies().isEmpty());

        Base firstBase = first.getBase(1);
        Base secondBase = second.getBase(1);
        assertNotSame(firstBase, secondBase);
        assertEquals(firstBase.getPosition(), secondBase.getPosition());
        firstBase.removeUnits(10);
        assertEquals(45, secondBase.getGarrison());
    }

    @Test
    void basesFitOnMapAndHaveNonOverlappingHitRegions() {
        List<Base> bases = new ArrayList<>(LevelFactory.createPrototype().getBases());
        double radius = LevelFactory.BASE_RADIUS;
        for (int i = 0; i < bases.size(); i++) {
            Base base = bases.get(i);
            assertTrue(base.getPosition().x() >= 25 + radius);
            assertTrue(base.getPosition().x() <= LevelFactory.WORLD_WIDTH - 25 - radius);
            assertTrue(base.getPosition().y() >= 115 + radius);
            assertTrue(base.getPosition().y() <= 605 - radius);
            for (int j = i + 1; j < bases.size(); j++) {
                assertTrue(base.getPosition().distanceTo(bases.get(j).getPosition()) > 2 * radius);
            }
        }
    }

    private long count(GameWorld world, Faction faction) {
        return world.getBases().stream().filter(base -> base.getOwner() == faction).count();
    }
}
