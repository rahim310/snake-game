package snake.control;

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

    private static Snake create() {
        int headCol = (Layout.COLS + LENGTH) / 2 - 1;   // centers the body
        return new Snake(headCol, ROW, LENGTH, Direction.RIGHT);
    }
}
