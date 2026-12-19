package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/** Original simple game glyphs. Labels remain visible next to action icons. */
final class UiIcons {
    enum Kind { FLAG, GRID, BATTLE, SETTINGS, COMPASS, LOCK, CHECK, PAUSE }
    private final ShapeRenderer s;
    UiIcons(ShapeRenderer shapes){s=shapes;}
    void draw(Kind icon,float x,float y,float size,Color color){
        s.setColor(color);
        float u=size/24f,stroke=2.2f*u;
        switch(icon){
            case FLAG -> {
                s.rectLine(x-7*u,y-10*u,x-7*u,y+10*u,stroke);
                s.triangle(x-6*u,y+9*u,x+10*u,y+4*u,x-6*u,y-1*u);
            }
            case GRID -> {
                for(int i=0;i<2;i++)for(int j=0;j<2;j++)
                    s.rect(x+(-9+i*11)*u,y+(-9+j*11)*u,7*u,7*u);
            }
            case BATTLE -> {
                s.rectLine(x-9*u,y-9*u,x+8*u,y+8*u,stroke);
                s.rectLine(x+9*u,y-9*u,x-8*u,y+8*u,stroke);
                s.triangle(x+7*u,y+11*u,x+11*u,y+7*u,x+10*u,y+12*u);
                s.triangle(x-7*u,y+11*u,x-11*u,y+7*u,x-10*u,y+12*u);
            }
            case SETTINGS -> {
                ring(x,y,6*u,stroke);
                for(int i=0;i<8;i++){
                    double a=i*Math.PI/4;
                    float dx=(float)Math.cos(a),dy=(float)Math.sin(a);
                    s.rectLine(x+dx*6*u,y+dy*6*u,x+dx*10*u,y+dy*10*u,stroke);
                }
            }
            case COMPASS -> {
                ring(x,y,10*u,stroke*.8f);
                s.triangle(x+5*u,y+7*u,x+1*u,y-3*u,x-3*u,y+1*u);
                s.triangle(x-5*u,y-7*u,x-1*u,y+3*u,x+3*u,y-1*u);
            }
            case LOCK -> {
                s.rectLine(x-6*u,y+2*u,x-6*u,y+7*u,stroke);
                s.rectLine(x+6*u,y+2*u,x+6*u,y+7*u,stroke);
                s.rectLine(x-6*u,y+7*u,x+6*u,y+7*u,stroke);
                s.rect(x-8*u,y-8*u,16*u,10*u);
            }
            case CHECK -> {
                s.rectLine(x-9*u,y,x-3*u,y-6*u,stroke);
                s.rectLine(x-3*u,y-6*u,x+9*u,y+7*u,stroke);
            }
            case PAUSE -> {
                s.rect(x-6*u,y-9*u,4*u,18*u);
                s.rect(x+2*u,y-9*u,4*u,18*u);
            }
        }
    }
    private void ring(float x,float y,float radius,float stroke){
        for(int i=0;i<24;i++){
            double a=i*Math.PI/12,b=(i+1)*Math.PI/12;
            s.rectLine(x+(float)Math.cos(a)*radius,y+(float)Math.sin(a)*radius,
                x+(float)Math.cos(b)*radius,y+(float)Math.sin(b)*radius,stroke);
        }
    }
}
