package snake.ai;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Set;
import snake.core.Direction;
import snake.core.Grid;
import snake.core.Layout;
import snake.core.Snake;

/**
 * Free For All AI.
 *
 * The board is modelled in time: each cell has the first step at which a head may enter it
 * (bodies move away) and the last step (the ring that is about to close). One flood fill on
 * that model covers walls, tails and arena shrinks.
 *
 * Each difficulty behaves differently, in ways you can see:
 *   Very Easy - wanders around. Only the hoarder (gold) goes for apples.
 *   Easy      - heads straight at apples, even into pockets.
 *   Normal    - paths around obstacles to apples and avoids dead ends.
 *   Hard      - clears shrinks cleanly, prefers open space, and the hunter cuts ahead of you.
 *   Expert    - expects to be cut off, claims territory, and reacts faster under pressure.
 *
 * Only the hunter goes after the player. Up to Normal, it circles near the player's head
 * instead of cutting them off. The hoarder (gold) favours golden apples and clusters of food.
 * The survivor (purple) keeps away from heads and edges and doesn't fight over food.
 */
public final class BattleAI {
    private BattleAI() {}

    /** Flavour, in percent of the tier's weights. choose() adds the rest of each role. */
    public enum Personality {
        HUNTER(60, 90),
        HOARDER(160, 80),
        SURVIVOR(60, 160);

        final int food;
        final int space;

        Personality(int food, int space) {
            this.food = food;
            this.space = space;
        }
    }

    private static final class Tier {
        final int roomCap;       // free cells that look "enough"; 0 = its whole length plus margin
        final int margin;        // spare cells wanted beyond its length
        final boolean foresight; // expects enemy heads to close off space
        final boolean pathfinds; // finds food around obstacles, otherwise heads straight at it
        final int food;          // points per step closer to food
        final int territory;     // points per cell it reaches first
        final int ambush;        // hunter only: weight of cutting the player off
        final int late;          // % chance of missing a turn while nervous
        final int nerves;        // nervous when an enemy head is this many cells away

        Tier(int roomCap, int margin, boolean foresight, boolean pathfinds, int food, int territory, int ambush,
             int late, int nerves) {
            this.roomCap = roomCap;
            this.margin = margin;
            this.foresight = foresight;
            this.pathfinds = pathfinds;
            this.food = food;
            this.territory = territory;
            this.ambush = ambush;
            this.late = late;
            this.nerves = nerves;
        }
    }

    //                               cap, margin, foresight, pathfinds, food,terr, ambush, late,nerves
    private static final Tier VERY_EASY = new Tier(1,  0, false, false,  0, 0,  0, 75,  8);
    private static final Tier EASY      = new Tier(4,  0, false, false, 12, 0,  0, 40,  5);
    private static final Tier NORMAL    = new Tier(0,  0, false, true,  12, 0,  0,  0,  4);   // late is set per role below
    private static final Tier HARD      = new Tier(0,  1, false, true,   8, 0,  8, 22,  3);
    private static final Tier EXPERT    = new Tier(0,  2, true,  true,   9, 1, 13,  6,  3);

    // Normal only, per role. The late turn is what kills a snake there, and how often a snake
    // is near another head depends on its role, so one shared value is unfair.
    private static final int NORMAL_HUNTER_LATE = 22;
    private static final int NORMAL_HOARDER_LATE = 22;
    private static final int NORMAL_SURVIVOR_LATE = 38;
    private static final int NORMAL_HUNTER_NERVES = 3;

    private static final int COLS = Layout.COLS;
    private static final int NEVER = Integer.MAX_VALUE;
    private static final Direction[] DIRS = Direction.values();
    private static final Random RANDOM = new Random();

