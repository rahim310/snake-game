package snake.control;

import java.awt.Point;
import javax.swing.Timer;
import snake.ai.MenuWanderer;
import snake.core.Direction;
import snake.core.Layout;
import snake.core.Snake;
import snake.game.Game;

/** The decorative snake on the main menu. */
public final class MenuSnake {
    public static final int STEP_MS = 150;

    private static final int LENGTH = 8;
    private static final int ROW = Layout.ROWS / 2 - 1;   // one above the player snake

    private final Game game;
    private final Runnable onChange;
    private final Timer timer = new Timer(STEP_MS, e -> step());
    private Snake snake;

    MenuSnake(Game game, Runnable onChange) {
        this.game = game;
        this.onChange = onChange;
    }

    Snake get() {
        return snake;
    }

    void start() {
        if (snake != null) return;
        snake = create();
        timer.restart();
    }

    void stop() {
        snake = null;
        timer.stop();
    }

    private void step() {
        if (snake == null) {
            timer.stop();
            return;
        }
        if (!MenuWanderer.move(snake, game)) {
            game.addDyingSnake(snake, 0);   // red skin
            snake = create();
        }
        onChange.run();
    }

    private Snake create() {
        int headCol = (Layout.COLS + LENGTH) / 2 - 1;   // centers the body
        int row = findClearRow(headCol);
        return new Snake(headCol, row, LENGTH, Direction.RIGHT);
    }

    private int findClearRow(int headCol) {
        for (int delta = 0; delta < Layout.ROWS; delta++) {
            int up = ROW - delta;
            if (up >= 0 && isClearRow(headCol, up)) return up;
            int down = ROW + delta;
            if (delta > 0 && down < Layout.ROWS && isClearRow(headCol, down)) return down;
        }
        return ROW;
    }

    private boolean isClearRow(int headCol, int row) {
        for (int i = 0; i < LENGTH; i++) {
            Point p = new Point(headCol - i, row);
            if (game.getSnake().occupies(p) || game.getFoods().contains(p)) return false;
        }
        return true;
    }
}
