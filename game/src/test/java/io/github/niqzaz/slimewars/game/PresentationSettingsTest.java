package io.github.niqzaz.slimewars.game;
import io.github.niqzaz.slimewars.campaign.CampaignProgress;
import io.github.niqzaz.slimewars.ai.Difficulty;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class PresentationSettingsTest {
    @Test void allOptionsRoundTripIndependently(){
        for(boolean music:new boolean[]{false,true})for(boolean sound:new boolean[]{false,true})for(boolean motion:new boolean[]{false,true}){
            PresentationSettings p=new PresentationSettings(music,sound,motion);
            assertEquals(p,PresentationSettings.decode(p.encode()));
            assertEquals(new PresentationSettings(!music,sound,motion),p.toggleMusic());
            assertEquals(new PresentationSettings(music,!sound,motion),p.toggleEffects());
            assertEquals(new PresentationSettings(music,sound,!motion),p.toggleMotion());
        }
    }
    @Test void invalidSettingsFallBackWithoutTouchingCampaign(){
        for(String bad:new String[]{"","v2|111","v1|01","v1|10x","junk"})
            assertEquals(PresentationSettings.DEFAULT,PresentationSettings.decode(bad));
        assertEquals(PresentationSettings.DEFAULT,PresentationSettings.decode(null));
    }
    @Test void legacySoundSettingsAndNewLanguageDifficultyRoundTrip(){
        PresentationSettings old=PresentationSettings.decode("v1|001");
        assertEquals(new PresentationSettings(false,false,true),old);
        assertEquals(UiText.RU,old.language());assertEquals(Difficulty.NORMAL,old.difficulty());
        for(UiText lang:UiText.values())for(Difficulty d:Difficulty.values()){
            PresentationSettings p=new PresentationSettings(false,true,true,lang,d);
            assertEquals(p,PresentationSettings.decode(p.encode()));
            assertEquals(d,p.toggleLanguage().difficulty());
            assertEquals(lang,p.toggleMusic().language());
            assertEquals(lang,p.withDifficulty(Difficulty.HARD).language());
        }
    }
    @Test void allSettingsTargetsMatchVisibleRows(){
        CampaignProgress progress=new CampaignProgress();
        assertEquals(MenuLayout.Action.SETTINGS,MenuLayout.pick(MenuLayout.Page.HOME,MenuLayout.SETTINGS.centerX(),MenuLayout.SETTINGS.centerY(),progress,1555).action());
        HudLayout.Area[] rows={MenuLayout.MUSIC,MenuLayout.EFFECTS,MenuLayout.MOTION,MenuLayout.LANGUAGE,MenuLayout.BACK};
        MenuLayout.Action[] actions={MenuLayout.Action.MUSIC,MenuLayout.Action.EFFECTS,MenuLayout.Action.MOTION,MenuLayout.Action.LANGUAGE,MenuLayout.Action.BACK};
        for(int i=0;i<rows.length;i++)
            assertEquals(actions[i],MenuLayout.pick(MenuLayout.Page.SETTINGS,rows[i].centerX(),rows[i].centerY(),progress,1555).action());
        assertEquals(MenuLayout.Action.NONE,MenuLayout.pick(MenuLayout.Page.SETTINGS,550,462,progress).action());
    }
}
