package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.model.Army;
import io.github.niqzaz.slimewars.model.Faction;
import io.github.niqzaz.slimewars.model.Position;

/** Draws an original, animated slime formation directly from the simulation wave clock. */
final class SwarmRenderer implements Disposable {
    private final Texture texture = new Texture(Gdx.files.classpath("units/swarm.png"));
    private final TextureRegion friendly = new TextureRegion(texture, 0, 0, 64, 64);
    private final TextureRegion hostile = new TextureRegion(texture, 64, 0, 64, 64);

    SwarmRenderer() {
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
    }

    void draw(SpriteBatch batch, BattleSession session) {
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
            TextureRegion region = army.getOwner() == Faction.PLAYER ? friendly : hostile;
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
                    if (localTravel < 30 || localTravel > length - 26) continue;
                    double phase = time * 13.0 + wave * 1.27 + slot * 1.9 + (army.getId() % 11);
                    float bob = (float)Math.abs(Math.sin(phase));
                    float side = SwarmLayout.lateral(slot, count) + (float)Math.sin(phase*.55)*1.5f;
                    float x = cx + ux*fore - uy*side;
                    float y = cy + uy*fore + ux*side + bob*2.7f;
                    float width = 20.5f - bob*2.0f;
                    float height = 22f + bob*2.8f;
                    batch.draw(region, x-width/2, y-height/2, width, height);
                    rendered++;
                }
            }
        }
    }

    @Override public void dispose() { texture.dispose(); }
}
