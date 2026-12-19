package io.github.niqzaz.slimewars.evolution;

import io.github.niqzaz.slimewars.model.BaseRole;

/** Stable IDs and tuning values shared by simulation and presentation. */
public enum Mutation {
    REGENERATION("regeneration",15,-10,0,0),
    LIVING_ARMOR("living-armor",-10,0,0,0),
    NEURAL_NETWORK("neural-network",-8,0,4,0),
    SPORE_NURSERY("spore-nursery",20,0,0,0),
    PARASITIC_PULSE("parasitic-pulse",-10,0,0,3),
    MOBILE_GEL("mobile-gel",0,12,-3,0);
    public static final int OTHER_NURSERY_PRODUCTION=-8;
    public static final int ARMOR_PERIOD=2;
    public final String id;
    public final int productionPercent, speedPercent, trailSeconds, captureUnits;
    Mutation(String id,int production,int speed,int trail,int capture){
        this.id=id;productionPercent=production;speedPercent=speed;trailSeconds=trail;captureUnits=capture;
    }
    public double production(BaseRole role){
        int percent=switch(this){
            case LIVING_ARMOR -> role==BaseRole.FORTRESS?productionPercent:0;
            case SPORE_NURSERY -> role==BaseRole.NURSERY?productionPercent:OTHER_NURSERY_PRODUCTION;
            default -> productionPercent;
        };
        return 1+percent/100.0;
    }
    public static Mutation byId(String id){
        for(Mutation m:values())if(m.id.equals(id))return m;
        throw new IllegalArgumentException("Unknown mutation");
    }
}
