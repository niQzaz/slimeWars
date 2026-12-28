package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.match.Expedition;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.MatchState;
import java.util.Objects;

/** Storage is a platform adapter; victory or explicit transfer is the persistence boundary. */
public final class CampaignController {
    public interface Storage {
        String read();
        void write(String snapshot);
    }
    /** Campaign-only adapters retain the v1 API and format. */
    public interface ProfileStorage extends Storage {
        java.util.Map<String,Long> times();
        void writeProfile(String snapshot,java.util.Map<String,Long> times);
    }
    private final Storage storage;
    private CampaignProgress progress;
    private boolean readOnly;
    private boolean dirty;
    private String warning="";

    public CampaignController(Storage storage) {
        this.storage=Objects.requireNonNull(storage);
        try {
            ProgressCodec.Load load=ProgressCodec.decode(storage.read());
            progress=load.progress();
            readOnly=load.status()==ProgressCodec.Status.FUTURE;
            if (readOnly) warning="Newer save preserved. Progress is temporary.";
            else if(load.status()==ProgressCodec.Status.CORRUPT) warning="Invalid save. Fresh start; next win saves.";
        } catch (RuntimeException ex) {
            progress=new CampaignProgress(); readOnly=true;
            warning="Save unavailable. Progress is temporary.";
        }
    }
    public enum ImportResult { IMPORTED, UNCHANGED, INVALID, INCOMPATIBLE, UNAVAILABLE, WRITE_FAILED }

    /** Never present a partial in-memory fallback as a full backup of an unreadable/future save. */
    public String exportCode() { if(readOnly)return null;
        return storage instanceof ProfileStorage profile
            ? ProfileTransfer.encode(ProgressCodec.encode(progress),profile.times()) : ProgressTransfer.encode(progress); }

    /** A manual import only adds progress. Validate before any write; publish into
     * memory only after storage succeeds, and never overwrite an unreadable/newer save. */
    public ImportResult importCode(String code) {
        if(readOnly) return ImportResult.UNAVAILABLE;
        ProfileStorage profile=storage instanceof ProfileStorage p?p:null;
        var data=profile==null?null:ProfileTransfer.decode(code);
        ProgressCodec.Load load=data==null?ProgressTransfer.decode(code):data.campaign();
        if(load.status()==ProgressCodec.Status.FUTURE) return ImportResult.INCOMPATIBLE;
        if(load.status()!=ProgressCodec.Status.READY) return ImportResult.INVALID;
        CampaignProgress merged=progress.merge(load.progress());
        var times=new java.util.HashMap<String,Long>();
        if(profile!=null){
            times.putAll(profile.times());
            data.times().forEach((key,ticks)->times.merge(key,ticks,Math::min));
        }
        if(merged==progress && !dirty && (profile==null||times.equals(profile.times())))return ImportResult.UNCHANGED;
        try {
            if(profile==null)storage.write(ProgressCodec.encode(merged));
            else profile.writeProfile(ProgressCodec.encode(merged),times);
            progress=merged; dirty=false; warning="";
            return ImportResult.IMPORTED;
        } catch(RuntimeException failure) {
            return ImportResult.WRITE_FAILED;
        }
    }
    public CampaignProgress progress() { return progress; }
    public String warning() { return warning; }
    public void recordResult(CampaignLevel level,BattleSession session) {
        recordResult(level,Difficulty.NORMAL,session);
    }
    public void recordResult(CampaignLevel level,Difficulty difficulty,BattleSession session) {
        if(session.getState()!=MatchState.VICTORY || !progress.unlocked(level) || session.getTick()<=0) return;
        CampaignProgress updated=progress.recordVictory(level,difficulty,session.getTick());
        if (updated!=progress) { progress=updated; dirty=true; }
        persistVictory();
    }
    public void recordExpedition(Difficulty difficulty,BattleSession session){
        Expedition sector=session.expedition();
        if(sector==null||session.getState()!=MatchState.VICTORY||session.getTick()<=0||!progress.expeditions().unlocked(sector.number()))return;
        int medals=sector.medals(session);
        if(medals==0)return;
        CampaignProgress updated=progress.withExpeditions(progress.expeditions().win(sector,difficulty,session.getTick(),medals));
        if(updated!=progress){progress=updated;dirty=true;}
        persistVictory();
    }
    private void persistVictory(){
        if(!dirty || readOnly) return;
        try {
            storage.write(ProgressCodec.encode(progress)); dirty=false; warning="";
        } catch (RuntimeException ex) {
            warning="Could not save. Next victory retries.";
        }
    }
}