    private static final int HUNTER_WEIGHT = 130;
    private static final int CHASE_RANGE = 30;
    private static final int HARD_LOOK_AHEAD = 9;
    private static final int EXPERT_LOOK_AHEAD = 11;
    private static final int COPY_PENALTY = 120;
    private static final int STALK_DISTANCE = 4;   // how far from the player's head the hunter circles
    private static final int GOLDEN_PULL = 4;
    private static final int SHRINK_NOTICE = 8;    // ticks before a shrink to drift inwards
    private static final int HIGH_SHRINK_NOTICE = 9;
    private static final int HIGH_IGNORE_RING = 6;
    private static final int RING_PENALTY = 60;
    private static final int HIGH_RING_PENALTY = 90;
    private static final int HARD_NOSE_PENALTY = 600;   // avoids unreactable jumps onto player's next cell
    private static final int EXPERT_NOSE_PENALTY = 450;
    private static final int EXPERT_HEAD_ON_PENALTY = 250;  // a cell another head could also take
    private static final int EXPERT_TRAP_ROOM = 60;         // the hunter squeezes below this much player room
    private static final int EXPERT_TRAP_WEIGHT = 5;
    private static final int DOOMED = -1_000_000;  // the arena closes on this move
    private static final int TRAPPED = -100_000;   // not enough room
    private static final int CAN_BE_SHUT = -3_000; // enough room only if nobody closes in

