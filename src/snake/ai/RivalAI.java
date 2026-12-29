package snake.ai;

import java.awt.Point;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import snake.core.Direction;
import snake.core.Grid;
import snake.core.Layout;
import snake.core.Snake;

/**
 * Nemesis AI, about as skilled as Free For All on Hard. A mix of two roles:
 *   the hoarder  - goes hard for food, and golden food is worth a detour
 *   the survivor - wants open space, keeps off walls and heads, doesn't fight over food
 *
 * Priorities: stay alive, then eat, then keep out of the player's way. It never tries to
 * block, trap or cut off the player.
 */
public final class RivalAI {
    private RivalAI() {}

    private static final Random RANDOM = new Random();

    // Survival
    private static final int TRAPPED = -1_000_000;    // not enough room: outweighs everything
    private static final int BAD_PENALTY = 50_000;    // still better than being trapped
    private static final int SPARE_ROOM = 1;          // free cells wanted beyond its length
    private static final int SPACE_W = 2;
    private static final int SPACE_CAP = 30;
    private static final int EDGE_W = 4;              // per cell away from a wall
    private static final int EDGE_CAP = 3;

    // Food
    private static final int FOOD_W = 20;             // per step closer
    private static final int FOOD_RANGE = 60;
    private static final int GOLDEN_PULL = 8;         // cells of detour a golden food is worth
    private static final int CONTESTED_DIVISOR = 4;   // the player would get there first

    // Keeping away from the player
    private static final int[] GAP_PENALTY = { 160, 80, 20 };        // 1, 2, 3 cells from their head
    private static final int[] LANE_PENALTY = { 600, 120, 60 };      // 1, 2, 3 cells ahead of them

    // Reaction time: moves before it notices a new food
    private static final int NOTICE_TICKS = 1;

    // How long each food has been around. By identity: a new food is a new Point.
    private static Map<Point, Integer> foodAges = new IdentityHashMap<>();

    // Exploring (no food in sight)
    private static final int EXPLORE_STRAIGHT_BONUS = 25;
    private static final int EXPLORE_EDGE_W = 30;     // turns early enough to see the middle
    private static final int EXPLORE_TURN_PERCENT = 10;

    // Hard-level imperfection
    private static final int STRAIGHT_BONUS = 3;
    private static final int JITTER = 24;             // about one step of food distance
    private static final int LATE_PERCENT = 14;       // chance of turning too late when nervous
    private static final int NERVES = 3;              // nervous when the player's head is this close

