package io.github.niqzaz.slimewars.android;

import android.os.Bundle;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import io.github.niqzaz.slimewars.game.SlimeWarsGame;

/** Single offline Android activity; gameplay remains in the portable game module. */
public final class AndroidLauncher extends AndroidApplication {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AndroidApplicationConfiguration configuration = new AndroidApplicationConfiguration();
        configuration.useImmersiveMode = true;
        configuration.disableAudio = false;
        configuration.maxSimultaneousSounds = 12;
        configuration.numSamples = 0;
        initialize(new SlimeWarsGame(getPackageName().endsWith(".lab")), configuration);
    }
}
