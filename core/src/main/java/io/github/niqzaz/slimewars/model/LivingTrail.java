package io.github.niqzaz.slimewars.model;

/**
 * An earned, directed gel connection. Its lifetime is measured in completed
 * simulation ticks. Ownership revisions prevent captured-and-recaptured
 * endpoints from reviving an obsolete connection.
 */
public record LivingTrail(int sourceBaseId, int targetBaseId, Faction owner,
                          long createdTick, long expiresTick,
                          long sourceRevision, long targetRevision) {
    public static final double SPEED_MULTIPLIER = 1.25;
    public static final long LIFETIME_TICKS = 240; // 12 seconds at 20 Hz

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
