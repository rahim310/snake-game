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

    // Last-snake-standing AI skill per slot: 0 red (smartest), 1 gold, 2 purple (dumbest).
    private static final int[] BATTLE_SLOPPINESS = { 4, 10, 16 };        // random noise on every move's score
    private static final int[] BATTLE_MISTAKE_PERCENT = { 4, 12, 22 };   // chance per tick of a random move

    private final ScoreBoard scoreBoard = new ScoreBoard();
    private final Deque<Direction> inputQueue = new ArrayDeque<>();
    private final Set<Point> obstacles = new HashSet<>();
    private final List<Point> foods = new ArrayList<>();
    private final List<Point[]> portals = new ArrayList<>();
    private final Rectangle arena = new Rectangle();   // the cells that are still floor, in grid coordinates
    private final Random random = new Random();

    private GameMode mode;
    private Snake snake;
    private Snake[] rivals = new Snake[0];   // a slot is null while its snake is dead
    private int[] rivalRespawnTicks = new int[0];
    private int ticksToShrink;
    private boolean won;
    private int placement;

    public Game() {
        reset(GameModes.ALL.get(0));
    }

    public void reset(GameMode mode) {
        this.mode = mode;
        snake = new Snake(Layout.COLS / 2, Layout.ROWS / 2, 3);
        rivals = new Snake[mode.rivalCount()];
        rivalRespawnTicks = new int[mode.rivalCount()];
        arena.setBounds(0, 0, Layout.COLS, Layout.ROWS);
        ticksToShrink = mode.shrinkEveryTicks();
        won = false;
        placement = 0;
        inputQueue.clear();
        obstacles.clear();
        foods.clear();
        portals.clear();
        scoreBoard.reset(mode);

        placePortals();
        for (int i = 0; i < rivals.length; i++) spawnRival(i);
        fillFood();
    }

    public GameMode getMode() { return mode; }

    public Snake getSnake() { return snake; }

    /** Number of AI slots in this mode. */
    public int getRivalSlots() { return rivals.length; }

    /** The AI snake in this slot, or null if it is dead right now. */
    public Snake getRival(int slot) { return rivals[slot]; }

    public List<Point> getFoods() { return Collections.unmodifiableList(foods); }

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

        Point next = snake.nextHead();
        Point exit = portalExit(next);
        if (exit != null) next = exit;   // the head comes out of the other portal
        boolean eating = foods.contains(next);

        if (!arena.contains(next) || hitsRival(next) || obstacles.contains(next) || snake.hitsBody(next, eating)) {
            // A fatal turn never happens on screen: keep the head facing the way the body goes,
            // otherwise it is drawn rotated on top of a straight body.
            snake.setDirection(previous);
            placement = aliveRivals() + 1;
            return false;
        }

        if (eating) {
            snake.grow();
        }
        snake.moveTo(next);

        if (eating) {
            foods.remove(next);
            scoreBoard.add(POINTS_PER_FOOD);
            fillFood();
            mode.onFoodEaten(this);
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

        return mode.foodCount() == 0 || !foods.isEmpty();
    }

    public void clearObstacles() {
        obstacles.clear();
    }

    /** Puts one obstacle on a random free cell away from the head. Returns false if there is no room. */
    public boolean spawnObstacle() {
        Point head = snake.getHead();
        List<Point> candidates = new ArrayList<>();
        for (Point p : freeCells()) {
            int dist = Math.max(Math.abs(p.x - head.x), Math.abs(p.y - head.y));
            if (dist > OBSTACLE_SAFE_RADIUS) {
                candidates.add(p);
            }
        }
        if (candidates.isEmpty()) return false;

        obstacles.add(candidates.get(random.nextInt(candidates.size())));
        return true;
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
            boolean eating = foods.remove(rival.nextHead());
            if (eating) rival.grow();
            rival.move();
            if (eating) fillFood();
        }
    }

    /** The snake whose body sits next to the victim's head and blocks it: the one that gets the kill. */
    private Snake blockerOf(Snake victim) {
        Point head = victim.getHead();
        for (Direction d : Direction.values()) {
            if (d.isOpposite(victim.getDirection())) continue;

            Point p = new Point(head.x + d.dx, head.y + d.dy);
            if (snake.occupies(p)) return snake;
            for (Snake r : rivals) {
                if (r != null && r != victim && r.occupies(p)) return r;
            }
        }
        return null;
    }

    private Direction chooseRivalMove(int slot) {
        Snake rival = rivals[slot];
        if (mode.battle()) {
            List<Snake> others = new ArrayList<>();
            others.add(snake);
            for (int j = 0; j < rivals.length; j++) {
                if (j != slot && rivals[j] != null) others.add(rivals[j]);
            }
            int skill = slot % BATTLE_SLOPPINESS.length;
            return BattleAI.choose(rival, others, obstacles, arena, canShrink(),
                    BATTLE_SLOPPINESS[skill], BATTLE_MISTAKE_PERCENT[skill]);
        }
        return RivalAI.choose(rival, snake, foods, obstacles);   // races the player for food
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

    private static int chebyshev(int x1, int y1, int x2, int y2) {
        return Math.max(Math.abs(x1 - x2), Math.abs(y1 - y2));
    }

    /** Places the mode's portal pairs. Both cells of a pair are far apart and away from the head. */
    private void placePortals() {
        for (int pair = 0; pair < mode.portalPairs(); pair++) {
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

    /** Tops the map up to the mode's food count. */
    private void fillFood() {
        while (foods.size() < mode.foodCount()) {
            List<Point> free = freeCells();
            if (free.isEmpty()) return;
            foods.add(free.get(random.nextInt(free.size())));
        }
    }

    private boolean isFree(Point p) {
        if (!arena.contains(p)) return false;
        if (snake.occupies(p) || obstacles.contains(p) || foods.contains(p) || portalExit(p) != null) return false;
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
