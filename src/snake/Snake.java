package snake;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.Deque;

public class Snake {
    private final Deque<Point> body = new ArrayDeque<>();
    private Direction direction = Direction.RIGHT;
    private boolean growPending = false;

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

    public Point nextHead() {
        Point h = body.peekFirst();
        return new Point(h.x + direction.dx, h.y + direction.dy);
    }

    public void grow() { growPending = true; }

    public void move() {
        moveTo(nextHead());
    }

    /** Puts the head on the given cell (not necessarily next to the old head: portals) and drops the tail. */
    public void moveTo(Point newHead) {
        body.addFirst(newHead);
        if (growPending) {
            growPending = false;
        } else {
            body.removeLast();
        }
    }

    public boolean occupies(Point p) {
        return body.contains(p);
    }

    public boolean hitsBody(Point p, boolean growing) {
        Point tail = body.peekLast();
        for (Point c : body) {
            if (c.equals(p) && (growing || c != tail)) {
                return true;
            }
        }
        return false;
    }
}
