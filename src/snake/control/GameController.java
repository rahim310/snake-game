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
import snake.storage.Settings;
import snake.ui.MenuButton;
import snake.ui.Popup;
import snake.ui.Slider;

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

    /** Writes whatever is still waiting to be saved. */
    public void saveAll() {
        game.getScoreBoard().saveIfNeeded();
        Settings.flush();
    }

    /** Pauses when the window loses focus, if a game is running. */
    public void autoPause() {
        if (state == GameState.PLAYING || state == GameState.COUNTDOWN || state == GameState.READY) {
            pauseGame();
        }
    }

    public void goToMenu() {
        saveAll();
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
        selectMenuTab(tab, false);
    }

    private void selectMenuTab(int tab, boolean focusTab) {
        if (state != GameState.MENU) return;
        if (tab == menuTab && pendingMode == null) return;
        menuTab = tab;
        pendingMode = null;
        screens.showMainMenu(menuTab, focusTab);
    }

    public boolean isTabFocused() {
        MenuButton b = popup.getFocused();
        return b != null && b.kind == MenuButton.Kind.TAB;
    }

    /** Switches between the Play and Settings tabs and keeps focus on the active tab. */
    public void switchMenuTab(int direction) {
        if (state != GameState.MENU || pendingMode != null) return;
        selectMenuTab(Math.floorMod(menuTab + direction, 2), true);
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
        } else if (m.battle()) {
            pendingMode = m;
            screens.showBattleOptions(m);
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

    /** Moves the keyboard focus to the next (+1) or previous (-1) button of the open popup. */
    public void moveFocus(int direction) {
        popup.moveFocus(direction);
        viewChanged();
    }

    /** Runs the focused button. False if nothing is focused, or only a slider. */
    public boolean activateFocused() {
        MenuButton b = popup.getFocused();
        if (b == null || b instanceof Slider) return false;
        b.action.run();
        return true;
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
        if (game.isOpenDirection(first)) game.queueDirection(first);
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
            return;
        }
        // Recorded here, not in endGame(): leaving during the death animation must not dodge a loss.
        if (mode.battle()) game.getScoreBoard().recordResult(game.hasWon());

        if (!game.getDyingSnakes().isEmpty()) {
            timer.stop();
            state = GameState.DYING;
            deathTimer.restart();
            viewChanged();
        } else {
            endGame();
        }
    }

    public void skipDeath() {
        if (state == GameState.DYING) endGame();
    }

    private void endGame() {
        deathTimer.stop();
        timer.stop();
        state = GameState.GAME_OVER;
        settings.clear();
        saveAll();
        screens.showGameOver(game, mode);
    }

    private void applySpeed() {
        int delay = mode.tickDelay(game.getScoreBoard().getScore());
        timer.setDelay(delay);
        timer.setInitialDelay(delay);
    }
}
