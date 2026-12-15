package snake;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.Deque;

public class Snake {
    private final Deque<Point> body = new ArrayDeque<>();
    private Direction direction = Direction.RIGHT;
    private int growPending = 0;   // how many more cells the snake still has to grow (a golden apple gives 2)
    private Point previousTail;    // where the tail was before the last step (for smooth drawing)
    private long movedAt;          // System.nanoTime() of the last step, 0 = has not moved yet

    /** A snake facing right: the head is at (startCol, startRow) and the body trails to its left. */
    public Snake(int startCol, int startRow, int length) {
        this(startCol, startRow, length, Direction.RIGHT);
    }

    /** A snake whose head is at (headCol, headRow), facing the given direction, with the body trailing behind it. */
    public Snake(int headCol, int headRow, int length, Direction facing) {
        direction = facing;
        for (int i = 0; i < length; i++) {
            body.addLast(new Point(headCol - i * facing.dx, headRow - i * facing.dy));
        }
    }

    public Direction getDirection() { return direction; }

    public void setDirection(Direction d) { direction = d; }

    public Point getHead() { return body.peekFirst(); }

    public Iterable<Point> getBody() { return body; }

    public int length() { return body.size(); }

    /** Where the tail was before the last step, or null if the snake has not moved. */
    public Point getPreviousTail() { return previousTail; }

    /** How far the drawing of the last step has got: 0 = just started, 1 = finished. */
    public float stepProgress(int stepMs) {
        if (movedAt == 0) return 1f;
        return Math.min(1f, (System.nanoTime() - movedAt) / (stepMs * 1_000_000f));
    }

    public Point nextHead() {
        Point h = body.peekFirst();
        return new Point(h.x + direction.dx, h.y + direction.dy);
    }

    /** Grows the snake by one cell. Call it twice to grow by two. */
    public void grow() { growPending++; }

    public void move() {
        moveTo(nextHead());
    }

    /** Puts the head on the given cell (not necessarily next to the old head: portals) and drops the tail, unless it is growing. */
    public void moveTo(Point newHead) {
        previousTail = body.peekLast();
        body.addFirst(newHead);
        if (growPending > 0) {
            growPending--;
        } else {
            body.removeLast();
        }
        movedAt = System.nanoTime();
    }

    public boolean occupies(Point p) {
        return body.contains(p);
    }

    /** True if p is on the body. The tail does not count when it is about to move away (it stays if the snake is growing). */
    public boolean hitsBody(Point p, boolean growing) {
        Point tail = body.peekLast();
        boolean tailStays = growing || growPending > 0;
        for (Point c : body) {
            if (c.equals(p) && (tailStays || c != tail)) {
                return true;
            }
        }
        return false;
    }
}
