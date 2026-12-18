package io.github.niqzaz.slimewars.game;
import io.github.niqzaz.slimewars.campaign.CampaignProgress;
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
    @Test void allSettingsTargetsMatchVisibleRows(){
        CampaignProgress progress=new CampaignProgress();
        assertEquals(MenuLayout.Action.SETTINGS,MenuLayout.pick(MenuLayout.Page.HOME,MenuLayout.SETTINGS.centerX(),MenuLayout.SETTINGS.centerY(),progress,1555).action());
        HudLayout.Area[] rows={MenuLayout.MUSIC,MenuLayout.EFFECTS,MenuLayout.MOTION,MenuLayout.BACK};
        MenuLayout.Action[] actions={MenuLayout.Action.MUSIC,MenuLayout.Action.EFFECTS,MenuLayout.Action.MOTION,MenuLayout.Action.BACK};
        for(int i=0;i<rows.length;i++)
            assertEquals(actions[i],MenuLayout.pick(MenuLayout.Page.SETTINGS,rows[i].centerX(),rows[i].centerY(),progress,1555).action());
        assertEquals(MenuLayout.Action.NONE,MenuLayout.pick(MenuLayout.Page.SETTINGS,550,430,progress).action());
    }
}
