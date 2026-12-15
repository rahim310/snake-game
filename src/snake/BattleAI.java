package snake;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Brain of the AI snakes in last-snake-standing modes. Stateless: looks at the board, returns the direction for this tick.
 * Every legal move is scored on territory: the cells this snake can reach before any other snake, minus the cells
 * the others reach first. That keeps it in open space and makes it cut the others off.
 *
 * Three dials make it dumber (all set per snake in Game):
 *  - sloppiness:   noise on every move's score, so it sometimes picks the second or third best move
 *  - mistakeChance: now and then a random SAFE move instead of the best one
 *  - blunderChance: now and then a random move that is NOT checked for safety: it can run into a wall and die
 */
public final class BattleAI {
    private BattleAI() {}

    private static final int COLS = Layout.COLS;
    private static final int ROWS = Layout.ROWS;
    private static final Direction[] DIRS = Direction.values();
    private static final Random RANDOM = new Random();

    private static final int UNREACHED = -1;

    // Weights: raise one to make the snakes care more about it.
    private static final int MINE_W = 3;                // per cell this snake reaches first
    private static final int THEIRS_W = 1;              // per cell the others reach first (higher = more aggressive)
    private static final int EDGE_PENALTY = 40;         // stepping onto the ring that is about to become a wall
    private static final int STRAIGHT_BONUS = 1;        // tie-breaker: avoids jittery zigzags
    private static final int TRAPPED_PENALTY = 10000;   // the move leaves too little room to survive

    /**
     * Returns the direction to move, or null if every move kills the snake.
     * The result can still be a deadly move when a blunder happens: Game checks for that.
     *
     * @param others         every other living snake (the player and the other AIs)
     * @param arena          the cells that are still floor, in grid coordinates
     * @param arenaShrinks   true if the outer ring of the arena will turn into a wall soon
     * @param sloppiness     0 = scores are exact; higher = random noise (0..sloppiness) added to every move's score.
     *                       Moves usually differ by tens of points (3 per cell of territory), so 30+ starts to matter
     *                       and 100 makes the snake pick bad moves often.
     * @param mistakeChance  percent chance per tick that the snake ignores its brain and takes a random legal move
     * @param blunderChance  percent chance per tick that the snake takes a random direction (it only cannot reverse),
     *                       walls and bodies included. This is what makes snakes die. Rolled before mistakeChance.
     */
    public static Direction choose(Snake self, List<Snake> others, Set<Point> obstacles,
                                   Rectangle arena, boolean arenaShrinks,
                                   int sloppiness, int mistakeChance, int blunderChance) {
        // Cells nobody can enter. Other snakes are blocked completely: the ones that moved already
        // still have their tail there, and the ones that have not moved yet are still on it.
        boolean[] wall = new boolean[COLS * ROWS];
        for (int c = 0; c < COLS; c++) {
            for (int r = 0; r < ROWS; r++) {
                if (!arena.contains(c, r)) wall[r * COLS + c] = true;
            }
        }
        for (Point p : obstacles) wall[idx(p)] = true;
        for (Snake o : others) {
            for (Point p : o.getBody()) wall[idx(p)] = true;
        }
        markBody(wall, self);   // own tail is left free: it moves away together with the head

        // Same as wall, plus the ring that is about to close. Used for planning, never for legality.
        boolean[] soon = wall.clone();
        if (arenaShrinks) markRing(soon, arena);

        Point head = self.getHead();
        Direction best = null;
        int bestScore = Integer.MIN_VALUE;
        List<Direction> legal = new ArrayList<>();

        for (Direction d : DIRS) {
            if (d.isOpposite(self.getDirection())) continue;

            Point next = new Point(head.x + d.dx, head.y + d.dy);
            if (!arena.contains(next) || wall[idx(next)]) continue;
            legal.add(d);

            int score = evaluate(self, others, wall, soon, arena, arenaShrinks, next);
            if (d == self.getDirection()) score += STRAIGHT_BONUS;
            if (sloppiness > 0) score += RANDOM.nextInt(sloppiness + 1);

            if (score > bestScore) {
                bestScore = score;
                best = d;
            }
        }

        // One roll decides: blunder (any turn, may be fatal), mistake (a random safe turn) or the brain's pick.
        // A snake with no legal move is already trapped, so it does not get a second chance from a roll.
        if (!legal.isEmpty()) {
            int roll = RANDOM.nextInt(100);
            if (roll < blunderChance) return randomTurn(self);
            if (roll < blunderChance + mistakeChance) return legal.get(RANDOM.nextInt(legal.size()));
        }
        return best;
    }

