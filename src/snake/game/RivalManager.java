package snake.game;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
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
    private static final int SPAWN_MIN_DIST = 6;   // from the player
    private static final int SPAWN_GAP = 4;        // between rivals
    private static final int SPAWN_ATTEMPTS = 200;
    private static final int POINTS_PER_NEMESIS_KILL = 50;

    // AI skill. Sloppiness is noise on move scores; the percents are chances per tick.
    private static final int NEMESIS_SLOPPINESS = 30;
    private static final int NEMESIS_MISTAKE_PERCENT = 12;
    // Free For All at normal difficulty, per slot: red, gold, purple.
    private static final int[] BATTLE_SLOPPINESS = { 30, 60, 100 };
    private static final int[] BATTLE_MISTAKE_PERCENT = { 10, 20, 36 };   // random safe move
    private static final int[] BATTLE_BLUNDER_PERCENT = { 5, 10, 24 };    // random move that can kill
    private int vision;   // fog radius, 0 = sees everything
    private final Board board;
    private final FoodManager food;
    private final ScoreBoard scoreBoard;
    private final List<DyingSnake> dyingSnakes;
    private final Random random;
    private GameMode mode;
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

    void update(boolean arenaShrinks) {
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
                awardKill(board.snakeAt(next, rival));
                kill(i, d);
                continue;
            }
            move(rival, next);
            if (exit != null) Sounds.play(Sounds.Effect.PORTAL);
        }
    }

    void kill(int slot, Direction hitDirection) {
        if (board.rivals[slot] != null) {
            dyingSnakes.add(new DyingSnake(board.rivals[slot], slot, hitDirection));
            Sounds.play(Sounds.Effect.EXPLOSION);
        }
        board.rivals[slot] = null;
        respawnTicks[slot] = RESPAWN_TICKS;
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

        // Battle modes have no portals or bad food, so only obstacles are passed.
        List<Snake> others = new ArrayList<>();
        others.add(board.player);
        for (int j = 0; j < board.rivals.length; j++) {
            if (j != slot && board.rivals[j] != null) others.add(board.rivals[j]);
        }
        int skill = slot % BATTLE_SLOPPINESS.length;
        int scale = Settings.getAiMistakeScale();
        return BattleAI.choose(rival, others, board.obstacles, board.arena, arenaShrinks,
                BATTLE_SLOPPINESS[skill] * scale / 100,
                BATTLE_MISTAKE_PERCENT[skill] * scale / 100,
                BATTLE_BLUNDER_PERCENT[skill] * scale / 100);
    }
}
