package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.ai.EnemyAi;
import io.github.niqzaz.slimewars.evolution.EvolutionRules;
import io.github.niqzaz.slimewars.model.*;
import java.util.List;
import java.util.Set;
import static io.github.niqzaz.slimewars.model.BaseRole.*;
import static io.github.niqzaz.slimewars.model.Faction.*;

/** Practice only. No campaign, challenge, sector or checkpoint identifiers. */
public enum FrontMap {
    LAST_WAVE(ExpeditionObjective.RELAY_HOLD, List.of(8)),
    CENTER(ExpeditionObjective.RELAY_HOLD, List.of(11)),
    WINGS(ExpeditionObjective.DUAL_RELAY, List.of(7,8)),
    NURSERY_PASS(ExpeditionObjective.CONQUEST, List.of());

    private final ExpeditionObjective objective;
    private final List<Integer> targets;
    FrontMap(ExpeditionObjective objective, List<Integer> targets) {
        this.objective = objective;
        this.targets = targets;
    }
    public List<Integer> targets() { return targets; }

    public BattleSession start(Difficulty difficulty, boolean trails) {
        return start(difficulty, trails, true);
    }
    /** The same map with the previous policy serves as the headless control. */
    public BattleSession start(Difficulty difficulty, boolean trails, boolean coordinated) {
        int delay = this == LAST_WAVE ? 110 : 80;
        var settings = difficulty.tune(new EnemyAi.Settings(delay, 40, 8, 2, true).withStrategy());
        var ai = new EnemyAi(settings, Set.copyOf(targets), coordinated);
        return new BattleSession(field(trails), ai, null, 0, 0, objective, this);
    }

    private GameWorld field(boolean trails) {
        if (this == CENTER) {
            // Practice handicap only: dumping 100% should expose both starting bases.
            GameWorld center = new Expedition(2).createField(trails, EvolutionRules.NONE, BiomeRule.NONE);
            center.getBase(1).removeUnits(4);
            center.getBase(3).removeUnits(4);
            return center;
        }
        Border border = switch (this) {
            case WINGS -> new Border(550,List.of(new Border.Gate(5,8,232),new Border.Gate(7,6,472)));
            case NURSERY_PASS -> new Border(550,List.of(new Border.Gate(5,6,350)));
            default -> Border.OPEN;
        };
        GameWorld w = new GameWorld(trails, EvolutionRules.NONE, BiomeRule.NONE, border);
        switch (this) {
            case LAST_WAVE -> {
                add(w,1,155,450,PLAYER,34,STANDARD);
                add(w,2,730,445,ENEMY,46,STANDARD);
                add(w,3,245,215,PLAYER,22,NURSERY);
                add(w,4,885,225,ENEMY,28,NURSERY);
                add(w,5,444,493,NEUTRAL,10,FORTRESS);
                add(w,8,450,260,PLAYER,8,RELAY);
            }
            case WINGS -> {
                pair(w,1,145,470,40,STANDARD);
                pair(w,3,200,215,32,NURSERY);
                add(w,5,408,232,PLAYER,23,STANDARD);
                add(w,8,692,232,ENEMY,18,RELAY);
                add(w,7,408,472,PLAYER,18,RELAY);
                add(w,6,692,472,ENEMY,23,STANDARD);
            }
            case NURSERY_PASS -> {
                pair(w,1,156,225,38,STANDARD);
                pair(w,3,215,483,29,NURSERY);
                pair(w,5,405,350,18,RELAY);
            }
            default -> throw new IllegalStateException();
        }
        return w;
    }
    private static void pair(GameWorld w,int id,int x,int y,int n,BaseRole role) {
        add(w,id,x,y,PLAYER,n,role);
        add(w,id+1,1100-x,y,ENEMY,n,role);
    }
    private static void add(GameWorld w,int id,int x,int y,Faction owner,int n,BaseRole role) {
        w.addBase(new Base(id,new Position(x,y),owner,n,Base.DEFAULT_PRODUCTION_RATE,role));
    }
}
