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
    private GameWorld lastWorld;
    private final List<Fade> fades = new ArrayList<>();
    private static final double FADE_SECONDS = .42;
    private record Fade(Visual visual, double start, boolean severed) {}

    record Visual(LivingTrail trail, TrailLayout.Segment segment, TrailLayout.Point label,
                  int secondsLeft, float remaining, boolean highlighted) {}

    void prepare(GameWorld world, Base selected, Base target, double clock, boolean reducedMotion) {
        if (world != lastWorld) {
            visuals.clear();
            fades.clear();
            lastWorld = world;
        }
        if (reducedMotion) fades.clear();
        else {
            fades.removeIf(f -> clock - f.start() >= FADE_SECONDS);
            // Presentation-only snapshot of disappearing routes, bounded for large maps.
            for (Visual v : visuals) {
                LivingTrail old = v.trail();
                if (world.getTrail(old.sourceBaseId(), old.targetBaseId()) == null && fades.size() < 24) {
                    fades.add(new Fade(v, clock, old.remainingTicks(world.getTick()) > 0));
                }
            }
        }
        visuals.clear();
        labels.clear();
        playerTrail = false;
        for (LivingTrail trail : world.getTrails()) {
            if (trail.owner() == Faction.PLAYER) playerTrail = true;
            Base from = world.getBase(trail.sourceBaseId()), to = world.getBase(trail.targetBaseId());
            var route = world.route(from,to);
            boolean placed = false;
            for (int leg = 0; leg < route.legs(); leg++) {
                TrailLayout.Segment segment = route.legs() == 1
                    ? TrailLayout.segment(from.getPosition(),to.getPosition())
                    : TrailLayout.segment(route.point(leg), route.point(leg+1),
                        leg == 0 ? Math.min(48, (float)(route.offset(leg+1)-route.offset(leg))*.65f) : 0,
                        leg+1 == route.legs() ? Math.min(48, (float)(route.offset(leg+1)-route.offset(leg))*.65f) : 0, 0);
                if (segment == null) continue;
                boolean highlight = selected != null && selected.getId() == from.getId()
                    && (target == null || target.getId() == to.getId());
                TrailLayout.Point label = null;
                // Put labels beside the path, not over base garrisons. In crowded routes
                // the directional strand remains visible even when the label must be omitted.
                outer: for (float fraction : LABEL_FRACTIONS) {
                    if (placed || segment.length() < 58) break;
                    for (float normal : LABEL_SIDES) {
                        TrailLayout.Point p = segment.at(fraction, normal);
                        if (TrailLayout.labelClear(p, world.getBases(), labels) && clearOfRidges(p,world)) {
                            placed = true;
                            label = p;
                            labels.add(p);
                            break outer;
                        }
                    }
                }
                long ticks = trail.remainingTicks(world.getTick());
                int secondsLeft = (int)Math.ceil(ticks * GameSimulation.FIXED_STEP_SECONDS);
                float strength = (float)ticks / trail.lifetimeTicks();
                visuals.add(new Visual(trail,segment,label,secondsLeft,strength,highlight));
            }
        }
    }
    private boolean clearOfRidges(TrailLayout.Point p, GameWorld world) {
        for (var ridge : world.ridges()) if (Math.abs(ridge.x()-p.x()) < 70) return false;
        return true;
    }

    List<Visual> visuals() { return visuals; }
    boolean hasPlayerTrail() { return playerTrail; }

    void draw(ShapeRenderer shapes, UiSurface surface, Color player, Color enemy, Color board, double clock,
              boolean reducedMotion, GraphicsQuality quality) {
        for (Fade fade : fades) {
            Visual v = fade.visual();
            TrailLayout.Segment s = v.segment();
            Color color = v.trail().owner() == Faction.PLAYER ? player : enemy;
            float left = Math.max(0, 1f - (float)((clock - fade.start()) / FADE_SECONDS));
            shapes.setColor(color.r,color.g,color.b,left*.55f);
            // A capture breaks the line at its center; expiry simply dissolves.
            if (fade.severed()) {
                TrailLayout.Point a=s.at(.5f*left,0), b=s.at(1-.5f*left,0), end=s.at(1,0);
                shapes.rectLine(s.x(),s.y(),a.x(),a.y(),4*left);
                shapes.rectLine(b.x(),b.y(),end.x(),end.y(),4*left);
            } else {
                TrailLayout.Point end=s.at(1,0);
                shapes.rectLine(s.x(),s.y(),end.x(),end.y(),4*left);
            }
        }
        for (Visual v : visuals) {
            TrailLayout.Segment s = v.segment();
            Color color = v.trail().owner() == Faction.PLAYER ? player : enemy;
            TrailLayout.Point end = s.at(1,0);
            int level = v.trail().level();
            double age = Math.max(0, clock - v.trail().createdTick() * GameSimulation.FIXED_STEP_SECONDS);
            float upgrade = reducedMotion || level == 1 ? 0 : (float)Math.max(0,1-age/.5);
            float pulse = reducedMotion ? 0 : (float)(.5+.5*Math.sin(clock*(2+level)));
            float alpha = Math.min(.95f,.20f+.42f*v.remaining()+.08f*(level-1)+.10f*pulse);
            float glow = (v.highlighted() ? 18 : 13) + 3*(level-1)+5*upgrade;
            shapes.setColor(color.r,color.g,color.b,alpha*.29f);
            shapes.rectLine(s.x(),s.y(),end.x(),end.y(),glow);
            shapes.circle(s.x(),s.y(),glow/2,16);
            shapes.circle(end.x(),end.y(),glow/2,16);
            shapes.setColor(color.r,color.g,color.b,Math.min(1,alpha+(v.highlighted()?.25f:0)));
            shapes.rectLine(s.x(),s.y(),end.x(),end.y(),(v.highlighted()?5.5f:3.7f)+1.4f*(level-1)+2*upgrade);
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
            int beadCap = switch (quality) { case LOW -> 2; case MEDIUM -> 4; case HIGH -> 6; };
            int beads = Math.min(beadCap,Math.max(1,(int)(s.length()/46)));
            for (int i=0;!reducedMotion && i<beads;i++) {
                float fraction=(float)((clock*(.32+.10*level)+i/(double)beads)%1);
                TrailLayout.Point p = s.at(fraction,0);
                shapes.setColor(color.r,color.g,color.b,alpha*.29f);shapes.circle(p.x(),p.y(),6,12);
                shapes.setColor(color.r,color.g,color.b,.28f+.47f*v.remaining());shapes.circle(p.x(),p.y(),2.5f+.5f*level,10);
            }

            if (v.label()!=null) {
                TrailLayout.Point p=v.label();
                float x=p.x()-TrailLayout.LABEL_WIDTH/2,y=p.y()-TrailLayout.LABEL_HEIGHT/2;
                surface.fill(x,y,TrailLayout.LABEL_WIDTH,TrailLayout.LABEL_HEIGHT,7,board);
                surface.progress(x+5,y+2,TrailLayout.LABEL_WIDTH-10,3,v.remaining(),color);
                shapes.setColor(color);
                for (int i=0;i<level;i++) shapes.circle(p.x()+(i-(level-1)*.5f)*7,y+TrailLayout.LABEL_HEIGHT-3,2,8);
            }
        }
    }
}
