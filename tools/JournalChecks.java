package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Preferences;
import com.badlogic.gdx.files.FileHandle;
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import java.nio.file.Files;
import java.util.List;

public class JournalChecks {
    public static void main(String[] args) throws Exception {
        if(!JournalChecks.class.desiredAssertionStatus())throw new IllegalStateException("Use -ea");
        var dir=Files.createTempDirectory("slime-replay");
        var file=new FileHandle(dir.resolve("goals.xml").toFile());
        try{
            var l=CampaignLevel.TWIN_DELTA;
            var prefs=new Lwjgl3Preferences(file);
            assert ReplayJournal.stage(prefs,l)==0;
            for(int stage=0;stage<2;stage++){
                var w=new GameWorld();
                w.addBase(new Base(1,new Position(100,200),Faction.PLAYER,100,1));
                w.addBase(new Base(2,new Position(100,400),Faction.PLAYER,100,1));
                w.addBase(new Base(3,new Position(300,300),Faction.ENEMY,1,1));
                var s=new BattleSession(w);
                s.startReplayGoal(ReplayGoal.forStage(l,stage));
                if(stage==0)s.dispatchGroup(List.of(1,2),3);
                else for(var share:List.of(DispatchShare.QUARTER,DispatchShare.HALF,DispatchShare.ALL)){
                    s.setShare(share);
                    s.dispatchFrom(1,3);
                }
                assert !s.replayWon() && ReplayJournal.record(prefs,l,s)==0;
                s.update(10);
                assert s.replayWon();
                var broken=new Lwjgl3Preferences(file){
                    @Override public void flush(){throw new IllegalStateException("storage unavailable");}
                };
                assert ReplayJournal.record(broken,l,s)==-1;
                assert ReplayJournal.stage(broken,l)==stage;
                assert ReplayJournal.record(prefs,l,s)==stage+1;
                prefs=new Lwjgl3Preferences(file);
                assert ReplayJournal.stage(prefs,l)==stage+1;
                assert ReplayJournal.record(prefs,l,s)==-1;
                assert ReplayJournal.stage(prefs,CampaignLevel.SPORE_RING)==0;
            }
            assert ReplayGoal.forStage(l,ReplayJournal.stage(prefs,l))==null;
            for(var goal:ReplayGoal.values())for(var lang:UiText.values())
                assert !ReplayJournal.label(goal,lang).isBlank();
            System.out.println("PASS two saves, reload, rollback, duplicate, isolation and localized labels");
        }finally{
            Files.deleteIfExists(file.file().toPath());
            Files.deleteIfExists(dir);
        }
    }
}
