package io.github.niqzaz.slimewars.mastery;

import io.github.niqzaz.slimewars.evolution.Mutation;

/** Mutually exclusive starting alternatives. A mutation occupies one of the two run slots. */
public enum Starter {
    BALANCED("balanced",null,null),
    NETWORK("network",Mutation.NEURAL_NETWORK,Achievement.TRAIL),
    VANGUARD("vanguard",Mutation.MOBILE_GEL,Achievement.RELAY);
    public final String id;
    public final Mutation mutation;
    public final Achievement requirement;
    Starter(String id,Mutation mutation,Achievement requirement){
        this.id=id;this.mutation=mutation;this.requirement=requirement;
    }
    public static Starter byId(String id){
        for(Starter s:values())if(s.id.equals(id))return s;
        throw new IllegalArgumentException("Unknown starter");
    }
}
