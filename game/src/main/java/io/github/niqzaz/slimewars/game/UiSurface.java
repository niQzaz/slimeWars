package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/**
 * Draws a true rounded gradient as non-overlapping trapezoids in the existing Filled pass.
 * Each vertex samples the same vertical gradient, including in the corner bands.
 * No square gradient rectangle above a rounded mask, clipping state, texture, or GL switch.
 */
final class UiSurface {
    enum Role { PRIMARY, SECONDARY, ACCENT, SELECTED, DISABLED, DANGER, NEUTRAL }
    private static final int CURVE_STEPS=10;
    private static final float[] Y=new float[CURVE_STEPS+1], INSET=new float[CURVE_STEPS+1];
    private static final float[] COS=new float[4*CURVE_STEPS+1], SIN=new float[4*CURVE_STEPS+1];
    private static final float AA=1.15f;
    static {
        for(int i=0;i<=CURVE_STEPS;i++){
            double angle=Math.PI*.5*i/CURVE_STEPS;
            Y[i]=(float)(1-Math.cos(angle)); INSET[i]=(float)(1-Math.sin(angle));
        }
        Y[0]=0; Y[CURVE_STEPS]=1; INSET[0]=1; INSET[CURVE_STEPS]=0;
        for(int i=0;i<COS.length;i++){
            double angle=i*Math.PI/(2*CURVE_STEPS);
            COS[i]=(float)Math.cos(angle);SIN[i]=(float)Math.sin(angle);
        }
        // Exact axes match the band endpoints.
        for(int i=0;i<5;i++){
            COS[i*CURVE_STEPS]=(i==0||i==4)?1:i==2?-1:0;
            SIN[i*CURVE_STEPS]=i==1?1:i==3?-1:0;
        }
    }
    private final ShapeRenderer shapes;
    // Mutable scratch colors belong to this renderer only; tokens are never modified.
    private final Color row0=new Color(),row1=new Color(),bottom=new Color(),top=new Color(),transparent=new Color();
    private float lastX,lastY,lastOX,lastOY;

    UiSurface(ShapeRenderer shapes){this.shapes=shapes;}

    static float radius(float width,float height,float requested){
        return Math.max(0,Math.min(requested,Math.min(width,height)*.5f));
    }

    void fill(float x,float y,float w,float h,float r,Color color){
        gradient(x,y,w,h,r,color,color);
    }

    void gradient(float x,float y,float w,float h,float r,Color low,Color high){
        if(w<=0||h<=0)return;
        r=radius(w,h,r);
        if(r<=0){shapes.rect(x,y,w,h,low,low,high,high);return;}
        for(int i=1;i<=CURVE_STEPS;i++){
            band(x,y,w,h,r*Y[i-1],r*Y[i],r*INSET[i-1],r*INSET[i],low,high);
        }
        band(x,y,w,h,r,h-r,0,0,low,high);
        for(int i=CURVE_STEPS;i>0;i--){
            band(x,y,w,h,h-r*Y[i],h-r*Y[i-1],r*INSET[i],r*INSET[i-1],low,high);
        }
    }

    private void band(float x,float y,float w,float h,float y0,float y1,float inset0,float inset1,Color low,Color high){
        if(y1<=y0)return;
        row0.set(low).lerp(high,y0/h);row1.set(low).lerp(high,y1/h);
        float l0=x+inset0,r0=x+w-inset0,l1=x+inset1,r1=x+w-inset1,b=y+y0,t=y+y1;
        shapes.triangle(l0,b,r0,b,r1,t,row0,row0,row1);
        shapes.triangle(l0,b,r1,t,l1,t,row0,row1,row1);
    }

    void outlined(float x,float y,float w,float h,float r,float stroke,Color edge,Color low,Color high){
        if(w<=0||h<=0)return;
        r=radius(w,h,r);
        stroke=Math.max(0,Math.min(stroke,Math.min(w,h)*.5f));
        if(stroke>0){
            fringe(x,y,w,h,r,edge);
            fill(x,y,w,h,r,edge);
        }
        gradient(x+stroke,y+stroke,w-2*stroke,h-2*stroke,Math.max(0,r-stroke),low,high);
    }

