package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.model.Army;
import io.github.niqzaz.slimewars.model.Position;

/** Draws an original, animated slime formation directly from the simulation wave clock. */
final class SwarmRenderer {
    private final GelArt art;
    SwarmRenderer(GelArt art){this.art=art;}

    void draw(SpriteBatch batch, BattleSession session, boolean reducedMotion) {
        double offset = session.getRenderOffsetSeconds();
        double time = session.getTick() * .05 + offset;
        long candidates = 0;
        for (Army army : session.getWorld().getArmies()) {
            for (int wave = army.getResolvedWaves(); wave < army.getWaveCount(); wave++) {
                if (army.getElapsedSeconds() + offset < army.getLaunchDelay(wave)) break;
                candidates += SwarmLayout.samples(army.getWaveSize(wave));
            }
        }
        int stride = SwarmLayout.stride(candidates);
        long sampleIndex = 0;
        int rendered = 0;
        batch.setColor(1, 1, 1, 1);
        for (Army army : session.getWorld().getArmies()) {
            if (rendered >= SwarmLayout.FRAME_SPRITE_BUDGET) break;
            Position start = army.getStartPosition(), target = army.getTargetPosition();
            double dx = target.x() - start.x(), dy = target.y() - start.y();
            double length = Math.hypot(dx, dy);
            if (length <= 0) continue;
            float ux = (float)(dx / length), uy = (float)(dy / length);
            TextureRegion region = art.slime(army.getOwner());
            for (int wave = army.getResolvedWaves(); wave < army.getWaveCount(); wave++) {
                if (army.getElapsedSeconds() + offset < army.getLaunchDelay(wave)) break;
                double travel = army.getWaveProgress(wave, offset) * length;
                float cx = (float)(start.x() + ux * travel);
                float cy = (float)(start.y() + uy * travel);
                int count = SwarmLayout.samples(army.getWaveSize(wave));
                for (int slot = 0; slot < count; slot++) {
                    if (sampleIndex++ % stride != 0 || rendered >= SwarmLayout.FRAME_SPRITE_BUDGET) continue;
                    float fore = SwarmLayout.longitudinal(slot, count);
                    double localTravel = travel + fore;
                    // Bases conceal the troop's origin and arrival without covering garrison text.
                    if (localTravel < 39 || localTravel > length - 37) continue;
                    double phase = time * 13.0 + wave * 1.27 + slot * 1.9 + (army.getId() % 11);
                    float bob = reducedMotion?0:(float)Math.abs(Math.sin(phase));
                    float side = SwarmLayout.lateral(slot, count) + (reducedMotion?0:(float)Math.sin(phase*.55)*1.7f);
                    float x = cx + ux*fore - uy*side;
                    float y = cy + uy*fore + ux*side + bob*2.7f;
                    float width = 24f - bob*2.6f;
                    float height = 25f + bob*3.4f;
                    batch.draw(region, x-width/2, y-height/2, width, height);
                    rendered++;
                }
            }
        }
    }

}
