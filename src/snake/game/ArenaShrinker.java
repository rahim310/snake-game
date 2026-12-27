package snake.game;

import java.awt.Rectangle;
import snake.storage.Settings;

/** Counts down in real milliseconds, so the speed setting does not affect the pace. */
final class ArenaShrinker {
    private static final int WARNING_MS = 2000;
    private static final int MIN_SIZE = 2;

    private final Rectangle arena;
    private int intervalMs;   // 0 = never shrinks
    private int remainingMs;

    ArenaShrinker(Rectangle arena) {
        this.arena = arena;
    }

    void reset(int intervalMs) {
        this.intervalMs = intervalMs;
        remainingMs = Settings.getFirstShrinkMs();
    }

    boolean canShrink() {
        return intervalMs > 0 && arena.width > MIN_SIZE && arena.height > MIN_SIZE;
    }

    int secondsLeft() {
        return (int) Math.ceil(remainingMs / 1000.0);
    }

    boolean isWarning() {
        return canShrink() && remainingMs <= WARNING_MS;
    }

    /** Returns true if the arena shrank. */
    boolean tick(int elapsedMs) {
        if (!canShrink()) return false;

        remainingMs -= elapsedMs;
        if (remainingMs > 0) return false;

        remainingMs += intervalMs;
        arena.grow(-1, -1);
        return true;
    }
}