    /** Any direction except straight back. Does not look at walls or bodies. */
    private static Direction randomTurn(Snake self) {
        List<Direction> turns = new ArrayList<>();
        for (Direction d : DIRS) {
            if (!d.isOpposite(self.getDirection())) turns.add(d);
        }
        return turns.get(RANDOM.nextInt(turns.size()));
    }

    /** Scores the board as it would be after this snake moves its head to next. */
    private static int evaluate(Snake self, List<Snake> others, boolean[] wall, boolean[] soon,
                                Rectangle arena, boolean arenaShrinks, Point next) {
        int ni = idx(next);
        boolean wasSoon = soon[ni];
        wall[ni] = true;   // the new head is part of the board now
        soon[ni] = true;

        int[] mine = distances(soon, next);
        int hardReach = countReached(distances(wall, next));
        int[][] theirs = new int[others.size()][];
        for (int k = 0; k < theirs.length; k++) {
            theirs[k] = distances(soon, others.get(k).getHead());
        }

        // Territory: a cell is mine if I get there strictly before every other snake.
        int mineCells = 0;
        int theirCells = 0;
        for (int i = 0; i < mine.length; i++) {
            if (soon[i]) continue;

            int nearestOther = Integer.MAX_VALUE;
            for (int[] t : theirs) {
                if (t[i] != UNREACHED && t[i] < nearestOther) nearestOther = t[i];
            }

            if (mine[i] != UNREACHED && mine[i] < nearestOther) {
                mineCells++;
            } else if (nearestOther != Integer.MAX_VALUE && (mine[i] == UNREACHED || nearestOther <= mine[i])) {
                theirCells++;
            }
        }

        wall[ni] = false;
        soon[ni] = wasSoon;

        int score = MINE_W * mineCells - THEIRS_W * theirCells;

        // Survival: never walk into a pocket too small to fit the snake.
        if (hardReach < self.length()) score -= TRAPPED_PENALTY;

        // Do not wait on the edge for the wall to arrive.
        if (arenaShrinks && isRingCell(arena, next)) score -= EDGE_PENALTY;

        return score;
    }

    private static int countReached(int[] dist) {
        int n = 0;
        for (int d : dist) {
            if (d != UNREACHED) n++;
        }
        return n;
    }

    /** BFS step count from start to every cell, UNREACHED where walls block the way. */
    private static int[] distances(boolean[] wall, Point start) {
        int[] dist = new int[COLS * ROWS];
        Arrays.fill(dist, UNREACHED);
        int[] queue = new int[COLS * ROWS];
        int qHead = 0;
        int qTail = 0;

        int s = idx(start);
        dist[s] = 0;
        queue[qTail++] = s;

        while (qHead < qTail) {
            int cur = queue[qHead++];
            int cx = cur % COLS;
            int cy = cur / COLS;
            for (Direction d : DIRS) {
                int nx = cx + d.dx;
                int ny = cy + d.dy;
                if (nx < 0 || nx >= COLS || ny < 0 || ny >= ROWS) continue;
                int ni = ny * COLS + nx;
                if (wall[ni] || dist[ni] != UNREACHED) continue;
                dist[ni] = dist[cur] + 1;
                queue[qTail++] = ni;
            }
        }
        return dist;
    }

    /** Marks every cell of the snake except its tail. */
    private static void markBody(boolean[] wall, Snake s) {
        int remaining = s.length() - 1;
        for (Point p : s.getBody()) {
            if (remaining-- <= 0) break;
            wall[idx(p)] = true;
        }
    }

    /** Marks the outermost ring of the arena. */
    private static void markRing(boolean[] cells, Rectangle arena) {
        for (int c = arena.x; c < arena.x + arena.width; c++) {
            for (int r = arena.y; r < arena.y + arena.height; r++) {
                if (isRingCell(arena, c, r)) cells[r * COLS + c] = true;
            }
        }
    }

    private static boolean isRingCell(Rectangle arena, Point p) {
        return isRingCell(arena, p.x, p.y);
    }

    private static boolean isRingCell(Rectangle arena, int c, int r) {
        return c == arena.x || c == arena.x + arena.width - 1
                || r == arena.y || r == arena.y + arena.height - 1;
    }

    private static int idx(Point p) { return p.y * COLS + p.x; }
}
