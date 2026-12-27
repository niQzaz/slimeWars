package io.github.niqzaz.slimewars.game;

/** Mobile-first drawing and touch bounds in the same design coordinate space. */
final class HudLayout {
    static final float BOARD_BOTTOM = 115;
    static final float BOARD_TOP = 590;
    static final Area RESUME = new Area(322, 267, 213, 92);
    static final Area RESTART = new Area(565, 267, 213, 92);
    static final Area MODE_RESTART = new Area(322, 184, 456, 68);
    static final Area MODE_HALF = new Area(322, 184, 273, 68);
    static final Area REMATCH = new Area(322,60,456,68);
    static final Area TUTORIAL_HINTS = new Area(322,60,456,68);
    static final Area MENU_HALF = new Area(609, 184, 169, 68);

    private HudLayout() {}

    static float left(float worldWidth) { return (1100 - worldWidth) / 2f; }
    static float right(float worldWidth) { return 1100 - left(worldWidth); }

    static Area pause(float worldWidth) {
        return new Area(right(worldWidth) - 146, 606, 125, 78);
    }

    static Circle shareToggle(float worldWidth) {
        return new Circle(right(worldWidth) - 70, 57, 44);
    }

    /** The four bubbles unfurl leftward inside the footer; no base is covered. */
    static Circle shareOption(float worldWidth, int index, float eased) {
        Circle main = shareToggle(worldWidth);
        float distance = 105 * (4 - index);
        return new Circle(main.x - distance * eased, main.y,
            38 * (0.65f + 0.35f * eased));
    }

    record Circle(float x, float y, float radius) {
        boolean contains(float px, float py) {
            return Math.hypot(px - x, py - y) <= Math.max(radius, 50);
        }
    }

    record Area(float x, float y, float width, float height) {
        boolean contains(float px, float py) {
            return px >= x && px <= x + width && py >= y && py <= y + height;
        }

        Area expanded(float horizontal, float vertical) {
            return new Area(x-horizontal, y-vertical, width+horizontal*2, height+vertical*2);
        }

        float centerX() { return x + width / 2; }
        float centerY() { return y + height / 2; }
    }
}
