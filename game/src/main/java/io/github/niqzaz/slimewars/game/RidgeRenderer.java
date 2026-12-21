package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import io.github.niqzaz.slimewars.model.MarchRoute.Ridge;

/** Stacked basalt plates with moss or amber seams and paired luminous gate posts. */
final class RidgeRenderer {
    private static final Color INK = Color.valueOf("122733");
    private static final Color STONE = Color.valueOf("345165");
    private static final Color LEAF = Color.valueOf("398770");
    private static final Color JADE = Color.valueOf("335958");
    private static final Color OCHRE = Color.valueOf("6C5043");
    private static final Color COPPER = Color.valueOf("946745");
    private static final Color LIGHT = Color.valueOf("FFEB9C");
    private static final Color MOSS = Color.valueOf("92DDB0");
    private static final Color AMBER = Color.valueOf("FFBF57");
    private RidgeRenderer() {}

    static void draw(ShapeRenderer sh, UiSurface surface, Ridge ridge, boolean amber) {
        float x = ridge.x(), y = ridge.gateY();
        Color gem = amber ? AMBER : MOSS;
        sh.setColor(gem.r,gem.g,gem.b,.09f);
        sh.rect(x-19,y-Ridge.HALF_OPENING,38,2*Ridge.HALF_OPENING);
        for (int sign = -1; sign <= 1; sign += 2) {
            float gate = y + sign*Ridge.HALF_OPENING;
            float end = sign < 0 ? HudLayout.BOARD_BOTTOM+1 : HudLayout.BOARD_TOP-1;
            int count = Math.max(1,Math.round(Math.abs(end-gate)/27));
            float h = Math.abs(end-gate)/count;
            surface.fill(x-15,Math.min(gate,end),30,Math.abs(end-gate),9,INK);
            for (int i = 0; i < count; i++) {
                float center = gate + sign*(i+.5f)*h;
                float dx = ((i*7+ridge.x())%5)-2;
                surface.fill(x-14+dx,center-h*.46f,28,h*.92f,7,INK);
                surface.fill(x-12+dx,center-h*.36f,24,h*.79f,6,amber ? OCHRE : JADE);
                float side = ((i+ridge.x()/10)&1)==0 ? 1 : -1;
                float edge = x+dx+side*10;
                if (amber) {
                    // Faceted crystal caps grow out of the basalt at different angles.
                    float tip = edge + side*(i%3==1?9:4);
                    float top = center + h*.45f;
                    sh.setColor(COPPER);
                    sh.triangle(edge,center-10,tip,top,edge-17*side,center+3);
                    sh.setColor(AMBER);
                    sh.triangle(edge-3*side,center-5,tip,top,edge-9*side,center+4);
                    sh.setColor(LIGHT);
                    sh.triangle(edge-9*side,center+4,tip,top,edge-10*side,center+7);
                } else {
                    // Interlocking roots and paired leaves mark the overgrown pass.
                    sh.setColor(LEAF);
                    sh.rectLine(x-side*9,center-h*.53f,x+side*9,center+h*.53f,6);
                    sh.circle(edge,center+3,7,9);
                    sh.circle(edge-side*7,center+7,6,9);
                    sh.setColor(MOSS);
                    sh.triangle(edge-side*4,center+2,edge+side*9,center+11,edge-side*3,center+8);
                    sh.circle(x-side*7,center-4,2.3f,7);
                }
            }
            sh.setColor(INK); sh.circle(x,gate,19,12);
            sh.setColor(STONE); sh.circle(x,gate,16,12);
            sh.setColor(gem); sh.circle(x,gate,12,6);
            sh.setColor(INK); sh.circle(x,gate,8,6);
            sh.setColor(gem);
            sh.triangle(x-5,gate+sign*3,x+5,gate+sign*3,x,gate-sign*6);
        }
    }
}
