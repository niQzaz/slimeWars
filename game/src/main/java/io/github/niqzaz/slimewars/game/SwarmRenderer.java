package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.model.Army;
import io.github.niqzaz.slimewars.model.Position;
import io.github.niqzaz.slimewars.model.MarchRoute;

/** Draws an original, animated slime formation directly from the simulation wave clock. */
final class SwarmRenderer {
    private final GelArt art;
    SwarmRenderer(GelArt art){this.art=art;}

    void draw(SpriteBatch batch, BattleSession session, boolean reducedMotion, GraphicsQuality quality) {
        double offset = session.getRenderOffsetSeconds();
        double time = session.getTick() * .05 + offset;
        long candidates = 0;
        for (Army army : session.getWorld().getArmies()) {
            for (int wave = army.getResolvedWaves(); wave < army.getWaveCount(); wave++) {
                if (army.getElapsedSeconds() + offset < army.getLaunchDelay(wave)) break;
                candidates += SwarmLayout.samples(army.getWaveSize(wave));
            }
        }
        int stride = SwarmLayout.stride(candidates,quality.swarmSprites);
        long sampleIndex = 0;
        int rendered = 0;
        batch.setColor(1, 1, 1, 1);
        for (Army army : session.getWorld().getArmies()) {
            if (rendered >= quality.swarmSprites) break;
            MarchRoute path = army.route();
            double length = path.length();
            if (length <= 0) continue;
            for (int wave = army.getResolvedWaves(); wave < army.getWaveCount(); wave++) {
                if (army.getElapsedSeconds() + offset < army.getLaunchDelay(wave)) break;
                double travel = army.getWaveProgress(wave, offset) * length;

                int count = SwarmLayout.samples(army.getWaveSize(wave));
                for (int slot = 0; slot < count; slot++) {
                    if (sampleIndex++ % stride != 0 || rendered >= quality.swarmSprites) continue;
                    float fore = SwarmLayout.longitudinal(slot, count);
                    double localTravel = travel + fore;
                    // Bases conceal the troop's origin and arrival without covering garrison text.
                    if (localTravel < 39 || localTravel > length - 37) continue;
                    double phase = time * 13.0 + wave * 1.27 + slot * 1.9 + (army.getId() % 11);
                    float bob = reducedMotion?0:(float)Math.abs(Math.sin(phase));
                    float variation=.88f+((army.getId()+slot*7+wave*3)%9)*.026f;
                    TextureRegion region=art.slime(army.getOwner(),(int)(army.getId()+wave*3+slot));
                    float side = SwarmLayout.lateral(slot, count) + (reducedMotion?0:(float)Math.sin(phase*.55)*1.7f);
                    int leg = path.legAt(localTravel);
                    Position a = path.point(leg), b = path.point(leg+1);
                    double span = path.offset(leg+1)-path.offset(leg);
                    float ux = (float)((b.x()-a.x())/span), uy = (float)((b.y()-a.y())/span);
                    float along = (float)(localTravel-path.offset(leg));
                    // Tuck the formation in at bends, avoiding a sideways jump at the gate.
                    if (path.legs() > 1) side *= Math.min(1, Math.min(along,span-along)/45);
                    float x = (float)a.x() + ux*along - uy*side;
                    float y = (float)a.y() + uy*along + ux*side + bob*(army.isTrailBoosted()?5.3f:3.8f);
                    float fade=reducedMotion?1:VisualMotion.clamp((float)Math.min((localTravel-39)/18,(length-37-localTravel)/24));
                    float width = (29f - bob*5.5f)*variation*(.8f+.2f*fade);
                    float height = (26f + bob*6.4f)*variation*(.8f+.2f*fade);
                    if(army.isTrailBoosted()&&!reducedMotion&&quality!=GraphicsQuality.LOW&&(rendered&3)==0){
                        batch.setColor(1,1,1,.25f*fade);
                        batch.draw(region,x-ux*12-width*.38f,y-uy*12-height*.38f,width*.76f,height*.76f);
                        batch.setColor(1,1,1,1);
                    }
                    batch.setColor(1,1,1,fade);
                    batch.draw(region, x-width/2, y-height/2, width, height);
                    rendered++;
                }
            }
        }
        batch.setColor(1,1,1,1);
    }

}
