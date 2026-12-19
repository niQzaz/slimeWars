package io.github.niqzaz.slimewars.evolution;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.BattleSession;

/** Shared battle entry for the short evolution and extended route modes. */
public interface RunBattle {
    Difficulty difficulty();
    BattleSession newSession();
}
