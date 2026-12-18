package io.github.niqzaz.slimewars.game;

import org.junit.jupiter.api.Test;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;

final class GelGardenAssetsTest {
    private BufferedImage image(String path)throws Exception{
        try(InputStream in=getClass().getClassLoader().getResourceAsStream(path)){
            assertNotNull(in,path);BufferedImage result=ImageIO.read(in);assertNotNull(result,path);return result;
        }
    }
    @Test void allRuntimeArtHasExpectedDimensionsAndPaddedAtlasCells()throws Exception{
        BufferedImage colonies=image("art/colonies.png"), infantry=image("art/gel-swarm.png");
        assertEquals(512,colonies.getWidth());assertEquals(512,colonies.getHeight());
        assertTrue(colonies.getColorModel().hasAlpha());
        for(int row=0;row<3;row++)for(int col=0;col<4;col++){
            int x=col*128,y=row*128;
            assertEquals(0,colonies.getRGB(x,y)>>>24);
            assertEquals(255,colonies.getRGB(x+64,y+60)>>>24);
        }
        assertEquals(192,infantry.getWidth());assertEquals(96,infantry.getHeight());assertTrue(infantry.getColorModel().hasAlpha());
        BufferedImage hero=image("art/gel-garden-hero.jpg"), floor=image("art/gel-garden-floor.jpg");
        assertEquals(960,hero.getWidth());assertEquals(640,hero.getHeight());assertEquals(1280,floor.getWidth());assertEquals(534,floor.getHeight());
    }
    @Test void originalMusicAndEveryCueArePackagedInDesktopResources()throws Exception{
        assertOgg("garden-loop");
        for(SoundCue cue:SoundCue.values())assertOgg(cue.asset);
    }
    private void assertOgg(String name)throws Exception{
        try(InputStream in=getClass().getClassLoader().getResourceAsStream("audio/"+name+".ogg")){
            assertNotNull(in,name);assertEquals("OggS",new String(in.readNBytes(4),StandardCharsets.US_ASCII));
        }
    }
}
