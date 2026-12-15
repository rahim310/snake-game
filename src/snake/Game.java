package snake;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class Game {

    private static final int POINTS_PER_FOOD = 10;
    private static final int MAX_BUFFERED_MOVES = 2;
    private static final int EARLY_OBSTACLES = 10;       // each of the first 10 foods eaten adds one obstacle...
    private static final int FOODS_PER_LATE_OBSTACLE = 2; // ...after that it takes this many foods for one more
    private static final int MAX_OBSTACLES = 25;
    private static final int OBSTACLE_SAFE_RADIUS = 3;   // no obstacle spawns this close to the head
    private static final int RIVAL_LENGTH = 3;
    private static final int RIVAL_RESPAWN_TICKS = 20;   // how long a rival stays dead (if the mode respawns them)
    private static final int RIVAL_SPAWN_MIN_DIST = 6;   // a rival never spawns this close to the player
    private static final int RIVAL_SPAWN_GAP = 4;        // ...or this close to another rival
    private static final int SHRINK_WARNING_TICKS = 12;  // the next wall ring flashes this long before it closes in
    private static final int MIN_ARENA = 2;              // the arena stops shrinking at this many cells per side
    private static final int PORTAL_EDGE_MARGIN = 1;     // portals never sit on the outermost cells
    private static final int PORTAL_MIN_SEPARATION = 8;  // the two portals of a pair are at least this far apart
    private static final int PORTAL_SAFE_RADIUS = 3;     // no portal spawns this close to the head
    private static final int PORTAL_MOVE_EVERY_FOODS = 5; // the portals jump to new cells after this many apples

    private static final int FOOD_MIN_SEPARATION = 10;   // with 2+ foods on the map, a new one spawns at least this many steps from the others (if there is room)
    private static final int GOLDEN_FOOD_PERCENT = 10;   // chance that a food which spawns is golden instead of normal
    private static final int POINTS_PER_GOLDEN_FOOD = 25;
    private static final int GOLDEN_FOOD_GROWTH = 2;     // cells the snake grows when it eats a golden food
    private static final int BAD_FOOD_PERCENT = 15;      // chance per apple eaten that a bad food appears with the new apple
    private static final int POINTS_LOST_BAD_FOOD = 15;  // eating a bad food costs this many points (the score never goes below 0)

    // The menu toggles.
    private static final int NEMESIS_RIVALS = 1;         // Nemesis: one rival that races the player for food...
    private static final int NEMESIS_FOOD = 2;           // ...and two foods on the map
    private static final int PORTAL_PAIRS = 2;           // Portals: this many pairs

    // ---- AI skill: the numbers to change to make the snakes smarter or dumber ----

    // Nemesis (the rival that races you for food). One food step is worth 20 points to its brain.
    private static final int NEMESIS_SLOPPINESS = 30;        // 0 = exact. ~20-40 = detours, 60+ = wanders
    private static final int NEMESIS_MISTAKE_PERCENT = 12;   // chance per tick of a random safe move

    // Free For All, per slot: 0 red (smartest), 1 gold, 2 purple (dumbest). Ticks are 150 ms.
    private static final int[] BATTLE_SLOPPINESS = { 40, 70, 100 };       // noise on every move's score
    private static final int[] BATTLE_MISTAKE_PERCENT = { 12, 24, 36 };    // chance per tick of a random SAFE move
    private static final int[] BATTLE_BLUNDER_PERCENT = { 6, 12, 24 };      // chance per tick of a random move that can KILL it

    private final ScoreBoard scoreBoard = new ScoreBoard();
    private final Deque<Direction> inputQueue = new ArrayDeque<>();
    private final Set<Point> obstacles = new HashSet<>();
    private final List<Point> foods = new ArrayList<>();          // every food on the map, golden ones included
    private final Set<Point> goldenFoods = new HashSet<>();       // the cells in foods that are golden
    private final List<Point> badFoods = new ArrayList<>();
    private final List<Point[]> portals = new ArrayList<>();
    private final Rectangle arena = new Rectangle();   // the cells that are still floor, in grid coordinates
    private final Random random = new Random();

    private GameMode mode;
    private int foodCount;     // the mode's food count, raised by the Nemesis toggle
    private int portalPairs;   // from the Portals toggle
    private boolean wrap;      // from the Wrap toggle: the grid edges are connected
    private int foodsEaten;    // by the player: decides the number of obstacles
    private int foodsSincePortalMove;
    private boolean portalMoveDue;   // the portals must move as soon as the player's body is out of them
    private Snake snake;
    private Snake[] rivals = new Snake[0];   // a slot is null while its snake is dead
    private int[] rivalRespawnTicks = new int[0];
    private int ticksToShrink;
    private boolean won;
    private int placement;

    public Game() {
        reset(GameModes.ALL.get(0), new Options());
    }

    /** Starts a new game in the given mode. The toggles in options are ignored by modes that do not accept them. */
    public void reset(GameMode mode, Options options) {
        this.mode = mode;

        boolean nemesis = mode.acceptsToggles() && options.isNemesis();
        boolean portalsOn = mode.acceptsToggles() && options.isPortals();
        boolean wrapOn = mode.acceptsToggles() && options.isWrap();
        int rivalCount = mode.rivalCount() + (nemesis ? NEMESIS_RIVALS : 0);
        foodCount = nemesis ? Math.max(mode.foodCount(), NEMESIS_FOOD) : mode.foodCount();
        portalPairs = portalsOn ? PORTAL_PAIRS : 0;
        wrap = wrapOn;

        snake = new Snake(Layout.COLS / 2, Layout.ROWS / 2, 3);
        rivals = new Snake[rivalCount];
        rivalRespawnTicks = new int[rivalCount];
        arena.setBounds(0, 0, Layout.COLS, Layout.ROWS);
        ticksToShrink = mode.shrinkEveryTicks();
        won = false;
        placement = 0;
        foodsEaten = 0;
        foodsSincePortalMove = 0;
        portalMoveDue = false;
        inputQueue.clear();
        obstacles.clear();
        foods.clear();
        goldenFoods.clear();
        badFoods.clear();
        portals.clear();

        // Every mode and toggle combination keeps its own best score.
        scoreBoard.reset(mode.id() + (nemesis ? "+nemesis" : "") + (portalsOn ? "+portals" : "")
                + (wrapOn ? "+wrap" : ""));

        placePortals();
        refreshObstacles();
        for (int i = 0; i < rivals.length; i++) spawnRival(i);
        fillFood();
    }

    public GameMode getMode() { return mode; }

    /** True if the grid edges are connected (Wrap toggle): the renderer needs it to draw snakes across an edge. */
    public boolean isWrap() { return wrap; }

    public Snake getSnake() { return snake; }

    /** Number of AI slots in this game. */
    public int getRivalSlots() { return rivals.length; }

    /** The AI snake in this slot, or null if it is dead right now. */
    public Snake getRival(int slot) { return rivals[slot]; }

    public List<Point> getFoods() { return Collections.unmodifiableList(foods); }

    /** The foods that are golden (a subset of getFoods()): worth more points and they grow the snake twice. */
    public Set<Point> getGoldenFoods() { return Collections.unmodifiableSet(goldenFoods); }

    /** Bad foods: eating one costs points. There is at most one at a time, and it goes away with the next apple. */
    public List<Point> getBadFoods() { return Collections.unmodifiableList(badFoods); }

    public Set<Point> getObstacles() { return Collections.unmodifiableSet(obstacles); }

    /** Each entry is the two cells of one portal pair. */
    public List<Point[]> getPortals() { return Collections.unmodifiableList(portals); }

    /** The cells that are still floor. Everything else inside the grid is a wall. */
    public Rectangle getArena() { return new Rectangle(arena); }

    public ScoreBoard getScoreBoard() { return scoreBoard; }

    /** True if the last update() ended the game because the player is the last snake alive. */
    public boolean hasWon() { return won; }

    /** The player's final position, 1 = best. Only meaningful once the player died. */
    public int getPlacement() { return placement; }

    /** Snakes still alive, the player included. */
    public int aliveSnakes() { return 1 + aliveRivals(); }

    /** Snakes that started the game, the player included. */
    public int totalSnakes() { return 1 + rivals.length; }

    /** Whether the arena is still going to shrink. */
    public boolean canShrink() {
        return mode.shrinkEveryTicks() > 0 && arena.width > MIN_ARENA && arena.height > MIN_ARENA;
    }

    public int getTicksToShrink() { return ticksToShrink; }

    public int getSecondsToShrink() {
        return (int) Math.ceil(ticksToShrink * mode.tickDelay(0) / 1000.0);
    }

    /** True shortly before the outer ring turns into a wall. */
    public boolean isShrinkWarning() {
        return canShrink() && ticksToShrink <= SHRINK_WARNING_TICKS;
    }

    public void queueDirection(Direction d) {
        if (d == null || inputQueue.size() >= MAX_BUFFERED_MOVES) return;

        Direction reference = inputQueue.isEmpty() ? snake.getDirection() : inputQueue.peekLast();
        if (d == reference || d.isOpposite(reference)) return;

        inputQueue.addLast(d);
    }

    /** Advances the game one tick. Returns false when it is over: check hasWon() to see how. */
    public boolean update() {
        Direction previous = snake.getDirection();
        if (!inputQueue.isEmpty()) {
            snake.setDirection(inputQueue.pollFirst());
        }

        Point next = wrapped(snake.nextHead());
        Point exit = portalExit(next);
        if (exit != null) next = exit;   // the head comes out of the other portal
        boolean eating = foods.contains(next);
        boolean golden = eating && goldenFoods.contains(next);
        boolean eatingBad = badFoods.contains(next);

        if (!arena.contains(next) || hitsRival(next) || obstacles.contains(next) || snake.hitsBody(next, eating)) {
            // A fatal turn never happens on screen: keep the head facing the way the body goes,
            // otherwise it is drawn rotated on top of a straight body.
            snake.setDirection(previous);
            placement = aliveRivals() + 1;
            return false;
        }

        if (eating) {
            growBy(snake, golden);
        }
        snake.moveTo(next);

        if (eating) {
            foods.remove(next);
            goldenFoods.remove(next);
            scoreBoard.add(golden ? POINTS_PER_GOLDEN_FOOD : POINTS_PER_FOOD);
            foodsEaten++;
            badFoods.clear();   // the old bad food goes away with the apple, then a new one may appear
            fillFood();
            refreshObstacles();

            if (portalPairs > 0 && ++foodsSincePortalMove >= PORTAL_MOVE_EVERY_FOODS) {
                foodsSincePortalMove = 0;
                portalMoveDue = true;
            }
            maybeSpawnBadFood();
        }

        if (eatingBad) {
            badFoods.remove(next);
            scoreBoard.add(-Math.min(POINTS_LOST_BAD_FOOD, scoreBoard.getScore()));
        }

        // The portals wait until no part of the body is still on the way through one: the renderer
        // needs the portals where they were to draw that part of the body.
        if (portalMoveDue && !bodyCrossesPortal()) {
            portalMoveDue = false;
            portals.clear();
            placePortals();
        }

        // The rivals move after the player, so they see the player's new position and never run into it.
        updateRivals();

        if (canShrink() && --ticksToShrink <= 0) {
            ticksToShrink = mode.shrinkEveryTicks();
            arena.grow(-1, -1);

            // The player is checked first: if everybody dies on the same shrink, the player did not outlast them.
            if (isOutsideArena(snake)) {
                placement = aliveRivals() + 1;
                return false;
            }
            for (int i = 0; i < rivals.length; i++) {
                if (rivals[i] != null && isOutsideArena(rivals[i])) killRival(i);
            }
        }

        if (mode.battle() && rivals.length > 0 && aliveRivals() == 0) {
            won = true;
            return false;
        }

        return foodCount == 0 || !foods.isEmpty();
    }

    /** Makes the snake grow for the food it just ate: one cell, or GOLDEN_FOOD_GROWTH for a golden one. */
    private void growBy(Snake s, boolean golden) {
        int cells = golden ? GOLDEN_FOOD_GROWTH : 1;
        for (int i = 0; i < cells; i++) s.grow();
    }

    /**
     * Rebuilds the obstacles on random free cells away from the head. One per food for the first
     * EARLY_OBSTACLES foods, then one per FOODS_PER_LATE_OBSTACLE foods, or the mode's starting
     * amount if that is more. Runs at the start and after every apple.
     */
    private void refreshObstacles() {
        obstacles.clear();

        int earned = foodsEaten <= EARLY_OBSTACLES
                ? foodsEaten
                : EARLY_OBSTACLES + (foodsEaten - EARLY_OBSTACLES) / FOODS_PER_LATE_OBSTACLE;
        int count = Math.max(mode.startObstacles(), Math.min(MAX_OBSTACLES, earned));
        for (int i = 0; i < count; i++) {
            if (!spawnObstacle()) break;
        }
    }

    /** Puts one obstacle on a random free cell away from the head. Returns false if there is no room. */
    private boolean spawnObstacle() {
        Point head = snake.getHead();
        List<Point> candidates = new ArrayList<>();
        for (Point p : freeCells()) {
            int dist = chebyshev(p.x, p.y, head.x, head.y);
            if (dist > OBSTACLE_SAFE_RADIUS) {
                candidates.add(p);
            }
        }
        if (candidates.isEmpty()) return false;

        obstacles.add(candidates.get(random.nextInt(candidates.size())));
        return true;
    }

    /** With a small chance, puts a bad food on a completely random free cell. */
    private void maybeSpawnBadFood() {
        if (random.nextInt(100) >= BAD_FOOD_PERCENT) return;

        List<Point> free = freeCells();
        if (!free.isEmpty()) {
            badFoods.add(free.get(random.nextInt(free.size())));
        }
    }

    private void updateRivals() {
        for (int i = 0; i < rivals.length; i++) {
            if (rivals[i] == null) {
                if (mode.rivalsRespawn() && --rivalRespawnTicks[i] <= 0 && !spawnRival(i)) {
                    rivalRespawnTicks[i] = 1;   // no room right now, try again next tick
                }
                continue;
            }

            Direction d = chooseRivalMove(i);
            if (d == null) {             // trapped: dies (and maybe comes back later)
                if (mode.battle()) {
                    Snake killer = blockerOf(rivals[i]);
                    if (killer != null) killer.grow();   // a kill makes the killer one longer
                }
                killRival(i);
                continue;
            }

            Snake rival = rivals[i];
            rival.setDirection(d);
            Point next = wrapped(rival.nextHead());

            // A blunder: the AI picked a direction that runs into something. It dies there.
            if (rivalCrashes(rival, next)) {
                if (mode.battle()) {
                    Snake killer = snakeAt(next, rival);
                    if (killer != null) killer.grow();   // running into a body counts as a kill for its owner
                }
                killRival(i);
                continue;
            }

            boolean eating = foods.remove(next);
            if (eating) growBy(rival, goldenFoods.remove(next));
            rival.moveTo(next);
            if (eating) fillFood();
        }
    }

    /** True if the rival would die by moving its head onto next. Its own tail does not count: it moves away. */
    private boolean rivalCrashes(Snake rival, Point next) {
        return !arena.contains(next) || obstacles.contains(next)
                || snakeAt(next, rival) != null || rival.hitsBody(next, false);
    }

    /** Another snake (the player or a living rival, not except) that has a body cell on p, or null. */
    private Snake snakeAt(Point p, Snake except) {
        if (snake != except && snake.occupies(p)) return snake;
        for (Snake r : rivals) {
            if (r != null && r != except && r.occupies(p)) return r;
        }
        return null;
    }

    /** The snake whose body sits next to the victim's head and blocks it: the one that gets the kill. */
    private Snake blockerOf(Snake victim) {
        Point head = victim.getHead();
        for (Direction d : Direction.values()) {
            if (d.isOpposite(victim.getDirection())) continue;

            Point p = wrapped(new Point(head.x + d.dx, head.y + d.dy));
            if (snake.occupies(p)) return snake;
            for (Snake r : rivals) {
                if (r != null && r != victim && r.occupies(p)) return r;
            }
        }
        return null;
    }

    private Direction chooseRivalMove(int slot) {
        Snake rival = rivals[slot];
        Set<Point> blocked = blockedForRivals();
        if (mode.battle()) {
            List<Snake> others = new ArrayList<>();
            others.add(snake);
            for (int j = 0; j < rivals.length; j++) {
                if (j != slot && rivals[j] != null) others.add(rivals[j]);
            }
            int skill = slot % BATTLE_SLOPPINESS.length;
            return BattleAI.choose(rival, others, blocked, arena, canShrink(),
                    BATTLE_SLOPPINESS[skill], BATTLE_MISTAKE_PERCENT[skill], BATTLE_BLUNDER_PERCENT[skill]);
        }
        // Races the player for food. In fog of war it only sees as far as the player does.
        return RivalAI.choose(rival, snake, foods, blocked,
                NEMESIS_SLOPPINESS, NEMESIS_MISTAKE_PERCENT, mode.fogRadius(), wrap);
    }

    /** What the AI snakes treat as solid: the obstacles, the bad foods, and the portals (only the player can use those). */
    private Set<Point> blockedForRivals() {
        if (portals.isEmpty() && badFoods.isEmpty()) return obstacles;

        Set<Point> blocked = new HashSet<>(obstacles);
        blocked.addAll(badFoods);
        for (Point[] pair : portals) {
            blocked.add(pair[0]);
            blocked.add(pair[1]);
        }
        return blocked;
    }

    private void killRival(int slot) {
        rivals[slot] = null;
        rivalRespawnTicks[slot] = RIVAL_RESPAWN_TICKS;
    }

    private int aliveRivals() {
        int n = 0;
        for (Snake r : rivals) {
            if (r != null) n++;
        }
        return n;
    }

    private boolean hitsRival(Point p) {
        for (Snake r : rivals) {
            if (r != null && r.occupies(p)) return true;
        }
        return false;
    }

    private boolean isOutsideArena(Snake s) {
        for (Point p : s.getBody()) {
            if (!arena.contains(p)) return true;
        }
        return false;
    }

    /** Puts a new rival in the slot: anywhere free, facing the middle of the arena, away from the others. */
    private boolean spawnRival(int slot) {
        Point playerHead = snake.getHead();
        for (int attempt = 0; attempt < 200; attempt++) {
            int c = arena.x + random.nextInt(arena.width);
            int r = arena.y + random.nextInt(arena.height);
            Direction facing = towardCenter(c, r);

            boolean ok = true;
            for (int i = 0; i < RIVAL_LENGTH && ok; i++) {
                ok = isFree(new Point(c - i * facing.dx, r - i * facing.dy));
            }
            if (!ok || chebyshev(c, r, playerHead.x, playerHead.y) <= RIVAL_SPAWN_MIN_DIST) continue;

            for (Snake other : rivals) {
                if (other != null && chebyshev(c, r, other.getHead().x, other.getHead().y) <= RIVAL_SPAWN_GAP) {
                    ok = false;
                    break;
                }
            }
            if (ok) {
                rivals[slot] = new Snake(c, r, RIVAL_LENGTH, facing);
                return true;
            }
        }
        return false;
    }

    private Direction towardCenter(int c, int r) {
        int dx = (2 * arena.x + arena.width) - (2 * c + 1);    // twice the offset to the arena centre
        int dy = (2 * arena.y + arena.height) - (2 * r + 1);
        if (Math.abs(dx) >= Math.abs(dy)) return dx >= 0 ? Direction.RIGHT : Direction.LEFT;
        return dy >= 0 ? Direction.DOWN : Direction.UP;
    }

    /** Chessboard distance between two cells. With wrap, going around the edge counts if it is shorter. */
    private int chebyshev(int x1, int y1, int x2, int y2) {
        int dx = Math.abs(x1 - x2);
        int dy = Math.abs(y1 - y2);
        if (wrap) {
            dx = Math.min(dx, Layout.COLS - dx);
            dy = Math.min(dy, Layout.ROWS - dy);
        }
        return Math.max(dx, dy);
    }

    /** Number of steps between two cells if nothing was in the way. With wrap, going around the edge counts if it is shorter. */
    private int steps(Point a, Point b) {
        int dx = Math.abs(a.x - b.x);
        int dy = Math.abs(a.y - b.y);
        if (wrap) {
            dx = Math.min(dx, Layout.COLS - dx);
            dy = Math.min(dy, Layout.ROWS - dy);
        }
        return dx + dy;
    }

    /** Where a head stepping onto p really ends up: with wrap, past one edge means in on the opposite one. */
    private Point wrapped(Point p) {
        if (!wrap) return p;
        return new Point(Math.floorMod(p.x, Layout.COLS), Math.floorMod(p.y, Layout.ROWS));
    }

    /** Places the portal pairs. Both cells of a pair are far apart and away from the head. */
    private void placePortals() {
        for (int pair = 0; pair < portalPairs; pair++) {
            Point a = randomPortalCell(null);
            Point b = a == null ? null : randomPortalCell(a);
            if (a != null && b != null) {
                portals.add(new Point[] { a, b });
            }
        }
    }

    private Point randomPortalCell(Point partner) {
        Point head = snake.getHead();
        for (int attempt = 0; attempt < 200; attempt++) {
            int c = PORTAL_EDGE_MARGIN + random.nextInt(Layout.COLS - 2 * PORTAL_EDGE_MARGIN);
            int r = PORTAL_EDGE_MARGIN + random.nextInt(Layout.ROWS - 2 * PORTAL_EDGE_MARGIN);
            Point p = new Point(c, r);

            if (!isFree(p)) continue;
            if (chebyshev(c, r, head.x, head.y) <= PORTAL_SAFE_RADIUS) continue;
            if (partner != null && Math.abs(c - partner.x) + Math.abs(r - partner.y) < PORTAL_MIN_SEPARATION) continue;
            return p;
        }
        return null;
    }

    /** The other end of the portal on p, or null if p is not a portal. */
    private Point portalExit(Point p) {
        for (Point[] pair : portals) {
            if (pair[0].equals(p)) return pair[1];
            if (pair[1].equals(p)) return pair[0];
        }
        return null;
    }

    /** True while the player's body has a jump in it: some part of it went through a portal and has not come out yet. */
    private boolean bodyCrossesPortal() {
        Point previous = null;
        for (Point p : snake.getBody()) {
            if (previous != null && steps(previous, p) != 1) return true;
            previous = p;
        }
        // The tail is still drawn gliding out of the portal for one more step.
        Point oldTail = snake.getPreviousTail();
        return oldTail != null && steps(previous, oldTail) > 1;
    }

    /** Tops the map up to the food count. Each new food has a small chance to be golden. */
    private void fillFood() {
        while (foods.size() < foodCount) {
            List<Point> free = freeCells();
            if (free.isEmpty()) return;

            Point cell = pickFoodCell(free);
            foods.add(cell);
            if (random.nextInt(100) < GOLDEN_FOOD_PERCENT) goldenFoods.add(cell);
        }
    }

    /**
     * A random free cell that is at least FOOD_MIN_SEPARATION steps from every food already on the map.
     * If no cell is that far, the one that is farthest from the nearest food.
     */
    private Point pickFoodCell(List<Point> free) {
        if (foods.isEmpty()) return free.get(random.nextInt(free.size()));

        List<Point> far = new ArrayList<>();
        Point farthest = null;
        int farthestDist = -1;
        for (Point p : free) {
            int nearest = Integer.MAX_VALUE;
            for (Point f : foods) {
                nearest = Math.min(nearest, steps(p, f));
            }
            if (nearest >= FOOD_MIN_SEPARATION) far.add(p);
            if (nearest > farthestDist) {
                farthestDist = nearest;
                farthest = p;
            }
        }
        return far.isEmpty() ? farthest : far.get(random.nextInt(far.size()));
    }

    private boolean isFree(Point p) {
        if (!arena.contains(p)) return false;
        if (snake.occupies(p) || obstacles.contains(p) || foods.contains(p) || badFoods.contains(p)
                || portalExit(p) != null) return false;
        for (Snake r : rivals) {
            if (r != null && r.occupies(p)) return false;
        }
        return true;
    }

    private List<Point> freeCells() {
        List<Point> free = new ArrayList<>();
        for (int c = 0; c < Layout.COLS; c++) {
            for (int r = 0; r < Layout.ROWS; r++) {
                Point p = new Point(c, r);
                if (isFree(p)) {
                    free.add(p);
                }
            }
        }
        return free;
    }
}
