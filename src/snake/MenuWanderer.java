package snake;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Movement of the decorative snake on the main menu: it goes right, wraps around the edges,
 * and now and then makes a single step up or down before going right again. It never goes left.
 */
public final class MenuWanderer {
    private MenuWanderer() {}

    private static final Random RANDOM = new Random();
    private static final int JOG_PERCENT = 15;   // chance per step of one step up or down instead of going right

    /**
     * Moves the snake one step. Never into its own body, or onto the snake and apple that sit on the menu board.
     * If going right is blocked it steps up or down instead. Returns false if it has nowhere to go.
     */
    public static boolean move(Snake snake, Game game) {
        Direction current = snake.getDirection();

        List<Direction> options = new ArrayList<>();
        if (current == Direction.RIGHT && RANDOM.nextInt(100) < JOG_PERCENT) {
            options.add(RANDOM.nextBoolean() ? Direction.UP : Direction.DOWN);
        }
        options.add(Direction.RIGHT);
        // Last resorts when right is blocked: up or down, never a reversal.
        for (Direction d : new Direction[] { Direction.UP, Direction.DOWN }) {
            if (!d.isOpposite(current)) options.add(d);
        }

        for (Direction d : options) {
            Point next = step(snake.getHead(), d);
            if (isSafe(snake, game, next)) {
                snake.setDirection(d);
                snake.moveTo(next);
                return true;
            }
        }
        return false;
    }

    private static boolean isSafe(Snake snake, Game game, Point p) {
        return !snake.hitsBody(p, false)
                && !game.getSnake().occupies(p)
                && !game.getFoods().contains(p);
    }

    /** The cell one step from p in direction d. Past one edge it comes out of the opposite one. */
    private static Point step(Point p, Direction d) {
        return new Point(Math.floorMod(p.x + d.dx, Layout.COLS), Math.floorMod(p.y + d.dy, Layout.ROWS));
    }
}
