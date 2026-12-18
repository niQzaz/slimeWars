package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Game;

/** Platform-neutral libGDX entry point. Desktop setup stays in lwjgl3. */
public final class SlimeWarsGame extends Game {
    @Override
    public void create() {
        setScreen(new GameScreen());
    }

    @Override
    public void dispose() {
        if (getScreen() != null) {
            getScreen().dispose();
        }
    }
}
