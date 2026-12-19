package io.github.niqzaz.slimewars.match;

import java.util.List;

/** Independent of the fixed sector's legacy objective and record identity. */
public enum ExpeditionObjective {
    CONQUEST, RELAY_HOLD, DUAL_RELAY;
    public static ExpeditionObjective legacy(Expedition sector){return sector.control()?RELAY_HOLD:CONQUEST;}
    public List<Integer> targets(Expedition sector){
        return switch(this){
            case CONQUEST->List.of();
            case RELAY_HOLD->List.of(sector.targetId());
            case DUAL_RELAY->{
                if(sector.layout()==Expedition.Layout.SIEGE)throw new IllegalArgumentException("Dual relays require a crossing or flank map");
                yield List.of(7,8);
            }
        };
    }
}
