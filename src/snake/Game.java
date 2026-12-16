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
    private static final int MAX_OBSTACLES = 30;
    private static final int OBSTACLE_SAFE_RADIUS = 3;   // no obstacle spawns this close to the head
    private static final int OBSTACLE_EDGE_MARGIN = 1;   // no obstacle spawns on the outermost cells of the grid
    private static final int RIVAL_LENGTH = 3;
    private static final int RIVAL_RESPAWN_TICKS = 20;   // how long a rival stays dead (if the mode respawns them)
    private static final int RIVAL_SPAWN_MIN_DIST = 6;   // a rival never spawns this close to the player
    private static final int RIVAL_SPAWN_GAP = 4;        // ...or this close to another rival
    private static final int SHRINK_WARNING_MS = 2000;   // the next wall ring flashes this long before it closes in
    private static final int MIN_ARENA = 2;              // the arena stops shrinking at this many cells per side
    private static final int PORTAL_START_PAIRS = 1;     // the Portals toggle starts with this many pairs...
    private static final int PORTAL_MAX_PAIRS = 5;       // ...and every jump adds one, up to this many (Renderer needs this many colours)
    private static final int PORTAL_EDGE_MARGIN = 1;     // portals never sit on the outermost cells
    private static final int PORTAL_MIN_SEPARATION = 8;  // the two portals of a pair are at least this far apart
    private static final int PORTAL_SAFE_RADIUS = 3;     // no portal spawns this close to the head
    private static final int PORTAL_MOVE_EVERY_FOODS = 5; // the portals jump to new cells after this many apples, and one more pair appears

    private static final int FOOD_MIN_SEPARATION = 10;   // with 2+ foods on the map, a new one spawns at least this many steps from the others (if there is room)
    private static final int GOLDEN_FOOD_PERCENT = 10;   // chance that a food which spawns is golden instead of normal
    private static final int POINTS_PER_GOLDEN_FOOD = 25;
    private static final int GOLDEN_FOOD_GROWTH = 2;     // cells the snake grows when it eats a golden food
    private static final int BAD_FOOD_PERCENT = 15;      // chance per apple eaten that a bad food appears with the new apple
    private static final int POINTS_LOST_BAD_FOOD = 15;  // eating a bad food costs this many points (the score never goes below 0)

    // The menu toggles.
    private static final int NEMESIS_RIVALS = 1;         // Nemesis: one rival that races the player for food...
    private static final int NEMESIS_FOOD = 2;           // ...and two foods on the map
    private static final int POINTS_PER_NEMESIS_KILL = 50; // the player makes the Nemesis crash or traps it

    // ---- AI skill: the numbers to change to make the snakes smarter or dumber ----

    // Nemesis (the rival that races you for food). One food step is worth 20 points to its brain.
    private static final int NEMESIS_SLOPPINESS = 30;        // 0 = exact. ~20-40 = detours, 60+ = wanders
    private static final int NEMESIS_MISTAKE_PERCENT = 12;   // chance per tick of a random safe move

    // Free For All, per slot: 0 red (smartest), 1 gold, 2 purple (dumbest). Ticks are 150 ms.
    private static final int[] BATTLE_SLOPPINESS = { 30, 60, 100 };       // noise on every move's score
    private static final int[] BATTLE_MISTAKE_PERCENT = { 10, 20, 36 };    // chance per tick of a random SAFE move
    private static final int[] BATTLE_BLUNDER_PERCENT = { 5, 10, 24 };      // chance per tick of a random move that can KILL it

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
    private int portalPairs;   // how many pairs there should be right now (0 = the Portals toggle is off)
    private boolean wrap;      // from the Wrap toggle: the grid edges are connected
    private int foodsEaten;    // by the player: decides the number of obstacles
    private int foodsSincePortalMove;
    private boolean portalMoveDue;   // the portals must move as soon as the player's body is out of them
    private Snake snake;
    private final List<DyingSnake> dyingSnakes = new ArrayList<>();
    private boolean playerAlive = true;
    private Snake[] rivals = new Snake[0];   // a slot is null while its snake is dead
    private int[] rivalRespawnTicks = new int[0];
    private int shrinkEveryMs; // snapshot taken when the game starts: changing the setting never affects a running game
    private int msToShrink;    // real milliseconds until the next shrink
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
        portalPairs = portalsOn ? PORTAL_START_PAIRS : 0;
        wrap = wrapOn;
        playerAlive = true;
        dyingSnakes.clear();
        snake = new Snake(Layout.COLS / 2, Layout.ROWS / 2, 3);
        rivals = new Snake[rivalCount];
        rivalRespawnTicks = new int[rivalCount];
        arena.setBounds(0, 0, Layout.COLS, Layout.ROWS);
        shrinkEveryMs = mode.shrinkEveryMs();
        msToShrink = shrinkEveryMs;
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
        addObstacles();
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
    public int aliveSnakes() { return (playerAlive ? 1 : 0) + aliveRivals(); }

    /** Snakes that started the game, the player included. */
    public int totalSnakes() { return 1 + rivals.length; }

    /** Whether the arena is still going to shrink. */
    public boolean canShrink() {
        return shrinkEveryMs > 0 && arena.width > MIN_ARENA && arena.height > MIN_ARENA;
    }

    /** Real milliseconds until the next shrink. */
    public int getMsToShrink() { return msToShrink; }

    public int getSecondsToShrink() {
        return (int) Math.ceil(msToShrink / 1000.0);
    }

    /** True shortly before the outer ring turns into a wall. */
    public boolean isShrinkWarning() {
        return canShrink() && msToShrink <= SHRINK_WARNING_MS;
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
        Direction hitDirection = snake.getDirection();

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
            killPlayer(hitDirection);
            return false;
        }
        if (eating) {
            growBy(snake, golden);
        }
        snake.moveTo(next);
        if (hitDirection != previous) {
            Sounds.play(Sounds.Effect.TURN);
        }

        if (eating) {
            Sounds.play(golden ? Sounds.Effect.EAT_GOLDEN : Sounds.Effect.EAT);
            foods.remove(next);
            goldenFoods.remove(next);
            scoreBoard.add(golden ? POINTS_PER_GOLDEN_FOOD : POINTS_PER_FOOD);
            foodsEaten++;
            badFoods.clear();   // the old bad food goes away with the apple, then a new one may appear
            fillFood();
            addObstacles();

            if (portalPairs > 0 && ++foodsSincePortalMove >= PORTAL_MOVE_EVERY_FOODS) {
                foodsSincePortalMove = 0;
                portalMoveDue = true;
            }
            maybeSpawnBadFood();
        }

        if (eatingBad) {
            Sounds.play(Sounds.Effect.EAT_BAD);
            badFoods.remove(next);
            scoreBoard.add(-Math.min(POINTS_LOST_BAD_FOOD, scoreBoard.getScore()));
        }

        // The portals wait until no part of the body is still on the way through one: the renderer
        // needs the portals where they were to draw that part of the body.
        if (portalMoveDue && !bodyCrossesPortal()) {
            portalMoveDue = false;
            portalPairs = Math.min(PORTAL_MAX_PAIRS, portalPairs + 1);   // one more pair every time they jump
            portals.clear();
            placePortals();
        }

        // The rivals move after the player, so they see the player's new position and never run into it.
        updateRivals();

        if (canShrink()) {
            // The countdown runs in real milliseconds: every tick takes off as long as it lasted, so the speed
            // setting (even changed from the pause screen) never changes how fast the arena closes in.
            msToShrink -= mode.tickDelay(scoreBoard.getScore());
            if (msToShrink <= 0) {
                msToShrink += shrinkEveryMs;
                arena.grow(-1, -1);

                // The player is checked first: if everybody dies on the same shrink, the player did not outlast them.
                boolean playerCrushed = isOutsideArena(snake);
                if (playerCrushed) {
                    placement = aliveRivals() + 1;
                    killPlayer(null);
                }
                for (int i = 0; i < rivals.length; i++) {
                    if (rivals[i] != null && isOutsideArena(rivals[i])) killRival(i, null);
                }
                if (playerCrushed) return false;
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
     * Adds obstacles on random free cells away from the head until there are as many as the player has
     * earned: one per food for the first EARLY_OBSTACLES foods, then one per FOODS_PER_LATE_OBSTACLE foods,
     * or the mode's starting amount if that is more. An obstacle never moves or disappears once it is placed:
     * it stays until the game ends. Runs at the start and after every apple.
     */
    private void addObstacles() {
        int earned = foodsEaten <= EARLY_OBSTACLES
                ? foodsEaten
                : EARLY_OBSTACLES + (foodsEaten - EARLY_OBSTACLES) / FOODS_PER_LATE_OBSTACLE;
        int count = Math.max(mode.startObstacles(), Math.min(MAX_OBSTACLES, earned));
        while (obstacles.size() < count) {
            if (!spawnObstacle()) break;
        }
    }

    /**
     * Puts one obstacle on a random free cell away from the head. Never on the outermost cells of the grid,
     * and never right next to a portal (it could box the exit in). Returns false if there is no room.
     */
    private boolean spawnObstacle() {
        Point head = snake.getHead();
        List<Point> candidates = new ArrayList<>();
        for (Point p : freeCells()) {
            if (isOnOuterEdge(p, OBSTACLE_EDGE_MARGIN)) continue;
            if (nextToPortal(p)) continue;
            if (chebyshev(p.x, p.y, head.x, head.y) > OBSTACLE_SAFE_RADIUS) {
                candidates.add(p);
            }
        }
        if (candidates.isEmpty()) return false;

        obstacles.add(candidates.get(random.nextInt(candidates.size())));
        return true;
    }

    /** True if p is within margin cells of the edge of the whole grid. */
    private static boolean isOnOuterEdge(Point p, int margin) {
        return p.x < margin || p.x >= Layout.COLS - margin || p.y < margin || p.y >= Layout.ROWS - margin;
    }

    /** True if p touches a portal cell (up, down, left or right). */
    private boolean nextToPortal(Point p) {
        for (Direction d : Direction.values()) {
            if (portalExit(wrapped(new Point(p.x + d.dx, p.y + d.dy))) != null) return true;
        }
        return false;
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
                awardKill(blockerOf(rivals[i]));
                killRival(i, rivals[i].getDirection());
                continue;
            }

            Snake rival = rivals[i];
            Direction previous = rival.getDirection();
            rival.setDirection(d);
            Point next = wrapped(rival.nextHead());

            // A blunder: the AI picked a direction that runs into something. It dies there.
            if (rivalCrashes(rival, next)) {
                rival.setDirection(previous);
                awardKill(snakeAt(next, rival));   // running into a body counts as a kill for its owner
                killRival(i, d);
                continue;
            }

            boolean eating = foods.remove(next);
            if (eating) {
                boolean golden = goldenFoods.remove(next);
                growBy(rival, golden);
                Sounds.play(golden ? Sounds.Effect.EAT_GOLDEN : Sounds.Effect.EAT);
            }
            rival.moveTo(next);
            if (eating) fillFood();
        }
    }

    /**
     * A kill: in last-snake-standing the killer grows, otherwise the player earns bonus points
     * for taking out the Nemesis. Does nothing if nobody gets the credit (the rival died on an obstacle or its own body).
     */
    private void awardKill(Snake killer) {
        if (killer == null) return;

        if (mode.battle()) {
            killer.grow();
        } else if (killer == snake) {
            scoreBoard.add(POINTS_PER_NEMESIS_KILL);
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

    private void killRival(int slot, Direction hitDirection) {
        if (rivals[slot] != null) {
            dyingSnakes.add(new DyingSnake(rivals[slot], slot, hitDirection));
            Sounds.play(Sounds.Effect.EXPLOSION);
        }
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
            if (!hasOpenSurroundings(p)) continue;
            if (chebyshev(c, r, head.x, head.y) <= PORTAL_SAFE_RADIUS) continue;
            if (partner != null && Math.abs(c - partner.x) + Math.abs(r - partner.y) < PORTAL_MIN_SEPARATION) continue;
            return p;
        }
        return null;
    }

    /**
     * True if all four neighbours of p are floor with no obstacle and no other portal. Whichever way the player
     * comes out of a portal, the cell in front of it is then safe, and the exit can be taken blind in fog of war.
     */
    private boolean hasOpenSurroundings(Point p) {
        for (Direction d : Direction.values()) {
            Point n = wrapped(new Point(p.x + d.dx, p.y + d.dy));
            if (!arena.contains(n) || obstacles.contains(n) || portalExit(n) != null) return false;
        }
        return true;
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

    /** A snake playing its death animation (shake, then fade out) after being removed from play. */
    public static final class DyingSnake {
        public static final int SHAKE_MS = 500;
        public static final int VANISH_MS = 500;
        public static final int DURATION_MS = SHAKE_MS + VANISH_MS;

        public final Snake snake;
        public final int rivalSlot;            // -1 for the player, >= 0 for an AI/menu snake skin slot
        public final Direction hitDirection;   // direction of the fatal impact, or null if crushed by the arena
        private final long diedAt = System.nanoTime();

        DyingSnake(Snake snake, int rivalSlot, Direction hitDirection) {
            this.snake = snake;
            this.rivalSlot = rivalSlot;
            this.hitDirection = hitDirection;
        }

        public float elapsedMs() {
            return (System.nanoTime() - diedAt) / 1_000_000f;
        }

        public boolean isFinished() {
            return elapsedMs() >= DURATION_MS;
        }

        public float alpha() {
            float elapsed = elapsedMs();
            if (elapsed <= SHAKE_MS) return 1f;
            return Math.max(0f, 1f - (elapsed - SHAKE_MS) / VANISH_MS);
        }
    }

    public boolean isPlayerAlive() { return playerAlive; }

    /** Snakes currently playing their shake-and-vanish death animation. */
    public List<DyingSnake> getDyingSnakes() {
        dyingSnakes.removeIf(DyingSnake::isFinished);
        return Collections.unmodifiableList(dyingSnakes);
    }

    /** Plays the death animation for a snake outside the main game (e.g. the menu snake). Silent on purpose. */
    public void addDyingSnake(Snake s, int rivalSlot) {
        if (s != null) dyingSnakes.add(new DyingSnake(s, rivalSlot, s.getDirection()));
    }

    private void killPlayer(Direction hitDirection) {
        if (!playerAlive) return;
        playerAlive = false;
        dyingSnakes.add(new DyingSnake(snake, -1, hitDirection));
        Sounds.play(Sounds.Effect.EXPLOSION);
    }
}
