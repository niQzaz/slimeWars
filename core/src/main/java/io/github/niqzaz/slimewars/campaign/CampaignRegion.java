package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.ai.Difficulty;
import java.util.List;
import static io.github.niqzaz.slimewars.campaign.CampaignLevel.*;

/** A permanent view over existing campaign and sector records. No extra save or currency. */
public enum CampaignRegion {
    VERDANT("Verdant lands","Expansion and trails",1,List.of(FIRST_CONTACT,CROSSROADS,SPLIT_STREAM,BLOOM_BASIN)),
    HIGHLANDS("Wild highlands","Multiple fronts",7,List.of(LANTERN_RIDGE,TWIN_DELTA,SPORE_RING,HEART_OF_GEL)),
    MYCELIUM("Mycelial network","Specialized nests",13,List.of(ROOTWORKS,SHELL_PASS,CURRENT_GATE,MYCELIAL_SIEGE)),
    BORDERLANDS("Borderlands","Gate assaults",19,List.of(AMBER_BREACH,FLOODED_FLANK,BIFURCATED_FRONT,CITADEL_BREACH));

    public static final int MISSIONS=4, SECTORS=6, MAX_STARS=MISSIONS*3, MAX_MEDALS=SECTORS*3;
    private final String title, focus;
    private final int firstSector;
    private final List<CampaignLevel> levels;
    CampaignRegion(String title,String focus,int firstSector,List<CampaignLevel> levels){
        this.title=title;this.focus=focus;this.firstSector=firstSector;this.levels=List.copyOf(levels);
    }
    public String title(){return title;}
    public String focus(){return focus;}
    public List<CampaignLevel> levels(){return levels;}
    public CampaignLevel first(){return levels.get(0);}
    public CampaignLevel last(){return levels.get(levels.size()-1);}
    public int firstSector(){return firstSector;}
    public int lastSector(){return firstSector+SECTORS-1;}
    public static CampaignRegion of(CampaignLevel level){
        for(CampaignRegion r:values())if(r.levels.contains(level))return r;
        throw new IllegalArgumentException("Unassigned mission");
    }
    public static CampaignRegion forSector(int number){
        for(CampaignRegion r:values())if(number>=r.firstSector()&&number<=r.lastSector())return r;
        throw new IllegalArgumentException("Unassigned sector");
    }
    public record Status(boolean unlocked,int wins,int stars,int sectors,int medals){
        public boolean conquered(){return wins==MISSIONS;}
        public boolean mastered(){return conquered()&&stars==MAX_STARS&&sectors==SECTORS&&medals==MAX_MEDALS;}
    }
    public Status status(CampaignProgress progress){
        int wins=0,stars=0,sectors=0,medals=0;
        for(CampaignLevel level:levels){
            if(progress.cleared(level))wins++;
            int best=0;
            for(Difficulty d:Difficulty.values())best=Math.max(best,progress.stars(level,d));
            stars+=best;
        }
        for(int n=firstSector();n<=lastSector();n++){
            int best=0;
            for(Difficulty d:Difficulty.values()){
                var record=progress.expeditions().record(n,d);
                if(record!=null)best=Math.max(best,record.stars());
            }
            if(best>0)sectors++;
            medals+=best;
        }
        return new Status(progress.unlocked(first()),wins,stars,sectors,medals);
    }
    public boolean sectorsAvailable(CampaignProgress progress){return progress.expeditions().unlocked(firstSector());}
    /** Existing sector frontier, clamped to this region. Independent of mission unlocks. */
    public int recommendedSector(CampaignProgress progress){
        if(!sectorsAvailable(progress))throw new IllegalStateException("Locked sector range");
        return Math.min(lastSector(),progress.expeditions().frontier());
    }
    public static int conqueredCount(CampaignProgress progress){
        int n=0;for(CampaignRegion r:values())if(r.status(progress).conquered())n++;return n;
    }
    public static int masteredCount(CampaignProgress progress){
        int n=0;for(CampaignRegion r:values())if(r.status(progress).mastered())n++;return n;
    }
}
