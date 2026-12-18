package snake.game;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import snake.core.Direction;
import snake.core.Grid;
import snake.core.Layout;
import snake.core.Snake;

/** Everything that is on the grid, and the questions about which cells are taken. */
final class Board {
    private static final int PLAYER_LENGTH = 3;

    final Rectangle arena = new Rectangle();   // cells that are still floor
    final Set<Point> obstacles = new HashSet<>();
    final List<Point> foods = new ArrayList<>();
    final Set<Point> goldenFoods = new HashSet<>();   // subset of foods
    final List<Point> badFoods = new ArrayList<>();
    final List<Point[]> portals = new ArrayList<>();
    Snake player;
    Snake[] rivals;   // a slot is null while its snake is dead
    boolean wrap;
    Point flag;   // the Challenge goal, null in other modes

    void reset(boolean wrap, int rivalSlots) {
        this.wrap = wrap;
        player = new Snake(Layout.COLS / 2, Layout.ROWS / 2, PLAYER_LENGTH);
        rivals = new Snake[rivalSlots];
        arena.setBounds(0, 0, Layout.COLS, Layout.ROWS);
        flag = null;
        obstacles.clear();
        foods.clear();
        goldenFoods.clear();
        badFoods.clear();
        portals.clear();
    }

    Point wrapped(Point p) {
        return Grid.wrap(p, wrap);
    }

    /** The other end of the portal on p, or null. */
    Point portalExit(Point p) {
        for (Point[] pair : portals) {
            if (pair[0].equals(p)) return pair[1];
            if (pair[1].equals(p)) return pair[0];
        }
        return null;
    }

    /** A snake other than except that occupies p, or null. The player is checked first. */
    Snake snakeAt(Point p, Snake except) {
        if (player != except && player.occupies(p)) return player;
        for (Snake r : rivals) {
            if (r != null && r != except && r.occupies(p)) return r;
        }
        return null;
    }

    int aliveRivals() {
        int n = 0;
        for (Snake r : rivals) {
            if (r != null) n++;
        }
        return n;
    }

    boolean isFree(Point p) {
        return arena.contains(p) && !obstacles.contains(p) && !foods.contains(p) && !badFoods.contains(p)
                && !p.equals(flag) && portalExit(p) == null && snakeAt(p, null) == null;
    }

    List<Point> freeCells() {
        List<Point> free = new ArrayList<>();
        for (int c = 0; c < Layout.COLS; c++) {
            for (int r = 0; r < Layout.ROWS; r++) {
                Point p = new Point(c, r);
                if (isFree(p)) free.add(p);
            }
        }
        return free;
    }

    /**
     * Cells a snake could walk to from start without crossing a rock or the wall.
     * Snakes, food and portals are ignored. blocked (may be null) is treated as a rock.
     */
    boolean[] reachable(Point start, Point blocked) {
        boolean[] seen = new boolean[Grid.CELLS];
        Deque<Point> queue = new ArrayDeque<>();
        seen[Grid.index(start)] = true;
        queue.add(start);
        while (!queue.isEmpty()) {
            Point p = queue.poll();
            for (Direction d : Direction.values()) {
                Point n = Grid.step(p, d, wrap);
                if (!Grid.inBounds(n) || seen[Grid.index(n)]) continue;
                if (!arena.contains(n) || obstacles.contains(n) || n.equals(blocked)) continue;
                seen[Grid.index(n)] = true;
                queue.add(n);
            }
        }
        return seen;
    }

    static int count(boolean[] cells) {
        int n = 0;
        for (boolean c : cells) {
            if (c) n++;
        }
        return n;
    }
}
