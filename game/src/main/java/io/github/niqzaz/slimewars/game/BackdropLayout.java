package io.github.niqzaz.slimewars.game;

/** A full-window projection aligned with the safe, fixed-height gameplay camera.
 * Computed on resize only; extending the art never changes touch or world bounds. */
record BackdropLayout(float x,float y,float width,float height) {
    static final float FOOTER_SOLID=99, FOOTER_FADE=155, HEADER_FADE=535, HEADER_SOLID=610;

    static BackdropLayout fullWindow(float worldLeft,float worldBottom,float worldWidth,float worldHeight,
                                     int screenX,int screenY,int screenWidth,int screenHeight,
                                     int displayWidth,int displayHeight){
        float ux=worldWidth/Math.max(1,screenWidth),uy=worldHeight/Math.max(1,screenHeight);
        return new BackdropLayout(worldLeft-screenX*ux,worldBottom-screenY*uy,
            displayWidth*ux,displayHeight*uy);
    }
}
