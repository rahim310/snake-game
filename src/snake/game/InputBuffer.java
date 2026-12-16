package snake.game;

import java.util.ArrayDeque;
import java.util.Deque;
import snake.core.Direction;

/** Buffers turns so two quick key presses both count. */
final class InputBuffer {
    private static final int CAPACITY = 2;

    private final Deque<Direction> queue = new ArrayDeque<>();

    void add(Direction d, Direction current) {
        if (d == null || queue.size() >= CAPACITY) return;

        Direction reference = queue.isEmpty() ? current : queue.peekLast();
        if (d == reference || d.isOpposite(reference)) return;

        queue.addLast(d);
    }

    /** Null if nothing is queued. */
    Direction poll() {
        return queue.pollFirst();
    }

    void clear() {
        queue.clear();
    }
}
