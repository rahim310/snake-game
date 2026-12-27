package snake.game;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import snake.core.Direction;
import snake.core.Snake;
import snake.mode.ChallengeDifficulty;
import snake.mode.GameMode;
import snake.mode.GameModes;
import snake.mode.Modifiers;
import snake.resources.Sounds;
import snake.storage.ScoreBoard;

/** Runs one tick at a time and delegates each rule to its manager. */
public class Game {

    private static final int POINTS_PER_FOOD = 10;
    private static final int POINTS_PER_GOLDEN_FOOD = 25;
    private static final int POINTS_LOST_BAD_FOOD = 15;
    private static final int NEMESIS_RIVALS = 1;
    private static final int NEMESIS_FOOD = 2;
    private static final int FOG_RADIUS = 6;   // visible cells around the head
    private static final int CHALLENGE_FOG_RADIUS = 5;  // tighter visibility in Challenge
    private static final int SHRINKS_PER_WAVE = 2;
    private static final int FOODS_PER_WAVE = 2;
    private static final int SHRINKS_PER_BODY_SHRINK = 2;

    private final ScoreBoard scoreBoard = new ScoreBoard();
    private final InputBuffer input = new InputBuffer();
    private final List<DyingSnake> dyingSnakes = new ArrayList<>();
    private final Board board = new Board();
    private final FoodManager food;
    private final ObstacleManager obstacles;
    private final PortalManager portals;
    private final RivalManager rivals;
    private final ChallengeManager challenge;
    private final ArenaShrinker shrinker = new ArenaShrinker(board.arena);

    private GameMode mode;
    private ChallengeDifficulty challengeDifficulty = ChallengeDifficulty.MEDIUM;
    private int foodsEaten;
    private int steps;
    private int shrinks;
    private int bodyShrinkIntervalMs;   // 0 = snakes never shrink over time
    private int bodyShrinkRemainingMs;
    private int fogRadius;   // 0 = no fog
    private boolean playerAlive;
    private boolean won;
    private int placement;

    public Game() {
        Random random = new Random();
        food = new FoodManager(board, random);
        obstacles = new ObstacleManager(board, random);
        portals = new PortalManager(board, random);
        rivals = new RivalManager(board, food, scoreBoard, dyingSnakes, random);
        challenge = new ChallengeManager(board, random);
        reset(GameModes.ALL.get(0), new Modifiers());
    }

    /** Modifiers are ignored by modes that do not accept them. */
    public void reset(GameMode mode, Modifiers modifiers) {
        this.mode = mode;
        challengeDifficulty = modifiers.getDifficulty();

        boolean accepted = mode.acceptsModifiers();
        boolean nemesis = accepted && modifiers.isNemesis();
        boolean portalsOn = accepted && modifiers.isPortals();
        boolean wrap = accepted && modifiers.isWrap();
        boolean fog = mode.acceptsFog() && modifiers.isFog(mode);
        fogRadius = fog ? (mode.challenge() ? CHALLENGE_FOG_RADIUS : FOG_RADIUS) : 0;
        playerAlive = true;
        won = false;
        placement = 0;
        foodsEaten = 0;
        steps = 0;
        shrinks = 0;
        bodyShrinkIntervalMs = mode.shrinkEveryMs() * SHRINKS_PER_BODY_SHRINK;
        bodyShrinkRemainingMs = bodyShrinkIntervalMs;
        dyingSnakes.clear();
        input.clear();

        board.reset(wrap, mode.rivalCount() + (nemesis ? NEMESIS_RIVALS : 0));
        shrinker.reset(mode.shrinkEveryMs());
        food.reset(nemesis ? Math.max(mode.foodCount(), NEMESIS_FOOD) : mode.foodCount());
        portals.reset(portalsOn);
        rivals.reset(mode, fogRadius);

        // Every mode and modifier combination keeps its own best score.
        scoreBoard.reset(mode.id() + (nemesis ? "+nemesis" : "") + (portalsOn ? "+portals" : "")
                + (wrap ? "+wrap" : "") + (fog ? "+fog" : ""));

        if (mode.challenge()) challenge.build(challengeDifficulty);
        if (mode.battle()) rivals.spawnBattle();
        portals.place();
        obstacles.refill(foodsEaten, mode.startObstacles());
        if (!mode.battle()) {
            for (int i = 0; i < board.rivals.length; i++) rivals.spawn(i);
        }
        food.fill();
        if (mode.battle()) food.stopRefilling();   // later food comes from waves and dead snakes
    }

