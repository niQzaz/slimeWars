package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.Faction;
import io.github.niqzaz.slimewars.model.GameWorld;
import io.github.niqzaz.slimewars.model.Position;

/** Creates a fresh, original test map in world coordinates. */
public final class LevelFactory {
    public static final int WORLD_WIDTH = 1100;
    public static final int WORLD_HEIGHT = 700;
    public static final double BASE_RADIUS = 34.0;

    private LevelFactory() {}

    public static GameWorld createPrototype() { return createPrototype(true); }

    public static GameWorld createPrototype(boolean livingTrailsEnabled) {
        GameWorld world = new GameWorld(livingTrailsEnabled);

        // Player starts west, enemy east; several possible routes through the neutral center.
        add(world, 1, 150, 378, Faction.PLAYER, 45);
        add(world, 2, 255, 207, Faction.PLAYER, 30);
        add(world, 3, 950, 378, Faction.ENEMY, 35);
        add(world, 4, 845, 207, Faction.ENEMY, 24);

        add(world, 5, 365, 508, Faction.NEUTRAL, 8);
        add(world, 6, 735, 508, Faction.NEUTRAL, 8);
        add(world, 7, 550, 377, Faction.NEUTRAL, 12);
        add(world, 8, 415, 233, Faction.NEUTRAL, 6);
        add(world, 9, 685, 233, Faction.NEUTRAL, 6);

        return world;
    }

    private static void add(GameWorld world, int id, double x, double y, Faction owner, int garrison) {
        world.addBase(new Base(id, new Position(x, y), owner, garrison));
    }
}
