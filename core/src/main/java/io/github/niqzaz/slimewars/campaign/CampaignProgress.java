package io.github.niqzaz.slimewars.campaign;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** Immutable contiguous campaign progress and personal bests in simulation ticks. */
public final class CampaignProgress {
    private final Map<CampaignLevel,Long> best;
    public CampaignProgress() { this(Map.of()); }
    CampaignProgress(Map<CampaignLevel,Long> best) {
        EnumMap<CampaignLevel,Long> copy=new EnumMap<>(CampaignLevel.class);
        copy.putAll(best);
        boolean gap=false;
        for (CampaignLevel level : CampaignLevel.values()) {
            Long ticks=copy.get(level);
            if (ticks==null) gap=true;
            else if (gap || ticks<=0) throw new IllegalArgumentException("Invalid progression");
        }
        this.best=Collections.unmodifiableMap(copy);
    }
    public boolean cleared(CampaignLevel level) { return best.containsKey(level); }
    public boolean unlocked(CampaignLevel level) {
        Objects.requireNonNull(level);
        return level.ordinal()==0 || cleared(CampaignLevel.values()[level.ordinal()-1]);
    }
    public int completedCount() { return best.size(); }
    public Long bestTicks(CampaignLevel level) { return best.get(level); }
    public CampaignLevel continueLevel() {
        for (CampaignLevel level : CampaignLevel.values()) if (!cleared(level)) return level;
        return CampaignLevel.values()[CampaignLevel.values().length-1];
    }
    public CampaignProgress recordVictory(CampaignLevel level,long ticks) {
        if (!unlocked(level) || ticks<=0) throw new IllegalArgumentException("Victory must be on an unlocked level");
        Long previous=best.get(level);
        if (previous!=null && previous<=ticks) return this;
        EnumMap<CampaignLevel,Long> copy=new EnumMap<>(CampaignLevel.class);
        copy.putAll(best); copy.put(level,ticks);
        return new CampaignProgress(copy);
    }
}