    /** Returns false when the game is over. */
    public boolean update() {
        Snake player = board.player;
        Direction previous = player.getDirection();
        Direction queued = input.poll();
        if (queued != null) player.setDirection(queued);
        Direction heading = player.getDirection();

        Point next = board.wrapped(player.nextHead());
        Point exit = board.portalExit(next);
        if (exit != null) next = exit;
        boolean eating = board.foods.contains(next);
        boolean golden = eating && board.goldenFoods.contains(next);
        boolean eatingBad = board.badFoods.contains(next);

        if (isFatal(next, eating)) {
            player.setDirection(previous);   // the fatal turn is never drawn
            placement = board.aliveRivals() + 1;
            killPlayer(heading);
            return false;
        }

        if (eating) FoodManager.grow(player, golden);
        player.moveTo(next);
        steps++;
        if (exit != null) Sounds.play(Sounds.Effect.PORTAL);
        else if (heading != previous) Sounds.play(Sounds.Effect.TURN);
        if (eating) eatFood(next, golden);
        if (eatingBad) eatBadFood(next);

        if (next.equals(board.flag)) {
            Sounds.play(Sounds.Effect.VICTORY);
            won = true;
            return false;
        }

        portals.moveIfDue();
        if (rivals.update(shrinker.canShrink())) {   // after the player, so they see its new position
            placement = board.aliveRivals() + 2;     // the rival that hit us died too, but it still ranks ahead
            killPlayer(heading);
            return false;
        }

        int elapsedMs = mode.tickDelay(scoreBoard.getScore());
        if (shrinker.tick(elapsedMs)) {
            if (crushSnakes()) return false;
            removeSwallowedFood();
            if (++shrinks % SHRINKS_PER_WAVE == 0) food.addWave(FOODS_PER_WAVE);
        }
        if (tickBodyShrink(elapsedMs)) {
            shrinkSnakes();
        }

        if (mode.battle() && board.rivals.length > 0 && board.aliveRivals() == 0) {
            won = true;
            return false;
        }
        // Battle arenas can run out of food: that must not end the match.
        return mode.battle() || food.target() == 0 || !board.foods.isEmpty();
    }

    private boolean isFatal(Point next, boolean eating) {
        return !board.arena.contains(next)
                || board.snakeAt(next, board.player) != null
                || board.obstacles.contains(next)
                || board.player.hitsBody(next, eating);
    }

    private void eatFood(Point cell, boolean golden) {
        FoodManager.playEatSound(golden);
        board.foods.remove(cell);
        board.goldenFoods.remove(cell);
        scoreBoard.add(golden ? POINTS_PER_GOLDEN_FOOD : POINTS_PER_FOOD);
        foodsEaten++;
        board.badFoods.clear();
        food.fill();
        if (!mode.battle()) obstacles.refill(foodsEaten, mode.startObstacles());
        portals.onFoodEaten();
        if (!mode.battle()) food.maybeSpawnBad();   // the battle AI knows nothing about poison
    }

    private void eatBadFood(Point cell) {
        Sounds.play(Sounds.Effect.EAT_BAD);
        board.badFoods.remove(cell);
        board.player.shrink();
        scoreBoard.add(-Math.min(POINTS_LOST_BAD_FOOD, scoreBoard.getScore()));
    }

    /** Counts down in real ms from match start, including during the initial arena shrink timer. */
    private boolean tickBodyShrink(int elapsedMs) {
        if (bodyShrinkIntervalMs <= 0) return false;

        bodyShrinkRemainingMs -= elapsedMs;
        if (bodyShrinkRemainingMs > 0) return false;

        bodyShrinkRemainingMs += bodyShrinkIntervalMs;
        return true;
    }

    /** Shrinks every living snake by one segment, stopping at {@link Snake#MIN_LENGTH}. */
    private void shrinkSnakes() {
        board.player.shrink();
        for (Snake rival : board.rivals) {
            if (rival != null) rival.shrink();
        }
    }

    /** Removes food now buried under the wall. */
    private void removeSwallowedFood() {
        board.foods.removeIf(p -> !board.arena.contains(p));
        board.goldenFoods.removeIf(p -> !board.arena.contains(p));
    }

