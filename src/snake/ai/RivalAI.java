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
    private static final int GOLDEN_EAT_BONUS = 1000;
    private static final int GOLDEN_PRIORITY = 8;          // cells of detour a golden food is worth
    private static final int GOLDEN_CONTEST_COUNT = 2;     // a golden food counts as this many
    private static final int BLOCK_W = 5;                  // per step added to the player's path to food
    private static final int BLOCK_CAP = 15;
    private static final int CONTEST_W = 25;               // per food reached before the player
    private static final int SPACE_W = 1;
    private static final int SPACE_CAP = 20;               // keep SPACE_W * SPACE_CAP below 2 * FOOD_W
    private static final int STRAIGHT_BONUS = 1;
    private static final int EXPLORE_STRAIGHT_BONUS = 25;  // no food in sight
    private static final int BAD_PENALTY = 5000;           // keep below TRAPPED_PENALTY
    private static final int TRAPPED_PENALTY = 10000;
    private static final int KILL_BONUS = 20000;           // 0 disables it

    /** The board as each snake sees it. */
    private static final class World {
        boolean[] rivalWall;    // includes bad food
        boolean[] playerWall;   // bad food does not kill, so the player can cross it
        List<Point[]> portals;
        Set<Point> golden;
        boolean wrap;

        int[] distances(boolean[] wall, Point start) {
            return Pathfinder.distances(wall, start, wrap, portals);
        }

        Point step(Point from, Direction d) {
            return Pathfinder.step(from, d, wrap, portals);
        }
    }

    /**
     * Null if every move is deadly.
     *
     * @param vision radius it can see in fog (food and player only), 0 = everything
     */
    public static Direction choose(Snake rival, Snake player, List<Point> foods, Set<Point> golden,
                                   List<Point> badFoods, Set<Point> obstacles, List<Point[]> portals,
                                   int sloppiness, int mistakeChance, int vision, boolean wrap) {
        boolean[] wall = new boolean[Grid.CELLS];
        for (Point p : obstacles) wall[Grid.index(p)] = true;
        Pathfinder.markBodyExceptTail(wall, rival);
        Pathfinder.markBodyExceptTail(wall, player);

        World world = new World();
        world.portals = portals;
        world.golden = golden;
        world.wrap = wrap;
        world.playerWall = wall.clone();
        for (Point p : badFoods) wall[Grid.index(p)] = true;
        world.rivalWall = wall;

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
        Point target = pickTarget(world, head, player.getHead(), seen, playerSeen);

        Direction best = null;
        int bestScore = Integer.MIN_VALUE;
        List<Direction> legal = new ArrayList<>();   // moves a mistake can pick

        for (Direction d : Direction.values()) {
            if (d.isOpposite(rival.getDirection())) continue;

            Point next = world.step(head, d);
            if (!Grid.inBounds(next) || next.equals(playerTail)) continue;

            boolean bad = badFoods.contains(next);
            if (!bad && world.rivalWall[Grid.index(next)]) continue;
            if (rival.hitsBody(next, false)) continue;   // its own tail stays while it is growing
            if (!bad) legal.add(d);

            int score = evaluate(rival, player, seen, world, next, target, playerSeen);
            if (bad) score -= BAD_PENALTY;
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
     * Golden food counts as closer than it is.
     */
    private static Point pickTarget(World world, Point rivalHead, Point playerHead,
                                    List<Point> foods, boolean playerSeen) {
        int[] dr = world.distances(world.rivalWall, rivalHead);
        int[] dp = playerSeen ? world.distances(world.playerWall, playerHead) : null;

        Point steal = null;
        int stealRank = Integer.MAX_VALUE;
        int stealR = Integer.MAX_VALUE;

        Point contest = null;
        int contestGap = Integer.MAX_VALUE;
        int contestR = Integer.MAX_VALUE;

        for (Point f : foods) {
            int r = dr[Grid.index(f)];
            if (r == Pathfinder.UNREACHED) continue;
            int p = playerDistance(dp, f);
            int pull = world.golden.contains(f) ? GOLDEN_PRIORITY : 0;

            int rank = p - pull;
            if (r <= p && (rank < stealRank || (rank == stealRank && r < stealR))) {
                stealRank = rank;
                stealR = r;
                steal = f;
            }

            int gap = r - p - pull;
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

    private static int evaluate(Snake rival, Snake player, List<Point> foods, World world,
                                Point next, Point target, boolean playerSeen) {
        int ni = Grid.index(next);
        boolean rivalWas = world.rivalWall[ni];
        boolean playerWas = world.playerWall[ni];
        world.rivalWall[ni] = true;
        world.playerWall[ni] = true;

        int[] dr = world.distances(world.rivalWall, next);
        int[] dp = playerSeen ? world.distances(world.playerWall, player.getHead()) : null;
        int exits = playerSeen ? countExits(player, world) : -1;

        world.rivalWall[ni] = rivalWas;
        world.playerWall[ni] = playerWas;

        int reach = Pathfinder.countReached(dr);
        int score = 0;

        if (reach < rival.length()) score -= TRAPPED_PENALTY;

        if (foods.contains(next)) {
            score += world.golden.contains(next) ? GOLDEN_EAT_BONUS : EAT_BONUS;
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
            if (r != Pathfinder.UNREACHED && r < p) {
                foodsWon += world.golden.contains(f) ? GOLDEN_CONTEST_COUNT : 1;
            }
        }
        score += BLOCK_W * Math.min(playerFood, BLOCK_CAP);
        score += CONTEST_W * foodsWon;
        score += SPACE_W * Math.min(reach, SPACE_CAP);

        if (exits == 0) score += KILL_BONUS;

        return score;
    }

    private static int countExits(Snake player, World world) {
        int exits = 0;
        for (Direction d : Direction.values()) {
            if (d.isOpposite(player.getDirection())) continue;
            Point n = world.step(player.getHead(), d);
            if (Grid.inBounds(n) && !world.playerWall[Grid.index(n)]) exits++;
        }
        return exits;
    }
}
