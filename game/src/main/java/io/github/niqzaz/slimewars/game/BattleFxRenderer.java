package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import io.github.niqzaz.slimewars.model.Faction;

/** Bounded, sprite-atlas gel bursts. Observes the same committed wave events as audio. */
final class BattleFxRenderer {
    private static final Color MINT=Color.valueOf("79F2B9"),CORAL=Color.valueOf("FFA08C"),
        LILAC=Color.valueOf("C8C0E9"),GOLD=Color.valueOf("FFE0A0");
    private final GelArt art;
    BattleFxRenderer(GelArt art){this.art=art;}
    void draw(SpriteBatch batch,BattleFx effects,double clock,boolean reduced,GraphicsQuality quality){
        for(BattleFx.Cue cue:effects.active()){
            float t=(float)cue.progress(clock);
            if(t>=1)continue;
            float x=(float)cue.position().x(),y=(float)cue.position().y();
            Color c=cue.kind()==BattleFx.Kind.UPGRADE?GOLD:cue.faction()==Faction.PLAYER?MINT:cue.faction()==Faction.ENEMY?CORAL:LILAC;
            boolean big=cue.kind()==BattleFx.Kind.CAPTURE||cue.kind()==BattleFx.Kind.UPGRADE;
            float ease=VisualMotion.ease(t);
            float radius=reduced?55:48+(big?29:15)*ease;
            float alpha=reduced?.55f:(1-t)*(big?.92f:.72f);
            batch.setColor(c.r,c.g,c.b,alpha);
            batch.draw(art.ripple(),x-radius*1.43f,y-radius*1.43f,radius*2.86f,radius*2.86f);
            batch.setColor(c.r,c.g,c.b,alpha*.5f);
            batch.draw(art.glow(),x-radius,y-radius,radius*2,radius*2);
            if(reduced)continue;
            int count=big?quality.burstParticles:Math.max(2,quality.burstParticles/2);
            for(int i=0;i<count;i++){
                double angle=i*Math.PI*2/count+cue.baseId()*.37;
                float r=43+ease*(big?36:20),px=x+(float)Math.cos(angle)*r,py=y+(float)Math.sin(angle)*r;
                float size=(18+6*(i%3))*(1-.65f*t);
                batch.setColor(c.r,c.g,c.b,alpha);
                batch.draw(art.glow(),px-size/2,py-size/2,size,size);
            }
        }
        batch.setColor(1,1,1,1);
    }
}
