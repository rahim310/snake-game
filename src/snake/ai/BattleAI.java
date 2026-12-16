package snake.ai;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import snake.core.Direction;
import snake.core.Grid;
import snake.core.Layout;
import snake.core.Snake;

/**
 * Last snake standing AI. Scores each move on territory: cells this snake reaches first,
 * minus cells the others reach first.
 */
public final class BattleAI {
    private BattleAI() {}

    private static final Random RANDOM = new Random();

    private static final int MINE_W = 3;
    private static final int THEIRS_W = 1;             // higher = more aggressive
    private static final int EDGE_PENALTY = 40;        // for stepping onto the ring about to close
    private static final int STRAIGHT_BONUS = 1;       // avoids zigzags
    private static final int TRAPPED_PENALTY = 10000;

    /** Null if every move is deadly. A blunder can return a deadly direction on purpose. */
    public static Direction choose(Snake self, List<Snake> others, Set<Point> obstacles,
                                   Rectangle arena, boolean arenaShrinks,
                                   int sloppiness, int mistakeChance, int blunderChance) {
        boolean[] wall = buildWalls(self, others, obstacles, arena);
        boolean[] soon = wall.clone();   // for planning only, never for legality
        if (arenaShrinks) markRing(soon, arena);

        Point head = self.getHead();
        Direction best = null;
        int bestScore = Integer.MIN_VALUE;
        List<Direction> legal = new ArrayList<>();

        for (Direction d : Direction.values()) {
            if (d.isOpposite(self.getDirection())) continue;

            Point next = Grid.step(head, d, false);
            if (!arena.contains(next) || wall[Grid.index(next)]) continue;
            if (self.hitsBody(next, false)) continue;   // its own tail stays while it is growing
            legal.add(d);

            int score = evaluate(self, others, wall, soon, arena, arenaShrinks, next);
            if (d == self.getDirection()) score += STRAIGHT_BONUS;
            if (sloppiness > 0) score += RANDOM.nextInt(sloppiness + 1);

            if (score > bestScore) {
                bestScore = score;
                best = d;
            }
        }

        // A trapped snake gets no roll.
        if (!legal.isEmpty()) {
            int roll = RANDOM.nextInt(100);
            if (roll < blunderChance) return randomTurn(self);
            if (roll < blunderChance + mistakeChance) return legal.get(RANDOM.nextInt(legal.size()));
        }
        return best;
    }

    private static boolean[] buildWalls(Snake self, List<Snake> others, Set<Point> obstacles, Rectangle arena) {
        boolean[] wall = new boolean[Grid.CELLS];
        for (int c = 0; c < Layout.COLS; c++) {
            for (int r = 0; r < Layout.ROWS; r++) {
                if (!arena.contains(c, r)) wall[Grid.index(new Point(c, r))] = true;
            }
        }
        for (Point p : obstacles) wall[Grid.index(p)] = true;
        for (Snake o : others) {
            for (Point p : o.getBody()) wall[Grid.index(p)] = true;
        }
        Pathfinder.markBodyExceptTail(wall, self);
        return wall;
    }

    private static Direction randomTurn(Snake self) {
        List<Direction> turns = new ArrayList<>();
        for (Direction d : Direction.values()) {
            if (!d.isOpposite(self.getDirection())) turns.add(d);
        }
        return turns.get(RANDOM.nextInt(turns.size()));
    }

    private static int evaluate(Snake self, List<Snake> others, boolean[] wall, boolean[] soon,
                                Rectangle arena, boolean arenaShrinks, Point next) {
        int ni = Grid.index(next);
        boolean wasSoon = soon[ni];
        wall[ni] = true;
        soon[ni] = true;

        int[] mine = Pathfinder.distances(soon, next, false);
        int hardReach = Pathfinder.countReached(Pathfinder.distances(wall, next, false));
        int[][] theirs = new int[others.size()][];
        for (int k = 0; k < theirs.length; k++) {
            theirs[k] = Pathfinder.distances(soon, others.get(k).getHead(), false);
        }

        int mineCells = 0;
        int theirCells = 0;
        for (int i = 0; i < mine.length; i++) {
            if (soon[i]) continue;

            int nearestOther = Integer.MAX_VALUE;
            for (int[] t : theirs) {
                if (t[i] != Pathfinder.UNREACHED && t[i] < nearestOther) nearestOther = t[i];
            }

            if (mine[i] != Pathfinder.UNREACHED && mine[i] < nearestOther) {
                mineCells++;
            } else if (nearestOther != Integer.MAX_VALUE) {
                theirCells++;
            }
        }

        wall[ni] = false;
        soon[ni] = wasSoon;

        int score = MINE_W * mineCells - THEIRS_W * theirCells;
        if (hardReach < self.length()) score -= TRAPPED_PENALTY;
        if (arenaShrinks && isRingCell(arena, next.x, next.y)) score -= EDGE_PENALTY;
        return score;
    }

    private static void markRing(boolean[] cells, Rectangle arena) {
        for (int c = arena.x; c < arena.x + arena.width; c++) {
            for (int r = arena.y; r < arena.y + arena.height; r++) {
                if (isRingCell(arena, c, r)) cells[Grid.index(new Point(c, r))] = true;
            }
        }
    }

    private static boolean isRingCell(Rectangle arena, int c, int r) {
        return c == arena.x || c == arena.x + arena.width - 1
                || r == arena.y || r == arena.y + arena.height - 1;
    }
}