    /** Null if every move is immediately fatal. others must list the player first. */
    public static Direction choose(Snake self, List<Snake> others,
                                   List<Point> foods, Set<Point> goldenFoods, Set<Point> obstacles,
                                   Rectangle arena, int ticksUntilShrink, Personality personality,
                                   int aiLevel) {
        Tier tier = tierFor(aiLevel);
        Point head = self.getHead();

        boolean beginner = tier == VERY_EASY || tier == EASY;
        boolean high = tier == HARD || tier == EXPERT;
        boolean stalker = personality == Personality.HUNTER && !high;
        int foodWeight = tier.food;
        int roomCap = tier.roomCap;
        int ambush = tier.ambush;
        int nerves = tier.nerves;
        int late = tier.late;
        if (beginner && personality == Personality.HOARDER) foodWeight = 12;
        if (beginner && personality != Personality.HOARDER) roomCap = tier == VERY_EASY ? 8 : 0;
        if (beginner && personality == Personality.SURVIVOR) late = late * 3 / 4;
        if (high && personality == Personality.SURVIVOR) late = tier == HARD ? 14 : 5;
        if (stalker) {
            ambush = tier == VERY_EASY ? 8 : 10;
            nerves = 2;   // calm near you, or it crashes while circling
        }
        if (tier == NORMAL) {
            late = personality == Personality.HUNTER ? NORMAL_HUNTER_LATE
                    : personality == Personality.HOARDER ? NORMAL_HOARDER_LATE
                    : NORMAL_SURVIVOR_LATE;
            if (stalker) nerves = NORMAL_HUNTER_NERVES;
        }

        // Step from which each cell is free, ignoring our own body.
        int[] base = new int[Grid.CELLS];
        for (int i = 0; i < Grid.CELLS; i++) {
            if (!arena.contains(i % COLS, i / COLS)) base[i] = NEVER;
        }
        for (Point p : obstacles) base[Grid.index(p)] = NEVER;
        for (Snake o : others) Pathfinder.markBody(base, o, o.getGrowPending() + 1);

        // Last step at which a head may still be on each cell.
        int[] closeAt = new int[Grid.CELLS];
        Arrays.fill(closeAt, NEVER);
        if (ticksUntilShrink != NEVER) {
            for (int i = 0; i < Grid.CELLS; i++) {
                if (onRing(arena, i % COLS, i / COLS)) closeAt[i] = ticksUntilShrink - 2;
            }
        }

        // How soon any enemy can reach each cell.
        int[] enemyBase = base;
        if (high) {
            enemyBase = base.clone();
            Pathfinder.markBody(enemyBase, self, self.getGrowPending() + 1);
        }
        int[] enemyDist = new int[Grid.CELLS];
        Arrays.fill(enemyDist, NEVER);
        boolean pressured = false;
        for (int k = 0; k < others.size(); k++) {
            Point h = others.get(k).getHead();
            int[] theirs = flood(enemyBase, closeAt, h, 0);
            for (int i = 0; i < Grid.CELLS; i++) {
                if (theirs[i] >= 0) enemyDist[i] = Math.min(enemyDist[i], theirs[i]);
            }
            if (Math.abs(h.x - head.x) + Math.abs(h.y - head.y) <= nerves) pressured = true;
        }

        int shrinkNotice = high ? HIGH_SHRINK_NOTICE : SHRINK_NOTICE;
        int ringPenalty = high ? HIGH_RING_PENALTY : RING_PENALTY;
        boolean ignoreRing = high && ticksUntilShrink <= HIGH_IGNORE_RING
                && arena.width > 2 && arena.height > 2;
        Point playerNext = null;
        if (high && !others.isEmpty()) {
            Snake you = others.get(0);
            playerNext = new Point(you.getHead().x + you.getDirection().dx,
                    you.getHead().y + you.getDirection().dy);
        }
        int jitter = tier == HARD ? 24 : tier == EXPERT ? 4 : 6;

        Direction best = null;
        int bestScore = Integer.MIN_VALUE;

        for (Direction d : DIRS) {
            if (d.isOpposite(self.getDirection())) continue;
            Point next = new Point(head.x + d.dx, head.y + d.dy);
            if (!arena.contains(next) || obstacles.contains(next) || self.hitsBody(next, false)
                    || occupied(others, next)) {
                continue;
            }

            int n = Grid.index(next);
            boolean doomed = closeAt[n] < 1;

            int growth = self.getGrowPending()
                    + (foods.contains(next) ? (goldenFoods.contains(next) ? 2 : 1) : 0);
            int[] openAt = base.clone();
            Pathfinder.markBody(openAt, self, growth);
            openAt[n] = self.length() + growth + 1;

            int[] mine = flood(openAt, closeAt, next, 1);
            int room = ignoreRing ? countInterior(mine, arena) : Pathfinder.countReached(mine);
            int length = self.length() + growth;
            int need = roomCap > 0 ? Math.min(roomCap, length) : length + tier.margin;

            int score = 0;
            if (doomed) {
                score += DOOMED;
            } else if (room < need) {
                score += TRAPPED + room * 100;
            } else if (tier.foresight) {
                int[] shut = openAt.clone();
                for (Snake o : others) blockAround(shut, o.getHead(), n);
                int[] safeFlood = flood(shut, closeAt, next, 1);
                int safeRoom = ignoreRing ? countInterior(safeFlood, arena) : Pathfinder.countReached(safeFlood);
                if (safeRoom < length) score += CAN_BE_SHUT + safeRoom * 50;
                score += Math.min(safeRoom, 30) * personality.space / 100;
            } else if (high) {
                score += Math.min(room, 20) * personality.space / 100;
            }

            if (tier.territory > 0) {
                int owned = 0;
                for (int i = 0; i < Grid.CELLS; i++) {
                    if (mine[i] >= 0 && mine[i] <= enemyDist[i]
                            && (!ignoreRing || !onRing(arena, i % COLS, i / COLS))) {
                        owned++;
                    }
                }
                int share = owned * tier.territory * personality.space / 100;
                score += personality == Personality.HOARDER ? share / 3 : share;
            }

            int foodValue = tier.pathfinds
                    ? foodScore(foods, goldenFoods, mine, enemyDist, next, personality)
                    : straightFoodScore(foods, goldenFoods, next);
            score += foodValue * foodWeight * personality.food / 100;

            if (personality == Personality.HUNTER) {
                Snake you = others.get(0);
                int gap = Math.abs(you.getHead().x - next.x) + Math.abs(you.getHead().y - next.y);
                if (stalker) {
                    score += (CHASE_RANGE - Math.abs(gap - STALK_DISTANCE)) * ambush * HUNTER_WEIGHT / 100;
                } else {
                    int minCut = tier == HARD ? 4 : 3;
                    int maxCut = tier == HARD ? HARD_LOOK_AHEAD : EXPERT_LOOK_AHEAD;
                    score += cutOffScore(you, base, mine, minCut, maxCut, tier.ambush);
                }
                if (d == you.getDirection() && gap <= 8 && copying(self, you)) score -= COPY_PENALTY;
            }
            if (personality == Personality.SURVIVOR) score += cautionScore(next, others, arena, tier);

            if (playerNext != null && next.equals(playerNext)) {
                score -= tier == HARD ? HARD_NOSE_PENALTY : EXPERT_NOSE_PENALTY;
            }

            if (tier == EXPERT) {
                // Don't gamble on a head-on. The player's straight-ahead cell is already penalised.
                if (!next.equals(playerNext)) {
                    for (Snake o : others) {
                        if (Math.abs(o.getHead().x - next.x) + Math.abs(o.getHead().y - next.y) == 1) {
                            score -= EXPERT_HEAD_ON_PENALTY;
                            break;
                        }
                    }
                }
                // Red only: prefer moves that leave the player less room.
                if (personality == Personality.HUNTER) {
                    int playerRoom = Pathfinder.countReached(flood(openAt, closeAt, others.get(0).getHead(), 0));
                    score += Math.max(0, EXPERT_TRAP_ROOM - playerRoom) * EXPERT_TRAP_WEIGHT;
                }
            }

            if (ticksUntilShrink <= shrinkNotice && onRing(arena, next.x, next.y)) {
                score -= ringPenalty * (shrinkNotice - ticksUntilShrink + 1);
            }
            if (d == self.getDirection()) score += 3;
            score += RANDOM.nextInt(jitter);   // breaks ties and softens robotic pathing

            if (score > bestScore) {
                bestScore = score;
                best = d;
            }
        }

        // The human-like mistake: turning too late. A beginner hoarder never does it past an apple.
        boolean grabbing = beginner && personality == Personality.HOARDER && best != null
                && foods.contains(new Point(head.x + best.dx, head.y + best.dy));
        if (!grabbing && pressured && (!high || best != null) && best != self.getDirection()
                && RANDOM.nextInt(100) < late && canKeepGoing(self, others, closeAt)) {
            return self.getDirection();
        }
        return best;
    }

