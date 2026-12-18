package io.github.niqzaz.slimewars.game;

/** Mobile-first drawing and touch bounds in the same design coordinate space. */
final class HudLayout {
    static final float BOARD_BOTTOM = 115;
    static final float BOARD_TOP = 590;
    static final Area RESUME = new Area(322, 267, 213, 92);
    static final Area RESTART = new Area(565, 267, 213, 92);
    static final Area PLAY_AGAIN = new Area(427, 256, 246, 94);

    private HudLayout() {}

    static float left(float worldWidth) { return (1100 - worldWidth) / 2f; }
    static float right(float worldWidth) { return 1100 - left(worldWidth); }

    static Area pause(float worldWidth) {
        return new Area(right(worldWidth) - 140, 600, 125, 92);
    }

    static Area amountSlider(float worldWidth) {
        return new Area(right(worldWidth) - 400, 15, 365, 85);
    }

    static int sliderUnits(Area area, float x, int garrison) {
        if (garrison <= 0) return 0;
        double fraction = Math.max(0, Math.min(1, (x - area.x) / area.width));
        return 1 + (int) Math.round(fraction * (garrison - 1L));
    }

    static float sliderFraction(int units, int garrison) {
        return garrison <= 1 ? 0f : (float)((units - 1.0) / (garrison - 1.0));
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
