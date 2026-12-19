package io.github.niqzaz.slimewars.challenge;

import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.match.*;
import java.util.Objects;

/** A per-code checkpoint and personal record, ranked by wins, then sum of won battle ticks. */
public record ChallengeAttempt(ChallengeSpec spec, RunBattle run, long attempts,
                               long currentTicks, int bestWins, long bestTicks) {
    public ChallengeAttempt {
        Objects.requireNonNull(spec);Objects.requireNonNull(run);
        if(!spec.matches(run)||attempts<1||currentTicks<0||bestTicks<0||bestWins<wins(run)
            ||bestWins>spec.stages()||(bestWins==0)!=(bestTicks==0)||(wins(run)==0)!=(currentTicks==0)
            ||bestWins==wins(run)&&bestTicks>currentTicks)
            throw new IllegalArgumentException("Invalid challenge checkpoint");
    }
    public static ChallengeAttempt start(ChallengeSpec spec){return new ChallengeAttempt(spec,spec.start(),1,0,0,0);}
    public ChallengeAttempt retry(){
        if(!finished())throw new IllegalStateException("Challenge already active");
        return new ChallengeAttempt(spec,spec.start(),Math.addExact(attempts,1),0,bestWins,bestTicks);
    }
    public int wins(){return wins(run);}
    public boolean finished(){return run instanceof EvolutionRun e?e.finished():((RouteRun)run).finished();}
    private static int wins(RunBattle run){return run instanceof EvolutionRun e?e.wins():((RouteRun)run).wins();}
    private ChallengeAttempt step(RunBattle next){return new ChallengeAttempt(spec,next,attempts,currentTicks,bestWins,bestTicks);}
    public ChallengeAttempt begin(){return step(run instanceof EvolutionRun e?e.begin():((RouteRun)run).begin());}
    public ChallengeAttempt choose(Mutation mutation){return step(run instanceof EvolutionRun e?e.choose(mutation):((RouteRun)run).choose(mutation));}
    public ChallengeAttempt branch(int index){return step(((RouteRun)run).branch(index));}
    public ChallengeAttempt event(RouteRun.Event event){return step(((RouteRun)run).event(event));}
    public ChallengeAttempt finish(BattleSession session){
        RunBattle next=run instanceof EvolutionRun e?e.finish(session):((RouteRun)run).finish(session);
        long ticks=currentTicks;
        int won=wins(next);
        if(won>wins())ticks=Math.addExact(ticks,Math.max(1,session.getTick()));
        boolean better=won>bestWins||won==bestWins&&won>0&&ticks<bestTicks;
        return new ChallengeAttempt(spec,next,attempts,ticks,better?won:bestWins,better?ticks:bestTicks);
    }
    public String encode(){
        String checkpoint=run instanceof EvolutionRun e?e.encode():((RouteRun)run).encode();
        return "1\n"+spec.code()+"\n"+attempts+"\n"+currentTicks+"\n"+bestWins+"\n"+bestTicks+"\n"+checkpoint;
    }
    public static ChallengeAttempt decode(String value){
        if(value==null||value.length()>2048)throw new IllegalArgumentException("Invalid challenge checkpoint");
        String[] p=value.split("\n",-1);
        if(p.length!=7||!p[0].equals("1"))throw new IllegalArgumentException("Unknown challenge checkpoint");
        ChallengeSpec spec=ChallengeSpec.decode(p[1]);
        ChallengeAttempt a=new ChallengeAttempt(spec,spec.shortRun()?EvolutionRun.decode(p[6]):RouteRun.decode(p[6]),
            Long.parseLong(p[2]),Long.parseLong(p[3]),Integer.parseInt(p[4]),Long.parseLong(p[5]));
        if(!a.encode().equals(value))throw new IllegalArgumentException("Inconsistent challenge checkpoint");
        return a;
    }
}
