package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.match.DispatchShare;

/** Presentation-only expandable percentage picker, using shared rendered/hit geometry. */
final class ShareMenu {
    private static final float OPEN_SECONDS = .22f;
    private static final float CLOSE_SECONDS = .17f;
    private static final DispatchShare[] OPTIONS = DispatchShare.values();
    private boolean open;
    private float progress;

    boolean isOpen() { return open; }
    boolean isVisible() { return progress > 0; }
    float easedProgress() {
        float remaining = 1 - progress;
        return 1 - remaining * remaining * remaining;
    }

    void update(float seconds) {
        float delta = Math.max(0, seconds);
        progress = open ? Math.min(1, progress + delta / OPEN_SECONDS)
            : Math.max(0, progress - delta / CLOSE_SECONDS);
    }

    void close() { open = false; }

    void reset() {
        open = false;
        progress = 0;
    }

    /** The expanded picker is non-modal. Only its footer controls claim touches;
     * board taps and drags are always available. During motion, visible bubbles
     * still intercept touches but cannot choose a share until they separate. */
    boolean intercepts(float x, float y, float worldWidth) {
        if (HudLayout.shareToggle(worldWidth).contains(x, y)) return true;
        if (!isVisible()) return false;
        for (DispatchShare share : OPTIONS) {
            if (HudLayout.shareOption(worldWidth, share.ordinal(), easedProgress()).contains(x, y)) return true;
        }
        return false;
    }

    boolean optionsReady() { return open && easedProgress() >= .98f; }

    /** The main control is Open when collapsed and Back when expanded.
     * Choosing a percentage never closes the picker. */
    DispatchShare tap(float x, float y, float worldWidth) {
        if (HudLayout.shareToggle(worldWidth).contains(x, y)) {
            open = !open;
            return null;
        }
        if (!optionsReady()) return null;
        for (DispatchShare share : OPTIONS) {
            if (HudLayout.shareOption(worldWidth, share.ordinal(), easedProgress()).contains(x, y)) {
                return share;
            }
        }
        return null;
    }
}
