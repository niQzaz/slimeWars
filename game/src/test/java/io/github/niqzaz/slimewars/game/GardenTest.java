package io.github.niqzaz.slimewars.game;

import org.junit.jupiter.api.Test;
import javax.imageio.ImageIO;
import static org.junit.jupiter.api.Assertions.*;

class GardenTest {
    @Test void countdownUsesTheSimulationClock(){
        assertEquals(0,VisualMotion.countdown(61));
        assertEquals(3,VisualMotion.countdown(60));
        assertEquals(3,VisualMotion.countdown(41));
        assertEquals(2,VisualMotion.countdown(40));
        assertEquals(1,VisualMotion.countdown(20));
        assertEquals(1,VisualMotion.countdown(1));
        assertEquals(0,VisualMotion.countdown(0));
    }
    @Test void rotationHasItsOwnCueAndYieldsToCapture() throws Exception {
        try(var in=getClass().getResourceAsStream("/audio/"+SoundCue.ROTATE.asset+".ogg")){
            assertNotNull(in);
            assertArrayEquals(new byte[]{79,103,103,83},in.readNBytes(4));
        }
        var gate=new AudioRateLimiter();
        assertTrue(gate.allow(SoundCue.CAPTURE,0));
        assertFalse(gate.allow(SoundCue.ROTATE,10));
        assertTrue(gate.allow(SoundCue.ROTATE,120000000L));
        assertTrue(gate.allow(SoundCue.VICTORY,120000001L));
    }
    @Test void atlasCellsArePaddedAndLeaveGarrisonsClear() throws Exception {
        var atlas=ImageIO.read(getClass().getResource("/art/garden.png"));
        assertEquals(384,atlas.getWidth());
        assertEquals(288,atlas.getHeight());
        for(int i=0;i<12;i++){
            int pixels=0;
            for(int x=0;x<96;x++)for(int y=0;y<96;y++){
                if((atlas.getRGB(i%4*96+x,i/4*96+y)>>>24)==0)continue;
                pixels++;
                assertTrue(x>0&&x<95&&y>0&&y<95);
                if(i>=8&&i<=10)assertTrue(y<55);
            }
            assertTrue(pixels>500);
        }
    }
}
