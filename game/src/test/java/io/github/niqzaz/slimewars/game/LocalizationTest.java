package io.github.niqzaz.slimewars.game;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class LocalizationTest {
    @Test void missionTitlesDescriptionsAndStageTagsAreLocalized(){
        for(CampaignLevel level:CampaignLevel.values()){
            assertNotEquals(level.title(),UiText.RU.t(level.title()));
            assertNotEquals(level.description(),UiText.RU.t(level.description()));
            assertNotEquals(level.difficulty(),UiText.RU.t(level.difficulty()));
            assertEquals(level.title(),UiText.EN.t(level.title()));
        }
        for(Difficulty d:Difficulty.values())assertNotEquals(UiText.EN.difficulty(d),UiText.RU.difficulty(d));
        assertEquals("1 база",UiText.RU.bases(1));assertEquals("2 базы",UiText.RU.bases(2));assertEquals("11 баз",UiText.RU.bases(11));
    }
    @Test void bundledFontSupportsFullRussianAlphabetAndStarGlyphs()throws Exception{
        Set<Integer> glyphs=new HashSet<>();
        try(InputStream f=getClass().getClassLoader().getResourceAsStream("ui/slime-ui.fnt")){
            assertNotNull(f);
            var matcher=Pattern.compile("(?m)^char id=(\\d+) ").matcher(new String(f.readAllBytes(),StandardCharsets.UTF_8));
            while(matcher.find())glyphs.add(Integer.parseInt(matcher.group(1)));
        }
        for(int ch=0x410;ch<=0x44f;ch++)assertTrue(glyphs.contains(ch),"Missing "+(char)ch);
        for(int ch:new int[]{0x401,0x451,0x2605,0x2606,0x2264})assertTrue(glyphs.contains(ch),"Missing "+(char)ch);
        assertEquals("★★☆",UiText.stars(2));assertEquals("01:00.05",MenuScreen.preciseTime(1201));
    }
}
