package io.github.niqzaz.slimewars.mastery;

/** Stable persistence bits, never spendable XP. */
public enum Achievement {
    FIRST_WIN(1), TRAIL(2), RELAY(4), DUAL(8), EVOLUTION(16), ROUTE(32);
    public final int bit;
    Achievement(int bit){this.bit=bit;}
}
