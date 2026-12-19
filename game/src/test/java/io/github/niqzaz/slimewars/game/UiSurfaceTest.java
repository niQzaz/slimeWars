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
