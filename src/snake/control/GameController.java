package snake.control;

import javax.swing.Timer;
import snake.core.Snake;
import snake.game.DyingSnake;
import snake.game.Game;
import snake.mode.GameMode;
import snake.mode.GameModes;
import snake.mode.Options;
import snake.ui.Popup;

/** State transitions and the game loop. */
public class GameController {

    static final int TAB_PLAY = 0;
    static final int TAB_SETTINGS = 1;

    private static final int COUNTDOWN_SECONDS = 3;
    private static final Options MENU_OPTIONS = new Options();   // the menu board ignores the toggles

    private final Game game = new Game();
    private final Options options = new Options();
    private final Popup popup = new Popup();
    private final SettingsScreen settings = new SettingsScreen(popup);
    private final MenuScreens screens = new MenuScreens(this, popup, options, settings);
    private final MenuSnake menuSnake = new MenuSnake(game, this::viewChanged);
    private final Timer timer = new Timer(150, e -> tick());   // real delay is set per mode
    private final Timer countdownTimer = new Timer(1000, e -> countdownTick());
    private final Timer deathTimer = new Timer(DyingSnake.DURATION_MS, e -> endGame());
    private final Runnable onChange;

    private GameState state = GameState.MENU;
    private GameMode mode = GameModes.ALL.get(0);
    private int countdown;
    private int menuTab = TAB_PLAY;
    private boolean pauseSettingsOpen;

    public GameController(Runnable onChange) {
        this.onChange = onChange;
        deathTimer.setRepeats(false);
    }

    public GameState getState() { return state; }

    public Game getGame() { return game; }

    public Popup getPopup() { return popup; }

    public int getCountdown() { return state == GameState.COUNTDOWN ? countdown : 0; }

    public Snake getMenuSnake() { return state == GameState.MENU ? menuSnake.get() : null; }

    public void viewChanged() {
        onChange.run();
    }

    public void goToMenu() {
        deathTimer.stop();
        timer.stop();
        countdownTimer.stop();
        game.reset(GameModes.ALL.get(0), MENU_OPTIONS);
        state = GameState.MENU;
        menuSnake.stop();
        menuSnake.start();
        pauseSettingsOpen = false;
        menuTab = TAB_PLAY;
        screens.showMainMenu(menuTab);
    }

    public void selectMenuTab(int tab) {
        if (state != GameState.MENU) return;
        menuTab = tab;
        screens.showMainMenu(menuTab);
    }

    public void toggleNemesis() {
        options.setNemesis(!options.isNemesis());
        refreshToggles();
    }

    public void togglePortals() {
        options.setPortals(!options.isPortals());
        refreshToggles();
    }

    public void toggleWrap() {
        options.setWrap(!options.isWrap());
        refreshToggles();
    }

    private void refreshToggles() {
        screens.syncToggles();
        viewChanged();
    }

    public boolean isSettingsOpen() {
        return (state == GameState.MENU && menuTab == TAB_SETTINGS)
                || (state == GameState.PAUSED && pauseSettingsOpen);
    }

    public void openSettings() {
        if (state == GameState.MENU) {
            selectMenuTab(TAB_SETTINGS);
        } else if (state == GameState.PAUSED) {
            pauseSettingsOpen = true;
            screens.showPauseSettings();
        }
    }

    public void closeSettings() {
        if (state == GameState.MENU) {
            selectMenuTab(TAB_PLAY);
        } else if (state == GameState.PAUSED) {
            pauseSettingsOpen = false;
            screens.showPause();
        }
    }

    public void moveSettingsFocus(int direction) {
        settings.moveFocus(direction);
        viewChanged();
    }

    public void adjustSetting(int direction) {
        settings.adjust(direction);
        viewChanged();
    }

    public void resetSettings() {
        if (!isSettingsOpen()) return;
        settings.reset(state == GameState.MENU);
        viewChanged();
    }

    public void startGame(GameMode newMode) {
        mode = newMode;
        restartGame();
    }

    public void restartGame() {
        deathTimer.stop();
        timer.stop();
        menuSnake.stop();
        game.reset(mode, options);
        popup.hide();
        countdown = COUNTDOWN_SECONDS;
        state = GameState.COUNTDOWN;
        countdownTimer.restart();
        viewChanged();
    }

    private void countdownTick() {
        countdown--;
        if (countdown <= 0) {
            countdownTimer.stop();
            state = GameState.PLAYING;
            applySpeed();
            timer.start();
        }
        viewChanged();
    }

    public void pauseGame() {
        timer.stop();
        state = GameState.PAUSED;
        pauseSettingsOpen = false;
        screens.showPause();
    }

    public void resumeGame() {
        state = GameState.PLAYING;
        pauseSettingsOpen = false;
        popup.hide();
        applySpeed();
        timer.start();
        viewChanged();
    }

    private void tick() {
        if (game.update()) {
            applySpeed();
            viewChanged();
        } else if (!game.getDyingSnakes().isEmpty()) {
            timer.stop();
            state = GameState.DYING;
            deathTimer.restart();
            viewChanged();
        } else {
            endGame();
        }
    }

    private void endGame() {
        deathTimer.stop();
        timer.stop();
        state = GameState.GAME_OVER;
        settings.clear();
        screens.showGameOver(game, mode);
    }

    private void applySpeed() {
        int delay = mode.tickDelay(game.getScoreBoard().getScore());
        timer.setDelay(delay);
        timer.setInitialDelay(delay);
    }
}
