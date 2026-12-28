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
 * Last snake standing AI. Scores each move on territory (cells this snake reaches first,
 * minus cells the others reach first), food and a per-rival {@link Personality}.
 */
public final class BattleAI {
    private BattleAI() {}

    /**
     * Playstyle weights for each Free For All rival:
     *   HUNTER   - aggressive cutoff specialist; squeezes rivals' space and hunts for traps,
     *              willing to skirt the closing ring and skip food to seal off an exit.
     *   HOARDER  - greedy food racer; sprints for apples, shrink waves and death drops to
     *              outgrow the lobby and wall off the late-game arena, ignoring empty territory.
     *   SURVIVOR - passive center camper; hugs the middle of the arena, avoids the closing ring
     *              and rival heads, and maximizes breathing room while others eliminate each other.
     */
    public enum Personality {
        /** Red: cuts off rival space and actively traps opponents, largely ignoring food. */
        //         mine theirs edge  eat  won chase kill center headAvoid
        HUNTER  (    2,     3,   25,  30,  10,    1, 400,     0,        0),

        /** Gold: prioritizes apples above territory to grow long and dominate late-game space. */
        HOARDER (    2,     0,   35, 140,  45,   12,   0,     0,        0),

        /** Purple: stays centered, dodges rival heads and the shrinking ring, and plays to outlast. */
        SURVIVOR(    5,     0,  120,  35,  10,    1,   0,     4,       60);

        final int mineW;         // per cell this snake reaches before any rival
        final int theirsW;       // penalty per cell a rival reaches first (higher = more aggressive)
        final int edgePenalty;   // penalty for stepping onto the ring about to close
        final int eatBonus;      // immediate reward for stepping onto an apple
        final int foodWonW;      // bonus per apple this snake reaches before any rival
        final int chaseW;        // penalty per step to the nearest reachable apple
        final int killBonus;     // reward for sealing a rival's last exit (quarter reward for 1 exit left)
        final int centerW;       // penalty per step away from the arena center
        final int headAvoid;     // penalty for stepping adjacent to a rival's head

        Personality(int mineW, int theirsW, int edgePenalty, int eatBonus, int foodWonW,
                    int chaseW, int killBonus, int centerW, int headAvoid) {
            this.mineW = mineW;
            this.theirsW = theirsW;
            this.edgePenalty = edgePenalty;
            this.eatBonus = eatBonus;
            this.foodWonW = foodWonW;
            this.chaseW = chaseW;
            this.killBonus = killBonus;
            this.centerW = centerW;
            this.headAvoid = headAvoid;
        }
    }

    private static final Random RANDOM = new Random();

    private static final int STRAIGHT_BONUS = 1;       // avoids zigzags
    private static final int TRAPPED_PENALTY = 10000;
    private static final int CHASE_RANGE = 40;         // used when no food is reachable

    /** Null if every move is deadly. A blunder can return a deadly direction on purpose. */
    public static Direction choose(Snake self, List<Snake> others, List<Point> foods, Set<Point> obstacles,
                                   Rectangle arena, boolean arenaShrinks, Personality personality,
                                   int sloppiness, int mistakeChance, int blunderChance) {
        boolean[] wall = buildWalls(self, others, obstacles, arena);
        boolean[] soon = arenaShrinks ? wall.clone() : wall;   // for planning only, never for legality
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

            int score = evaluate(self, others, foods, wall, soon, arena, arenaShrinks, personality, next);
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

    private static int evaluate(Snake self, List<Snake> others, List<Point> foods, boolean[] wall,
                                boolean[] soon, Rectangle arena, boolean arenaShrinks,
                                Personality personality, Point next) {
        int ni = Grid.index(next);
        boolean wasSoon = soon[ni];
        wall[ni] = true;
        soon[ni] = true;

        int[] mine = Pathfinder.distances(soon, next, false);
        int hardReach = Pathfinder.countReached(arenaShrinks ? Pathfinder.distances(wall, next, false) : mine);
        int[][] theirs = new int[others.size()][];
        for (int k = 0; k < theirs.length; k++) {
            theirs[k] = Pathfinder.distances(soon, others.get(k).getHead(), false);
        }

        int mineCells = 0;
        int theirCells = 0;
        for (int i = 0; i < mine.length; i++) {
            if (soon[i]) continue;

            int nearestOther = nearest(theirs, i);
            if (mine[i] != Pathfinder.UNREACHED && mine[i] < nearestOther) {
                mineCells++;
            } else if (nearestOther != Integer.MAX_VALUE) {
                theirCells++;
            }
        }

        // Checked while next is marked as a wall, so we see whether this move seals a rival in.
        int killScore = 0;
        if (personality.killBonus > 0) {
            for (Snake o : others) {
                int exits = countExits(o, wall, arena);
                if (exits == 0) killScore += personality.killBonus;
                else if (exits == 1) killScore += personality.killBonus / 4;
            }
        }

        wall[ni] = false;
        soon[ni] = wasSoon;

        int score = personality.mineW * mineCells - personality.theirsW * theirCells
                + foodScore(foods, mine, theirs, next, personality) + killScore;
        if (hardReach < self.length()) score -= TRAPPED_PENALTY;
        if (arenaShrinks && isRingCell(arena, next.x, next.y)) score -= personality.edgePenalty;
        if (personality.centerW > 0) score -= personality.centerW * distanceToCenter(next, arena);
        if (personality.headAvoid > 0) {
            // Avoids stepping where a rival could meet us head-on on its turn.
            for (Snake o : others) {
                if (Grid.isAdjacent(next, o.getHead(), false)) score -= personality.headAvoid;
            }
        }
        return score;
    }

    /** Rewards eating now, winning races to food and getting closer to it. */
    private static int foodScore(List<Point> foods, int[] mine, int[][] theirs, Point next,
                                 Personality personality) {
        if (foods.isEmpty()) return 0;

        int score = 0;
        int closest = CHASE_RANGE;
        for (Point f : foods) {
            if (f.equals(next)) {
                score += personality.eatBonus;
                closest = 0;
                continue;
            }
            int i = Grid.index(f);
            if (mine[i] == Pathfinder.UNREACHED) continue;
            closest = Math.min(closest, mine[i]);
            if (mine[i] < nearest(theirs, i)) score += personality.foodWonW;
        }
        return score - personality.chaseW * closest;
    }

    /** Safe non-reversing moves left for another snake after our candidate step. */
    private static int countExits(Snake other, boolean[] wall, Rectangle arena) {
        int exits = 0;
        Point head = other.getHead();
        for (Direction d : Direction.values()) {
            if (d.isOpposite(other.getDirection())) continue;
            Point n = Grid.step(head, d, false);
            if (arena.contains(n) && !wall[Grid.index(n)]) exits++;
        }
        return exits;
    }

    /** Symmetric Manhattan distance to the center of the arena (0 on the center cell(s)). */
    private static int distanceToCenter(Point p, Rectangle arena) {
        int dx = Math.abs((2 * p.x + 1) - (2 * arena.x + arena.width)) / 2;
        int dy = Math.abs((2 * p.y + 1) - (2 * arena.y + arena.height)) / 2;
        return dx + dy;
    }

    /** Steps the closest other snake needs to reach cell i, MAX_VALUE if none can. */
    private static int nearest(int[][] theirs, int i) {
        int best = Integer.MAX_VALUE;
        for (int[] t : theirs) {
            if (t[i] != Pathfinder.UNREACHED && t[i] < best) best = t[i];
        }
        return best;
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
