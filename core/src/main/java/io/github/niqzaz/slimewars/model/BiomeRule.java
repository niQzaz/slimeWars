package io.github.niqzaz.slimewars.model;

/** Symmetric, immutable environment modifiers. The neutral default preserves all old worlds. */
public enum BiomeRule {
    NONE(0,0,0), FOREST(4,0,0), CRYSTAL(0,0,25), ICE(0,-15,0);
    public final int trailSeconds, offTrailPercent, relayProductionPercent;
    BiomeRule(int trailSeconds,int offTrailPercent,int relayProductionPercent){
        this.trailSeconds=trailSeconds;this.offTrailPercent=offTrailPercent;this.relayProductionPercent=relayProductionPercent;
    }
    public int trailTicks(){return trailSeconds*20;}
    public double offTrailSpeed(){return 1+offTrailPercent/100.0;}
    public double production(BaseRole role){return role==BaseRole.RELAY?1+relayProductionPercent/100.0:1;}
    /** Stable correspondence with the existing eight sector backgrounds. */
    public static BiomeRule forSectorIndex(int index){
        return switch(index){case 0->FOREST;case 1->CRYSTAL;case 4->ICE;default->NONE;};
    }
}
