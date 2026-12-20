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
    @Test void citadelAtlasContainsFourDistinctLevelsAndThreeFactionPalettes() throws Exception {
        BufferedImage atlas=image("art/towers-citadel.png");
        int cell=GelArt.TOWER_CELL;
        assertEquals(cell*4,atlas.getWidth());assertEquals(cell*4,atlas.getHeight());
        assertTrue(atlas.getColorModel().hasAlpha());
        for(int row=0;row<3;row++)for(int col=0;col<4;col++){
            int ox=col*cell,oy=row*cell,opaque=0,different=0;
            for(int x=0;x<cell;x++){
                assertEquals(0,atlas.getRGB(ox+x,oy)>>>24);
                assertEquals(0,atlas.getRGB(ox+x,oy+cell-1)>>>24);
                assertEquals(0,atlas.getRGB(ox,oy+x)>>>24);
                assertEquals(0,atlas.getRGB(ox+cell-1,oy+x)>>>24);
                for(int y=0;y<cell;y++){
                    int pixel=atlas.getRGB(ox+x,oy+y);
                    if((pixel>>>24)>200)opaque++;
                    if(col>0&&pixel!=atlas.getRGB(ox-cell+x,oy+y))different++;
                    if(row>0)assertEquals(atlas.getRGB(ox+x,y)>>>24,pixel>>>24,"same faction silhouette");
                }
            }
            assertTrue(opaque>20000,"non-empty tower");
            if(col>0)assertTrue(different>500,"each level changes artwork");
        }
        int player=atlas.getRGB(120,60),enemy=atlas.getRGB(120,cell+60),neutral=atlas.getRGB(120,2*cell+60);
        assertTrue((player>>8&255)>(player>>16&255),"mint");
        assertTrue((enemy>>16&255)>(enemy>>8&255),"coral");
        assertTrue((neutral&255)>(neutral>>8&255),"lilac");
        assertTrue((atlas.getRGB(128,3*cell+128)>>>24)>0,"dust is retained");
    }
    @Test void garrisonDigitAtlasHasAllTenOutlinedGlyphsWithTransparentPadding() throws Exception {
        BufferedImage atlas=image("ui/garrison-digits.png");
        assertEquals(320,atlas.getWidth());assertEquals(160,atlas.getHeight());
        assertTrue(atlas.getColorModel().hasAlpha());
        try(InputStream in=getClass().getClassLoader().getResourceAsStream("ui/garrison-digits.fnt")){
            assertNotNull(in);
            String fnt=new String(in.readAllBytes(),StandardCharsets.UTF_8);
            assertTrue(fnt.contains("chars count=10"));
            for(int i=0;i<10;i++){
                assertTrue(fnt.contains("char id="+(48+i)+" "));
                int x=i%5*64,y=i/5*80,light=0,dark=0;
                for(int dx=0;dx<64;dx++)for(int dy=0;dy<80;dy++){
                    int c=atlas.getRGB(x+dx,y+dy);
                    if((c>>>24)>200){
                        if((c>>16&255)>200)light++;
                        if((c>>16&255)<50)dark++;
                    }
                }
                assertTrue(light>100);assertTrue(dark>100);
                assertEquals(0,atlas.getRGB(x,y)>>>24);
            }
        }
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