    /**
     * A late turn may hit a wall, a rock or a body, but never a head (that would also kill the
     * other snake, possibly the player) and never the closing ring (that would be bad luck,
     * not something an opponent forced).
     */
    private static boolean canKeepGoing(Snake self, List<Snake> others, int[] closeAt) {
        Point next = new Point(self.getHead().x + self.getDirection().dx,
                self.getHead().y + self.getDirection().dy);
        for (Snake o : others) {
            if (o.getHead().equals(next)) return false;
        }
        boolean onBoard = next.x >= 0 && next.x < COLS && next.y >= 0 && next.y < Layout.ROWS;
        return !onBoard || closeAt[Grid.index(next)] >= 1;
    }

    private static Tier tierFor(int aiLevel) {
        if (aiLevel <= 1) return VERY_EASY;
        if (aiLevel == 2) return EASY;
        if (aiLevel == 3) return NORMAL;
        if (aiLevel == 4) return HARD;
        return EXPERT;
    }

    /** Higher when a food is near. Each role treats contested food differently. */
    private static int foodScore(List<Point> foods, Set<Point> golden, int[] mine,
                                 int[] enemyDist, Point next, Personality personality) {
        boolean hoarder = personality == Personality.HOARDER;
        int best = 0;
        for (Point f : foods) {
            int i = Grid.index(f);
            boolean eatsNow = f.equals(next);
            if (!eatsNow && mine[i] < 0) continue;
            int value = CHASE_RANGE - (eatsNow ? 0 : mine[i]);
            if (golden.contains(f)) value += hoarder ? 2 * GOLDEN_PULL : GOLDEN_PULL;
            if (hoarder) value += 2 * Math.min(3, neighbours(foods, f));
            if (!eatsNow && mine[i] > enemyDist[i]) {
                if (personality == Personality.SURVIVOR) value = 0;   // not worth a fight
                else value /= 3;
            }
            best = Math.max(best, value);
        }
        return best;
    }

    /** Other foods close to this one: a dead snake leaves a whole trail. */
    private static int neighbours(List<Point> foods, Point f) {
        int n = 0;
        for (Point o : foods) {
            if (!o.equals(f) && Math.abs(o.x - f.x) + Math.abs(o.y - f.y) <= 4) n++;
        }
        return n;
    }

    /** The naive version: distance as the crow flies, so it walks into pockets and behind rocks. */
    private static int straightFoodScore(List<Point> foods, Set<Point> golden, Point next) {
        int best = 0;
        for (Point f : foods) {
            int distance = Math.abs(f.x - next.x) + Math.abs(f.y - next.y);
            int value = CHASE_RANGE - distance + (golden.contains(f) ? GOLDEN_PULL : 0);
            best = Math.max(best, value);
        }
        return best;
    }

