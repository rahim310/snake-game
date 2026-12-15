package snake;

import java.awt.Point;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Brain of the red snake. Stateless: looks at the board, returns the direction for this tick.
 * It competes for food: it picks one target food (preferably one the player wants too),
 * then scores every legal move by how close it gets to that target, plus a mild bonus for
 * moves that lengthen the player's path to food or let the rival reach more foods first.
 * It never hunts the player's body on purpose.
 */
public final class RivalAI {
    private RivalAI() {}

    private static final int COLS = Layout.COLS;
    private static final int ROWS = Layout.ROWS;
    private static final Direction[] DIRS = Direction.values();

    private static final int UNREACHED = -1;
    private static final int FAR = 40;           // distance used for a food that cannot be reached

    // Weights: raise one to make the rival care more about it.
    private static final int FOOD_W = 20;        // per step of distance to the target food
    private static final int EAT_BONUS = 500;    // the move eats a food right now
    private static final int BLOCK_W = 5;        // per step added to the player's path to its nearest food
    private static final int BLOCK_CAP = 15;     // beyond this, making the player's path longer gains nothing
    private static final int CONTEST_W = 25;     // per food the rival would reach strictly before the player
    private static final int SPACE_W = 1;        // per free cell reachable after the move (tie-breaker only)
    private static final int SPACE_CAP = 20;     // keep SPACE_W * SPACE_CAP below 2 * FOOD_W so it never beats food
    private static final int STRAIGHT_BONUS = 1; // tie-breaker: avoids jittery zigzags
    private static final int TRAPPED_PENALTY = 10000; // the move leaves too little room to survive
    private static final int KILL_BONUS = 20000; // opportunistic only: this move leaves the player no exit. 0 disables it.

    /** Returns the direction to move, or null if every move kills the rival. */
    public static Direction choose(Snake rival, Snake player, List<Point> foods, Set<Point> obstacles) {
        // Cells nobody can enter. Tails are left free: they move away as the snake moves.
        boolean[] wall = new boolean[COLS * ROWS];
        for (Point p : obstacles) wall[idx(p)] = true;
        markBody(wall, rival);
        markBody(wall, player);

        Point head = rival.getHead();
        Point playerTail = tail(player);   // the player already moved this tick, so its tail is still there
        Point target = pickTarget(wall, head, player.getHead(), foods);

        Direction best = null;
        int bestScore = Integer.MIN_VALUE;

        for (Direction d : DIRS) {
            if (d.isOpposite(rival.getDirection())) continue;

            Point next = new Point(head.x + d.dx, head.y + d.dy);
            if (!inBounds(next) || wall[idx(next)] || next.equals(playerTail)) continue;

            int score = evaluate(rival, player, foods, wall, next, target);
            if (d == rival.getDirection()) score += STRAIGHT_BONUS;

            if (score > bestScore) {
                bestScore = score;
                best = d;
            }
        }
        return best;
    }

    /**
     * The food the rival goes for. The rival moves before the player's next move, so it wins a
     * food if its distance r <= the player's distance p.
     *  1. Among foods it wins, take the one the player is closest to (steal what the player wants).
     *  2. If the player wins every food, contest the one where the player's lead is smallest.
     */
    private static Point pickTarget(boolean[] wall, Point rivalHead, Point playerHead, List<Point> foods) {
        int[] dr = distances(wall, rivalHead);
        int[] dp = distances(wall, playerHead);

        Point steal = null;
        int stealP = Integer.MAX_VALUE;
        int stealR = Integer.MAX_VALUE;

        Point contest = null;
        int contestGap = Integer.MAX_VALUE;
        int contestR = Integer.MAX_VALUE;

        for (Point f : foods) {
            int fi = idx(f);
            int r = dr[fi];
            if (r == UNREACHED) continue;
            int p = dp[fi] == UNREACHED ? FAR : dp[fi];

            if (r <= p && (p < stealP || (p == stealP && r < stealR))) {
                stealP = p;
                stealR = r;
                steal = f;
            }

            int gap = r - p;
            if (gap < contestGap || (gap == contestGap && r < contestR)) {
                contestGap = gap;
                contestR = r;
                contest = f;
            }
        }
        return steal != null ? steal : contest;
    }

    /** Scores the board as it would be after the rival moves its head to next. */
    private static int evaluate(Snake rival, Snake player, List<Point> foods,
                                boolean[] wall, Point next, Point target) {
        int ni = idx(next);
        wall[ni] = true;   // the rival's new head is part of the board now
        int[] dr = distances(wall, next);
        int[] dp = distances(wall, player.getHead());
        int exits = countExits(player, wall);
        wall[ni] = false;

        int reach = 0;
        for (int d : dr) {
            if (d != UNREACHED) reach++;
        }

        int score = 0;

        // Survival: never walk into a pocket too small to fit the snake.
        if (reach < rival.length()) score -= TRAPPED_PENALTY;

        // Food: the main goal.
        boolean eating = foods.contains(next);
        if (eating) {
            score += EAT_BONUS;
        } else if (target != null && dr[idx(target)] != UNREACHED) {
            score -= FOOD_W * dr[idx(target)];
        } else {
            score -= FOOD_W * FAR;
        }

        // Competition: after this move, how far is the player from its nearest food,
        // and how many foods would the rival reach strictly first (the player moves next).
        int playerFood = FAR;
        int foodsWon = 0;
        for (Point f : foods) {
            if (f.equals(next)) continue;   // being eaten right now
            int fi = idx(f);
            int p = dp[fi] == UNREACHED ? FAR : dp[fi];
            playerFood = Math.min(playerFood, p);
            if (dr[fi] != UNREACHED && dr[fi] < p) foodsWon++;
        }
        score += BLOCK_W * Math.min(playerFood, BLOCK_CAP);
        score += CONTEST_W * foodsWon;

        // Prefer roomier positions when everything else is equal.
        score += SPACE_W * Math.min(reach, SPACE_CAP);

        // Free win if it happens, but the rival does not plan for it.
        if (exits == 0) score += KILL_BONUS;

        return score;
    }

    /** How many of its three forward/side moves the player can still make. */
    private static int countExits(Snake player, boolean[] wall) {
        Point ph = player.getHead();
        int exits = 0;
        for (Direction d : DIRS) {
            if (d.isOpposite(player.getDirection())) continue;
            int x = ph.x + d.dx;
            int y = ph.y + d.dy;
            if (x < 0 || x >= COLS || y < 0 || y >= ROWS) continue;
            if (!wall[y * COLS + x]) exits++;
        }
        return exits;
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

    private static Point tail(Snake s) {
        Point t = null;
        for (Point p : s.getBody()) t = p;
        return t;
    }

    private static int idx(Point p) { return p.y * COLS + p.x; }

    private static boolean inBounds(Point p) {
        return p.x >= 0 && p.x < COLS && p.y >= 0 && p.y < ROWS;
    }
}
