package snake.game;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import snake.core.Grid;
import snake.core.Snake;
import snake.resources.Sounds;

final class FoodManager {
    private static final int MIN_SEPARATION = 10;
    private static final int GOLDEN_PERCENT = 10;
    private static final int BAD_PERCENT = 15;
    private static final int GOLDEN_GROWTH = 2;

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
            List<Point> free = board.freeCells();
            if (free.isEmpty()) return;

            Point cell = pickCell(free);
            board.foods.add(cell);
            if (random.nextInt(100) < GOLDEN_PERCENT) board.goldenFoods.add(cell);
        }
    }

    void maybeSpawnBad() {
        if (random.nextInt(100) >= BAD_PERCENT) return;

        List<Point> free = board.freeCells();
        if (!free.isEmpty()) board.badFoods.add(randomOf(free));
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