    /** A one-unit transparent contour fringe, with no overlapping triangles or MSAA requirement. */
    private void fringe(float x,float y,float w,float h,float r,Color edge){
        if(r<2||Math.min(w,h)<8)return;
        transparent.set(edge);transparent.a=0;
        float firstX=0,firstY=0,firstOX=0,firstOY=0;
        for(int corner=0;corner<4;corner++){
            float cx=(corner==0||corner==3)?x+w-r:x+r;
            float cy=corner<2?y+h-r:y+r;
            for(int i=0;i<=CURVE_STEPS;i++){
                int k=corner*CURVE_STEPS+i;
                float px=cx+r*COS[k],py=cy+r*SIN[k],ox=px+AA*COS[k],oy=py+AA*SIN[k];
                if(corner==0&&i==0){firstX=px;firstY=py;firstOX=ox;firstOY=oy;}
                else fringeQuad(px,py,ox,oy,edge);
                lastX=px;lastY=py;lastOX=ox;lastOY=oy;
            }
        }
        fringeQuad(firstX,firstY,firstOX,firstOY,edge);
    }
    private void fringeQuad(float x,float y,float ox,float oy,Color edge){
        shapes.triangle(lastX,lastY,lastOX,lastOY,ox,oy,edge,transparent,transparent);
        shapes.triangle(lastX,lastY,ox,oy,x,y,edge,transparent,edge);
    }

    void panel(float x,float y,float w,float h,float r){
        outlined(x,y,w,h,r,UiTheme.STROKE,UiTheme.BORDER,UiTheme.SURFACE_BOTTOM,UiTheme.SURFACE_TOP);
    }

    void card(HudLayout.Area a,Color edge,Color fill,boolean focused){
        outlined(a.x(),a.y(),a.width(),a.height(),UiTheme.RADIUS,
            focused?UiTheme.FOCUS_STROKE:UiTheme.STROKE,focused?UiTheme.WHITE:edge,fill,fill);
    }

    void button(HudLayout.Area a,Role role,boolean hover,float pressed,boolean focused){
        control(a.x(),a.y(),a.width(),a.height(),UiTheme.RADIUS,role,hover,pressed,focused);
    }

    void control(float x,float y,float w,float h,float radius,Role role,boolean hover,float pressed,boolean focused){
        Color low,high,edge;
        switch(role){
            case PRIMARY, SELECTED -> {low=UiTheme.PRIMARY_BOTTOM;high=UiTheme.PRIMARY_TOP;edge=UiTheme.PRIMARY_EDGE;}
            case DANGER -> {low=UiTheme.DANGER_BOTTOM;high=UiTheme.DANGER_TOP;edge=UiTheme.CORAL;}
            case NEUTRAL -> {low=UiTheme.NEUTRAL_BOTTOM;high=UiTheme.NEUTRAL_TOP;edge=UiTheme.LILAC;}
            case DISABLED -> {low=high=UiTheme.DISABLED;edge=UiTheme.DISABLED_BORDER;}
            case ACCENT -> {low=UiTheme.SURFACE_BOTTOM;high=UiTheme.SURFACE_TOP;edge=UiTheme.MINT;}
            default -> {low=UiTheme.SURFACE_BOTTOM;high=UiTheme.SURFACE_TOP;edge=UiTheme.BORDER;}
        }
        bottom.set(low);top.set(high);
        if(role!=Role.DISABLED){
            if(hover){bottom.lerp(Color.WHITE,.08f);top.lerp(Color.WHITE,.08f);}
            float amount=VisualMotion.clamp(pressed)*.16f;
            bottom.lerp(UiTheme.INK,amount);top.lerp(UiTheme.INK,amount);
        }
        outlined(x,y,w,h,radius,focused?UiTheme.FOCUS_STROKE:UiTheme.STROKE,focused?UiTheme.WHITE:edge,bottom,top);
    }

    void progress(float x,float y,float w,float h,float fraction,Color accent){
        fill(x,y,w,h,h*.5f,UiTheme.PROGRESS_TRACK);
        float progressWidth=w*VisualMotion.clamp(fraction);
        if(progressWidth>0)fill(x,y,progressWidth,h,h*.5f,accent);
    }
}
