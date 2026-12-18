package io.github.niqzaz.slimewars.model;

/**
 * An earned, directed gel connection. Its lifetime is measured in completed
 * simulation ticks. Ownership revisions prevent captured-and-recaptured
 * endpoints from reviving an obsolete connection.
 */
public record LivingTrail(int sourceBaseId, int targetBaseId, Faction owner,
                          long createdTick, long expiresTick,
                          long sourceRevision, long targetRevision, int level) {
    public static final int MAX_LEVEL = 3;
    // Keep ordinary small reinforcements legal; one slime cannot earn a route.
    public static final int MIN_CREATE_UNITS = 2;
    public static final int MIN_PROGRESS_UNITS = 6;

    public LivingTrail {
        if (level < 1 || level > MAX_LEVEL) throw new IllegalArgumentException("Invalid trail level");
    }

    public int speedBonusPercent() {
        return switch (level) { case 1 -> 25; case 2 -> 40; default -> 55; };
    }

    public double speedMultiplier() { return 1.0 + speedBonusPercent() / 100.0; }
    public long lifetimeTicks() { return expiresTick-createdTick; }

    static long lifetimeTicks(int level) { return 240L + 80L * (level - 1); }

    public long remainingTicks(long tick) {
        return tick < createdTick ? 0 : Math.max(0, expiresTick - tick);
    }

    boolean activeAt(long tick, Base source, Base target) {
        return remainingTicks(tick) > 0
            && source != null && target != null
            && source.getOwner() == owner && target.getOwner() == owner
            && source.getOwnershipRevision() == sourceRevision
            && target.getOwnershipRevision() == targetRevision;
    }
}
