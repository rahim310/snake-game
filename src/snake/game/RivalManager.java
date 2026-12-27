package snake.game;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import snake.ai.BattleAI;
import snake.ai.RivalAI;
import snake.core.Direction;
import snake.core.Grid;
import snake.core.Snake;
import snake.mode.GameMode;
import snake.resources.Sounds;
import snake.storage.ScoreBoard;
import snake.storage.Settings;

/** Spawns, moves and kills the AI snakes. */
final class RivalManager {
    private static final int LENGTH = 3;
    private static final int RESPAWN_TICKS = 20;
    private static final int SPAWN_MIN_DIST = 6;          // from the player
    private static final int SPAWN_GAP = 4;               // between rivals
    private static final int SPAWN_ATTEMPTS = 200;
    private static final int CORNER_MARGIN = LENGTH - 1;  // keeps the trailing body inside the arena
    private static final int CORNER_SPAN = 5;             // 5x5 head zone in each corner
    private static final int POINTS_PER_NEMESIS_KILL = 50;

    // AI skill. Sloppiness is noise on move scores; the percents are chances per tick.
    private static final int NEMESIS_SLOPPINESS = 66;
    private static final int NEMESIS_MISTAKE_PERCENT = 22;

    /*
     * Free For All profiles at normal difficulty, indexed by rival slot (skin color):
     *   0 (Red)    - HUNTER:   aggressive cutoff play, looks for traps and ignores most food.
     *   1 (Gold)   - HOARDER:  rushes apples to grow large and crowd out the late arena.
     *   2 (Purple) - SURVIVOR: camps the center, avoids heads and edges, outlasts the rest.
     * Error rates are kept close across slots so each personality reads clearly instead of
     * being drowned out by random self-kills.
     */
    private static final BattleAI.Personality[] BATTLE_PERSONALITIES = {
            BattleAI.Personality.HUNTER, BattleAI.Personality.HOARDER, BattleAI.Personality.SURVIVOR
    };
    private static final int[] BATTLE_SLOPPINESS = { 35, 45, 40 };
    private static final int[] BATTLE_MISTAKE_PERCENT = { 10, 14, 10 };   // random safe move
    private static final int[] BATTLE_BLUNDER_PERCENT = { 5, 7, 4 };      // random move that can kill

    private final Board board;
    private final FoodManager food;
    private final ScoreBoard scoreBoard;
    private final List<DyingSnake> dyingSnakes;
    private final Random random;
    private GameMode mode;
    private int vision;   // fog radius, 0 = sees everything
    private int[] respawnTicks;

    RivalManager(Board board, FoodManager food, ScoreBoard scoreBoard,
                 List<DyingSnake> dyingSnakes, Random random) {
        this.board = board;
        this.food = food;
        this.scoreBoard = scoreBoard;
        this.dyingSnakes = dyingSnakes;
        this.random = random;
    }

    void reset(GameMode mode, int fogRadius) {
        this.mode = mode;
        this.vision = fogRadius;
        respawnTicks = new int[board.rivals.length];
    }

    /** Returns true if a rival crashed head-on into the player this tick. Game then kills the player. */
    boolean update(boolean arenaShrinks) {
        boolean[] stepped = new boolean[board.rivals.length];   // who already moved this tick
        for (int i = 0; i < board.rivals.length; i++) {
            Snake rival = board.rivals[i];
            if (rival == null) {
                if (mode.rivalsRespawn() && --respawnTicks[i] <= 0 && !spawn(i)) {
                    respawnTicks[i] = 1;   // no room, try next tick
                }
                continue;
            }

            Direction d = chooseMove(i, arenaShrinks);
            if (d == null) {   // trapped
                awardKill(blockerOf(rival));
                kill(i, rival.getDirection());
                continue;
            }

            Direction previous = rival.getDirection();
            rival.setDirection(d);
            Point next = board.wrapped(rival.nextHead());
            Point exit = board.portalExit(next);
            if (exit != null) next = exit;

            if (crashes(rival, next)) {
                rival.setDirection(previous);
                Snake hit = board.snakeAt(next, rival);
                if (hit != null && hit.getHead().equals(next) && hasStepped(hit, stepped)) {
                    // Two heads on one cell: both die and nobody scores.
                    kill(i, d);
                    if (hit == board.player) return true;
                    kill(slotOf(hit), hit.getDirection());
                } else {
                    awardKill(hit);
                    kill(i, d);
                }
                continue;
            }
            move(rival, next);
            stepped[i] = true;
            if (exit != null) Sounds.play(Sounds.Effect.PORTAL);
        }
        return false;
    }

    private boolean hasStepped(Snake s, boolean[] stepped) {
        if (s == board.player) return true;   // the player always moves first
        int slot = slotOf(s);
        return slot >= 0 && stepped[slot];
    }

    private int slotOf(Snake s) {
        for (int k = 0; k < board.rivals.length; k++) {
            if (board.rivals[k] == s) return k;
        }
        return -1;
    }

    void kill(int slot, Direction hitDirection) {
        Snake dead = board.rivals[slot];
        board.rivals[slot] = null;   // before dropping food, so its cells count as free
        respawnTicks[slot] = RESPAWN_TICKS;
        if (dead == null) return;

        dyingSnakes.add(new DyingSnake(dead, slot, hitDirection));
        Sounds.play(Sounds.Effect.EXPLOSION);
        if (mode.battle()) dropFood(dead);
    }

    /** An apple on every other body cell, starting at the head. */
    private void dropFood(Snake dead) {
        boolean drop = true;
        for (Point p : dead.getBody()) {
            if (drop && board.isFree(p)) board.foods.add(p);
            drop = !drop;
        }
    }

