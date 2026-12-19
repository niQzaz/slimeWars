package io.github.niqzaz.slimewars.game;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BackdropLayoutTest {
    @Test void matchingWindowLeavesOriginalWorldIntact(){
        var b=BackdropLayout.fullWindow(0,0,1100,700,0,0,1100,700,1100,700);
        assertEquals(new BackdropLayout(0,0,1100,700),b);
    }
    @Test void tabletAndSafeInsetsContinueArtWithoutMovingWorld(){
        verify(0,0,1100,700,0,58,1024,652,1024,768);
        verify(-200,0,1500,700,40,15,1480,690,1560,720);
        verify(-280,0,1660,700,0,0,1680,720,1680,720);
    }
    private void verify(float wx,float wy,float ww,float wh,int sx,int sy,int sw,int sh,int dw,int dh){
        var b=BackdropLayout.fullWindow(wx,wy,ww,wh,sx,sy,sw,sh,dw,dh);
        // Same coordinate at every edge of safe viewport under full-window projection.
        assertEquals(wx,b.x()+sx*b.width()/dw,.001f);
        assertEquals(wy,b.y()+sy*b.height()/dh,.001f);
        assertEquals(wx+ww,b.x()+(sx+sw)*b.width()/dw,.001f);
        assertEquals(wy+wh,b.y()+(sy+sh)*b.height()/dh,.001f);
        assertTrue(b.x()<=wx && b.y()<=wy);
        assertTrue(b.x()+b.width()>=wx+ww-.001f && b.y()+b.height()>=wy+wh-.001f);
    }
    @Test void fadesEndBeforeHudTextAndOverlapOnlyArt(){
        assertTrue(BackdropLayout.FOOTER_SOLID>=80 && BackdropLayout.FOOTER_FADE>BackdropLayout.FOOTER_SOLID);
        assertTrue(BackdropLayout.HEADER_SOLID<=622 && BackdropLayout.HEADER_FADE<BackdropLayout.HEADER_SOLID);
        assertTrue(BackdropLayout.FOOTER_FADE<BackdropLayout.HEADER_FADE);
    }
}
