package snake;

import javax.swing.Timer;

public class GameController {

    private static final String[] NO_INFO = new String[0];
    private static final int COUNTDOWN_SECONDS = 3;

    // The board behind the main menu is always this plain one: no rivals, portals or extra food,
    // whatever the toggles say. Only a real game (startGame / restartGame) applies the toggles.
    private static final Options MENU_OPTIONS = new Options();

    // The red snake on the menu: it goes right, wraps around the edges, and now and then steps up or down.
    private static final int MENU_SNAKE_LENGTH = 8;
    private static final int MENU_SNAKE_ROW = Layout.ROWS / 2 - 1;   // middle row, one above the parked player snake
    static final int MENU_SNAKE_MS = 150;                            // the renderer needs it too

    private final Game game = new Game();
    private final Options options = new Options();
    private final Popup popup = new Popup();
    private final Timer timer = new Timer(150, e -> tick());   // real delay is set per mode
    private final Timer countdownTimer = new Timer(1000, e -> countdownTick());
    private final Timer menuTimer = new Timer(MENU_SNAKE_MS, e -> menuTick());
    private final Runnable onChange;   // tells the view to repaint
    private GameState state = GameState.MENU;
    private GameMode mode = GameModes.ALL.get(0);
    private int countdown;
    private Snake menuSnake;            // null unless the menu is on screen
    private MenuButton nemesisButton;   // the toggle buttons of the menu that is on screen
    private MenuButton portalsButton;
    private MenuButton wrapButton;

    public GameController(Runnable onChange) {
        this.onChange = onChange;
    }

    public GameState getState() { return state; }

    public Game getGame() { return game; }

    public Popup getPopup() { return popup; }

    /** Seconds left before the game starts, or 0 if no countdown is running. */
    public int getCountdown() { return state == GameState.COUNTDOWN ? countdown : 0; }

    /** The decorative snake on the main menu, or null if there is none right now. */
    public Snake getMenuSnake() { return state == GameState.MENU ? menuSnake : null; }

    public void viewChanged() {
        onChange.run();
    }

    public void goToMenu() {
        timer.stop();
        countdownTimer.stop();
        game.reset(GameModes.ALL.get(0), MENU_OPTIONS);
        state = GameState.MENU;
        menuSnake = null;   // a fresh one starts each time the menu opens
        updateMenuSnake();

        // Mode buttons first, toggles last: the popup draws the toggles in their own OPTIONS section.
        MenuButton[] buttons = new MenuButton[GameModes.ALL.size() + 3];
        for (int i = 0; i < GameModes.ALL.size(); i++) {
            GameMode m = GameModes.ALL.get(i);
            buttons[i] = new MenuButton(m.name() + " (" + (i + 1) + ")", () -> startGame(m));
        }
        nemesisButton = MenuButton.toggle("Nemesis (N)", options.isNemesis(), this::toggleNemesis);
        portalsButton = MenuButton.toggle("Portals (P)", options.isPortals(), this::togglePortals);
        wrapButton = MenuButton.toggle("Wrap edges (W)", options.isWrap(), this::toggleWrap);
        buttons[buttons.length - 3] = nemesisButton;
        buttons[buttons.length - 2] = portalsButton;
        buttons[buttons.length - 1] = wrapButton;

        popup.show("SNAKE",
                new String[] { "Choose a mode", "WASD / arrows: move", "Esc: pause", "Options skip Free For All" },
                buttons);
        viewChanged();
    }

    /** Menu toggle: a rival snake races you for food. Only takes effect when a game starts. */
    public void toggleNemesis() {
        options.setNemesis(!options.isNemesis());
        nemesisButton.on = options.isNemesis();
        viewChanged();
    }

    /** Menu toggle: pairs of portals. Only takes effect when a game starts. */
    public void togglePortals() {
        options.setPortals(!options.isPortals());
        portalsButton.on = options.isPortals();
        viewChanged();
    }

    /** Menu toggle: the grid edges teleport you to the other side. Only takes effect when a game starts. */
    public void toggleWrap() {
        options.setWrap(!options.isWrap());
        wrapButton.on = options.isWrap();
        viewChanged();
    }

    /** Starts the snake on the menu, or removes it when the menu is not on screen. */
    private void updateMenuSnake() {
        if (state == GameState.MENU) {
            if (menuSnake == null) {
                menuSnake = newMenuSnake();
                menuTimer.restart();
            }
        } else {
            menuSnake = null;
            menuTimer.stop();
        }
    }

    private Snake newMenuSnake() {
        // Centred horizontally: the body covers MENU_SNAKE_LENGTH cells around the middle column.
        int headCol = (Layout.COLS + MENU_SNAKE_LENGTH) / 2 - 1;
        return new Snake(headCol, MENU_SNAKE_ROW, MENU_SNAKE_LENGTH, Direction.RIGHT);
    }

    /** One step. If the snake boxes itself in, it starts over. */
    private void menuTick() {
        if (menuSnake == null) {
            menuTimer.stop();
            return;
        }
        if (!MenuWanderer.move(menuSnake, game)) {
            menuSnake = newMenuSnake();
        }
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
        menuTimer.stop();
        menuSnake = null;
        game.reset(mode, options);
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
