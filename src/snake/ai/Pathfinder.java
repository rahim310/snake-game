package snake.ai;

import java.awt.Point;
import java.util.Arrays;
import snake.core.Direction;
import snake.core.Grid;
import snake.core.Layout;
import snake.core.Snake;

final class Pathfinder {
    private Pathfinder() {}

    static final int UNREACHED = -1;

    /** BFS step count from start to every cell. */
    static int[] distances(boolean[] wall, Point start, boolean wrap) {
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
                Point next = Grid.step(cell, d, wrap);
                if (!Grid.inBounds(next)) continue;
                int ni = Grid.index(next);
                if (wall[ni] || dist[ni] != UNREACHED) continue;
                dist[ni] = dist[cur] + 1;
                queue[tail++] = ni;
            }
        }
        return dist;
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
