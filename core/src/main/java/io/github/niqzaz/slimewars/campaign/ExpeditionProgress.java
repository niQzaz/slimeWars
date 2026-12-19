package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.match.Expedition;
import io.github.niqzaz.slimewars.ai.Difficulty;
import java.util.*;

/** One record per sector/difficulty, no currencies or competitive stat buffs. */
public final class ExpeditionProgress {
    public record Record(long ticks,int medals){
        public Record{
            if(ticks<=0||medals<1||medals>7||(medals&Expedition.VICTORY_MEDAL)==0)
                throw new IllegalArgumentException("Invalid expedition record");
        }
        public int stars(){return Integer.bitCount(medals);}
    }
    private final Map<Integer,Map<Difficulty,Record>> records;
    public ExpeditionProgress(){this(Map.of());}
    ExpeditionProgress(Map<Integer,? extends Map<Difficulty,Record>> incoming){
        Map<Integer,Map<Difficulty,Record>> copy=new TreeMap<>();
        boolean gap=false;
        for(int n=1;n<=Expedition.COUNT;n++){
            Map<Difficulty,Record> slot=incoming.get(n);
            if(slot==null||slot.isEmpty()){gap=true;continue;}
            if(gap)throw new IllegalArgumentException("Expedition gap");
            Expedition sector=new Expedition(n);
            for(Record r:slot.values())
                if(((r.medals()&Expedition.SPEED_MEDAL)!=0)!=(r.ticks()<=sector.speedSeconds()*20L))
                    throw new IllegalArgumentException("Invalid speed medal");
            copy.put(n,Map.copyOf(slot));
        }
        if(copy.size()!=incoming.size())throw new IllegalArgumentException("Invalid sector record");
        records=Collections.unmodifiableMap(copy);
    }
    public int cleared(){return records.size();}
    public int frontier(){return Math.min(Expedition.COUNT,cleared()+1);}
    public boolean unlocked(int number){return number>=1&&number<=frontier();}
    public Record record(int number,Difficulty difficulty){return records.getOrDefault(number,Map.of()).get(difficulty);}
    public int medals(Difficulty difficulty){
        int sum=0;
        for(var slot:records.values()){Record r=slot.get(difficulty);if(r!=null)sum+=r.stars();}
        return sum;
    }
    public ExpeditionProgress win(Expedition sector,Difficulty difficulty,long ticks,int medals){
        Objects.requireNonNull(difficulty);
        if(!unlocked(sector.number()))throw new IllegalArgumentException("Locked sector");
        Record result=new Record(ticks,medals), old=record(sector.number(),difficulty);
        if(((medals&Expedition.SPEED_MEDAL)!=0)!=(ticks<=sector.speedSeconds()*20L))throw new IllegalArgumentException("Invalid speed medal");
        // Best time and earned medals are independent personal records, never lost.
        if(old!=null)result=new Record(Math.min(old.ticks(),ticks),old.medals()|medals);
        if(result.equals(old))return this;
        Map<Integer,Map<Difficulty,Record>> copy=new TreeMap<>(records);
        EnumMap<Difficulty,Record> slot=new EnumMap<>(Difficulty.class);
        slot.putAll(copy.getOrDefault(sector.number(),Map.of()));
        slot.put(difficulty,result);copy.put(sector.number(),slot);
        return new ExpeditionProgress(copy);
    }
    public ExpeditionProgress merge(ExpeditionProgress other){
        ExpeditionProgress merged=this;
        for(int n=1;n<=other.cleared();n++)
            for(Difficulty d:Difficulty.values()){
                Record r=other.record(n,d);
                if(r!=null)merged=merged.win(new Expedition(n),d,r.ticks(),r.medals());
            }
        return merged;
    }
}