    /**
     * Null if every move is deadly.
     *
     * @param vision radius it can see in fog (food and player only), 0 = everything
     */
    public static Direction choose(Snake rival, Snake player, List<Point> foods, Set<Point> golden,
                                   List<Point> badFoods, Set<Point> obstacles, List<Point[]> portals,
                                   int vision, boolean wrap) {
        Point head = rival.getHead();
        Point playerHead = player.getHead();
        boolean playerSeen = vision == 0 || canSee(head, playerHead, vision, wrap);

        List<Point> seen = new ArrayList<>();
        for (Point f : noticed(foods, NOTICE_TICKS)) {
            if (vision == 0 || canSee(head, f, vision, wrap)) seen.add(f);
        }

        // Step from which each cell is free, ignoring the rival's own body.
        int[] base = new int[Grid.CELLS];
        for (Point p : obstacles) base[Grid.index(p)] = Pathfinder.SOLID;
        Pathfinder.markBody(base, player, player.getGrowPending() + 1);

        // Only used to tell which food the player would reach first.
        int[] playerDist = null;
        List<Point> lane = new ArrayList<>();   // where the player is heading
        if (playerSeen) {
            int[] theirs = base.clone();
            Pathfinder.markBody(theirs, rival, rival.getGrowPending() + 1);
            playerDist = Pathfinder.perceived(theirs, playerHead, 0, 0, wrap, portals);

            Point p = playerHead;
            for (int i = 0; i < LANE_PENALTY.length; i++) {
                p = Pathfinder.step(p, player.getDirection(), wrap, portals);
                lane.add(p);
            }
        }

        // Bad food stops the rival's paths, not the player's.
        for (Point p : badFoods) base[Grid.index(p)] = Pathfinder.SOLID;

        boolean exploring = vision > 0 && seen.isEmpty();
        int straight = STRAIGHT_BONUS;
        if (seen.isEmpty()) {
            straight = RANDOM.nextInt(100) < EXPLORE_TURN_PERCENT ? 0 : EXPLORE_STRAIGHT_BONUS;
        }

        Direction best = null;
        int bestScore = Integer.MIN_VALUE;

        for (Direction d : Direction.values()) {
            if (d.isOpposite(rival.getDirection())) continue;

            Point next = Pathfinder.step(head, d, wrap, portals);
            if (!Grid.inBounds(next) || obstacles.contains(next) || player.occupies(next)
                    || rival.hitsBody(next, false)) {
                continue;
            }

            int growth = rival.getGrowPending();
            if (foods.contains(next)) growth += golden.contains(next) ? 2 : 1;

            int[] openAt = base.clone();
            Pathfinder.markBody(openAt, rival, growth);
            openAt[Grid.index(next)] = rival.length() + growth + 1;
            int room = Pathfinder.countReached(Pathfinder.flood(openAt, next, 1, wrap, portals));
            int score = room < rival.length() + growth + SPARE_ROOM
                    ? TRAPPED + room * 1000
                    : SPACE_W * Math.min(room, SPACE_CAP);
            if (badFoods.contains(next)) score -= BAD_PENALTY;

            int[] mine = Pathfinder.perceived(openAt, next, 1,
                    Pathfinder.penalty(head, d, wrap, portals), wrap, portals);
            score += FOOD_W * foodValue(seen, golden, mine, playerDist, next);

            if (!wrap) {
                int edge = Math.min(Math.min(next.x, Layout.COLS - 1 - next.x),
                        Math.min(next.y, Layout.ROWS - 1 - next.y));
                score += (exploring ? EXPLORE_EDGE_W : EDGE_W) * Math.min(edge, EDGE_CAP);
            }

            if (playerSeen) {
                int gap = Grid.manhattan(next, playerHead, wrap);
                if (gap >= 1 && gap <= GAP_PENALTY.length) score -= GAP_PENALTY[gap - 1];
                int ahead = lane.indexOf(next);
                if (ahead >= 0) score -= LANE_PENALTY[ahead];
            }

            if (d == rival.getDirection()) score += straight;
            score += RANDOM.nextInt(JITTER);

            if (score > bestScore) {
                bestScore = score;
                best = d;
            }
        }

        // The human-like mistake: turning too late. Never into the player's head or path.
        boolean nervous = playerSeen && Grid.manhattan(head, playerHead, wrap) <= NERVES;
        if (nervous && best != null && best != rival.getDirection() && RANDOM.nextInt(100) < LATE_PERCENT) {
            Point ahead = Pathfinder.step(head, rival.getDirection(), wrap, portals);
            if (!ahead.equals(playerHead) && !ahead.equals(lane.get(0))) return rival.getDirection();
        }
        return best;
    }

    /** The foods that have been on the board for longer than the reaction time. */
    private static List<Point> noticed(List<Point> foods, int delay) {
        Map<Point, Integer> ages = new IdentityHashMap<>();
        List<Point> out = new ArrayList<>();
        for (Point f : foods) {
            int age = foodAges.getOrDefault(f, 0) + 1;
            ages.put(f, age);
            if (age > delay) out.add(f);
        }
        foodAges = ages;   // eaten foods drop out
        return out;
    }

    /** Higher when a food is near. Food the player would reach first counts for much less. */
    private static int foodValue(List<Point> foods, Set<Point> golden, int[] mine,
                                 int[] playerDist, Point next) {
        int best = 0;
        for (Point f : foods) {
            int i = Grid.index(f);
            boolean eatsNow = f.equals(next);
            if (!eatsNow && mine[i] == Pathfinder.UNREACHED) continue;

            int value = Math.max(1, FOOD_RANGE - (eatsNow ? 0 : mine[i]));
            if (golden.contains(f)) value += GOLDEN_PULL;
            if (!eatsNow && playerDist != null && playerDist[i] != Pathfinder.UNREACHED
                    && mine[i] > playerDist[i]) {
                value /= CONTESTED_DIVISOR;
            }
            best = Math.max(best, value);
        }
        return best;
    }

    private static boolean canSee(Point from, Point to, int radius, boolean wrap) {
        int dx = Grid.dx(from, to, wrap);
        int dy = Grid.dy(from, to, wrap);
        return dx * dx + dy * dy <= radius * radius;
    }
}
