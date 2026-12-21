package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import io.github.niqzaz.slimewars.model.MarchRoute.Ridge;

/** Stacked basalt plates with moss or amber seams and paired luminous gate posts. */
final class RidgeRenderer {
    private static final Color INK = Color.valueOf("122733");
    private static final Color STONE = Color.valueOf("345165");
    private static final Color CAP = Color.valueOf("5F7887");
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
                surface.fill(x-12+dx,center-h*.36f,24,h*.79f,6,STONE);
                surface.fill(x-11+dx,center-h*.2f,22,h*.6f,6,CAP);
                sh.setColor(i%3==0 ? gem : STONE);
                sh.circle(x-5+dx,center+4,2.5f,7);
                sh.circle(x-1+dx,center+6,1.6f,7);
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
