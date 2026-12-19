package io.github.niqzaz.slimewars.challenge;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.evolution.*;
import io.github.niqzaz.slimewars.mastery.Starter;
import java.nio.ByteBuffer;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.zip.CRC32;

/** Immutable challenge identity. V1 period seeds and rules must never change. */
public record ChallengeSpec(Kind kind, int generator, Difficulty difficulty, Starter starter, long key) {
    public enum Kind { DAILY, WEEKLY, ROUTE, SHORT }
    private static final String PREFIX="SW1-";
    public static final LocalDate MIN_DATE=LocalDate.of(1970,1,1);
    public static final LocalDate MAX_DATE=LocalDate.of(9999,12,31);
    public ChallengeSpec {
        Objects.requireNonNull(kind);Objects.requireNonNull(difficulty);Objects.requireNonNull(starter);
        boolean shortRun=kind==Kind.DAILY||kind==Kind.SHORT;
        if(shortRun&&(generator!=1||starter!=Starter.BALANCED)
            ||!shortRun&&(generator<1||generator>4||generator<3&&starter!=Starter.BALANCED||generator==3&&starter==Starter.BALANCED))
            throw new IllegalArgumentException("Unsupported challenge rules");
        if(kind==Kind.DAILY||kind==Kind.WEEKLY){
            if(difficulty!=Difficulty.NORMAL||starter!=Starter.BALANCED||generator!=(shortRun?1:4)
                ||key<MIN_DATE.toEpochDay()-(kind==Kind.WEEKLY?3:0)||key>MAX_DATE.toEpochDay()
                ||kind==Kind.WEEKLY&&LocalDate.ofEpochDay(key).getDayOfWeek()!=DayOfWeek.MONDAY)
                throw new IllegalArgumentException("Invalid calendar challenge");
        }
    }
    public static LocalDate today(Clock clock){return LocalDate.now(clock.withZone(ZoneOffset.UTC));}
    public static ChallengeSpec daily(LocalDate day){return calendar(Kind.DAILY,day);}
    public static ChallengeSpec weekly(LocalDate day){return calendar(Kind.WEEKLY,day);}
    private static ChallengeSpec calendar(Kind kind,LocalDate day){
        if(day.isBefore(MIN_DATE)||day.isAfter(MAX_DATE))throw new IllegalArgumentException("Invalid date");
        LocalDate period=kind==Kind.WEEKLY?day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)):day;
        return new ChallengeSpec(kind,kind==Kind.DAILY?1:4,Difficulty.NORMAL,Starter.BALANCED,period.toEpochDay());
    }
    public static ChallengeSpec from(RouteRun run){return new ChallengeSpec(Kind.ROUTE,run.generator(),run.difficulty(),run.starter(),run.seed());}
    public static ChallengeSpec from(EvolutionRun run){return new ChallengeSpec(Kind.SHORT,1,run.difficulty(),Starter.BALANCED,run.seed());}
    public boolean shortRun(){return kind==Kind.DAILY||kind==Kind.SHORT;}
    public boolean calendar(){return kind==Kind.DAILY||kind==Kind.WEEKLY;}
    public LocalDate date(){if(!calendar())throw new IllegalStateException();return LocalDate.ofEpochDay(key);}
    public int stages(){return shortRun()?3:5;}
    public long seed(){
        if(!calendar())return key;
        // SplitMix64 finalizer: stable explicit 64-bit operations, separate namespaces.
        long z=key+(kind==Kind.DAILY?0x534c494d45444159L:0x534c494d45574545L);
        z=(z^(z>>>30))*0xbf58476d1ce4e5b9L;
        z=(z^(z>>>27))*0x94d049bb133111ebL;
        return z^(z>>>31);
    }
    public RunBattle start(){
        return shortRun()?EvolutionRun.start(seed(),difficulty):RouteRun.startVersioned(generator,seed(),difficulty,starter);
    }
    public boolean matches(RunBattle run){
        if(shortRun())return run instanceof EvolutionRun e&&e.seed()==seed()&&e.difficulty()==difficulty;
        return run instanceof RouteRun r&&r.seed()==seed()&&r.difficulty()==difficulty&&r.generator()==generator&&r.starter()==starter;
    }
    // V1 fixed wire IDs; not Java enum ordinals. CRC detects typos, not malicious modification.
    private static int kindId(Kind k){return switch(k){case DAILY->1;case WEEKLY->2;case ROUTE->3;case SHORT->4;};}
    private static int difficultyId(Difficulty d){return switch(d){case EASY->1;case NORMAL->2;case HARD->3;};}
    private static int starterId(Starter s){return switch(s){case BALANCED->1;case NETWORK->2;case VANGUARD->3;};}
    private static int checksum(byte[] data){CRC32 crc=new CRC32();crc.update(data,0,12);return (int)crc.getValue();}
    public String code(){
        byte[] bytes=new byte[16];ByteBuffer b=ByteBuffer.wrap(bytes);
        b.put((byte)kindId(kind)).put((byte)generator).put((byte)difficultyId(difficulty)).put((byte)starterId(starter)).putLong(key);
        b.putInt(checksum(bytes));
        return PREFIX+Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    public static ChallengeSpec decode(String input){
        if(input==null||input.length()>128)throw new IllegalArgumentException("Invalid challenge code");
        String s=input.trim();
        if(!s.startsWith(PREFIX)||s.length()!=26)throw new IllegalArgumentException("Invalid challenge code");
        byte[] data=Base64.getUrlDecoder().decode(s.substring(PREFIX.length()));
        if(data.length!=16)throw new IllegalArgumentException("Invalid challenge code");
        ByteBuffer b=ByteBuffer.wrap(data);
        Kind kind=switch(b.get()){case 1->Kind.DAILY;case 2->Kind.WEEKLY;case 3->Kind.ROUTE;case 4->Kind.SHORT;default->throw new IllegalArgumentException("Unknown kind");};
        int generator=b.get()&255;
        Difficulty difficulty=switch(b.get()){case 1->Difficulty.EASY;case 2->Difficulty.NORMAL;case 3->Difficulty.HARD;default->throw new IllegalArgumentException("Unknown difficulty");};
        Starter starter=switch(b.get()){case 1->Starter.BALANCED;case 2->Starter.NETWORK;case 3->Starter.VANGUARD;default->throw new IllegalArgumentException("Unknown starter");};
        ChallengeSpec spec=new ChallengeSpec(kind,generator,difficulty,starter,b.getLong());
        if(b.getInt()!=checksum(data)||!spec.code().equals(s))throw new IllegalArgumentException("Invalid challenge code");
        return spec;
    }
}
