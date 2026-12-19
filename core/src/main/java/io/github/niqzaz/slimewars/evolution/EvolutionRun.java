package io.github.niqzaz.slimewars.evolution;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.*;
import java.util.*;

/** Immutable checkpoint; one legal transition per battle or reward, no permanent power. */
public record EvolutionRun(long seed,Difficulty difficulty,int stage,Phase phase,List<String> decisions) implements RunBattle {
    public static final int GENERATOR=1, STAGES=3;
    public enum Phase { READY,BATTLE,REWARD,COMPLETE,FAILED }
    public EvolutionRun {
        Objects.requireNonNull(difficulty);Objects.requireNonNull(phase);
        decisions=List.copyOf(decisions);
        if(stage<0||stage>=STAGES||decisions.size()!=stage
            ||phase==Phase.REWARD&&stage==2||phase==Phase.COMPLETE&&stage!=2)
            throw new IllegalArgumentException("Invalid checkpoint");
        for(int i=0;i<decisions.size();i++){
            String id=decisions.get(i);
            if(!id.equals("-")&&!offers(seed,i,decisions.subList(0,i)).contains(Mutation.byId(id)))
                throw new IllegalArgumentException("Invalid reward decision");
        }
    }
    public static EvolutionRun start(long seed,Difficulty difficulty){return new EvolutionRun(seed,difficulty,0,Phase.READY,List.of());}
    public static int sector(long seed,int stage){
        Random r=new Random(seed);
        int[] ids={1+6*r.nextInt(4),2+6*r.nextInt(4),3+6*r.nextInt(4)};
        return ids[stage];
    }
    public Expedition expedition(){return new Expedition(sector(seed,stage));}
    public List<Mutation> mutations(){return decisions.stream().filter(d->!d.equals("-")).map(Mutation::byId).collect(java.util.stream.Collectors.toList());}
    public EvolutionRules rules(){return new EvolutionRules(mutations());}
    public List<Mutation> offers(){return phase==Phase.REWARD?offers(seed,stage,decisions):List.of();}
    private static List<Mutation> offers(long seed,int stage,List<String> decisions){
        // Both remaining families have Nursery; the siege finale always has Fortress.
        List<Mutation> pool=new ArrayList<>(Arrays.asList(Mutation.values()));
        pool.removeIf(m->decisions.contains(m.id));
        Collections.shuffle(pool,new Random(seed ^ (0x534C494D45L*(stage+1))));
        return List.copyOf(pool.subList(0,Math.min(3,pool.size())));
    }
    public EvolutionRun begin(){
        if(phase==Phase.BATTLE)return this;
        if(phase!=Phase.READY)throw new IllegalStateException("Not ready");
        return new EvolutionRun(seed,difficulty,stage,Phase.BATTLE,decisions);
    }
    public BattleSession newSession(){
        if(phase!=Phase.BATTLE)throw new IllegalStateException("Not in battle");
        return expedition().newSession(difficulty,rules(),stage+1);
    }
    public EvolutionRun finish(BattleSession session){
        if(phase!=Phase.BATTLE||session.evolutionStage()!=stage+1||session.evolutionStages()!=STAGES||!expedition().equals(session.expedition())
            ||!session.getWorld().evolution().mutations().equals(rules().mutations())||session.getState()==MatchState.RUNNING)
            throw new IllegalStateException("Invalid result");
        Phase next=session.getState()!=MatchState.VICTORY?Phase.FAILED:stage==2?Phase.COMPLETE:Phase.REWARD;
        return new EvolutionRun(seed,difficulty,stage,next,decisions);
    }
    /** Null is an explicit skip; the same reward cannot be consumed twice. */
    public EvolutionRun choose(Mutation mutation){
        if(phase!=Phase.REWARD||mutation!=null&&!offers().contains(mutation))throw new IllegalStateException("Invalid reward");
        List<String> next=new ArrayList<>(decisions);next.add(mutation==null?"-":mutation.id);
        return new EvolutionRun(seed,difficulty,stage+1,Phase.READY,next);
    }
    public boolean finished(){return phase==Phase.COMPLETE||phase==Phase.FAILED;}
    public int wins(){return phase==Phase.COMPLETE?3:stage+(phase==Phase.REWARD?1:0);}
    public String encode(){
        return "1|"+GENERATOR+"|"+seed+"|"+difficulty.name()+"|"+stage+"|"+phase.name()+"|"+String.join(",",decisions)
            +"|"+sector(seed,0)+","+sector(seed,1)+","+sector(seed,2)+"|"+String.join(",",offers().stream().map(m->m.id).collect(java.util.stream.Collectors.toList()));
    }
    public static EvolutionRun decode(String value){
        if(value==null||value.length()>512)throw new IllegalArgumentException("Invalid save");
        String[] p=value.split("\\|",-1);
        if(p.length!=9||!p[0].equals("1")||!p[1].equals(Integer.toString(GENERATOR)))throw new IllegalArgumentException("Unknown save version");
        EvolutionRun run=new EvolutionRun(Long.parseLong(p[2]),Difficulty.valueOf(p[3]),Integer.parseInt(p[4]),Phase.valueOf(p[5]),
            p[6].isEmpty()?List.of():Arrays.asList(p[6].split(",",-1)));
        if(!run.encode().equals(value))throw new IllegalArgumentException("Inconsistent save");
        return run;
    }
}
