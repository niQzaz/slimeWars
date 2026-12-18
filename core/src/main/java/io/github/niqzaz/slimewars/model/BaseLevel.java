package io.github.niqzaz.slimewars.model;

/** Tunable automatic progression. Thresholds count current defenders, not lifetime production. */
public enum BaseLevel {
    ONE(0, 1.0), TWO(50, 1.5), THREE(100, 2.0), FOUR(180, 2.5);

    private final int threshold;
    private final double productionMultiplier;

    BaseLevel(int threshold, double productionMultiplier) {
        this.threshold = threshold;
        this.productionMultiplier = productionMultiplier;
    }

    public int getNumber() { return ordinal() + 1; }
    public int getThreshold() { return threshold; }
    public double getProductionMultiplier() { return productionMultiplier; }
    public BaseLevel next() {
        return switch (this) {
            case ONE -> TWO;
            case TWO -> THREE;
            case THREE -> FOUR;
            case FOUR -> null;
        };
    }

    /** Multiple ranks may be earned by one large reinforcement or capture. */
    public static BaseLevel forGarrison(int garrison) {
        if (garrison >= FOUR.threshold) return FOUR;
        if (garrison >= THREE.threshold) return THREE;
        if (garrison >= TWO.threshold) return TWO;
        return ONE;
    }
}
