package io.github.niqzaz.slimewars.game;

/** Visual LOD only. Never changes the authoritative count of troops in a wave. */
final class SwarmLayout {
    static final int MAX_SPRITES_PER_WAVE = 8;
    static final int FRAME_SPRITE_BUDGET = 900;

    private SwarmLayout() {}

    static int samples(int waveSize) { return Math.min(waveSize, MAX_SPRITES_PER_WAVE); }

    static int stride(long candidates) {return stride(candidates,FRAME_SPRITE_BUDGET);}
    static int stride(long candidates,int budget) {
        return (int)Math.max(1, Math.min(Integer.MAX_VALUE,
            (candidates + budget - 1) / budget));
    }

    /** At most five slimes per front rank; the rest form a following rank. */
    static float lateral(int slot, int samples) {
        int row = slot / 5;
        int inRow = Math.min(5, samples - row*5);
        return (slot % 5 - (inRow - 1) / 2f) * 13.5f;
    }

    static float longitudinal(int slot, int samples) {
        return slot / 5 * -10f + (slot % 2 == 0 ? 1.5f : -1.5f);
    }
}