    /**
     * Cuts off what the wall caught. A snake dies only if it is left shorter than the minimum,
     * meaning the wall got its head or the segment behind it. Returns true if the player died.
     */
    private boolean crushSnakes() {
        // Player first: if everybody dies on the same shrink, the player did not outlast them.
        int playerLength = safeLength(board.player);
        boolean playerCrushed = playerLength < Snake.MIN_LENGTH;
        if (playerCrushed) {
            placement = board.aliveRivals() + 1;
            killPlayer(null);
        } else {
            board.player.truncate(playerLength);
        }
        for (int i = 0; i < board.rivals.length; i++) {
            Snake rival = board.rivals[i];
            if (rival == null) continue;

            int length = safeLength(rival);
            if (length < Snake.MIN_LENGTH) rivals.kill(i, null);
            else rival.truncate(length);
        }
        return playerCrushed;
    }

    /** Segments, counted from the head, before the first one outside the arena. */
    private int safeLength(Snake s) {
        int length = 0;
        for (Point p : s.getBody()) {
            if (!board.arena.contains(p)) break;
            length++;
        }
        return length;
    }

    private void killPlayer(Direction hitDirection) {
        if (!playerAlive) return;
        playerAlive = false;
        dyingSnakes.add(new DyingSnake(board.player, -1, hitDirection));
        Sounds.play(Sounds.Effect.EXPLOSION);
    }

    public boolean isOpenDirection(Direction d) {
        if (d == null || d.isOpposite(board.player.getDirection())) return false;
        Point h = board.player.getHead();
        Point next = board.wrapped(new Point(h.x + d.dx, h.y + d.dy));
        return board.arena.contains(next) && !board.obstacles.contains(next);
    }

    public void queueDirection(Direction d) {
        input.add(d, board.player.getDirection());
    }

    /** Death animation for a snake outside the game (the menu snake). Silent. */
    public void addDyingSnake(Snake s, int rivalSlot) {
        if (s != null) dyingSnakes.add(new DyingSnake(s, rivalSlot, s.getDirection()));
    }

    public List<DyingSnake> getDyingSnakes() {
        dyingSnakes.removeIf(DyingSnake::isFinished);
        return Collections.unmodifiableList(dyingSnakes);
    }

    public GameMode getMode() { return mode; }

    public boolean isWrap() { return board.wrap; }

    /** Visible radius in cells, 0 = no fog. */
    public int getFogRadius() { return fogRadius; }

    public Snake getSnake() { return board.player; }

    public boolean isPlayerAlive() { return playerAlive; }

    public int getRivalSlots() { return board.rivals.length; }

    /** Null while that rival is dead. */
    public Snake getRival(int slot) { return board.rivals[slot]; }

    public List<Point> getFoods() { return Collections.unmodifiableList(board.foods); }

    public Set<Point> getGoldenFoods() { return Collections.unmodifiableSet(board.goldenFoods); }

    public List<Point> getBadFoods() { return Collections.unmodifiableList(board.badFoods); }

    public Set<Point> getObstacles() { return Collections.unmodifiableSet(board.obstacles); }

    public List<Point[]> getPortals() { return Collections.unmodifiableList(board.portals); }

    /** The Challenge goal, or null in the other modes. */
    public Point getFlag() { return board.flag == null ? null : new Point(board.flag); }

    /** Moves the player has made. */
    public int getSteps() { return steps; }

    /** Challenge only: fewest steps from the start to the flag. */
    public int getShortestPath() { return challenge.shortestPath(); }

    /** Challenge only: the difficulty this board was built for. */
    public ChallengeDifficulty getChallengeDifficulty() { return challengeDifficulty; }

    public Rectangle getArena() { return new Rectangle(board.arena); }

    public ScoreBoard getScoreBoard() { return scoreBoard; }

    public boolean hasWon() { return won; }

    /** 1 = best. Only meaningful once the player died. */
    public int getPlacement() { return placement; }

    public int aliveSnakes() { return (playerAlive ? 1 : 0) + board.aliveRivals(); }

    public int totalSnakes() { return 1 + board.rivals.length; }

    public boolean canShrink() { return shrinker.canShrink(); }

    public int getSecondsToShrink() { return shrinker.secondsLeft(); }

    public boolean isShrinkWarning() { return shrinker.isWarning(); }
}
