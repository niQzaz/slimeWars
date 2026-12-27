package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Gdx;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import java.util.HashMap;
import java.util.Map;

/** Optional device-local records. Never overwrite campaign or expedition snapshots. */
final class RematchRecords {
    private final Map<String,Long> cache=new HashMap<>();
    static String key(CampaignLevel level,Difficulty d){return "v1."+level.id()+"."+d.name();}
    long best(CampaignLevel level,Difficulty d){
        String k=key(level,d);
        return cache.computeIfAbsent(k,id->{
            try{return Math.max(0L,Gdx.app.getPreferences("slimewars-rematches").getLong(id,0));}
            catch(RuntimeException e){return 0L;}
        });
    }
    String win(CampaignLevel level,Difficulty d,long ticks){
        long old=best(level,d);
        if(ticks<=0||old>0&&old<=ticks)return "";
        String k=key(level,d);
        try{
            Gdx.app.getPreferences("slimewars-rematches").putLong(k,ticks).flush();
            cache.put(k,ticks);
            return "";
        }catch(RuntimeException failure){return "Could not save. Next victory retries.";}
    }
}
