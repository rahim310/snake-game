package snake.core;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class Snake {
    public static final int MIN_LENGTH = 2;   // a head and a tail

    private final Deque<Point> body = new ArrayDeque<>();
    private Direction direction;
    private int growPending;
    private Point previousTail;   // for smooth drawing
    private Point tailCameFrom;   // the last cell the tail left, kept while growing
    private long movedAt;         // nanoTime of the last step, 0 = never moved
    private Point olderTail;      // the cell the tail left before tailCameFrom

    public Snake(int headCol, int headRow, int length) {
        this(headCol, headRow, length, Direction.RIGHT);
    }

    /** The body trails behind the head, opposite to the facing direction. */
    public Snake(int headCol, int headRow, int length, Direction facing) {
        direction = facing;
        for (int i = 0; i < length; i++) {
            body.addLast(new Point(headCol - i * facing.dx, headRow - i * facing.dy));
        }
    }

    public Snake(List<Point> cellsHeadFirst, Direction facing) {
        direction = facing;
        for (Point p : cellsHeadFirst) body.addLast(new Point(p));
    }

    public Direction getDirection() { return direction; }

    public void setDirection(Direction d) { direction = d; }

    public Point getHead() { return body.peekFirst(); }

    public Iterable<Point> getBody() { return body; }

    public Point getOlderTail() { return olderTail; }

    public int getGrowPending() { return growPending; }

    /** A copy of the body, head first. */
    public List<Point> cells() { return new ArrayList<>(body); }

    public int length() { return body.size(); }

    public Point getPreviousTail() { return previousTail; }

    /** Null if the tail has not moved yet, or was just cut. */
    public Point getTailCameFrom() { return tailCameFrom; }

    /** 0 = the last step has just started, 1 = it is fully drawn. */
    public float stepProgress(int stepMs) {
        if (movedAt == 0) return 1f;
        return Math.min(1f, (System.nanoTime() - movedAt) / (stepMs * 1_000_000f));
    }

    public Point nextHead() {
        Point h = getHead();
        return new Point(h.x + direction.dx, h.y + direction.dy);
    }

    public void grow() { growPending++; }

    /** Loses one segment, or one pending growth. Call after moveTo. */
    public void shrink() {
        if (growPending > 0) {
            growPending--;
        } else if (body.size() > MIN_LENGTH) {
            previousTail = body.removeLast();
            olderTail = tailCameFrom;
            tailCameFrom = previousTail;
        }
    }

    /** Keeps the first keep segments and drops the rest. */
    public void truncate(int keep) {
        if (keep >= body.size()) return;
        while (body.size() > keep) body.removeLast();
        previousTail = null;   // the new tail must not glide in from a cut cell
        tailCameFrom = null;
        olderTail = null;
    }

    /** The new head need not touch the old one (portals, wrap). */
    public void moveTo(Point newHead) {
        previousTail = body.peekLast();
        body.addFirst(newHead);
        if (growPending > 0) {
            growPending--;
        } else {
            olderTail = tailCameFrom;
            tailCameFrom = body.removeLast();
        }
        movedAt = System.nanoTime();
    }

    public boolean occupies(Point p) {
        return body.contains(p);
    }

    /** The tail only counts if it is not about to move away. */
    public boolean hitsBody(Point p, boolean growing) {
        Point tail = body.peekLast();
        boolean tailStays = growing || growPending > 0;
        for (Point c : body) {
            if (c.equals(p) && (tailStays || c != tail)) return true;
        }
        return false;
    }
}
