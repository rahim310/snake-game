package snake.control;

import java.util.ArrayList;
import java.util.List;
import snake.game.Game;
import snake.mode.ChallengeDifficulty;
import snake.mode.GameMode;
import snake.mode.GameModes;
import snake.mode.Modifiers;
import snake.storage.ScoreBoard;
import snake.ui.MenuButton;
import snake.ui.Popup;

/** Fills the popup for each screen. */
final class MenuScreens {
    private static final int MENU_MIN_HEIGHT = 458;   // the settings tab sets the height, the play tab matches it

    private final GameController controller;
    private final Popup popup;
    private final Modifiers modifiers;
    private final SettingsScreen settings;
    private MenuButton nemesis;
    private MenuButton portals;
    private MenuButton wrap;
    private MenuButton fog;

    MenuScreens(GameController controller, Popup popup, Modifiers modifiers, SettingsScreen settings) {
        this.controller = controller;
        this.popup = popup;
        this.modifiers = modifiers;
        this.settings = settings;
    }

    void showMainMenu(int tab) {
        showMainMenu(tab, false);
    }

    void showMainMenu(int tab, boolean focusTab) {
        List<MenuButton> items = new ArrayList<>();
        MenuButton playTab = MenuButton.tab("PLAY", tab == GameController.TAB_PLAY,
                () -> controller.selectMenuTab(GameController.TAB_PLAY));
        MenuButton settingsTab = MenuButton.tab("SETTINGS", tab == GameController.TAB_SETTINGS,
                () -> controller.selectMenuTab(GameController.TAB_SETTINGS));
        items.add(playTab);
        items.add(settingsTab);

        settings.clear();
        clearToggles();

        if (tab == GameController.TAB_PLAY) {
            addPlayItems(items);
        } else {
            settings.addTo(items, false, controller::resetSettings);
        }

        popup.show("SNAKE", Popup.NO_INFO, MENU_MIN_HEIGHT, items.toArray(new MenuButton[0]));
        if (focusTab) {
            popup.setFocused(tab == GameController.TAB_PLAY ? playTab : settingsTab);
        } else {
            settings.focusFirst();
        }
        controller.viewChanged();
    }

    private void addPlayItems(List<MenuButton> items) {
        for (int i = 0; i < GameModes.ALL.size(); i++) {
            GameMode m = GameModes.ALL.get(i);
            MenuButton b = new MenuButton(m.name(), () -> controller.chooseMode(m))
                    .withHint(String.valueOf(i + 1))
                    .withSubtitle(m.description());
            if (i == 0) b.withSection("GAME MODES");
            items.add(b);
        }
    }

    /** The popup that opens when Endless is chosen. */
    void showModifierOptions(GameMode mode) {
        clearToggles();
        nemesis = MenuButton.toggle("Nemesis", modifiers.isNemesis(), controller::toggleNemesis)
                .withHint("N").withSection("MODIFIERS");
        portals = MenuButton.toggle("Portals", modifiers.isPortals(), controller::togglePortals).withHint("P");
        wrap = MenuButton.toggle("Wrap edges", modifiers.isWrap(), controller::toggleWrap).withHint("W");
        fog = MenuButton.toggle("Fog", modifiers.isFog(mode), controller::toggleFog).withHint("F");
        popup.show(mode.name().toUpperCase(), Popup.NO_INFO,
                nemesis, portals, wrap, fog,
                new MenuButton("Start", () -> controller.startGame(mode)).withHint("Enter"),
                new MenuButton("Back", controller::closeOptions).withHint("Esc"));
        controller.viewChanged();
    }

    /** The popup that opens when Challenge is chosen: pick a difficulty to start. */
    void showChallengeOptions(GameMode mode) {
        clearToggles();

        List<MenuButton> items = new ArrayList<>();
        ChallengeDifficulty[] levels = ChallengeDifficulty.values();
        for (int i = 0; i < levels.length; i++) {
            ChallengeDifficulty level = levels[i];
            MenuButton b = new MenuButton(level.label(), () -> controller.startChallenge(level))
                    .withHint(String.valueOf(i + 1))
                    .withSubtitle(level.description());
            if (i == 0) b.withSection("DIFFICULTY");
            items.add(b);
        }

        fog = MenuButton.toggle("Fog", modifiers.isFog(mode), controller::toggleFog)
                .withHint("F").withSection("MODIFIERS");
        items.add(fog);
        items.add(new MenuButton("Back", controller::closeOptions).withHint("Esc"));

        popup.show(mode.name().toUpperCase(), Popup.NO_INFO, items.toArray(new MenuButton[0]));
        controller.viewChanged();
    }

    /** The popup that opens when Free For All is chosen: arena timing. */
    void showBattleOptions(GameMode mode) {
        clearToggles();

        List<MenuButton> items = new ArrayList<>();
        settings.addShrinkTo(items);
        items.add(new MenuButton("Start", () -> controller.startGame(mode)).withHint("Enter"));
        items.add(new MenuButton("Back", controller::closeOptions).withHint("Esc"));

        popup.show(mode.name().toUpperCase(), Popup.NO_INFO, items.toArray(new MenuButton[0]));
        settings.focusFirst();
        controller.viewChanged();
    }

    private void clearToggles() {
        nemesis = null;
        portals = null;
        wrap = null;
        fog = null;
    }

    void syncToggles(GameMode mode) {
        if (nemesis != null) nemesis.on = modifiers.isNemesis();
        if (portals != null) portals.on = modifiers.isPortals();
        if (wrap != null) wrap.on = modifiers.isWrap();
        if (fog != null) fog.on = modifiers.isFog(mode);
    }

    void showPause() {
        settings.clear();
        popup.show("PAUSED", Popup.NO_INFO,
                new MenuButton("Resume", controller::resumeGame).withHint("Esc"),
                new MenuButton("Settings", controller::openSettings).withHint("S"),
                mainMenuButton());
        controller.viewChanged();
    }

    void showPauseSettings() {
        List<MenuButton> items = new ArrayList<>();
        settings.addTo(items, true, controller::resetSettings);
        items.add(new MenuButton("Back", controller::closeSettings).withHint("Esc"));

        popup.show("SETTINGS", Popup.NO_INFO, items.toArray(new MenuButton[0]));
        settings.focusFirst();
        controller.viewChanged();
    }

    void showGameOver(Game game, GameMode mode) {
        String title = game.hasWon() ? "YOU WIN!" : "GAME OVER";
        String[] info;
        if (mode.challenge()) {
            info = game.hasWon()
                    ? new String[] { "Steps: " + game.getSteps(), "Shortest path: " + game.getShortestPath() }
                    : new String[] { "Steps: " + game.getSteps() };
        } else if (game.hasWon()) {
            info = new String[] { "Last snake standing" };
        } else if (mode.battle()) {
            info = new String[] { "Position: " + ordinal(game.getPlacement()) + " of " + game.totalSnakes() };
        } else {
            ScoreBoard scores = game.getScoreBoard();
            info = new String[] {
                    "Score: " + scores.getScore(),
                    (scores.isNewBest() ? "New best: " : "Best: ") + scores.getBest() };
        }
        popup.show(title, info,
                new MenuButton("Play again", controller::restartGame).withHint("Enter"),
                new MenuButton("Main menu", controller::goToMenu).withHint("Esc"));
        controller.viewChanged();
    }

    private MenuButton mainMenuButton() {
        return new MenuButton("Main menu", controller::goToMenu).withHint("M");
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
}
