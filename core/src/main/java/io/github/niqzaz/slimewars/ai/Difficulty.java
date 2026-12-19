package io.github.niqzaz.slimewars.ai;

import java.util.Objects;

/** Changes decisions, never resources, movement, production or combat rules. */
public enum Difficulty {
    EASY, NORMAL, HARD;

    public EnemyAi.Settings tune(EnemyAi.Settings base) {
        Objects.requireNonNull(base);
        return switch (this) {
            case EASY -> new EnemyAi.Settings(base.initialDelayTicks()+40,
                (int)Math.ceil(base.decisionIntervalTicks()*1.6),base.reserve()+4,base.captureMargin()+1,false,base.strategic());
            case NORMAL -> base;
            case HARD -> new EnemyAi.Settings(base.initialDelayTicks()/2,
                Math.max(12,(int)Math.ceil(base.decisionIntervalTicks()*.65)),
                Math.max(3,base.reserve()-2),base.captureMargin()+2,true,base.strategic());
        };
    }
}
