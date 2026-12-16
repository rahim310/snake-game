package snake.core;

import java.awt.Point;

/** Cell math. With wrap, opposite edges of the grid are connected. */
public final class Grid {
    private Grid() {}

    public static final int CELLS = Layout.COLS * Layout.ROWS;

    public static int index(Point p) { return p.y * Layout.COLS + p.x; }

    public static boolean inBounds(Point p) {
        return p.x >= 0 && p.x < Layout.COLS && p.y >= 0 && p.y < Layout.ROWS;
    }

    public static Point wrap(Point p, boolean wrap) {
        if (!wrap) return p;
        return new Point(Math.floorMod(p.x, Layout.COLS), Math.floorMod(p.y, Layout.ROWS));
    }

    public static Point step(Point p, Direction d, boolean wrap) {
        return wrap(new Point(p.x + d.dx, p.y + d.dy), wrap);
    }

    public static int dx(Point a, Point b, boolean wrap) {
        return axisDistance(a.x, b.x, Layout.COLS, wrap);
    }

    public static int dy(Point a, Point b, boolean wrap) {
        return axisDistance(a.y, b.y, Layout.ROWS, wrap);
    }

    public static int manhattan(Point a, Point b, boolean wrap) {
        return dx(a, b, wrap) + dy(a, b, wrap);
    }

    public static int chebyshev(Point a, Point b, boolean wrap) {
        return Math.max(dx(a, b, wrap), dy(a, b, wrap));
    }

    public static boolean isAdjacent(Point a, Point b, boolean wrap) {
        return manhattan(a, b, wrap) == 1;
    }

    /** Direction from a cell to a touching one, RIGHT if they do not touch. */
    public static Direction directionBetween(Point from, Point to, boolean wrap) {
        int dx = shortest(to.x - from.x, Layout.COLS, wrap);
        int dy = shortest(to.y - from.y, Layout.ROWS, wrap);
        for (Direction d : Direction.values()) {
            if (d.dx == dx && d.dy == dy) return d;
        }
        return Direction.RIGHT;
    }

    private static int axisDistance(int a, int b, int size, boolean wrap) {
        int d = Math.abs(a - b);
        return wrap ? Math.min(d, size - d) : d;
    }

    private static int shortest(int d, int size, boolean wrap) {
        if (!wrap) return d;
        if (d > size / 2) return d - size;
        if (d < -size / 2) return d + size;
        return d;
    }
}
