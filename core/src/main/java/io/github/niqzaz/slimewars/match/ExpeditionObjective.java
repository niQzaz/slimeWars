package io.github.niqzaz.slimewars.match;

import java.util.List;

/** Independent of the fixed sector's legacy objective and record identity. */
public enum ExpeditionObjective {
    CONQUEST, RELAY_HOLD, DUAL_RELAY, APEX_SYMBIONT, APEX_PULSAR;
    public boolean apex(){return this==APEX_SYMBIONT||this==APEX_PULSAR;}
    public io.github.niqzaz.slimewars.model.ApexColony.Kind apexKind(){
        return switch(this){
            case APEX_SYMBIONT->io.github.niqzaz.slimewars.model.ApexColony.Kind.SYMBIONT;
            case APEX_PULSAR->io.github.niqzaz.slimewars.model.ApexColony.Kind.PULSAR;
            default->throw new IllegalStateException("Not an Apex objective");
        };
    }
    public static ExpeditionObjective legacy(Expedition sector){return sector.control()?RELAY_HOLD:CONQUEST;}
    public List<Integer> targets(Expedition sector){
        return switch(this){
            case CONQUEST->List.of();
            case APEX_SYMBIONT, APEX_PULSAR->List.of(7,8);
            case RELAY_HOLD->List.of(sector.targetId());
            case DUAL_RELAY->{
                if(sector.layout()==Expedition.Layout.SIEGE)throw new IllegalArgumentException("Dual relays require a crossing or flank map");
                yield List.of(7,8);
            }
        };
    }
}
