package io.github.niqzaz.slimewars.match;

/** The three prototype dispatch choices. Fractions round down but never discard the last unit. */
public enum DispatchShare {
    QUARTER(25), HALF(50), ALL(100);

    private final int percent;

    DispatchShare(int percent) {
        this.percent = percent;
    }

    public int getPercent() {
        return percent;
    }

    public int unitsFrom(int garrison) {
        if (garrison < 0) {
            throw new IllegalArgumentException("Invalid garrison");
        }
        return garrison == 0 ? 0 : (int) Math.max(1, (long) garrison * percent / 100);
    }
}
