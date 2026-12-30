package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Gdx;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** One commit point for ordinary victories, rematches and transfers. The old
 * preferences are read only before the first commit and are never erased. */
final class RematchRecords implements CampaignController.ProfileStorage {
    interface Legacy {
        String campaign();
        long best(String key);
    }
    private final Path file;
    private final Legacy legacy;
    private Map<String,Long> times=Map.of();
    // Pending wins live only in this process. Publish them after a successful rename.
    private final Map<String,Long> pending=new HashMap<>();
    private String saved;
    RematchRecords(Path file){
        this(file,new Legacy(){
            public String campaign(){return Gdx.app.getPreferences("slimewars-campaign").getString("snapshot","");}
            public long best(String key){return Gdx.app.getPreferences("slimewars-rematches").getLong(key,0);}
        });
    }
    RematchRecords(Path file,Legacy legacy){this.file=file;this.legacy=legacy;}
    static String key(CampaignLevel level,Difficulty d){return ProfileTransfer.key(level,d);}
    public Map<String,Long> times(){return times;}
    long best(CampaignLevel level,Difficulty d){return times.getOrDefault(key(level,d),0L);}

    public String read(){
        if(saved!=null)return saved;
        try{
            if(Files.notExists(file)){
                String old=legacy.campaign();
                var load=ProgressCodec.decode(old);
                if(load.status()==ProgressCodec.Status.FUTURE)return old;
                if(load.status()!=ProgressCodec.Status.READY)throw new IOException();
                var records=new HashMap<String,Long>();
                for(var level:CampaignLevel.values())for(var d:Difficulty.values()){
                    String k=key(level,d);
                    long value=legacy.best(k);
                    if(value>0)records.put(k,value);
                }
                times=Map.copyOf(records);
                return saved=ProgressCodec.encode(load.progress());
            }
            if(Files.size(file)>ProfileTransfer.LIMIT)throw new IOException();
            String code=new String(Files.readAllBytes(file),StandardCharsets.UTF_8);
            var data=ProfileTransfer.decode(code);
            if(!code.startsWith(ProfileTransfer.PREFIX)||data.campaign().status()!=ProgressCodec.Status.READY)
                throw new IOException();
            times=data.times();
            return saved=ProgressCodec.encode(data.campaign().progress());
        }catch(IOException failure){throw new UncheckedIOException(failure);}
    }
    public void write(String snapshot){writeProfile(snapshot,times);}
    public void writeProfile(String snapshot,Map<String,Long> records){
        if(saved==null)throw new IllegalStateException();
        var merged=new HashMap<>(records);
        pending.forEach((key,value)->merged.merge(key,value,Math::min));
        var next=Map.copyOf(merged);
        byte[] bytes=ProfileTransfer.encode(snapshot,next).getBytes(StandardCharsets.UTF_8);
        Path temp=file.resolveSibling(file.getFileName()+".tmp");
        try{
            Files.createDirectories(file.toAbsolutePath().getParent());
            // A process killed before rename leaves only an ignored staging file.
            try(var out=new FileOutputStream(temp.toFile())){
                out.write(bytes);
                out.getFD().sync();
            }
            if(!Arrays.equals(bytes,Files.readAllBytes(temp)))throw new IOException();
            Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            saved=snapshot;
            times=next;
            pending.clear();
        }catch(IOException failure){throw new UncheckedIOException(failure);}
    }
    String win(CampaignLevel level,Difficulty d,long ticks){
        long old=best(level,d);
        if(ticks<=0)return "";
        if(old==0||ticks<old)pending.merge(key(level,d),ticks,Math::min);
        if(pending.isEmpty())return "";
        try{writeProfile(saved,times);return "";}
        catch(RuntimeException failure){return "Could not save. Next victory retries.";}
    }
}
