package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.match.DispatchShare;

/** Shared drawing/input bounds, expressed in world units. */
final class HudLayout {
    static final Area RESTART = new Area(938, 628, 138, 47);
    static final Area PLAY_AGAIN = new Area(454, 284, 192, 46);

    private HudLayout() {}

    static Area shareButton(DispatchShare share) {
        return new Area(790 + share.ordinal() * 95, 31, 87, 42);
    }

    record Area(float x, float y, float width, float height) {
        boolean contains(float px, float py) {
            return px >= x && px <= x + width && py >= y && py <= y + height;
        }

        float centerX() { return x + width / 2; }
        float centerY() { return y + height / 2; }
    }
}
