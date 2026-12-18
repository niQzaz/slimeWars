package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import io.github.niqzaz.slimewars.model.Faction;

/** Local rings and capped radial droplets, behind the authoritative base/count artwork. */
final class BattleFxRenderer {
    private static final Color MINT=Color.valueOf("79F2B9"), CORAL=Color.valueOf("FFA08C"),
        LILAC=Color.valueOf("C8C0E9"), GOLD=Color.valueOf("FFE0A0");
    void draw(ShapeRenderer shapes,BattleFx effects,double clock,boolean reduced){
        for(BattleFx.Cue cue:effects.active()){
            float t=(float)cue.progress(clock);
            if(t>=1)continue;
            float x=(float)cue.position().x(),y=(float)cue.position().y();
            Color c=cue.kind()==BattleFx.Kind.UPGRADE?GOLD:cue.faction()==Faction.PLAYER?MINT:cue.faction()==Faction.ENEMY?CORAL:LILAC;
            boolean big=cue.kind()==BattleFx.Kind.CAPTURE||cue.kind()==BattleFx.Kind.UPGRADE;
            float ease=1-(1-t)*(1-t);
            float radius=reduced?51:45+(big?22:14)*ease;
            float alpha=reduced?.52f:(1-t)*(big?.92f:.72f);
            shapes.setColor(c.r,c.g,c.b,alpha*.3f);shapes.circle(x,y,radius,32);
            shapes.setColor(c.r,c.g,c.b,alpha);
            ring(shapes,x,y,radius,big?3.5f:2.5f);
            if(reduced)continue;
            int count=big?10:5;
            for(int i=0;i<count;i++){
                double angle=i*Math.PI*2/count+cue.baseId()*.37;
                float r=43+ease*(big?27:16);
                float px=x+(float)Math.cos(angle)*r,py=y+(float)Math.sin(angle)*r;
                shapes.circle(px,py,(big?4.3f:3.1f)*(1-.65f*t),8);
            }
        }
    }
    private void ring(ShapeRenderer shapes,float x,float y,float r,float width){
        for(int i=0;i<24;i++){
            double a=i*Math.PI*2/24,b=(i+1)*Math.PI*2/24;
            shapes.rectLine(x+(float)Math.cos(a)*r,y+(float)Math.sin(a)*r,
                x+(float)Math.cos(b)*r,y+(float)Math.sin(b)*r,width);
        }
    }
}
