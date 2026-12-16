package snake.control;

import javax.swing.Timer;
import snake.core.Direction;
import snake.core.Snake;
import snake.game.DyingSnake;
import snake.game.Game;
import snake.mode.ChallengeDifficulty;
import snake.mode.GameMode;
import snake.mode.GameModes;
import snake.mode.Modifiers;
import snake.ui.Popup;

/** State transitions and the game loop. */
public class GameController {

    static final int TAB_PLAY = 0;
    static final int TAB_SETTINGS = 1;

    private static final int COUNTDOWN_SECONDS = 3;
    private static final Modifiers MENU_MODIFIERS = new Modifiers();

    private final Game game = new Game();
    private final Modifiers modifiers = new Modifiers();
    private final Popup popup = new Popup();
    private final SettingsScreen settings = new SettingsScreen(popup);
    private final MenuScreens screens = new MenuScreens(this, popup, modifiers, settings);
    private final MenuSnake menuSnake = new MenuSnake(game, this::viewChanged);
    private final Timer timer = new Timer(150, e -> tick());   // real delay is set per mode
    private final Timer countdownTimer = new Timer(1000, e -> countdownTick());
    private final Timer deathTimer = new Timer(DyingSnake.DURATION_MS, e -> endGame());
    private final Runnable onChange;

    private GameState state = GameState.MENU;
    private GameMode mode = GameModes.ALL.get(0);
    private GameMode pendingMode;   // the mode whose options popup is open, null on the main menu
    private int countdown;
    private int menuTab = TAB_PLAY;
    private boolean pauseSettingsOpen;
    private boolean awaitingInput;   // waiting for the first key (Challenge)

    public GameController(Runnable onChange) {
        this.onChange = onChange;
        deathTimer.setRepeats(false);
    }

    public GameState getState() { return state; }

    public Game getGame() { return game; }

    public Popup getPopup() { return popup; }

    public int getCountdown() { return state == GameState.COUNTDOWN ? countdown : 0; }

    public Snake getMenuSnake() { return state == GameState.MENU ? menuSnake.get() : null; }

    /** The mode whose options popup is open, or null. */
    public GameMode getPendingMode() { return state == GameState.MENU ? pendingMode : null; }

    public void viewChanged() {
        onChange.run();
    }

    public void goToMenu() {
        deathTimer.stop();
        timer.stop();
        countdownTimer.stop();
        game.reset(GameModes.ALL.get(0), MENU_MODIFIERS);
        state = GameState.MENU;
        menuSnake.stop();
        menuSnake.start();
        pauseSettingsOpen = false;
        awaitingInput = false;
        pendingMode = null;
        menuTab = TAB_PLAY;
        screens.showMainMenu(menuTab);
    }

    public void selectMenuTab(int tab) {
        if (state != GameState.MENU) return;
        menuTab = tab;
        pendingMode = null;
        screens.showMainMenu(menuTab);
    }

    /** Opens the options popup of a mode, or starts it right away if it has none. */
    public void chooseMode(GameMode m) {
        if (state != GameState.MENU) return;

        if (m.acceptsModifiers()) {
            pendingMode = m;
            screens.showModifierOptions(m);
        } else if (m.challenge()) {
            pendingMode = m;
            screens.showChallengeOptions(m);
        } else {
            startGame(m);
        }
    }

    public void closeOptions() {
        if (state != GameState.MENU || pendingMode == null) return;
        pendingMode = null;
        screens.showMainMenu(menuTab);
    }

    public void startChallenge(ChallengeDifficulty difficulty) {
        if (pendingMode == null) return;
        modifiers.setDifficulty(difficulty);
        startGame(pendingMode);
    }

    public void toggleNemesis() {
        modifiers.setNemesis(!modifiers.isNemesis());
        refreshToggles();
    }

    public void togglePortals() {
        modifiers.setPortals(!modifiers.isPortals());
        refreshToggles();
    }

    public void toggleWrap() {
        modifiers.setWrap(!modifiers.isWrap());
        refreshToggles();
    }

    public void toggleFog() {
        if (pendingMode == null) return;
        modifiers.setFog(pendingMode, !modifiers.isFog(pendingMode));
        refreshToggles();
    }

    private void refreshToggles() {
        screens.syncToggles(pendingMode);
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
        countdownTimer.stop();
        menuSnake.stop();
        game.reset(mode, modifiers);
        popup.hide();
        pendingMode = null;

        if (mode.startsOnInput()) {
            countdown = 0;
            awaitingInput = true;
            state = GameState.READY;
        } else {
            countdown = COUNTDOWN_SECONDS;
            awaitingInput = false;
            state = GameState.COUNTDOWN;
            countdownTimer.restart();
        }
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

    /** The first direction key of a game that waits for input. */
    public void startFromInput(Direction first) {
        if (state != GameState.READY) return;

        awaitingInput = false;
        state = GameState.PLAYING;
        applySpeed();
        timer.start();
        game.queueDirection(first);
        viewChanged();
    }

    /** Works during the countdown and while waiting for the first key too. */
    public void pauseGame() {
        timer.stop();
        countdownTimer.stop();
        state = GameState.PAUSED;
        pauseSettingsOpen = false;
        screens.showPause();
    }

    public void resumeGame() {
        pauseSettingsOpen = false;
        popup.hide();
        if (awaitingInput) {   // paused before the first key
            state = GameState.READY;
        } else if (countdown > 0) {   // paused before the game started
            state = GameState.COUNTDOWN;
            countdownTimer.restart();
        } else {
            state = GameState.PLAYING;
            applySpeed();
            timer.start();
        }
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
