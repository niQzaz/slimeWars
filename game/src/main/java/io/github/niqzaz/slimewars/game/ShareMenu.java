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

    boolean intercepts(float x, float y, float worldWidth) {
        return open || HudLayout.shareToggle(worldWidth).contains(x, y);
    }

    /** Only taps inside the actual bubble choose a value; outside taps dismiss, never send. */
    DispatchShare tap(float x, float y, float worldWidth) {
        if (HudLayout.shareToggle(worldWidth).contains(x, y)) {
            open = !open;
            return null;
        }
        if (!open) return null;
        // Don't choose an option while the circles still overlap during the opening animation.
        if (easedProgress() >= .95f) {
            for (DispatchShare share : OPTIONS) {
                if (HudLayout.shareOption(worldWidth, share.ordinal(), easedProgress()).contains(x, y)) {
                    close();
                    return share;
                }
            }
        }
        close();
        return null;
    }
}
