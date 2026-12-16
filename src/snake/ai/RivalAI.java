package snake.ai;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import snake.core.Direction;
import snake.core.Grid;
import snake.core.Snake;

/** Nemesis AI: races the player for food, never hunts it on purpose. */
public final class RivalAI {
    private RivalAI() {}

    private static final Random RANDOM = new Random();

    private static final int FAR = 40;                     // distance of an unreachable food
    private static final int FOOD_W = 20;
    private static final int EAT_BONUS = 500;
    private static final int BLOCK_W = 5;                  // per step added to the player's path to food
    private static final int BLOCK_CAP = 15;
    private static final int CONTEST_W = 25;               // per food reached before the player
    private static final int SPACE_W = 1;
    private static final int SPACE_CAP = 20;               // keep SPACE_W * SPACE_CAP below 2 * FOOD_W
    private static final int STRAIGHT_BONUS = 1;
    private static final int EXPLORE_STRAIGHT_BONUS = 25;  // no food in sight
    private static final int TRAPPED_PENALTY = 10000;
    private static final int KILL_BONUS = 20000;           // 0 disables it

    /**
     * Null if every move is deadly.
     *
     * @param vision radius it can see in fog (food and player only), 0 = everything
     */
    public static Direction choose(Snake rival, Snake player, List<Point> foods, Set<Point> obstacles,
                                   int sloppiness, int mistakeChance, int vision, boolean wrap) {
        boolean[] wall = new boolean[Grid.CELLS];
        for (Point p : obstacles) wall[Grid.index(p)] = true;
        Pathfinder.markBodyExceptTail(wall, rival);
        Pathfinder.markBodyExceptTail(wall, player);

        Point head = rival.getHead();

        List<Point> seen = foods;
        boolean playerSeen = true;
        if (vision > 0) {
            seen = new ArrayList<>();
            for (Point f : foods) {
                if (canSee(head, f, vision, wrap)) seen.add(f);
            }
            playerSeen = canSee(head, player.getHead(), vision, wrap);
        }

        Point playerTail = player.getTail();   // the player already moved, so its tail is still there
        Point target = pickTarget(wall, head, player.getHead(), seen, playerSeen, wrap);

        Direction best = null;
        int bestScore = Integer.MIN_VALUE;
        List<Direction> legal = new ArrayList<>();

        for (Direction d : Direction.values()) {
            if (d.isOpposite(rival.getDirection())) continue;

            Point next = Grid.step(head, d, wrap);
            if (!Grid.inBounds(next) || wall[Grid.index(next)] || next.equals(playerTail)) continue;
            legal.add(d);

            int score = evaluate(rival, player, seen, wall, next, target, playerSeen, wrap);
            if (d == rival.getDirection()) {
                score += (target == null) ? EXPLORE_STRAIGHT_BONUS : STRAIGHT_BONUS;
            }
            if (sloppiness > 0) score += RANDOM.nextInt(sloppiness + 1);

            if (score > bestScore) {
                bestScore = score;
                best = d;
            }
        }

        if (!legal.isEmpty() && RANDOM.nextInt(100) < mistakeChance) {
            return legal.get(RANDOM.nextInt(legal.size()));
        }
        return best;
    }

    private static boolean canSee(Point from, Point to, int radius, boolean wrap) {
        int dx = Grid.dx(from, to, wrap);
        int dy = Grid.dy(from, to, wrap);
        return dx * dx + dy * dy <= radius * radius;
    }

    /**
     * Of the foods the rival reaches first, the one closest to the player.
     * If there is none, the one where the player's lead is smallest.
     */
    private static Point pickTarget(boolean[] wall, Point rivalHead, Point playerHead, List<Point> foods,
                                    boolean playerSeen, boolean wrap) {
        int[] dr = Pathfinder.distances(wall, rivalHead, wrap);
        int[] dp = playerSeen ? Pathfinder.distances(wall, playerHead, wrap) : null;

        Point steal = null;
        int stealP = Integer.MAX_VALUE;
        int stealR = Integer.MAX_VALUE;

        Point contest = null;
        int contestGap = Integer.MAX_VALUE;
        int contestR = Integer.MAX_VALUE;

        for (Point f : foods) {
            int r = dr[Grid.index(f)];
            if (r == Pathfinder.UNREACHED) continue;
            int p = playerDistance(dp, f);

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

    private static int playerDistance(int[] dp, Point food) {
        int i = Grid.index(food);
        return (dp == null || dp[i] == Pathfinder.UNREACHED) ? FAR : dp[i];
    }

    private static int evaluate(Snake rival, Snake player, List<Point> foods, boolean[] wall,
                                Point next, Point target, boolean playerSeen, boolean wrap) {
        int ni = Grid.index(next);
        wall[ni] = true;
        int[] dr = Pathfinder.distances(wall, next, wrap);
        int[] dp = playerSeen ? Pathfinder.distances(wall, player.getHead(), wrap) : null;
        int exits = playerSeen ? countExits(player, wall, wrap) : -1;
        wall[ni] = false;

        int reach = Pathfinder.countReached(dr);
        int score = 0;

        if (reach < rival.length()) score -= TRAPPED_PENALTY;

        if (foods.contains(next)) {
            score += EAT_BONUS;
        } else if (target != null && dr[Grid.index(target)] != Pathfinder.UNREACHED) {
            score -= FOOD_W * dr[Grid.index(target)];
        } else {
            score -= FOOD_W * FAR;
        }

        int playerFood = FAR;
        int foodsWon = 0;
        for (Point f : foods) {
            if (f.equals(next)) continue;
            int p = playerDistance(dp, f);
            playerFood = Math.min(playerFood, p);
            int r = dr[Grid.index(f)];
            if (r != Pathfinder.UNREACHED && r < p) foodsWon++;
        }
        score += BLOCK_W * Math.min(playerFood, BLOCK_CAP);
        score += CONTEST_W * foodsWon;
        score += SPACE_W * Math.min(reach, SPACE_CAP);

        if (exits == 0) score += KILL_BONUS;

        return score;
    }

    private static int countExits(Snake player, boolean[] wall, boolean wrap) {
        int exits = 0;
        for (Direction d : Direction.values()) {
            if (d.isOpposite(player.getDirection())) continue;
            Point n = Grid.step(player.getHead(), d, wrap);
            if (Grid.inBounds(n) && !wall[Grid.index(n)]) exits++;
        }
        return exits;
    }
}
