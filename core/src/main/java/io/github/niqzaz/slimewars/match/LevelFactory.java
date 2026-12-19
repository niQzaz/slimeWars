package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.ai.EnemyAi;
import io.github.niqzaz.slimewars.model.BaseRole;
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
        return createMap(livingTrailsEnabled,false);
    }

    /** Same nine positions and garrisons; symmetric role pairs and a central fortress. */
    public static GameWorld createSpecializedSkirmish(boolean livingTrailsEnabled) {
        return createMap(livingTrailsEnabled,true);
    }

    public static BattleSession newSkirmish(boolean trails,Difficulty difficulty) {
        return new BattleSession(createSpecializedSkirmish(trails),
            new EnemyAi(difficulty.tune(new EnemyAi.Settings(80,40,8,2,true).withStrategy())));
    }

    private static GameWorld createMap(boolean livingTrailsEnabled,boolean roles) {
        GameWorld world = new GameWorld(livingTrailsEnabled);

        // Player starts west, enemy east; several possible routes through the neutral center.
        add(world, roles, 1, 150, 378, Faction.PLAYER, 45);
        add(world, roles, 2, 255, 207, Faction.PLAYER, 30);
        add(world, roles, 3, 950, 378, Faction.ENEMY, 35);
        add(world, roles, 4, 845, 207, Faction.ENEMY, 24);

        add(world, roles, 5, 365, 508, Faction.NEUTRAL, 8);
        add(world, roles, 6, 735, 508, Faction.NEUTRAL, 8);
        add(world, roles, 7, 550, 377, Faction.NEUTRAL, 12);
        add(world, roles, 8, 415, 233, Faction.NEUTRAL, 6);
        add(world, roles, 9, 685, 233, Faction.NEUTRAL, 6);

        return world;
    }

    private static void add(GameWorld world,boolean roles,int id,double x,double y,Faction owner,int garrison) {
        BaseRole role=roles?switch(id){
            case 2,4,5,6 -> BaseRole.NURSERY;
            case 7 -> BaseRole.FORTRESS;
            case 8,9 -> BaseRole.RELAY;
            default -> BaseRole.STANDARD;
        }:BaseRole.STANDARD;
        world.addBase(new Base(id,new Position(x,y),owner,garrison,Base.DEFAULT_PRODUCTION_RATE,role));
    }
}
