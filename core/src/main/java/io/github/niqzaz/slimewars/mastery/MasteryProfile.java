package io.github.niqzaz.slimewars.mastery;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.ExpeditionProgress;
import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.Faction;
import java.util.*;

/**
 * An immutable, bounded collection. OR/max/min are idempotent: replaying a
 * terminal checkpoint or importing a backup never adds a second reward.
 * No field is consulted by the simulation for production, speed or garrison.
 */
public final class MasteryProfile {
    public enum Mode { EVOLUTION(3), ROUTE(5);
        public final int stages; Mode(int stages){this.stages=stages;}
    }
    public record Record(int wins,long fastestBattleTicks) {
        public Record {if(wins<0||wins>5||fastestBattleTicks<0||wins==0&&fastestBattleTicks!=0)throw new IllegalArgumentException("Invalid record");}
    }
    private final int achievements, mutations, biomes;
    private final List<Record> records;
    private static final int SLOTS=Mode.values().length*Difficulty.values().length;
    public MasteryProfile(){this(0,0,0,Collections.nCopies(SLOTS,new Record(0,0)));}
    private MasteryProfile(int achievements,int mutations,int biomes,List<Record> records){
        if((achievements&~63)!=0||(mutations&~63)!=0||(biomes&~255)!=0||records.size()!=SLOTS)throw new IllegalArgumentException("Invalid profile");
        for(Mode m:Mode.values())for(Difficulty d:Difficulty.values())
            if(records.get(slot(m,d)).wins()>m.stages)throw new IllegalArgumentException("Invalid wins");
        this.achievements=achievements;this.mutations=mutations;this.biomes=biomes;this.records=List.copyOf(records);
    }
    private static int slot(Mode m,Difficulty d){return m.ordinal()*Difficulty.values().length+d.ordinal();}
    public boolean earned(Achievement a){return (achievements&a.bit)!=0;}
    public int achievements(){return Integer.bitCount(achievements);}
    public boolean discovered(Mutation m){return (mutations&(1<<m.ordinal()))!=0;}
    public int mutations(){return Integer.bitCount(mutations);}
    public boolean discoveredBiome(int i){return i>=0&&i<8&&(biomes&(1<<i))!=0;}
    public int biomes(){return Integer.bitCount(biomes);}
    public boolean unlocked(Starter s){return s.requirement==null||earned(s.requirement);}
    public Record record(Mode mode,Difficulty d){return records.get(slot(mode,d));}
    private static long best(long a,long b){return a==0?b:b==0?a:Math.min(a,b);}
    private MasteryProfile with(int a,int m,int b,List<Record> r){return new MasteryProfile(a,m,b,r);}
    public MasteryProfile merge(MasteryProfile other){
        List<Record> next=new ArrayList<>();
        for(int i=0;i<SLOTS;i++){
            Record a=records.get(i),b=other.records.get(i);
            next.add(new Record(Math.max(a.wins,b.wins),best(a.fastestBattleTicks,b.fastestBattleTicks)));
        }
        return with(achievements|other.achievements,mutations|other.mutations,biomes|other.biomes,next);
    }
    /** Old fixed-sector medals are sufficient evidence for first win and trail mastery. */
    public MasteryProfile migrate(ExpeditionProgress old){
        int a=achievements,b=biomes;
        for(int n=1;n<=old.cleared();n++)for(Difficulty d:Difficulty.values()){
            var r=old.record(n,d);if(r==null)continue;
            a|=Achievement.FIRST_WIN.bit;b|=1<<new Expedition(n).biomeIndex();
            if((r.medals()&Expedition.TRAIL_MEDAL)!=0)a|=Achievement.TRAIL.bit;
        }
        return with(a,mutations,b,records);
    }
    public MasteryProfile discover(List<Mutation> active){
        int m=mutations;for(Mutation mutation:active)m|=1<<mutation.ordinal();
        return with(achievements,m,biomes,records);
    }
    public MasteryProfile observe(BattleSession s){
        if(s.expedition()==null||s.getState()==MatchState.RUNNING||s.getTick()<=0)return this;
        int a=achievements,b=biomes|(1<<s.expedition().biomeIndex());
        if(s.getState()==MatchState.VICTORY){
            a|=Achievement.FIRST_WIN.bit;
            if(s.expeditionTrailMastered())a|=Achievement.TRAIL.bit;
            if(s.objective()==ExpeditionObjective.RELAY_HOLD&&s.expeditionHolder()==Faction.PLAYER&&s.expeditionHeldTicks()==Expedition.HOLD_TICKS)a|=Achievement.RELAY.bit;
            if(s.objective()==ExpeditionObjective.DUAL_RELAY&&s.objectiveOwned(Faction.PLAYER)==s.objectiveTargets().size())a|=Achievement.DUAL.bit;
        }
        return with(a,mutations,b,records).discover(s.getWorld().evolution().mutations());
    }
    private MasteryProfile result(Mode mode,Difficulty d,int wins,long battleTicks){
        int a=achievements;
        if(wins>0)a|=Achievement.FIRST_WIN.bit;
        if(wins==mode.stages)a|=(mode==Mode.EVOLUTION?Achievement.EVOLUTION:Achievement.ROUTE).bit;
        List<Record> r=new ArrayList<>(records);int i=slot(mode,d);Record old=r.get(i);
        r.set(i,new Record(Math.max(old.wins,wins),best(old.fastestBattleTicks,battleTicks)));
        return with(a,mutations,biomes,r);
    }
    /** Only completed stages are counted. An older checkpoint has no reliable elapsed time. */
    public MasteryProfile checkpoint(RunBattle run,long winningBattleTicks){
        if(run==null)return this;
        MasteryProfile next=discover(run instanceof RouteRun r?r.discoveredMutations():((EvolutionRun)run).mutations());
        int b=next.biomes;
        if(run instanceof RouteRun r){
            int seen=r.wins()+(r.phase()==RouteRun.Phase.FAILED?1:0);
            for(int i=0;i<seen;i++)b|=1<<r.nodes().get(i).expedition().biomeIndex();
            return next.with(next.achievements,next.mutations,b,next.records).result(Mode.ROUTE,r.difficulty(),r.wins(),winningBattleTicks);
        }
        EvolutionRun e=(EvolutionRun)run;
        int seen=e.wins()+(e.phase()==EvolutionRun.Phase.FAILED?1:0);
        for(int i=0;i<seen;i++)b|=1<<new Expedition(EvolutionRun.sector(e.seed(),i)).biomeIndex();
        return next.with(next.achievements,next.mutations,b,next.records).result(Mode.EVOLUTION,e.difficulty(),e.wins(),winningBattleTicks);
    }
    public String encode(){
        StringJoiner j=new StringJoiner("|");j.add("1").add(""+achievements).add(""+mutations).add(""+biomes);
        for(Record r:records)j.add(r.wins+":"+r.fastestBattleTicks);return j.toString();
    }
    public static MasteryProfile decode(String data){
        if(data==null||data.length()>512)throw new IllegalArgumentException("Invalid profile");
        String[] p=data.split("\\|",-1);
        if(p.length!=4+SLOTS||!p[0].equals("1"))throw new IllegalArgumentException("Unknown profile version");
        List<Record> r=new ArrayList<>();
        for(int i=4;i<p.length;i++){String[] v=p[i].split(":",-1);if(v.length!=2)throw new IllegalArgumentException("Invalid record");r.add(new Record(Integer.parseInt(v[0]),Long.parseLong(v[1])));}
        MasteryProfile profile=new MasteryProfile(Integer.parseInt(p[1]),Integer.parseInt(p[2]),Integer.parseInt(p[3]),r);
        if(!profile.encode().equals(data))throw new IllegalArgumentException("Invalid profile encoding");
        return profile;
    }
    @Override public boolean equals(Object o){return o instanceof MasteryProfile p&&encode().equals(p.encode());}
    @Override public int hashCode(){return encode().hashCode();}
}
