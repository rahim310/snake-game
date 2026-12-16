package snake;

import java.util.ArrayList;
import java.util.List;
import javax.swing.Timer;

public class GameController {

    /** The two tabs of the main menu. */
    private static final int TAB_PLAY = 0;
    private static final int TAB_SETTINGS = 1;

    private static final String[] NO_INFO = new String[0];
    private static final int COUNTDOWN_SECONDS = 3;

    // Both menu tabs are this tall (the height of the play tab), so the box does not jump when you switch tabs.
    private static final int MENU_MIN_HEIGHT = 506;

    private static final int VOLUME_STEP = 5;   // percent per click of the slider and per key press
    private static final int SPEED_STEP = 10;
    private static final int SHRINK_STEP = 400; // ms per click or key press of the shrink slider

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
    private final Timer deathTimer = new Timer(Game.DyingSnake.DURATION_MS, e -> endGame());
    private final Runnable onChange;   // tells the view to repaint
    private GameState state = GameState.MENU;
    private GameMode mode = GameModes.ALL.get(0);
    private int countdown;
    private Snake menuSnake;                  // null unless the menu is on screen
    private int menuTab = TAB_PLAY;           // which tab of the main menu is open
    private boolean pauseSettingsOpen;        // the pause screen shows the settings instead of its buttons
    private MenuButton nemesisButton;         // the toggle buttons of the menu tab that is on screen (null if not on this tab)
    private MenuButton portalsButton;
    private MenuButton wrapButton;
    private final List<MenuButton> settingSliders = new ArrayList<>();   // empty unless a settings screen is on screen
    private MenuButton soundSlider;
    private MenuButton speedSlider;
    private MenuButton shrinkSlider;

    public GameController(Runnable onChange) {
        this.onChange = onChange;
        deathTimer.setRepeats(false);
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
        deathTimer.stop();
        timer.stop();
        countdownTimer.stop();
        game.reset(GameModes.ALL.get(0), MENU_OPTIONS);
        state = GameState.MENU;
        menuSnake = null;   // a fresh one starts each time the menu opens
        updateMenuSnake();

        pauseSettingsOpen = false;
        menuTab = TAB_PLAY;
        showMenu();
    }

    // ---- main menu ----

    /** Builds the popup of the main menu for the open tab. */
    private void showMenu() {
        List<MenuButton> items = new ArrayList<>();
        items.add(MenuButton.tab("PLAY", menuTab == TAB_PLAY, () -> selectMenuTab(TAB_PLAY)));
        items.add(MenuButton.tab("SETTINGS", menuTab == TAB_SETTINGS, () -> selectMenuTab(TAB_SETTINGS)));

        clearSettingSliders();
        nemesisButton = null;
        portalsButton = null;
        wrapButton = null;

        if (menuTab == TAB_PLAY) {
            for (int i = 0; i < GameModes.ALL.size(); i++) {
                GameMode m = GameModes.ALL.get(i);
                MenuButton b = new MenuButton(m.name(), () -> startGame(m))
                        .withHint(String.valueOf(i + 1))
                        .withSubtitle(m.description());
                if (i == 0) b.withSection("GAME MODES");
                items.add(b);
            }
            nemesisButton = MenuButton.toggle("Nemesis", options.isNemesis(), this::toggleNemesis)
                    .withHint("N").withSection("OPTIONS");
            portalsButton = MenuButton.toggle("Portals", options.isPortals(), this::togglePortals).withHint("P");
            wrapButton = MenuButton.toggle("Wrap edges", options.isWrap(), this::toggleWrap).withHint("W");
            items.add(nemesisButton);
            items.add(portalsButton);
            items.add(wrapButton);
        } else {
            addSettingSliders(items, false);
        }

        popup.show("SNAKE", NO_INFO, MENU_MIN_HEIGHT, items.toArray(new MenuButton[0]));
        focusFirstSlider();
        viewChanged();
    }

    /** Opens a tab of the main menu. Does nothing outside the menu. */
    public void selectMenuTab(int tab) {
        if (state != GameState.MENU) return;
        menuTab = tab;
        showMenu();
    }

    /** Menu toggle: a rival snake races you for food. Only takes effect when a game starts. */
    public void toggleNemesis() {
        options.setNemesis(!options.isNemesis());
        if (nemesisButton != null) nemesisButton.on = options.isNemesis();
        viewChanged();
    }

    /** Menu toggle: pairs of portals. Only takes effect when a game starts. */
    public void togglePortals() {
        options.setPortals(!options.isPortals());
        if (portalsButton != null) portalsButton.on = options.isPortals();
        viewChanged();
    }

    /** Menu toggle: the grid edges teleport you to the other side. Only takes effect when a game starts. */
    public void toggleWrap() {
        options.setWrap(!options.isWrap());
        if (wrapButton != null) wrapButton.on = options.isWrap();
        viewChanged();
    }

    // ---- settings (the menu's settings tab and the pause screen's settings) ----

    /** True while a settings screen is on screen: the settings tab of the menu, or the settings of the pause screen. */
    public boolean isSettingsOpen() {
        return (state == GameState.MENU && menuTab == TAB_SETTINGS)
                || (state == GameState.PAUSED && pauseSettingsOpen);
    }

    /** Opens the settings: the settings tab on the main menu, or the settings screen on the pause screen. */
    public void openSettings() {
        if (state == GameState.MENU) {
            selectMenuTab(TAB_SETTINGS);
        } else if (state == GameState.PAUSED) {
            pauseSettingsOpen = true;
            showPauseSettings();
        }
    }

