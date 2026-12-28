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
            // Each climate has its own motion cadence: snow falls, embers rise,
            // water swells, and crystal/heart glow breathes in place.
            float vertical=switch(biome){
                case ICE->(float)((ny+1-(clock*(.035+seed*.035))%1)%1);
                case VOLCANO,MUSHROOM->(float)((ny+clock*(.025+seed*.05))%1);
                default->ny+(float)Math.sin(clock*.41+i)*.017f;
            };
            float px=x+width*(.03f+.94f*nx+drift);
            float py=y+height*(.04f+.92f*vertical);
            float size=10+seed*20;
            float tempo=switch(biome){case HEART->2.1f;case CRYSTAL->1.9f;case ICE->.5f;default->1.25f;};
            float opacity=(.15f+.18f*seed)*(.72f+.28f*(float)Math.sin(clock*tempo+i));
            if(biome==Biome.ICE||biome==Biome.VOLCANO||biome==Biome.MUSHROOM)
                opacity*=VisualMotion.clamp(Math.min(vertical,1-vertical)*12);
            batch.setColor(red,green,blue,opacity);
            batch.draw(glow,px-size/2,py-size/2,size,size);
            batch.setColor(red,green,blue,opacity*.9f);
            if(quality!=GraphicsQuality.LOW && (i%3)==0){
                // Short streaks in the air, four-point refractions in crystal caves.
                if(biome==Biome.CRYSTAL||biome==Biome.ICE){
                    batch.draw(glow,px-9,py-2,18,4);
                    batch.draw(glow,px-2,py-10,4,20);
                }else if(biome==Biome.VOLCANO||biome==Biome.MUSHROOM){
                    batch.draw(glow,px-3,py-11,6,15);
                }else{
                    float span=4+5*Math.abs((float)Math.sin(clock*6+i));
                    batch.draw(glow,px-span,py-2,span*2,5);
                }
            }
            batch.draw(glow,px-3,py-3,6,6);
        }
        if(biome==Biome.RUINS||biome==Biome.SWAMP||biome==Biome.HEART){
            for(int i=0;i<Math.max(1,quality.particles/9);i++){
                float phase=(float)((clock*.18+i*.37)%1);
                float size=14+phase*68;
                float px=x+width*(.08f+.84f*hash(i*79+83)),py=y+height*(.10f+.8f*hash(i*113+21));
                batch.setColor(red,green,blue,(1-phase)*.21f);
                batch.draw(art.ripple(),px-size/2,py-size/2,size,size);
            }
        }
        batch.setColor(1,1,1,1);
    }
    private static float hash(int n){
        n=(n^61)^(n>>>16);n*=9;n^=n>>>4;n*=0x27d4eb2d;n^=n>>>15;
        return (n&0xffff)/65535f;
    }
}
