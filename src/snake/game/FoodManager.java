package snake.game;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import snake.core.Direction;
import snake.core.Grid;
import snake.core.Snake;
import snake.resources.Sounds;

final class FoodManager {
    private static final int MIN_SEPARATION = 10;
    private static final int GOLDEN_PERCENT = 10;
    private static final int BAD_PERCENT = 15;
    private static final int BAD_SAFE_RADIUS = 3;
    private static final int GOLDEN_GROWTH = 2;
    private static final int MIN_OPEN_NEIGHBOURS = 2;   // fewer is a dead end: eating there is fatal

    private final Board board;
    private final Random random;
    private int target;   // how many foods should be on the map

    FoodManager(Board board, Random random) {
        this.board = board;
        this.random = random;
    }

    void reset(int target) {
        this.target = target;
    }

    /** From now on fill() adds nothing. */
    void stopRefilling() {
        target = 0;
    }

    int target() {
        return target;
    }

    static void grow(Snake s, boolean golden) {
        int cells = golden ? GOLDEN_GROWTH : 1;
        for (int i = 0; i < cells; i++) s.grow();
    }

    static void playEatSound(boolean golden) {
        Sounds.play(golden ? Sounds.Effect.EAT_GOLDEN : Sounds.Effect.EAT);
    }

    void fill() {
        while (board.foods.size() < target) {
            List<Point> free = usable(board.freeCells());
            if (free.isEmpty()) return;
            place(free);
        }
    }

    /** Adds count foods, away from the ring that closes next if possible. */
    void addWave(int count) {
        Rectangle inner = new Rectangle(board.arena);
        inner.grow(-1, -1);
        for (int i = 0; i < count; i++) {
            List<Point> free = usable(board.freeCells());
            if (free.isEmpty()) return;

            List<Point> inside = new ArrayList<>(free);
            inside.removeIf(p -> !inner.contains(p));
            place(inside.isEmpty() ? free : inside);
        }
    }

    private void place(List<Point> cells) {
        Point cell = pickCell(cells);
        board.foods.add(cell);
        if (random.nextInt(100) < GOLDEN_PERCENT) board.goldenFoods.add(cell);
    }

    void maybeSpawnBad() {
        if (random.nextInt(100) >= BAD_PERCENT) return;

        Point head = board.player.getHead();
        List<Point> safe = new ArrayList<>();
        for (Point p : board.freeCells()) {
            if (Grid.chebyshev(p, head, board.wrap) > BAD_SAFE_RADIUS) safe.add(p);
        }
        if (!safe.isEmpty()) board.badFoods.add(randomOf(safe));
    }

    /** Cells the player can reach and leave again. */
    private List<Point> usable(List<Point> cells) {
        boolean[] reachable = board.reachable(board.player.getHead(), null);
        List<Point> out = new ArrayList<>();
        for (Point p : cells) {
            if (reachable[Grid.index(p)] && openNeighbours(p) >= MIN_OPEN_NEIGHBOURS) out.add(p);
        }
        return out;
    }

    private int openNeighbours(Point p) {
        int open = 0;
        for (Direction d : Direction.values()) {
            Point n = Grid.step(p, d, board.wrap);
            if (Grid.inBounds(n) && board.arena.contains(n) && !board.obstacles.contains(n)) open++;
        }
        return open;
    }

    /** A random cell far from the other foods, or else the farthest one. */
    private Point pickCell(List<Point> free) {
        if (board.foods.isEmpty()) return randomOf(free);

        List<Point> far = new ArrayList<>();
        Point farthest = null;
        int farthestDist = -1;
        for (Point p : free) {
            int nearest = Integer.MAX_VALUE;
            for (Point f : board.foods) {
                nearest = Math.min(nearest, Grid.manhattan(p, f, board.wrap));
            }
            if (nearest >= MIN_SEPARATION) far.add(p);
            if (nearest > farthestDist) {
                farthestDist = nearest;
                farthest = p;
            }
        }
        return far.isEmpty() ? farthest : randomOf(far);
    }

    private Point randomOf(List<Point> cells) {
        return cells.get(random.nextInt(cells.size()));
    }
}
