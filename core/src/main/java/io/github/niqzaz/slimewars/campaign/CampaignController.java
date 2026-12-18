package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.MatchState;
import java.util.Objects;

/** Storage is a platform adapter; a victory is the only persistence boundary. */
public final class CampaignController {
    public interface Storage {
        String read();
        void write(String snapshot);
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
    public CampaignProgress progress() { return progress; }
    public String warning() { return warning; }
    public void recordResult(CampaignLevel level,BattleSession session) {
        recordResult(level,Difficulty.NORMAL,session);
    }
    public void recordResult(CampaignLevel level,Difficulty difficulty,BattleSession session) {
        if(session.getState()!=MatchState.VICTORY || !progress.unlocked(level) || session.getTick()<=0) return;
        CampaignProgress updated=progress.recordVictory(level,difficulty,session.getTick());
        if (updated!=progress) { progress=updated; dirty=true; }
        if(!dirty || readOnly) return;
        try {
            storage.write(ProgressCodec.encode(progress)); dirty=false; warning="";
        } catch (RuntimeException ex) {
            warning="Could not save. Next victory retries.";
        }
    }
}
