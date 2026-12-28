package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.ai.Difficulty;
import java.util.*;

/** The outer checksum covers both the campaign and the sorted rematch table. */
public final class ProfileTransfer {
    public static final String PREFIX="SLIMEWARS-2:";
    public static final int LIMIT=16384;
    private static final Set<String> KEYS=new HashSet<>();
    static {
        for(CampaignLevel level:CampaignLevel.values())
            for(Difficulty d:Difficulty.values()) KEYS.add(key(level,d));
    }
    private ProfileTransfer(){}
    public static String key(CampaignLevel level,Difficulty d){return "v1."+level.id()+"."+d.name();}
    public record Data(ProgressCodec.Load campaign,Map<String,Long> times) {
        public Data { times=Map.copyOf(times); }
    }
    public static String encode(String campaign,Map<String,Long> times){
        StringBuilder body=new StringBuilder(campaign).append('#');
        new TreeMap<>(times).forEach((key,value)->{
            if(!KEYS.contains(key)||value<=0)throw new IllegalArgumentException();
            body.append('|').append(key).append(':').append(value);
        });
        if(body.length()+PREFIX.length()+9>LIMIT)throw new IllegalArgumentException();
        return PREFIX+ProgressTransfer.checksum(body.toString())+":"+body;
    }
    public static Data decode(String code){
        if(code==null||code.length()>LIMIT)return error(ProgressCodec.Status.CORRUPT);
        String value=code.trim();
        if(!value.startsWith(PREFIX)){
            if(value.matches("SLIMEWARS-([3-9]|[1-9][0-9]+):.*"))return error(ProgressCodec.Status.FUTURE);
            return new Data(ProgressTransfer.decode(code),Map.of());
        }
        try {
            int end=PREFIX.length()+8;
            if(value.length()<=end||value.charAt(end)!=':')throw new IllegalArgumentException();
            String body=value.substring(end+1);
            if(!ProgressTransfer.checksum(body).equals(value.substring(PREFIX.length(),end)))throw new IllegalArgumentException();
            int split=body.indexOf('#');
            if(split<1)throw new IllegalArgumentException();
            var load=ProgressCodec.decode(body.substring(0,split));
            if(load.status()!=ProgressCodec.Status.READY)return error(load.status());
            String[] rows=body.substring(split+1).split("\\|",-1);
            if(!rows[0].isEmpty()||rows.length>KEYS.size()+1)throw new IllegalArgumentException();
            Map<String,Long> times=new HashMap<>();
            for(int i=1;i<rows.length;i++){
                String[] pair=rows[i].split(":",-1);
                if(pair.length!=2||!KEYS.contains(pair[0])||!pair[1].matches("[1-9][0-9]{0,18}")
                    ||times.put(pair[0],Long.parseLong(pair[1]))!=null)throw new IllegalArgumentException();
            }
            return new Data(load,times);
        } catch(IllegalArgumentException bad){return error(ProgressCodec.Status.CORRUPT);}
    }
    private static Data error(ProgressCodec.Status status){
        return new Data(new ProgressCodec.Load(new CampaignProgress(),status),Map.of());
    }
}
