package io.github.niqzaz.slimewars.simulation;

import io.github.niqzaz.slimewars.model.GameWorld;

import java.util.Objects;
import java.util.function.BooleanSupplier;

/** Single-threaded fixed-step simulation. No frame or graphics API is required. */
public final class GameSimulation {
    public static final double FIXED_STEP_SECONDS = 0.05;
    private static final double TIME_EPSILON = 1e-12;

    private final GameWorld world;
    private final ProductionSystem production = new ProductionSystem();
    private final MovementSystem movement = new MovementSystem();
    private final CombatSystem combat = new CombatSystem();
    private double accumulator;

    public GameSimulation(GameWorld world) {
        this.world = Objects.requireNonNull(world, "world");
    }

    public GameWorld getWorld() { return world; }
    public long getTick() { return world.getTick(); }

    /** Read-only interpolation remainder; never changes authoritative wave arrivals. */
    public double getRenderOffsetSeconds() { return Math.max(0, Math.min(FIXED_STEP_SECONDS, accumulator)); }

    /** Accept elapsed real time, but only run complete fixed simulation ticks. */
    public void update(double elapsedSeconds) {
        updateWhile(elapsedSeconds, () -> true);
    }

    /**
     * Advance complete ticks while the caller's condition remains true.
     * If stopped (for example after a match ends), discard the remaining frame time.
     */
    public void updateWhile(double elapsedSeconds, BooleanSupplier keepRunning) {
        updateWhile(elapsedSeconds, keepRunning, () -> {});
    }

    /** A deterministic command hook runs once, before each complete simulation tick. */
    public void updateWhile(double elapsedSeconds, BooleanSupplier keepRunning, Runnable beforeTick) {
        updateWhile(elapsedSeconds, keepRunning, beforeTick, () -> {});
    }

    public void updateWhile(double elapsedSeconds, BooleanSupplier keepRunning, Runnable beforeTick, Runnable afterTick) {
        Objects.requireNonNull(afterTick, "afterTick");
        Objects.requireNonNull(keepRunning, "keepRunning");
        Objects.requireNonNull(beforeTick, "beforeTick");
        if (!Double.isFinite(elapsedSeconds) || elapsedSeconds < 0) {
            throw new IllegalArgumentException("Elapsed time must be finite and non-negative");
        }
        double total = accumulator + elapsedSeconds;
        double completeSteps = Math.floor((total + TIME_EPSILON) / FIXED_STEP_SECONDS);
        if (completeSteps >= Long.MAX_VALUE - getTick()) {
            throw new IllegalArgumentException("Elapsed time exceeds the supported tick range");
        }
        long steps = (long) Math.max(0, completeSteps);
        // Keep even a tiny negative remainder when the boundary tolerance rounds up;
        // it will be repaid by the next frame instead of accumulating timing drift.
        accumulator = total - steps * FIXED_STEP_SECONDS;
        for (long i = 0; i < steps; i++) {
            if (!keepRunning.getAsBoolean()) {
                accumulator = 0.0;
                break;
            }
            beforeTick.run();
            step();
            afterTick.run();
        }
    }

    /** One exact simulation tick: production, movement, then combat. */
    public void step() {
        if (getTick() == Long.MAX_VALUE) throw new IllegalStateException("Tick range exhausted");
        production.update(world, FIXED_STEP_SECONDS);
        movement.update(world, FIXED_STEP_SECONDS);
        combat.update(world);
        world.finishTick();
    }
}
