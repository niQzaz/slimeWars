package io.github.niqzaz.slimewars.game;

import java.util.Arrays;

/** Shared monotonic clock throttle. Rare capture/outcome signals outrank ordinary splashes. */
final class AudioRateLimiter {
    private static final long GLOBAL_INTERVAL=110_000_000L;
    private final long[] last=new long[SoundCue.values().length];
    private long any;
    private int lastPriority;
    AudioRateLimiter(){reset();}
    void reset(){Arrays.fill(last,Long.MIN_VALUE);any=Long.MIN_VALUE;lastPriority=-1;}
    boolean allow(SoundCue cue,long now){
        long previous=last[cue.ordinal()];
        if(previous!=Long.MIN_VALUE&&now-previous<cue.intervalNanos)return false;
        if(any!=Long.MIN_VALUE&&now-any<GLOBAL_INTERVAL&&cue.priority<=lastPriority)return false;
        last[cue.ordinal()]=now;any=now;lastPriority=cue.priority;
        return true;
    }
}