    /**
     * Higher the sooner we can get onto the player's path (starting minCut cells ahead so the
     * player has time to react). If we can't intercept, a low score for heading to where their
     * straight run ends.
     */
    private static int cutOffScore(Snake player, int[] base, int[] mine,
                                   int minCut, int maxCut, int ambush) {
        Point head = player.getHead();
        Direction d = player.getDirection();
        int end = -1;
        for (int k = 1; ; k++) {
            int x = head.x + d.dx * k;
            int y = head.y + d.dy * k;
            if (x < 0 || x >= COLS || y < 0 || y >= Layout.ROWS) break;
            int cell = y * COLS + x;
            if (k < base[cell]) break;
            end = cell;
            if (k >= minCut && k <= maxCut && mine[end] >= 0 && mine[end] <= k) {
                return (CHASE_RANGE - k) * ambush * HUNTER_WEIGHT / 100
                        + Math.max(0, maxCut - mine[end]) / 2;
            }
        }
        int fallback = end >= 0 && mine[end] >= 0 ? Math.max(0, 14 - mine[end]) : 0;
        return fallback * ambush * HUNTER_WEIGHT / 100;
    }

    /** True if our last two steps matched the player's, on the same tick or one tick behind. */
    private static boolean copying(Snake self, Snake player) {
        List<Point> a = self.cells();
        List<Point> b = player.cells();
        return sameSteps(a, b, 0) || sameSteps(a, b, 1);
    }

    private static boolean sameSteps(List<Point> a, List<Point> b, int skip) {
        if (a.size() < 3 || b.size() < 3 + skip) return false;
        for (int i = 0; i < 2; i++) {
            int j = i + skip;
            if (a.get(i).x - a.get(i + 1).x != b.get(j).x - b.get(j + 1).x
                    || a.get(i).y - a.get(i + 1).y != b.get(j).y - b.get(j + 1).y) return false;
        }
        return true;
    }

    /** The survivor keeps away from every head and from the edges, where the arena closes. */
    private static int cautionScore(Point next, List<Snake> others, Rectangle arena, Tier tier) {
        int unit = tier == VERY_EASY ? 4 : tier == EASY ? 6 : tier == NORMAL ? 10 : tier == HARD ? 10 : 11;
        int edge = Math.min(Math.min(next.x - arena.x, arena.x + arena.width - 1 - next.x),
                Math.min(next.y - arena.y, arena.y + arena.height - 1 - next.y));
        int score = unit * Math.max(0, Math.min(edge, 4));
        for (Snake o : others) {
            int gap = Math.abs(o.getHead().x - next.x) + Math.abs(o.getHead().y - next.y);
            if (gap <= 1) score -= 8 * unit;
            else if (gap == 2) score -= 4 * unit;
            else if (gap == 3) score -= unit;
        }
        return score;
    }

    /** Arrival step of every cell reachable from start, -1 elsewhere. */
    private static int[] flood(int[] openAt, int[] closeAt, Point start, int startStep) {
        int[] dist = new int[Grid.CELLS];
        Arrays.fill(dist, -1);
        int[] queue = new int[Grid.CELLS];
        int s = Grid.index(start);
        dist[s] = startStep;
        queue[0] = s;
        int tail = 1;
        for (int i = 0; i < tail; i++) {
            int cur = queue[i];
            int x = cur % COLS;
            int y = cur / COLS;
            int step = dist[cur] + 1;
            for (Direction d : DIRS) {
                int nx = x + d.dx;
                int ny = y + d.dy;
                if (nx < 0 || nx >= COLS || ny < 0 || ny >= Layout.ROWS) continue;
                int n = ny * COLS + nx;
                if (dist[n] >= 0 || step < openAt[n] || step > closeAt[n]) continue;
                dist[n] = step;
                queue[tail++] = n;
            }
        }
        return dist;
    }

    /** Assumes an enemy may take any cell beside its head. */
    private static void blockAround(int[] openAt, Point head, int keep) {
        for (Direction d : DIRS) {
            int x = head.x + d.dx;
            int y = head.y + d.dy;
            if (x < 0 || x >= COLS || y < 0 || y >= Layout.ROWS) continue;
            int i = y * COLS + x;
            if (i != keep) openAt[i] = Math.max(openAt[i], 8);
        }
    }

    private static boolean occupied(List<Snake> snakes, Point p) {
        for (Snake s : snakes) {
            if (s.occupies(p)) return true;
        }
        return false;
    }

    private static int countInterior(int[] dist, Rectangle arena) {
        int n = 0;
        for (int i = 0; i < Grid.CELLS; i++) {
            if (dist[i] >= 0 && !onRing(arena, i % COLS, i / COLS)) n++;
        }
        return n;
    }

    private static boolean onRing(Rectangle a, int x, int y) {
        return a.contains(x, y)
                && (x == a.x || x == a.x + a.width - 1 || y == a.y || y == a.y + a.height - 1);
    }
}
