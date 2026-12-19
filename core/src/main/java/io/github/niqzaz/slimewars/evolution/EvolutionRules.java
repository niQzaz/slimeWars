package io.github.niqzaz.slimewars.evolution;

import io.github.niqzaz.slimewars.model.*;
import java.util.*;

/** Player-only immutable rules; standard worlds use NONE including Classic. */
public final class EvolutionRules {
    public static final EvolutionRules NONE=new EvolutionRules(List.of());
    private final List<Mutation> mutations;
    public EvolutionRules(Collection<Mutation> mutations){
        EnumSet<Mutation> set=EnumSet.noneOf(Mutation.class);
        for(Mutation m:mutations)if(!set.add(Objects.requireNonNull(m)))throw new IllegalArgumentException("Duplicate mutation");
        if(set.size()>2)throw new IllegalArgumentException("Too many mutations");
        this.mutations=List.copyOf(set);
    }
    public List<Mutation> mutations(){return mutations;}
    public double production(Faction owner,BaseRole role){
        if(owner!=Faction.PLAYER)return 1;
        double factor=1;for(Mutation m:mutations)factor*=m.production(role);return factor;
    }
    public double speed(Faction owner){
        if(owner!=Faction.PLAYER)return 1;
        double factor=1;for(Mutation m:mutations)factor*=1+m.speedPercent/100.0;return factor;
    }
    public int trailTicks(Faction owner){
        return owner==Faction.PLAYER?mutations.stream().mapToInt(m->m.trailSeconds*20).sum():0;
    }
    public int armorPeriod(Faction owner,BaseRole role){
        if(role!=BaseRole.FORTRESS)return 0;
        return owner==Faction.PLAYER&&mutations.contains(Mutation.LIVING_ARMOR)?Mutation.ARMOR_PERIOD:3;
    }
    public int captureUnits(Faction owner){
        return owner==Faction.PLAYER&&mutations.contains(Mutation.PARASITIC_PULSE)?Mutation.PARASITIC_PULSE.captureUnits:0;
    }
}
