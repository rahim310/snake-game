package snake.game;

import snake.core.Direction;
import snake.core.Snake;

/** A dead snake that shakes, then fades out. */
public final class DyingSnake {
    public static final int SHAKE_MS = 500;
    public static final int VANISH_MS = 500;
    public static final int DURATION_MS = SHAKE_MS + VANISH_MS;

    public final Snake snake;
    public final int rivalSlot;            // -1 = the player
    public final Direction hitDirection;   // null = crushed by the arena
    private final long diedAt = System.nanoTime();

    DyingSnake(Snake snake, int rivalSlot, Direction hitDirection) {
        this.snake = snake;
        this.rivalSlot = rivalSlot;
        this.hitDirection = hitDirection;
    }

    public float elapsedMs() {
        return (System.nanoTime() - diedAt) / 1_000_000f;
    }

    public boolean isFinished() {
        return elapsedMs() >= DURATION_MS;
    }

    public float alpha() {
        float elapsed = elapsedMs();
        if (elapsed <= SHAKE_MS) return 1f;
        return Math.max(0f, 1f - (elapsed - SHAKE_MS) / VANISH_MS);
    }
}
