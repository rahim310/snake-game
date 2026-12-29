package snake.game;

import java.awt.Rectangle;
import snake.storage.Settings;

/** Counts down in real milliseconds, so the speed setting does not affect the pace. */
final class ArenaShrinker {
    private static final int WARNING_MS = 1500;
    private static final int MIN_SIZE = 1;

    private final Rectangle arena;
    private int intervalMs;   // 0 = never shrinks
    private int remainingMs;
    private boolean earlyWavePending;

    ArenaShrinker(Rectangle arena) {
        this.arena = arena;
    }

    void reset(int intervalMs) {
        this.intervalMs = intervalMs;
        remainingMs = Settings.getFirstShrinkMs();
        earlyWavePending = true;
    }

    boolean earlyWaveDue() {
        if (!earlyWavePending || !canShrink() || remainingMs > intervalMs) return false;
        earlyWavePending = false;
        return true;
    }

    boolean canShrink() {
        return intervalMs > 0 && arena.width > MIN_SIZE && arena.height > MIN_SIZE;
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

    int ticksUntilShrink(int tickMs) {
        if (!canShrink()) return Integer.MAX_VALUE;
        if (remainingMs <= 0) return 1;
        int step = Math.max(1, tickMs);
        return (remainingMs + step - 1) / step;
    }
}