    /** Leaves the settings: back to the play tab, or back to the pause screen. */
    public void closeSettings() {
        if (state == GameState.MENU) {
            selectMenuTab(TAB_PLAY);
        } else if (state == GameState.PAUSED) {
            pauseSettingsOpen = false;
            showPause();
        }
    }

    /** Settings screen: moves the keyboard focus to the next slider (direction +1) or the previous one (-1). */
    public void moveSettingsFocus(int direction) {
        if (settingSliders.isEmpty()) return;

        int i = Math.max(0, settingSliders.indexOf(popup.getFocused()));
        popup.setFocused(settingSliders.get(Math.floorMod(i + direction, settingSliders.size())));
        viewChanged();
    }

    /** Settings screen: moves the focused slider one step down (-1) or up (+1). */
    public void adjustSetting(int direction) {
        MenuButton slider = popup.getFocused();
        if (slider == null || slider.kind != MenuButton.Kind.SLIDER) return;

        slider.setValue(slider.value + direction * slider.step);
        slider.action.run();   // the value is final now: save it
        viewChanged();
    }

    /** Settings screen: restores the visible settings to their defaults and updates the sliders. */
    public void resetSettings() {
        if (!isSettingsOpen()) return;

        Settings.resetDefaults(state == GameState.MENU);
        if (soundSlider != null) soundSlider.value = Settings.getVolume();
        if (speedSlider != null) speedSlider.value = Settings.getSpeed();
        if (shrinkSlider != null) shrinkSlider.value = Settings.getShrinkMs();
        viewChanged();
    }

    private void clearSettingSliders() {
        settingSliders.clear();
        soundSlider = null;
        speedSlider = null;
        shrinkSlider = null;
    }

    /**
     * Creates the sliders of the settings and adds them to the list of buttons of the screen being built.
     * The arena shrink pace is only offered outside a game: a running game keeps the pace it started with.
     */
    private void addSettingSliders(List<MenuButton> items, boolean gameInProgress) {
        clearSettingSliders();

        soundSlider = MenuButton.slider("Sound", 0, 100, VOLUME_STEP, Settings.getVolume(),
                v -> v == 0 ? "Muted" : v + "%", Settings::setVolume, this::volumeReleased)
                .withSection("AUDIO");
        speedSlider = MenuButton.slider("Speed", Settings.MIN_SPEED, Settings.MAX_SPEED, SPEED_STEP,
                Settings.getSpeed(), v -> v + "%", Settings::setSpeed, Settings::save)
                .withSection("GAMEPLAY");

        settingSliders.add(soundSlider);
        settingSliders.add(speedSlider);
        items.add(soundSlider);
        items.add(speedSlider);

        if (!gameInProgress) {
            shrinkSlider = MenuButton.slider("Arena shrink", Settings.MIN_SHRINK_MS, Settings.MAX_SHRINK_MS,
                    SHRINK_STEP, Settings.getShrinkMs(),
                    v -> (v / 1000) + "." + (v % 1000) / 100 + "s", Settings::setShrinkMs, Settings::save);
            settingSliders.add(shrinkSlider);
            items.add(shrinkSlider);
        }

        items.add(new MenuButton("Reset defaults", this::resetSettings).withHint("R"));
    }

    private void focusFirstSlider() {
        if (!settingSliders.isEmpty()) popup.setFocused(settingSliders.get(0));
    }

    /** The volume was set: keep it for next time and play a sample so the player hears the level. */
    private void volumeReleased() {
        Settings.save();
        Sounds.play(Sounds.Effect.EAT);
    }

    // ---- menu snake ----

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
            game.addDyingSnake(menuSnake, 0);   // slot 0 is the red skin
            menuSnake = newMenuSnake();
        }
        viewChanged();
    }

    // ---- playing ----

    /** Starts a game in the given mode. */
    public void startGame(GameMode newMode) {
        mode = newMode;
        restartGame();
    }

    /** Starts a new game in the current mode, after a short countdown. */
    public void restartGame() {
        deathTimer.stop();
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
        pauseSettingsOpen = false;
        showPause();
    }

    private void showPause() {
        clearSettingSliders();
        popup.show("PAUSED", NO_INFO,
                new MenuButton("Resume", this::resumeGame).withHint("Esc"),
                new MenuButton("Settings", this::openSettings).withHint("S"),
                new MenuButton("Main menu", this::goToMenu).withHint("M"));
        viewChanged();
    }

    /** The settings screen of the pause popup: the same sliders as the menu (minus the arena shrink), and a button back to the pause screen. */
    private void showPauseSettings() {
        List<MenuButton> items = new ArrayList<>();
        addSettingSliders(items, true);
        items.add(new MenuButton("Back", this::closeSettings).withHint("Esc"));

        popup.show("SETTINGS", NO_INFO, items.toArray(new MenuButton[0]));
        focusFirstSlider();
        viewChanged();
    }

    public void resumeGame() {
        state = GameState.PLAYING;
        pauseSettingsOpen = false;
        popup.hide();
        applySpeed();   // the speed may have been changed in the settings
        timer.start();
        viewChanged();
    }

    private void endGame() {
        deathTimer.stop();
        timer.stop();
        state = GameState.GAME_OVER;
        clearSettingSliders();

        MenuButton again = new MenuButton("Play again", this::restartGame).withHint("Enter");
        MenuButton menu = new MenuButton("Main menu", this::goToMenu).withHint("M");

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
        } else if (!game.getDyingSnakes().isEmpty()) {
            timer.stop();
            state = GameState.DYING;
            deathTimer.restart();
            viewChanged();
        } else {
            endGame();
        }
    }
}
