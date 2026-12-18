package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.ai.Difficulty;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/** v1 times migrate to Normal. v2 stores legacy records; v3 adds the expanded campaign and guards downgrades. */
public final class ProgressCodec {
    public enum Status { READY, CORRUPT, FUTURE }
    public record Load(CampaignProgress progress, Status status) {}
    private ProgressCodec() {}
    public static String encode(CampaignProgress progress) {
        StringBuilder text=new StringBuilder(progress.cleared(CampaignLevel.ROOTWORKS)?"v3":"v2");
        for (CampaignLevel level:CampaignLevel.values())
            for(Difficulty difficulty:Difficulty.values()){
                if(level.recordDifficulty(difficulty)!=difficulty)continue;
                Long ticks=progress.bestTicks(level,difficulty);
                if (ticks!=null) text.append('|').append(level.id()).append(':')
                    .append(difficulty.name().toLowerCase(Locale.ROOT)).append(':').append(ticks);
            }
        return text.toString();
    }
    public static Load decode(String text) {
        if (text==null || text.isEmpty()) return new Load(new CampaignProgress(),Status.READY);
        String[] parts=text.split("\\|",-1);
        boolean old=parts[0].equals("v1");
        boolean expanded=parts[0].equals("v3");
        if (!old && !expanded && !parts[0].equals("v2")) {
            return new Load(new CampaignProgress(),parts[0].matches("v[3-9][0-9]*|v[1-2][0-9]+")?Status.FUTURE:Status.CORRUPT);
        }
        try {
            EnumMap<CampaignLevel,Map<Difficulty,Long>> best=new EnumMap<>(CampaignLevel.class);
            for (int i=1;i<parts.length;i++) {
                String[] pair=parts[i].split(":",-1);
                if (pair.length!=(old?2:3) || !pair[pair.length-1].matches("[0-9]+")) throw new IllegalArgumentException();
                CampaignLevel level=null;
                for (CampaignLevel candidate:CampaignLevel.values()) if(candidate.id().equals(pair[0])) level=candidate;
                if(level==null || (!expanded && level.hasSpecializations()))throw new IllegalArgumentException();
                Difficulty difficulty=old?Difficulty.NORMAL:Difficulty.valueOf(pair[1].toUpperCase(Locale.ROOT));
                if(level.recordDifficulty(difficulty)!=difficulty)throw new IllegalArgumentException();
                Map<Difficulty,Long> times=best.computeIfAbsent(level,l->new EnumMap<>(Difficulty.class));
                if(times.putIfAbsent(difficulty,Long.parseLong(pair[pair.length-1]))!=null)throw new IllegalArgumentException();
            }
            return new Load(new CampaignProgress(best),Status.READY);
        } catch (IllegalArgumentException ex) {
            return new Load(new CampaignProgress(),Status.CORRUPT);
        }
    }
}
