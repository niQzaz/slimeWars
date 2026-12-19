package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.graphics.Color;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UiSurfaceTest {
    @Test void radiusFitsSmallOrPartialProgressShapes(){
        assertEquals(16f,UiSurface.radius(300,80,16));
        assertEquals(3.5f,UiSurface.radius(96,7,16));
        assertEquals(.5f,UiSurface.radius(1,7,16));
        assertEquals(0f,UiSurface.radius(0,7,16));
        assertEquals(0f,UiSurface.radius(8,7,-1));
        assertEquals(44f,UiSurface.radius(88,88,44));
    }
    @Test void pauseControlHasBreathingRoomInsideTheHeaderAtEveryWidth(){
        for(float width:new float[]{1100,1244,1400,1555,1660}){
            HudLayout.Area a=HudLayout.pause(width);
            assertTrue(a.y()>598&&a.y()+a.height()<692);
            assertTrue(a.x()+a.width()<HudLayout.right(width)-12);
            assertTrue(a.contains(a.centerX(),a.centerY()));
        }
    }
    @Test void boldAtlasRetainsTheOriginalGlyphRepertoire() throws Exception {
        var loader=getClass().getClassLoader();
        try(var regular=loader.getResourceAsStream("ui/slime-ui.fnt");
            var bold=loader.getResourceAsStream("ui/slime-ui-bold.fnt");
            var texture=loader.getResourceAsStream("ui/slime-ui-bold.png")){
            assertNotNull(regular);assertNotNull(bold);assertNotNull(texture);
            var expected=new String(regular.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
            var actual=new String(bold.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
            var ids=java.util.regex.Pattern.compile("(?m)^char id=(\\d+)");
            assertEquals(ids.matcher(expected).results().map(m->m.group(1)).toList(),
                ids.matcher(actual).results().map(m->m.group(1)).toList());
            var image=javax.imageio.ImageIO.read(texture);
            assertEquals(512,image.getWidth());assertEquals(1024,image.getHeight());assertTrue(image.getColorModel().hasAlpha());
        }
    }
    private static double linear(float x){return x<=.04045?x/12.92:Math.pow((x+.055)/1.055,2.4);}
    private static double luminance(Color c){return .2126*linear(c.r)+.7152*linear(c.g)+.0722*linear(c.b);}
    private static double contrast(Color a,Color b){
        double x=luminance(a),y=luminance(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);
    }
    @Test void primaryAndSecondaryTextHaveContrastAtGradientEndpointsAndPress(){
        for(Color c:new Color[]{UiTheme.PRIMARY_TOP,UiTheme.PRIMARY_BOTTOM,UiTheme.DANGER_TOP,UiTheme.DANGER_BOTTOM,
            UiTheme.NEUTRAL_TOP,UiTheme.NEUTRAL_BOTTOM}){
            assertTrue(contrast(UiTheme.INK,c)>=4.5);
            assertTrue(contrast(UiTheme.INK,new Color(c).lerp(UiTheme.INK,.16f))>=4.5);
        }
        for(Color c:new Color[]{UiTheme.SURFACE_TOP,UiTheme.SURFACE_BOTTOM,UiTheme.PANEL,UiTheme.DISABLED}){
            assertTrue(contrast(UiTheme.WHITE,c)>=4.5);
            assertTrue(contrast(UiTheme.MUTED,c)>=4.5);
            assertTrue(contrast(UiTheme.WHITE,new Color(c).lerp(Color.WHITE,.08f))>=4.5);
        }
    }
}