    /**
     * Places the player and every battle rival in a random spot inside one of the four corners,
     * one snake per corner, facing inward toward the arena.
     */
    void spawnBattle() {
        List<Integer> corners = new ArrayList<>();
        for (int c = 0; c < 4; c++) corners.add(c);
        Collections.shuffle(corners, random);

        board.player = spawnInCorner(corners.get(0));
        for (int i = 0; i < board.rivals.length; i++) {
            board.rivals[i] = spawnInCorner(corners.get((i + 1) % corners.size()));
        }
    }

    private Snake spawnInCorner(int corner) {
        Rectangle arena = board.arena;
        boolean right = (corner & 1) != 0;
        boolean bottom = (corner & 2) != 0;

        int col = right
                ? arena.x + arena.width - 1 - CORNER_MARGIN - random.nextInt(CORNER_SPAN)
                : arena.x + CORNER_MARGIN + random.nextInt(CORNER_SPAN);
        int row = bottom
                ? arena.y + arena.height - 1 - CORNER_MARGIN - random.nextInt(CORNER_SPAN)
                : arena.y + CORNER_MARGIN + random.nextInt(CORNER_SPAN);

        Direction horizontal = right ? Direction.LEFT : Direction.RIGHT;
        Direction vertical = bottom ? Direction.UP : Direction.DOWN;
        Direction facing = random.nextBoolean() ? horizontal : vertical;
        return new Snake(col, row, LENGTH, facing);
    }

    /** Returns false if no good spot was found. */
    boolean spawn(int slot) {
        Rectangle arena = board.arena;
        for (int attempt = 0; attempt < SPAWN_ATTEMPTS; attempt++) {
            Point head = new Point(arena.x + random.nextInt(arena.width), arena.y + random.nextInt(arena.height));
            Direction facing = towardCenter(head);
            if (isGoodSpawn(head, facing)) {
                board.rivals[slot] = new Snake(head.x, head.y, LENGTH, facing);
                return true;
            }
        }
        return false;
    }

    private boolean isGoodSpawn(Point head, Direction facing) {
        for (int i = 0; i < LENGTH; i++) {
            if (!board.isFree(new Point(head.x - i * facing.dx, head.y - i * facing.dy))) return false;
        }
        if (Grid.chebyshev(head, board.player.getHead(), board.wrap) <= SPAWN_MIN_DIST) return false;

        for (Snake other : board.rivals) {
            if (other != null && Grid.chebyshev(head, other.getHead(), board.wrap) <= SPAWN_GAP) return false;
        }
        return true;
    }

    private Direction towardCenter(Point p) {
        Rectangle arena = board.arena;
        int dx = (2 * arena.x + arena.width) - (2 * p.x + 1);   // twice the offset to the center
        int dy = (2 * arena.y + arena.height) - (2 * p.y + 1);
        if (Math.abs(dx) >= Math.abs(dy)) return dx >= 0 ? Direction.RIGHT : Direction.LEFT;
        return dy >= 0 ? Direction.DOWN : Direction.UP;
    }

    private void move(Snake rival, Point next) {
        boolean eating = board.foods.remove(next);
        boolean eatingBad = board.badFoods.remove(next);
        if (eating) {
            boolean golden = board.goldenFoods.remove(next);
            FoodManager.grow(rival, golden);
            FoodManager.playEatSound(golden);
        }
        rival.moveTo(next);
        if (eating) food.fill();
        if (eatingBad) {
            Sounds.play(Sounds.Effect.EAT_BAD);
            rival.shrink();
        }
    }

    private boolean crashes(Snake rival, Point next) {
        return !board.arena.contains(next) || board.obstacles.contains(next)
                || board.snakeAt(next, rival) != null || rival.hitsBody(next, false);
    }

    /** The snake that boxes the victim in, next to its head or behind a portal. */
    private Snake blockerOf(Snake victim) {
        for (Direction d : Direction.values()) {
            if (d.isOpposite(victim.getDirection())) continue;

            Point next = Grid.step(victim.getHead(), d, board.wrap);
            Point exit = board.portalExit(next);
            Snake blocker = board.snakeAt(exit != null ? exit : next, victim);
            if (blocker != null) return blocker;
        }
        return null;
    }

    private void awardKill(Snake killer) {
        if (killer == null) return;

        if (mode.battle()) {
            killer.grow();
        } else if (killer == board.player) {
            scoreBoard.add(POINTS_PER_NEMESIS_KILL);
        }
    }

    private Direction chooseMove(int slot, boolean arenaShrinks) {
        Snake rival = board.rivals[slot];
        if (!mode.battle()) {
            return RivalAI.choose(rival, board.player, board.foods, board.goldenFoods, board.badFoods,
                    board.obstacles, board.portals,
                    NEMESIS_SLOPPINESS, NEMESIS_MISTAKE_PERCENT, vision, board.wrap);
        }

        // Battle modes have no portals or bad food.
        List<Snake> others = new ArrayList<>();
        others.add(board.player);
        for (int j = 0; j < board.rivals.length; j++) {
            if (j != slot && board.rivals[j] != null) others.add(board.rivals[j]);
        }
        int profile = slot % BATTLE_PERSONALITIES.length;
        int scale = Settings.getAiMistakeScale();
        return BattleAI.choose(rival, others, board.foods, board.obstacles, board.arena, arenaShrinks,
                BATTLE_PERSONALITIES[profile],
                BATTLE_SLOPPINESS[profile] * scale / 100,
                BATTLE_MISTAKE_PERCENT[profile] * scale / 100,
                BATTLE_BLUNDER_PERCENT[profile] * scale / 100);
    }
}
