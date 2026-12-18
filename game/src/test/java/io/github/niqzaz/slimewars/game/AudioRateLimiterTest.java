package io.github.niqzaz.slimewars.game;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
final class AudioRateLimiterTest {
    @Test void wavesAreRateLimitedAndRareEventsCanInterrupt(){
        AudioRateLimiter limiter=new AudioRateLimiter();
        assertTrue(limiter.allow(SoundCue.IMPACT,0));
        assertFalse(limiter.allow(SoundCue.IMPACT,100_000_000));
        assertFalse(limiter.allow(SoundCue.REINFORCE,100_000_000));
        assertTrue(limiter.allow(SoundCue.CAPTURE,100_000_000));
        assertFalse(limiter.allow(SoundCue.CAPTURE,150_000_000));
        assertTrue(limiter.allow(SoundCue.VICTORY,150_000_000));
        assertFalse(limiter.allow(SoundCue.IMPACT,200_000_000));
        assertTrue(limiter.allow(SoundCue.IMPACT,300_000_000));
    }
    @Test void resumeClearsOldThrottle(){
        AudioRateLimiter limiter=new AudioRateLimiter();
        assertTrue(limiter.allow(SoundCue.SELECT,100));
        assertFalse(limiter.allow(SoundCue.SELECT,101));
        limiter.reset();
        assertTrue(limiter.allow(SoundCue.SELECT,101));
    }
}
