package io.github.niqzaz.slimewars.model;

/** Price of entering each level, paid from the base's own garrison. */
public enum BaseLevel {
    ONE(0, 1.0), TWO(15, 1.5), THREE(25, 2.0), FOUR(40, 2.5);

    private final int upgradeCost;
    private final double productionMultiplier;

    BaseLevel(int upgradeCost, double productionMultiplier) {
        this.upgradeCost = upgradeCost;
        this.productionMultiplier = productionMultiplier;
    }

    public int getNumber() { return ordinal() + 1; }
    public int getUpgradeCost() { return upgradeCost; }
    public double getProductionMultiplier() { return productionMultiplier; }
    public BaseLevel next() {
        return switch (this) {
            case ONE -> TWO;
            case TWO -> THREE;
            case THREE -> FOUR;
            case FOUR -> null;
        };
    }
}
