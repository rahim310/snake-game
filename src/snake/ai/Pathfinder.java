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

    /** BFS step count from start to every cell, on a board without portals. */
    static int[] distances(boolean[] wall, Point start, boolean wrap) {
        return distances(wall, start, wrap, Collections.<Point[]>emptyList());
    }

    /** BFS step count from start to every cell. Stepping into a portal lands on its other end. */
    static int[] distances(boolean[] wall, Point start, boolean wrap, List<Point[]> portals) {
        int[] dist = new int[Grid.CELLS];
        Arrays.fill(dist, UNREACHED);
        int[] queue = new int[Grid.CELLS];
        int head = 0;
        int tail = 0;

        int s = Grid.index(start);
        dist[s] = 0;
        queue[tail++] = s;

        while (head < tail) {
            int cur = queue[head++];
            Point cell = new Point(cur % Layout.COLS, cur / Layout.COLS);
            for (Direction d : Direction.values()) {
                Point next = step(cell, d, wrap, portals);
                if (!Grid.inBounds(next)) continue;
                int ni = Grid.index(next);
                if (wall[ni] || dist[ni] != UNREACHED) continue;
                dist[ni] = dist[cur] + 1;
                queue[tail++] = ni;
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
