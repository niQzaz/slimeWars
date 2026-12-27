package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.ai.Difficulty;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import io.github.niqzaz.slimewars.match.Expedition;

/** v1 times migrate to Normal. v2 stores legacy records; v3 adds the expanded campaign; v4 adds expedition records; v5 adds the front chapter. Newer saves are protected. */
public final class ProgressCodec {
    public enum Status { READY, CORRUPT, FUTURE }
    public record Load(CampaignProgress progress, Status status) {}
    private ProgressCodec() {}
    public static String encode(CampaignProgress progress) {
        StringBuilder text=new StringBuilder(progress.cleared(CampaignLevel.AMBER_BREACH)?"v5":progress.expeditions().cleared()>0?"v4":progress.cleared(CampaignLevel.ROOTWORKS)?"v3":"v2");
        for (CampaignLevel level:CampaignLevel.values())
            for(Difficulty difficulty:Difficulty.values()){
                if(level.recordDifficulty(difficulty)!=difficulty)continue;
                Long ticks=progress.bestTicks(level,difficulty);
                if (ticks!=null) text.append('|').append(level.id()).append(':')
                    .append(difficulty.name().toLowerCase(Locale.ROOT)).append(':').append(ticks);
            }
        for(int n=1;n<=progress.expeditions().cleared();n++)
            for(Difficulty d:Difficulty.values()){
                var record=progress.expeditions().record(n,d);
                if(record!=null)text.append("|e").append(n).append(':').append(d.name().toLowerCase(Locale.ROOT))
                    .append(':').append(record.ticks()).append(':').append(record.medals());
            }
        return text.toString();
    }
    public static Load decode(String text) {
        if (text==null || text.isEmpty()) return new Load(new CampaignProgress(),Status.READY);
        String[] parts=text.split("\\|",-1);
        boolean old=parts[0].equals("v1");
        boolean frontVersion=parts[0].equals("v5");
        boolean expeditionVersion=parts[0].equals("v4")||frontVersion;
        boolean expanded=parts[0].equals("v3")||expeditionVersion;
        if (!old && !expanded && !parts[0].equals("v2")) {
            return new Load(new CampaignProgress(),parts[0].matches("v[6-9][0-9]*|v[1-5][0-9]+")?Status.FUTURE:Status.CORRUPT);
        }
        try {
            EnumMap<CampaignLevel,Map<Difficulty,Long>> best=new EnumMap<>(CampaignLevel.class);
            Map<Integer,Map<Difficulty,ExpeditionProgress.Record>> expeditions=new TreeMap<>();
            for (int i=1;i<parts.length;i++) {
                String[] pair=parts[i].split(":",-1);
                if(expeditionVersion&&pair[0].matches("e[0-9]+")){
                    if(pair.length!=4||!pair[2].matches("[0-9]+")||!pair[3].matches("[0-9]+"))throw new IllegalArgumentException();
                    int number=new Expedition(Integer.parseInt(pair[0].substring(1))).number();
                    Difficulty d=Difficulty.valueOf(pair[1].toUpperCase(Locale.ROOT));
                    var slot=expeditions.computeIfAbsent(number,n->new EnumMap<>(Difficulty.class));
                    if(slot.putIfAbsent(d,new ExpeditionProgress.Record(Long.parseLong(pair[2]),Integer.parseInt(pair[3])))!=null)
                        throw new IllegalArgumentException();
                    continue;
                }
                if (pair.length!=(old?2:3) || !pair[pair.length-1].matches("[0-9]+")) throw new IllegalArgumentException();
                CampaignLevel level=null;
                for (CampaignLevel candidate:CampaignLevel.values()) if(candidate.id().equals(pair[0])) level=candidate;
                if(level==null || (!expanded && level.hasSpecializations()) || (!frontVersion && level.isFrontChapter()))throw new IllegalArgumentException();
                Difficulty difficulty=old?Difficulty.NORMAL:Difficulty.valueOf(pair[1].toUpperCase(Locale.ROOT));
                if(level.recordDifficulty(difficulty)!=difficulty)throw new IllegalArgumentException();
                Map<Difficulty,Long> times=best.computeIfAbsent(level,l->new EnumMap<>(Difficulty.class));
                if(times.putIfAbsent(difficulty,Long.parseLong(pair[pair.length-1]))!=null)throw new IllegalArgumentException();
            }
            return new Load(new CampaignProgress(best,new ExpeditionProgress(expeditions)),Status.READY);
        } catch (IllegalArgumentException ex) {
            return new Load(new CampaignProgress(),Status.CORRUPT);
        }
    }
}
