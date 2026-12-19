package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.ai.Difficulty;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** Immutable contiguous progression. Any difficulty unlocks the next map; records are separate. */
public final class CampaignProgress {
    private final Map<CampaignLevel,Map<Difficulty,Long>> best;
    private final ExpeditionProgress expeditions;
    public CampaignProgress() { this(Collections.emptyMap()); }
    CampaignProgress(Map<CampaignLevel,? extends Map<Difficulty,Long>> best) {
        this(best,new ExpeditionProgress());
    }
    CampaignProgress(Map<CampaignLevel,? extends Map<Difficulty,Long>> best, ExpeditionProgress expeditions) {
        this.expeditions=Objects.requireNonNull(expeditions);
        EnumMap<CampaignLevel,Map<Difficulty,Long>> copy=new EnumMap<>(CampaignLevel.class);
        boolean gap=false;
        for (CampaignLevel level : CampaignLevel.values()) {
            Map<Difficulty,Long> records=best.get(level);
            if(records==null || records.isEmpty()) { gap=true; continue; }
            if(gap) throw new IllegalArgumentException("Invalid progression");
            EnumMap<Difficulty,Long> times=new EnumMap<>(Difficulty.class);
            records.forEach((difficulty,ticks)->{
                if(ticks==null||ticks<=0||level.recordDifficulty(difficulty)!=difficulty)
                    throw new IllegalArgumentException("Invalid record");
                times.put(difficulty,ticks);
            });
            copy.put(level,Collections.unmodifiableMap(times));
        }
        this.best=Collections.unmodifiableMap(copy);
    }
    public ExpeditionProgress expeditions(){return expeditions;}
    public CampaignProgress withExpeditions(ExpeditionProgress next){
        return next==expeditions?this:new CampaignProgress(best,next);
    }
    public boolean cleared(CampaignLevel level) { return best.containsKey(level); }
    public boolean unlocked(CampaignLevel level) {
        Objects.requireNonNull(level);
        return level.ordinal()==0 || cleared(CampaignLevel.values()[level.ordinal()-1]);
    }
    public int completedCount() { return best.size(); }
    public Long bestTicks(CampaignLevel level) { return bestTicks(level,Difficulty.NORMAL); }
    public Long bestTicks(CampaignLevel level,Difficulty difficulty) {
        return best.getOrDefault(level,Collections.emptyMap()).get(level.recordDifficulty(difficulty));
    }
    public int stars(CampaignLevel level,Difficulty difficulty) {
        Long ticks=bestTicks(level,difficulty);return ticks==null?0:level.stars(ticks);
    }
    public CampaignLevel continueLevel() {
        for (CampaignLevel level : CampaignLevel.values()) if (!cleared(level)) return level;
        return CampaignLevel.values()[CampaignLevel.values().length-1];
    }
    /** Union of contiguous snapshots; retain the best time per difficulty. */
    public CampaignProgress merge(CampaignProgress other) {
        Objects.requireNonNull(other);
        CampaignProgress merged=this;
        for(CampaignLevel level:CampaignLevel.values())
            for(Difficulty difficulty:Difficulty.values()) {
                if(level.recordDifficulty(difficulty)!=difficulty) continue;
                Long ticks=other.bestTicks(level,difficulty);
                if(ticks!=null) merged=merged.recordVictory(level,difficulty,ticks);
            }
        return merged.withExpeditions(merged.expeditions.merge(other.expeditions));
    }
    public CampaignProgress recordVictory(CampaignLevel level,long ticks) {return recordVictory(level,Difficulty.NORMAL,ticks);}
    public CampaignProgress recordVictory(CampaignLevel level,Difficulty difficulty,long ticks) {
        if (!unlocked(level) || ticks<=0) throw new IllegalArgumentException("Victory must be on an unlocked level");
        difficulty=level.recordDifficulty(difficulty);
        Long previous=bestTicks(level,difficulty);
        if (previous!=null && previous<=ticks) return this;
        EnumMap<CampaignLevel,Map<Difficulty,Long>> copy=new EnumMap<>(CampaignLevel.class);
        copy.putAll(best);
        EnumMap<Difficulty,Long> times=new EnumMap<>(Difficulty.class);
        times.putAll(copy.getOrDefault(level,Collections.emptyMap())); times.put(difficulty,ticks);
        copy.put(level,times);
        return new CampaignProgress(copy,expeditions);
    }
}
