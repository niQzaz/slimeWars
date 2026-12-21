package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import io.github.niqzaz.slimewars.model.*;

/** A narrow mineral seam with a single straight link per opposing pair. */
final class RidgeRenderer {
    private static final Color INK = Color.valueOf("0A202C");
    private static final Color JADE = Color.valueOf("377572");
    private static final Color OCHRE = Color.valueOf("99572F");
    private static final Color LIGHT = Color.valueOf("FFF1C0");
    private static final Color MOSS = Color.valueOf("92EDBD");
    private static final Color AMBER = Color.valueOf("FFBF57");
    private static final int GAP = 58;
    private RidgeRenderer() {}

    static void draw(ShapeRenderer sh, GameWorld world, boolean amber, Base selected) {
        Border wall = world.border();
        if (wall.gates().isEmpty()) return;
        float x = wall.x(), last = HudLayout.BOARD_BOTTOM;
        Color gem = amber ? AMBER : MOSS;
        Color seam = amber ? OCHRE : JADE;
        for (Border.Gate gate : wall.gates()) {
            float y = gate.y();
            shaft(sh,x,last,y-GAP,seam,gem);
            last = y+GAP;
            float left = (float)world.getBase(gate.leftId()).getPosition().x()+59;
            float right = (float)world.getBase(gate.rightId()).getPosition().x()-59;
            boolean active = selected!=null && gate.other(selected.getId())!=0;
            sh.setColor(gem.r,gem.g,gem.b,active?.18f:.065f);
            sh.rectLine(left,y,right,y,14);
            sh.setColor(gem.r,gem.g,gem.b,active?1f:.74f);
            for (float dx=0;dx<Math.min(x-left,right-x);dx+=17) {
                sh.circle(x-dx,y,active?3:2,10);
                if(dx>0)sh.circle(x+dx,y,active?3:2,10);
            }
            if (active) {
                float dest = selected.getId()==gate.leftId()?right+59:left-59;
                for (int i=0;i<32;i++) {
                    double a = i*Math.PI/16;
                    sh.circle(dest+52*(float)Math.cos(a),y+52*(float)Math.sin(a),2.3f,8);
                }
            }
            for (int sign=-1;sign<=1;sign+=2) {
                float cy = y+sign*GAP;
                diamond(sh,x,cy,14,18,INK);
                diamond(sh,x,cy,10,14,gem);
                sh.setColor(seam);
                sh.triangle(x,cy-14,x+10,cy,x,cy+14);
                diamond(sh,x,cy,4,7,LIGHT);
            }
        }
        shaft(sh,x,last,HudLayout.BOARD_TOP,seam,gem);
    }

    private static void shaft(ShapeRenderer sh,float x,float low,float high,Color seam,Color gem) {
        sh.setColor(INK);
        sh.rect(x-6,low,12,high-low);
        sh.setColor(seam);
        sh.rect(x-4,low,8,high-low);
        sh.setColor(gem);
        sh.rect(x-1,low,2,high-low);
        for(float y=low+33;y<high-22;y+=39) {
            diamond(sh,x,y,8,9,INK);
            diamond(sh,x,y,5,6,gem);
        }
    }

    private static void diamond(ShapeRenderer sh,float x,float y,float w,float h,Color color) {
        sh.setColor(color);
        sh.triangle(x-w,y,x,y-h,x+w,y);
        sh.triangle(x+w,y,x,y+h,x-w,y);
    }
}
