package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.campaign.CampaignLevel;

/** Visual identity only: painted terrain and atmosphere never affect pathfinding or saves. */
enum Biome {
    FOREST("Glowing forest",0x82e9b9),
    CRYSTAL("Crystal caverns",0xbba0ff),
    MUSHROOM("Mushroom valley",0xffcb92),
    RUINS("Flooded ruins",0x76dbe4),
    ICE("Frozen lands",0xc6eaff),
    VOLCANO("Volcanic wastes",0xff9a62),
    SWAMP("Luminous swamp",0x88f4ce),
    HEART("Colony heart",0xffb5c5);
    final String title;
    final int light;
    Biome(String title,int light){this.title=title;this.light=light;}
    static Biome forLevel(CampaignLevel level){
        if(level==null)return FOREST;
        return switch(level){
            case FIRST_CONTACT->FOREST;case CROSSROADS->CRYSTAL;
            case SPLIT_STREAM->MUSHROOM;case BLOOM_BASIN->RUINS;
            case LANTERN_RIDGE->ICE;case TWIN_DELTA->VOLCANO;
            case SPORE_RING->SWAMP;case HEART_OF_GEL->HEART;
            case ROOTWORKS->MUSHROOM;case SHELL_PASS->CRYSTAL;
            case CURRENT_GATE->RUINS;case MYCELIAL_SIEGE->SWAMP;
            case AMBER_BREACH->FOREST;case FLOODED_FLANK->RUINS;
            case BIFURCATED_FRONT->VOLCANO;case CITADEL_BREACH->CRYSTAL;
        };
    }
    int column(){return ordinal()%2;}
    int row(){return ordinal()/2;}
}
