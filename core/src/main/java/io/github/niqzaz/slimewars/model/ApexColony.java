package io.github.niqzaz.slimewars.model;

/**
 * The finale's shield is authoritative, not a visual effect. Evaluate after all
 * ordered waves on a fixed tick; the resulting shield applies to the next tick.
 */
public final class ApexColony {
    public enum Kind { SYMBIONT, PULSAR }
    public enum Phase { SHIELDED, UNSEALING, EXPOSED, DEFEATED }
    public static final int CORE=9, FEEDER_A=7, FEEDER_B=8, UNSEAL_TICKS=40;
    private final Kind kind;
    private int charge;
    private Phase phase=Phase.SHIELDED;
    ApexColony(Kind kind){this.kind=java.util.Objects.requireNonNull(kind);}
    public Kind kind(){return kind;}
    public Phase phase(){return phase;}
    public int chargeTicks(){return charge;}
    public int feeders(GameWorld world){
        return (world.getBase(FEEDER_A).getOwner()==Faction.PLAYER?1:0)
            +(world.getBase(FEEDER_B).getOwner()==Faction.PLAYER?1:0);
    }
    public boolean conducting(GameWorld world){
        return world.hasTrailAtLevelIncident(Faction.PLAYER,2,FEEDER_A,FEEDER_B);
    }
    public static boolean feeder(int id){return id==FEEDER_A||id==FEEDER_B;}
    void update(GameWorld world){
        Base core=world.getBase(CORE);
        if(phase==Phase.DEFEATED||core.getOwner()==Faction.PLAYER){
            charge=UNSEAL_TICKS;phase=Phase.DEFEATED;core.setShielded(false);return;
        }
        boolean disrupted=kind==Kind.SYMBIONT?feeders(world)==2:feeders(world)>0&&conducting(world);
        charge=disrupted?Math.min(UNSEAL_TICKS,charge+1):0;
        phase=charge==UNSEAL_TICKS?Phase.EXPOSED:charge>0?Phase.UNSEALING:Phase.SHIELDED;
        core.setShielded(phase!=Phase.EXPOSED);
    }
}
