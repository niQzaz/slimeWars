package io.github.niqzaz.slimewars.evolution;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.BiomeRule;
import io.github.niqzaz.slimewars.mastery.Starter;
import java.util.*;
import java.util.stream.Collectors;

/** Versioned, immutable five-battle route. All saved decisions are replayed and validated. */
public final class RouteRun implements RunBattle {
    public static final int GENERATOR=2, SPECIALIZATION_GENERATOR=3, APEX_GENERATOR=4, STAGES=5;
    public enum Phase { READY, BATTLE, REWARD, ROUTE, EVENT, COMPLETE, FAILED }
    public enum Event { KEEP, ADAPT, REMOVE }
    public record Node(Expedition expedition,boolean elite) {}
    private final int generator;
    private final Starter starter;
    private final long seed;
    private final Difficulty difficulty;
    private final List<String> history;
    private final List<Node> nodes;
    private final List<Mutation> mutations;
    private final List<Mutation> discovered;
    private final Phase phase;
    private final int wins;
    private RouteRun(int generator,long seed,Difficulty difficulty,List<String> history){
        if(generator!=1&&generator!=GENERATOR&&generator!=SPECIALIZATION_GENERATOR&&generator!=APEX_GENERATOR)throw new IllegalArgumentException("Unknown route generator");
        this.generator=generator;this.seed=seed;this.difficulty=Objects.requireNonNull(difficulty);this.history=List.copyOf(history);
        State s=new State(generator,seed);
        if(generator>=SPECIALIZATION_GENERATOR){
            if(history.isEmpty()||!history.get(0).startsWith("S:"))throw new IllegalArgumentException("Missing starter");
            starter=Starter.byId(history.get(0).substring(2));
            if(starter==Starter.BALANCED&&generator==SPECIALIZATION_GENERATOR)throw new IllegalArgumentException("Invalid specialized route");
            if(starter.mutation!=null)s.add(starter.mutation);
        }else starter=Starter.BALANCED;
        for(int i=generator>=SPECIALIZATION_GENERATOR?1:0;i<history.size();i++)s.apply(history.get(i));
        nodes=List.copyOf(s.nodes);mutations=List.copyOf(s.mutations);discovered=List.copyOf(s.discovered);phase=s.phase;wins=s.wins;
    }
    public static RouteRun start(long seed,Difficulty difficulty){
        return new RouteRun(GENERATOR,seed,difficulty,List.of());
    }
    public static RouteRun start(long seed,Difficulty difficulty,Starter starter){
        Objects.requireNonNull(starter);
        return starter==Starter.BALANCED?start(seed,difficulty):new RouteRun(SPECIALIZATION_GENERATOR,seed,difficulty,List.of("S:"+starter.id));
    }
    /** New routes only. Old factory methods remain deterministic for legacy replays. */
    public static RouteRun startApex(long seed,Difficulty difficulty,Starter starter){
        return new RouteRun(APEX_GENERATOR,seed,difficulty,List.of("S:"+Objects.requireNonNull(starter).id));
    }
    /** Shared-code replay of the original generator, never re-rolls legacy routes. */
    public static RouteRun startVersioned(int generator,long seed,Difficulty difficulty,Starter starter){
        Objects.requireNonNull(starter);
        if(generator<SPECIALIZATION_GENERATOR&&starter!=Starter.BALANCED)
            throw new IllegalArgumentException("Legacy route requires balanced starter");
        return new RouteRun(generator,seed,difficulty,generator>=SPECIALIZATION_GENERATOR?List.of("S:"+starter.id):List.of());
    }
    public boolean hasApex(){return generator==APEX_GENERATOR;}
    public ExpeditionObjective finale(){return !hasApex()?ExpeditionObjective.CONQUEST:
        (seed&1)==0?ExpeditionObjective.APEX_SYMBIONT:ExpeditionObjective.APEX_PULSAR;}
    public Starter starter(){return starter;}
    public int generator(){return generator;}
    public long seed(){return seed;}
    public Difficulty difficulty(){return difficulty;}
    public int stage(){return nodes.size()-1;}
    public int wins(){return wins;}
    public Phase phase(){return phase;}
    public List<Node> nodes(){return nodes;}
    /** Acquisition order is retained for oldest-first replacement. */
    public List<Mutation> mutations(){return mutations;}
    public List<Mutation> discoveredMutations(){return discovered;}
    public EvolutionRules rules(){return new EvolutionRules(mutations);}
    public Node node(){return nodes.get(stage());}
    public Expedition expedition(){return node().expedition();}
    public BiomeRule biome(Node n){return generator==1?BiomeRule.NONE:BiomeRule.forSectorIndex(n.expedition().biomeIndex());}
    public ExpeditionObjective objective(int stage,Node n){
        return hasApex()&&stage==STAGES-1?finale():generator>=2&&stage==2?ExpeditionObjective.DUAL_RELAY:ExpeditionObjective.legacy(n.expedition());
    }
    public BiomeRule biome(){return biome(node());}
    public ExpeditionObjective objective(){return objective(stage(),node());}
    public boolean finished(){return phase==Phase.COMPLETE||phase==Phase.FAILED;}
    public List<Node> branches(){return phase==Phase.ROUTE?paths(generator,seed,stage()+1,nodes):List.of();}
    public List<Mutation> offers(){return phase==Phase.REWARD?rewards(seed,stage(),nodes,mutations,node().elite()?3:2):List.of();}
    public Mutation replacement(){
        return mutations.size()==2?mutations.get(0):null;
    }
    public Mutation eventMutation(){
        if(phase!=Phase.EVENT)throw new IllegalStateException("Not at event");
        return rewards(seed^0x4556454E54L,stage(),nodes,mutations,1).get(0);
    }
    private RouteRun next(String token){
        List<String> actions=new ArrayList<>(history);actions.add(token);
        return new RouteRun(generator,seed,difficulty,actions);
    }
    public RouteRun begin(){return phase==Phase.BATTLE?this:next("B");}
    @Override public BattleSession newSession(){
        if(phase!=Phase.BATTLE)throw new IllegalStateException("Not in battle");
        return expedition().newSession(difficulty,rules(),stage()+1,STAGES,node().elite(),biome(),objective());
    }
    public RouteRun finish(BattleSession session){
        if(phase!=Phase.BATTLE||session.evolutionStage()!=stage()+1||session.evolutionStages()!=STAGES
            ||!expedition().equals(session.expedition())||!session.getWorld().evolution().mutations().equals(rules().mutations())
            ||session.getWorld().biome()!=biome()||session.objective()!=objective()
            ||session.getState()==MatchState.RUNNING)throw new IllegalStateException("Invalid result");
        return next(session.getState()==MatchState.VICTORY?"W":"L");
    }
    public RouteRun choose(Mutation mutation){return next("R:"+(mutation==null?"-":mutation.id));}
    public RouteRun branch(int index){return next("C:"+index);}
    public RouteRun event(Event event){return next("E:"+Objects.requireNonNull(event).name());}
    public String encode(){
        return "1|"+generator+"|"+seed+"|"+difficulty.name()+"|"+String.join(",",history)+"|"+phase.name()+"|"+wins
            +"|"+nodes.stream().map(n->n.expedition().number()+(n.elite()?"E":"N")).collect(Collectors.joining(","))
            +"|"+mutations.stream().map(m->m.id).collect(Collectors.joining(","));
    }
    public static RouteRun decode(String value){
        if(value==null||value.length()>1024)throw new IllegalArgumentException("Invalid route save");
        String[] p=value.split("\\|",-1);
        if(p.length!=9||!p[0].equals("1"))throw new IllegalArgumentException("Unknown route version");
        RouteRun run=new RouteRun(Integer.parseInt(p[1]),Long.parseLong(p[2]),Difficulty.valueOf(p[3]),p[4].isEmpty()?List.of():Arrays.asList(p[4].split(",",-1)));
        if(!run.encode().equals(value))throw new IllegalArgumentException("Inconsistent route save");
        return run;
    }
    @Override public boolean equals(Object other){return other instanceof RouteRun r&&encode().equals(r.encode());}
    @Override public int hashCode(){return encode().hashCode();}
    private static long key(long seed,int stage,List<Node> nodes){
        long k=seed^(0x534C494D45L*(stage+1));
        for(Node n:nodes)k=k*31+n.expedition().number()+(n.elite()?37:0);
        return k;
    }
    private static Node fixed(int generator,long seed,int stage,List<Node> used){
        List<Expedition> pool=pool(used,false,stage==0?Expedition.Layout.CROSSING:Expedition.Layout.SIEGE);
        if(generator>=2){
            if(stage==0)pool.removeIf(e->rule(e)!=BiomeRule.FOREST&&rule(e)!=BiomeRule.ICE);
            else{
                BiomeRule opposite=rule(used.get(0).expedition())==BiomeRule.FOREST?BiomeRule.ICE:BiomeRule.FOREST;
                pool.removeIf(e->rule(e)!=opposite);
            }
        }
        Collections.shuffle(pool,new Random(key(seed,stage,used)));
        return new Node(pool.get(0),false);
    }
    private static List<Expedition> pool(List<Node> used,boolean relay,Expedition.Layout layout){
        List<Expedition> pool=new ArrayList<>();
        for(int i=1;i<=Expedition.COUNT;i++){
            Expedition e=new Expedition(i);
            if(e.control()==relay&&(layout==null||e.layout()==layout)&&used.stream().noneMatch(n->n.expedition().equals(e)))pool.add(e);
        }
        return pool;
    }
    private static BiomeRule rule(Expedition e){return BiomeRule.forSectorIndex(e.biomeIndex());}
    private static List<Node> paths(int generator,long seed,int stage,List<Node> used){
        // Stage 2 is conquest; the other junctions use relay. Reserve siege conquest for finale.
        List<Expedition> pool=pool(used,stage!=2,null);
        if(stage==2)pool.removeIf(e->e.layout()==Expedition.Layout.SIEGE);
        Collections.shuffle(pool,new Random(key(seed,stage,used)));
        if(generator>=2){
            // The first junction teaches crystal Relay production; the second
            // contrasts forest and ice on equivalent dual-target objectives.
            // The third contrasts crystal and a neutral environment.
            if(stage==1)pool.removeIf(e->rule(e)!=BiomeRule.CRYSTAL||e.layout()==Expedition.Layout.SIEGE);
            else{
                BiomeRule first=stage==2?BiomeRule.FOREST:BiomeRule.CRYSTAL;
                BiomeRule second=stage==2?BiomeRule.ICE:BiomeRule.NONE;
                Expedition a=pool.stream().filter(e->rule(e)==first).findFirst().orElseThrow();
                Expedition b=pool.stream().filter(e->rule(e)==second).findFirst().orElseThrow();
                boolean flip=new Random(key(seed,stage,used)^0x42494F4D45L).nextBoolean();
                return List.of(new Node(flip?b:a,false),new Node(flip?a:b,true));
            }
        }
        return List.of(new Node(pool.get(0),false),new Node(pool.get(1),true));
    }
    private static List<Mutation> rewards(long seed,int stage,List<Node> nodes,List<Mutation> active,int count){
        List<Mutation> pool=new ArrayList<>(Arrays.asList(Mutation.values()));pool.removeAll(active);
        Collections.shuffle(pool,new Random(key(seed^0x524557415244L,stage,nodes)));
        return List.copyOf(pool.subList(0,count));
    }
    private static final class State {
        final int generator;
        final long seed;
        final List<Node> nodes=new ArrayList<>();
        final List<Mutation> mutations=new ArrayList<>();
        final Set<Mutation> discovered=EnumSet.noneOf(Mutation.class);
        Phase phase=Phase.READY;
        int wins;
        State(int generator,long seed){this.generator=generator;this.seed=seed;nodes.add(fixed(generator,seed,0,nodes));}
        int stage(){return nodes.size()-1;}
        void require(boolean valid){if(!valid)throw new IllegalStateException("Invalid route transition");}
        void add(Mutation m){if(mutations.size()==2)mutations.remove(0);mutations.add(m);discovered.add(m);}
        void afterReward(){
            if(stage()==2)phase=Phase.EVENT;
            else advance();
        }
        void advance(){
            if(stage()==STAGES-2){nodes.add(fixed(generator,seed,STAGES-1,nodes));phase=Phase.READY;}
            else phase=Phase.ROUTE;
        }
        void apply(String a){
            if(a.equals("B")){require(phase==Phase.READY);phase=Phase.BATTLE;}
            else if(a.equals("W")){require(phase==Phase.BATTLE);wins++;phase=stage()==STAGES-1?Phase.COMPLETE:Phase.REWARD;}
            else if(a.equals("L")){require(phase==Phase.BATTLE);phase=Phase.FAILED;}
            else if(a.startsWith("R:")){
                require(phase==Phase.REWARD);
                if(!a.equals("R:-")){
                    Mutation m=Mutation.byId(a.substring(2));
                    require(rewards(seed,stage(),nodes,mutations,nodes.get(stage()).elite()?3:2).contains(m));add(m);
                }
                afterReward();
            }else if(a.equals("C:0")||a.equals("C:1")){
                require(phase==Phase.ROUTE);
                nodes.add(paths(generator,seed,stage()+1,nodes).get(a.charAt(2)-'0'));phase=Phase.READY;
            }else if(a.startsWith("E:")){
                require(phase==Phase.EVENT);
                switch(Event.valueOf(a.substring(2))){
                    case KEEP -> {}
                    case ADAPT -> {
                        Mutation m=rewards(seed^0x4556454E54L,stage(),nodes,mutations,1).get(0);
                        if(!mutations.isEmpty())mutations.remove(0);
                        mutations.add(m);discovered.add(m);
                    }
                    case REMOVE -> {require(!mutations.isEmpty());mutations.remove(0);}
                }
                advance();
            }else throw new IllegalArgumentException("Unknown route action");
        }
    }
}
