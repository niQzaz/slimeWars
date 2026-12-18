package io.github.niqzaz.slimewars.campaign;

import java.util.EnumMap;

/** One versioned snapshot. Invalid snapshots are never accepted as partial progress. */
public final class ProgressCodec {
    public enum Status { READY, CORRUPT, FUTURE }
    public record Load(CampaignProgress progress, Status status) {}
    private ProgressCodec() {}
    public static String encode(CampaignProgress progress) {
        StringBuilder text=new StringBuilder("v1");
        for (CampaignLevel level:CampaignLevel.values()) {
            Long ticks=progress.bestTicks(level);
            if (ticks!=null) text.append('|').append(level.id()).append(':').append(ticks);
        }
        return text.toString();
    }
    public static Load decode(String text) {
        if (text==null || text.isEmpty()) return new Load(new CampaignProgress(),Status.READY);
        String[] parts=text.split("\\|",-1);
        if (!parts[0].equals("v1")) {
            return new Load(new CampaignProgress(),parts[0].matches("v[2-9][0-9]*|v1[0-9]+")?Status.FUTURE:Status.CORRUPT);
        }
        try {
            EnumMap<CampaignLevel,Long> best=new EnumMap<>(CampaignLevel.class);
            for (int i=1;i<parts.length;i++) {
                String[] pair=parts[i].split(":",-1);
                if (pair.length!=2 || !pair[1].matches("[0-9]+")) throw new IllegalArgumentException();
                CampaignLevel level=null;
                for (CampaignLevel candidate:CampaignLevel.values()) if(candidate.id().equals(pair[0])) level=candidate;
                if(level==null || best.putIfAbsent(level,Long.parseLong(pair[1]))!=null) throw new IllegalArgumentException();
            }
            return new Load(new CampaignProgress(best),Status.READY);
        } catch (IllegalArgumentException ex) {
            return new Load(new CampaignProgress(),Status.CORRUPT);
        }
    }
}
