package io.github.niqzaz.slimewars.lwjgl3;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.niqzaz.slimewars.model.GameWorld;
import io.github.niqzaz.slimewars.simulation.GameSimulation;

/** Minimal desktop integration; match setup, rendering and input will be added separately. */
public final class Lwjgl3Launcher {
    private Lwjgl3Launcher() {}

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle("SlimeWars");
        configuration.setWindowedMode(960, 540);
        new Lwjgl3Application(new ApplicationAdapter() {
            private final GameSimulation simulation = new GameSimulation(new GameWorld());

            @Override
            public void render() {
                simulation.update(Gdx.graphics.getDeltaTime());
                ScreenUtils.clear(0.06f, 0.09f, 0.12f, 1f);
            }
        }, configuration);
    }
}
