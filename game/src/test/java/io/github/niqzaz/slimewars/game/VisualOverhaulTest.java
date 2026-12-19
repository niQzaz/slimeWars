package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.campaign.*;
import io.github.niqzaz.slimewars.ai.Difficulty;
import java.awt.image.BufferedImage;
import java.util.EnumSet;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class VisualOverhaulTest {
    @Test void eachCampaignLevelHasDistinctLocalizedBiome(){
        EnumSet<Biome> seen=EnumSet.noneOf(Biome.class);
        for(CampaignLevel level:CampaignLevel.values()){
            Biome biome=Biome.forLevel(level);
            if(!level.hasSpecializations())assertTrue(seen.add(biome));
            else assertTrue(seen.contains(biome));
            assertNotEquals(biome.title,UiText.RU.t(biome.title));
            assertTrue(biome.row()>=0&&biome.row()<4);
            assertTrue(biome.column()>=0&&biome.column()<2);
        }
        assertEquals(8,seen.size());
        assertEquals(Biome.FOREST,Biome.forLevel(null));
    }
    @Test void logisticsChapterNamesDescriptionsAndInitialHintsAreLocalized(){
        for(CampaignLevel l:CampaignLevel.values())if(l.hasSpecializations()){
            for(String label:new String[]{l.title(),l.description(),l.difficulty()})
                assertNotEquals(label,UiText.RU.t(label));
            var hint=AdvancedMissionGuide.hint(l,l.newSession().getWorld());
            for(String label:new String[]{hint.title(),hint.detail()})assertNotEquals(label,UiText.RU.t(label));
        }
    }
    @Test void qualityMigratesPreferencesAndDoesNotResetOtherOptions(){
        PresentationSettings old=PresentationSettings.decode("v2|011|EN|HARD");
        assertEquals(GraphicsQuality.MEDIUM,old.quality());
        assertFalse(old.music());assertTrue(old.effects());assertTrue(old.reducedMotion());
        assertEquals(UiText.EN,old.language());assertEquals(Difficulty.HARD,old.difficulty());
        for(GraphicsQuality q:GraphicsQuality.values()){
            PresentationSettings p=new PresentationSettings(false,true,true,UiText.EN,Difficulty.HARD,q);
            assertEquals(p,PresentationSettings.decode(p.encode()));
            assertEquals(q,p.toggleEffects().quality());assertEquals(q,p.toggleLanguage().quality());
            assertEquals(q,p.withDifficulty(Difficulty.EASY).quality());
            assertEquals(q,p.cycleQuality().cycleQuality().cycleQuality().quality());
        }
        assertEquals(GraphicsQuality.MEDIUM,PresentationSettings.decode("v1|111").quality());
        var a=MenuLayout.QUALITY;
        assertEquals(MenuLayout.Action.QUALITY,MenuLayout.pick(MenuLayout.Page.SETTINGS,a.centerX(),a.centerY(),new CampaignProgress(),1555).action());
    }
    @Test void qualityBudgetsAndVisualEasingAreBounded(){
        for(GraphicsQuality q:GraphicsQuality.values()) {
            assertTrue(q.particles<=52);assertTrue(q.swarmSprites<=900);
            for(long n:new long[]{1,299,300,301,900,10000})
                assertTrue((n+SwarmLayout.stride(n,q.swarmSprites)-1)/SwarmLayout.stride(n,q.swarmSprites)<=q.swarmSprites);
        }
        assertEquals(1f,VisualMotion.pulse(185,3,true));
        assertEquals(0,VisualMotion.revealedStars(3,0,false));
        assertEquals(3,VisualMotion.revealedStars(3,1,false));
        assertEquals(2,VisualMotion.revealedStars(2,0,true));
        assertEquals(1234L,VisualMotion.displayedTime(1234,0,true));
        assertEquals(1234L,VisualMotion.displayedTime(1234,1,false));
        for(int i=1;i<4;i++)assertTrue(VisualMotion.colonySize(i)<VisualMotion.colonySize(i+1));
    }
    @Test void runtimeAtlasesHaveValidDimensionsAndTransparentSprites() throws Exception {
        check("biomes-v9.jpg",1280,1280,false);
        check("colonies-v9.png",512,512,true);
        check("swarm-v9.png",384,192,true);
        check("effects-v9.png",256,128,true);
    }
    private void check(String file,int w,int h,boolean alpha)throws Exception{
        try(var in=getClass().getClassLoader().getResourceAsStream("art/"+file)){
            assertNotNull(in,file);BufferedImage img=ImageIO.read(in);
            assertNotNull(img,file);assertEquals(w,img.getWidth());assertEquals(h,img.getHeight());
            assertEquals(alpha,img.getColorModel().hasAlpha());
            if(alpha)assertEquals(0,img.getRGB(0,0)>>>24);
        }
    }
}
