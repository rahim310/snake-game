package snake.ai;

import java.awt.Point;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import snake.core.Direction;
import snake.core.Grid;
import snake.core.Layout;
import snake.core.Snake;

final class Pathfinder {
    private Pathfinder() {}

    static final int UNREACHED = -1;

    private static final Direction[] DIRS = Direction.values();
    /** [wrap][cell * 4 + direction] = neighbour index, -1 = off the board. */
    private static final int[][] NEIGHBOURS = { neighbours(false), neighbours(true) };
    private static final int[] QUEUE = new int[Grid.CELLS];   // all AI runs on the Swing thread

    private static int[] neighbours(boolean wrap) {
        int[] table = new int[Grid.CELLS * DIRS.length];
        for (int cell = 0; cell < Grid.CELLS; cell++) {
            Point p = new Point(cell % Layout.COLS, cell / Layout.COLS);
            for (Direction d : DIRS) {
                Point n = Grid.step(p, d, wrap);
                table[cell * DIRS.length + d.ordinal()] = Grid.inBounds(n) ? Grid.index(n) : -1;
            }
        }
        return table;
    }

    /** BFS step count from start to every cell, on a board without portals. */
    static int[] distances(boolean[] wall, Point start, boolean wrap) {
        return distances(wall, start, wrap, Collections.<Point[]>emptyList());
    }

    /** BFS step count from start to every cell. Stepping into a portal lands on its other end. */
    static int[] distances(boolean[] wall, Point start, boolean wrap, List<Point[]> portals) {
        int[] dist = new int[Grid.CELLS];
        Arrays.fill(dist, UNREACHED);

        int[] jump = null;   // where stepping onto a cell really puts you
        if (!portals.isEmpty()) {
            jump = new int[Grid.CELLS];
            for (int i = 0; i < jump.length; i++) jump[i] = i;
            for (Point[] pair : portals) {
                int a = Grid.index(pair[0]);
                int b = Grid.index(pair[1]);
                jump[a] = b;
                jump[b] = a;
            }
        }

        int[] table = NEIGHBOURS[wrap ? 1 : 0];
        int s = Grid.index(start);
        dist[s] = 0;
        QUEUE[0] = s;
        int tail = 1;

        for (int head = 0; head < tail; head++) {
            int cur = QUEUE[head];
            for (int d = 0; d < DIRS.length; d++) {
                int n = table[cur * DIRS.length + d];
                if (n < 0) continue;
                if (jump != null) n = jump[n];
                if (wall[n] || dist[n] != UNREACHED) continue;
                dist[n] = dist[cur] + 1;
                QUEUE[tail++] = n;
            }
        }
        return dist;
    }

    /** The cell a head ends up on after one move. */
    static Point step(Point from, Direction d, boolean wrap, List<Point[]> portals) {
        Point next = Grid.step(from, d, wrap);
        for (Point[] pair : portals) {
            if (pair[0].equals(next)) return pair[1];
            if (pair[1].equals(next)) return pair[0];
        }
        return next;
    }

    static int countReached(int[] dist) {
        int n = 0;
        for (int d : dist) {
            if (d != UNREACHED) n++;
        }
        return n;
    }

    /** The tail stays free: it moves away. */
    static void markBodyExceptTail(boolean[] wall, Snake s) {
        int remaining = s.length() - 1;
        for (Point p : s.getBody()) {
            if (remaining-- <= 0) break;
            wall[Grid.index(p)] = true;
        }
    }
}
