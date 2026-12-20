package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import io.github.niqzaz.slimewars.model.*;

/** Bounded, sprite-atlas gel bursts. Observes the same committed wave events as audio. */
final class BattleFxRenderer {
    private static final Color MINT=UiTheme.MINT,CORAL=UiTheme.CORAL,LILAC=UiTheme.LILAC,GOLD=UiTheme.GOLD;
    private final GelArt art;
    BattleFxRenderer(GelArt art){this.art=art;}
    void draw(SpriteBatch batch,BattleFx effects,double clock,boolean reduced,GraphicsQuality quality){
        for(BattleFx.Cue cue:effects.active()){
            float t=(float)cue.progress(clock);
            if(t>=1)continue;
            float x=(float)cue.position().x(),y=(float)cue.position().y();
            Color c=cue.kind()==BattleFx.Kind.UPGRADE?GOLD:cue.faction()==Faction.PLAYER?MINT:cue.faction()==Faction.ENEMY?CORAL:LILAC;
            boolean big=cue.kind()==BattleFx.Kind.CAPTURE;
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
    /** Ground-level dust after the tower pass. All particles are analytically
     * positioned, bounded by quality and need no allocation or physics. */
    void drawConstruction(SpriteBatch batch,GameWorld world,boolean reduced,GraphicsQuality quality){
        if(reduced)return;
        for(Base base:world.getBases()){
            if(!base.isConstructing())continue;
            float t=(float)base.getConstructionProgress();
            float x=(float)base.getPosition().x(),y=(float)base.getPosition().y();
            int count=Math.max(5,quality.burstParticles+3);
            float fade=Math.min(1,t*12)*Math.min(1,(1-t)*9);
            for(int i=0;i<count;i++){
                float phase=t*2.7f+i/(float)count;
                float p=phase-(float)Math.floor(phase);
                float progress=VisualMotion.ease(p);
                double angle=i*2.39996+base.getId()*.42;
                float px=x+(float)Math.cos(angle)*(22+44*progress);
                float py=y-20+(float)Math.sin(angle)*(11+13*progress)+19*(float)Math.sin(Math.PI*p);
                float size=(24+7*(i%3))*(.65f+.85f*progress);
                float opacity=.68f*fade*(float)Math.sin(Math.PI*p)*(1-.35f*p);
                batch.setColor(.73f,.58f,.39f,opacity);
                batch.draw(art.dust(),px-size/2,py-size/2,size,size);
                batch.setColor(.98f,.86f,.64f,opacity*.55f);
                batch.draw(art.dust(),px-size*.27f,py-size*.19f,size*.56f,size*.56f);
            }
        }
        batch.setColor(1,1,1,1);
    }
}
