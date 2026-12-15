package snake;

import javax.swing.Timer;

public class GameController {

    private static final String[] NO_INFO = new String[0];
    private static final int COUNTDOWN_SECONDS = 3;

    private final Game game = new Game();
    private final Popup popup = new Popup();
    private final Timer timer = new Timer(150, e -> tick());   // real delay is set per mode
    private final Timer countdownTimer = new Timer(1000, e -> countdownTick());
    private final Runnable onChange;   // tells the view to repaint
    private GameState state = GameState.MENU;
    private GameMode mode = GameModes.ALL.get(0);
    private int countdown;

    public GameController(Runnable onChange) {
        this.onChange = onChange;
    }

    public GameState getState() { return state; }

    public Game getGame() { return game; }

    public Popup getPopup() { return popup; }

    /** Seconds left before the game starts, or 0 if no countdown is running. */
    public int getCountdown() { return state == GameState.COUNTDOWN ? countdown : 0; }

    public void viewChanged() {
        onChange.run();
    }

    public void goToMenu() {
        timer.stop();
        countdownTimer.stop();
        game.reset(mode);
        state = GameState.MENU;

        MenuButton[] buttons = new MenuButton[GameModes.ALL.size()];
        for (int i = 0; i < buttons.length; i++) {
            GameMode m = GameModes.ALL.get(i);
            buttons[i] = new MenuButton(m.name() + " (" + (i + 1) + ")", () -> startGame(m));
        }
        popup.show("SNAKE",
                new String[] { "Choose a mode", "WASD / arrows: move", "Esc: pause" },
                buttons);
        viewChanged();
    }

    /** Starts a game in the given mode. */
    public void startGame(GameMode newMode) {
        mode = newMode;
        restartGame();
    }

    /** Starts a new game in the current mode, after a short countdown. */
    public void restartGame() {
        timer.stop();
        game.reset(mode);
        popup.hide();
        countdown = COUNTDOWN_SECONDS;
        state = GameState.COUNTDOWN;
        countdownTimer.restart();
        viewChanged();
    }

    private void countdownTick() {
        countdown--;
        if (countdown > 0) {
            viewChanged();
            return;
        }
        countdownTimer.stop();
        state = GameState.PLAYING;
        applySpeed();
        timer.start();
        viewChanged();
    }

    public void pauseGame() {
        timer.stop();
        state = GameState.PAUSED;
        popup.show("PAUSED", NO_INFO,
                new MenuButton("Resume (Esc)", this::resumeGame),
                new MenuButton("Main menu (M)", this::goToMenu));
        viewChanged();
    }

    public void resumeGame() {
        state = GameState.PLAYING;
        popup.hide();
        timer.start();
        viewChanged();
    }

    private void endGame() {
        timer.stop();
        state = GameState.GAME_OVER;

        MenuButton again = new MenuButton("Play again (Enter)", this::restartGame);
        MenuButton menu = new MenuButton("Main menu (M)", this::goToMenu);

        if (game.hasWon()) {
            popup.show("YOU WIN!", new String[] { "Last snake standing" }, again, menu);
        } else if (mode.battle()) {
            popup.show("GAME OVER",
                    new String[] { "Position: " + ordinal(game.getPlacement()) + " of " + game.totalSnakes() },
                    again, menu);
        } else {
            popup.show("GAME OVER",
                    new String[] { "Score: " + game.getScoreBoard().getScore() },
                    again, menu);
        }
        viewChanged();
    }

    private static String ordinal(int n) {
        if (n % 100 >= 11 && n % 100 <= 13) return n + "th";
        switch (n % 10) {
            case 1:  return n + "st";
            case 2:  return n + "nd";
            case 3:  return n + "rd";
            default: return n + "th";
        }
    }

    private void applySpeed() {
        int delay = mode.tickDelay(game.getScoreBoard().getScore());
        timer.setDelay(delay);
        timer.setInitialDelay(delay);   // so resume after pause uses the current speed too
    }

    private void tick() {
        if (game.update()) {
            applySpeed();
            viewChanged();
        } else {
            endGame();
        }
    }
}
