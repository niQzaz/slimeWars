package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Analytic, stable seeded motes: no emitter allocation, lifecycle or simulation mutations. */
final class Atmosphere {
    private final GelArt art;
    Atmosphere(GelArt art){this.art=art;}
    void draw(SpriteBatch batch,Biome biome,GraphicsQuality quality,boolean reduced,
              double clock,float x,float y,float width,float height){
        if(reduced)return;
        int color=biome.light;
        float red=((color>>16)&255)/255f,green=((color>>8)&255)/255f,blue=(color&255)/255f;
        TextureRegion glow=art.glow();
        for(int i=0;i<quality.particles;i++){
            // Keep illumination near the environment, not over the troop counts.
            float seed=hash(i*29+biome.ordinal()*571);
            float nx=hash(i*101+17),ny=hash(i*31+71);
            float drift=(float)Math.sin(clock*(.25+seed*.6)+i*2.7)*.021f;
            float px=x+width*(.03f+.94f*nx+drift);
            float py=y+height*(.04f+.92f*ny+(float)Math.sin(clock*.41+i)*.017f);
            float size=10+seed*20;
            float opacity=(.15f+.18f*seed)*(.72f+.28f*(float)Math.sin(clock*1.25+i));
            batch.setColor(red,green,blue,opacity);
            batch.draw(glow,px-size/2,py-size/2,size,size);
            batch.setColor(red,green,blue,opacity*.9f);
            batch.draw(glow,px-3,py-3,6,6);
        }
        batch.setColor(1,1,1,1);
    }
    private static float hash(int n){
        n=(n^61)^(n>>>16);n*=9;n^=n>>>4;n*=0x27d4eb2d;n^=n>>>15;
        return (n&0xffff)/65535f;
    }
}
