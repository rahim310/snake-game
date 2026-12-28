package snake.ai;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import snake.core.Direction;
import snake.core.Grid;
import snake.core.Snake;
import snake.game.Game;

/** Menu snake movement: mostly right, sometimes a step up or down, never left. */
public final class MenuWanderer {
    private MenuWanderer() {}

    private static final Random RANDOM = new Random();
    private static final int JOG_PERCENT = 25;

    /** Returns false if the snake is stuck. */
    public static boolean move(Snake snake, Game game) {
        Direction current = snake.getDirection();

        List<Direction> options = new ArrayList<>();
        if (current == Direction.RIGHT && RANDOM.nextInt(100) < JOG_PERCENT) {
            options.add(RANDOM.nextBoolean() ? Direction.UP : Direction.DOWN);
        }
        options.add(Direction.RIGHT);
        for (Direction d : new Direction[] { Direction.UP, Direction.DOWN }) {
            if (!d.isOpposite(current) && !options.contains(d)) options.add(d);
        }

        for (Direction d : options) {
            Point next = Grid.step(snake.getHead(), d, true);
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
}
