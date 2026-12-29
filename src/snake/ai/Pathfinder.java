package snake.ai;

import java.awt.Point;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;
import snake.core.Direction;
import snake.core.Grid;
import snake.core.Layout;
import snake.core.Snake;

/** Time-aware flood fill that understands wrap and portals. */
final class Pathfinder {
    private Pathfinder() {}

    static final int UNREACHED = -1;
    static final int SOLID = Integer.MAX_VALUE;   // never opens

    // How many extra steps a shortcut must save before food hunting bothers with it.
    private static final int WRAP_COST = 4;
    private static final int PORTAL_COST = 6;

    private static final Direction[] DIRS = Direction.values();

    /**
     * Arrival step of every cell reachable from start, UNREACHED elsewhere.
     * Cell n can be entered at step s only if s >= openAt[n].
     */
    static int[] flood(int[] openAt, Point start, int startStep, boolean wrap, List<Point[]> portals) {
        int[] jump = new int[Grid.CELLS];   // where stepping onto a cell really puts you
        for (int i = 0; i < jump.length; i++) jump[i] = i;
        for (Point[] pair : portals) {
            int a = Grid.index(pair[0]);
            int b = Grid.index(pair[1]);
            jump[a] = b;
            jump[b] = a;
        }

        int[] dist = new int[Grid.CELLS];
        Arrays.fill(dist, UNREACHED);
        int[] queue = new int[Grid.CELLS];
        queue[0] = Grid.index(start);
        dist[queue[0]] = startStep;
        int tail = 1;

        for (int i = 0; i < tail; i++) {
            int cur = queue[i];
            Point p = new Point(cur % Layout.COLS, cur / Layout.COLS);
            int step = dist[cur] + 1;
            for (Direction d : DIRS) {
                Point next = Grid.step(p, d, wrap);
                if (!Grid.inBounds(next)) continue;
                int n = jump[Grid.index(next)];
                if (dist[n] != UNREACHED || step < openAt[n]) continue;
                dist[n] = step;
                queue[tail++] = n;
            }
        }
        return dist;
    }

    /**
     * How far each cell looks to someone who doesn't readily think in shortcuts: crossing an
     * edge or a portal costs extra. For food hunting only; use flood() to judge safety.
     *
     * @param startPenalty extra cost of the move that led to start
     */
    static int[] perceived(int[] openAt, Point start, int startStep, int startPenalty,
                           boolean wrap, List<Point[]> portals) {
        int[] cost = new int[Grid.CELLS];
        int[] steps = new int[Grid.CELLS];   // real moves, for openAt
        Arrays.fill(cost, UNREACHED);
        PriorityQueue<int[]> queue = new PriorityQueue<>((a, b) -> Integer.compare(a[0], b[0]));

        int s = Grid.index(start);
        cost[s] = startStep + startPenalty;
        steps[s] = startStep;
        queue.add(new int[] { cost[s], s });

        while (!queue.isEmpty()) {
            int[] entry = queue.poll();
            int cur = entry[1];
            if (entry[0] > cost[cur]) continue;   // a cheaper way was found since
            Point p = new Point(cur % Layout.COLS, cur / Layout.COLS);
            for (Direction d : DIRS) {
                Point next = step(p, d, wrap, portals);
                if (!Grid.inBounds(next)) continue;
                int n = Grid.index(next);
                if (steps[cur] + 1 < openAt[n]) continue;
                int c = cost[cur] + 1 + penalty(p, d, wrap, portals);
                if (cost[n] != UNREACHED && cost[n] <= c) continue;
                cost[n] = c;
                steps[n] = steps[cur] + 1;
                queue.add(new int[] { c, n });
            }
        }
        return cost;
    }

    /** Extra perceived cost of one move: 0 unless it wraps or takes a portal. */
    static int penalty(Point from, Direction d, boolean wrap, List<Point[]> portals) {
        Point plain = new Point(from.x + d.dx, from.y + d.dy);
        Point wrapped = Grid.step(from, d, wrap);
        int extra = wrapped.equals(plain) ? 0 : WRAP_COST;
        if (!step(from, d, wrap, portals).equals(wrapped)) extra += PORTAL_COST;
        return extra;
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

    /** A segment is free once the tail has moved past it. */
    static void markBody(int[] openAt, Snake s, int delay) {
        int free = s.length() + delay;
        for (Point p : s.getBody()) {
            int i = Grid.index(p);
            openAt[i] = Math.max(openAt[i], free--);
        }
    }

    static int countReached(int[] dist) {
        int n = 0;
        for (int d : dist) {
            if (d != UNREACHED) n++;
        }
        return n;
    }
}
