package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.Faction;
import io.github.niqzaz.slimewars.model.GameWorld;
import io.github.niqzaz.slimewars.model.LivingTrail;
import io.github.niqzaz.slimewars.simulation.GameSimulation;

import java.util.ArrayList;
import java.util.List;

/** A gel channel with directional arrows, fading strength, and an unobtrusive countdown. */
final class TrailRenderer {
    private static final float[] LABEL_FRACTIONS = {.50f,.35f,.65f,.2f,.8f};
    private static final float[] LABEL_SIDES = {32,-39,50,-57};
    private final List<Visual> visuals = new ArrayList<>();
    private final List<TrailLayout.Point> labels = new ArrayList<>();
    private boolean playerTrail;

    record Visual(LivingTrail trail, TrailLayout.Segment segment, TrailLayout.Point label,
                  int secondsLeft, float remaining, boolean highlighted) {}

    void prepare(GameWorld world, Base selected, Base target) {
        visuals.clear();
        labels.clear();
        playerTrail = false;
        for (LivingTrail trail : world.getTrails()) {
            if (trail.owner() == Faction.PLAYER) playerTrail = true;
            Base from = world.getBase(trail.sourceBaseId()), to = world.getBase(trail.targetBaseId());
            TrailLayout.Segment segment = TrailLayout.segment(from.getPosition(), to.getPosition());
            if (segment == null) continue;
            boolean highlight = selected != null && selected.getId() == from.getId()
                && (target == null || target.getId() == to.getId());
            TrailLayout.Point label = null;
            // Put labels beside the path, not over base garrisons. In crowded routes
            // the directional strand remains visible even when the label must be omitted.
            outer: for (float fraction : LABEL_FRACTIONS) {
                for (float normal : LABEL_SIDES) {
                    TrailLayout.Point p = segment.at(fraction, normal);
                    if (TrailLayout.labelClear(p, world.getBases(), labels)) {
                        label = p;
                        labels.add(p);
                        break outer;
                    }
                }
            }
            long ticks = trail.remainingTicks(world.getTick());
            int secondsLeft = (int)Math.ceil(ticks * GameSimulation.FIXED_STEP_SECONDS);
            float strength = (float)ticks / LivingTrail.LIFETIME_TICKS;
            visuals.add(new Visual(trail,segment,label,secondsLeft,strength,highlight));
        }
    }

    List<Visual> visuals() { return visuals; }
    boolean hasPlayerTrail() { return playerTrail; }

    void draw(ShapeRenderer shapes, Color player, Color enemy, Color board, double clock) {
        for (Visual v : visuals) {
            TrailLayout.Segment s = v.segment();
            Color color = v.trail().owner() == Faction.PLAYER ? player : enemy;
            TrailLayout.Point end = s.at(1,0);
            float alpha = .20f + .50f * v.remaining();
            float glow = v.highlighted() ? 18 : 13;
            shapes.setColor(color.r,color.g,color.b,alpha*.29f);
            shapes.rectLine(s.x(),s.y(),end.x(),end.y(),glow);
            shapes.circle(s.x(),s.y(),glow/2,16);
            shapes.circle(end.x(),end.y(),glow/2,16);
            shapes.setColor(color.r,color.g,color.b,Math.min(1,alpha+(v.highlighted()?.25f:0)));
            shapes.rectLine(s.x(),s.y(),end.x(),end.y(),v.highlighted()?5.5f:3.7f);
            shapes.setColor(.87f,.98f,1f,alpha*.44f);
            shapes.rectLine(s.x(),s.y(),end.x(),end.y(),1.1f);

            // Repeated forward arrowheads and small moving gel beads distinguish the
            // earned channel from ordinary dashed army routes even without color.
            for (float distance = 24; distance < s.length()-10; distance += 66) {
                TrailLayout.Point p = s.at(distance/s.length(),0);
                shapes.triangle(p.x()+s.ux()*7, p.y()+s.uy()*7,
                    p.x()-s.ux()*6-s.uy()*5,p.y()-s.uy()*6+s.ux()*5,
                    p.x()-s.ux()*6+s.uy()*5,p.y()-s.uy()*6-s.ux()*5);
            }
            shapes.setColor(color.r,color.g,color.b,.28f+.47f*v.remaining());
            for (int i=0;i<Math.min(5,Math.max(1,(int)(s.length()/46)));i++) {
                float fraction=(float)((clock*.42+i*.21)%1);
                TrailLayout.Point p = s.at(fraction,0);
                shapes.setColor(color.r,color.g,color.b,alpha*.29f);shapes.circle(p.x(),p.y(),6,12);
                shapes.setColor(color.r,color.g,color.b,.28f+.47f*v.remaining());shapes.circle(p.x(),p.y(),3.0f,10);
            }

            if (v.label()!=null) {
                TrailLayout.Point p=v.label();
                float x=p.x()-TrailLayout.LABEL_WIDTH/2,y=p.y()-TrailLayout.LABEL_HEIGHT/2;
                shapes.setColor(board.r,board.g,board.b,.95f);
                shapes.rect(x,y,TrailLayout.LABEL_WIDTH,TrailLayout.LABEL_HEIGHT);
                shapes.setColor(color.r,color.g,color.b,.38f);
                shapes.rect(x,y,TrailLayout.LABEL_WIDTH,2);
                shapes.setColor(color);
                shapes.rect(x,y,TrailLayout.LABEL_WIDTH*v.remaining(),2);
            }
        }
    }
}
