package io.github.niqzaz.slimewars.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import io.github.niqzaz.slimewars.game.SlimeWarsGame;

/** Desktop backend configuration; game screens live in the portable game module. */
public final class Lwjgl3Launcher {
    private Lwjgl3Launcher() {}

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle("SlimeWars");
        configuration.setWindowedMode(1100, 700);
        configuration.setWindowSizeLimits(660, 420, -1, -1);
        configuration.useVsync(true);
        configuration.setForegroundFPS(60);
        new Lwjgl3Application(new SlimeWarsGame(), configuration);
    }
}
