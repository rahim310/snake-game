package snake.control;

import java.util.ArrayList;
import java.util.List;
import snake.game.Game;
import snake.mode.GameMode;
import snake.mode.GameModes;
import snake.mode.Options;
import snake.ui.MenuButton;
import snake.ui.Popup;

/** Fills the popup for each screen. */
final class MenuScreens {
    private static final int MENU_MIN_HEIGHT = 506;   // same height on both tabs

    private final GameController controller;
    private final Popup popup;
    private final Options options;
    private final SettingsScreen settings;
    private MenuButton nemesis;
    private MenuButton portals;
    private MenuButton wrap;

    MenuScreens(GameController controller, Popup popup, Options options, SettingsScreen settings) {
        this.controller = controller;
        this.popup = popup;
        this.options = options;
        this.settings = settings;
    }

    void showMainMenu(int tab) {
        List<MenuButton> items = new ArrayList<>();
        items.add(MenuButton.tab("PLAY", tab == GameController.TAB_PLAY,
                () -> controller.selectMenuTab(GameController.TAB_PLAY)));
        items.add(MenuButton.tab("SETTINGS", tab == GameController.TAB_SETTINGS,
                () -> controller.selectMenuTab(GameController.TAB_SETTINGS)));

        settings.clear();
        nemesis = null;
        portals = null;
        wrap = null;

        if (tab == GameController.TAB_PLAY) {
            addPlayItems(items);
        } else {
            settings.addTo(items, false, controller::resetSettings);
        }

        popup.show("SNAKE", Popup.NO_INFO, MENU_MIN_HEIGHT, items.toArray(new MenuButton[0]));
        settings.focusFirst();
        controller.viewChanged();
    }

    private void addPlayItems(List<MenuButton> items) {
        for (int i = 0; i < GameModes.ALL.size(); i++) {
            GameMode m = GameModes.ALL.get(i);
            MenuButton b = new MenuButton(m.name(), () -> controller.startGame(m))
                    .withHint(String.valueOf(i + 1))
                    .withSubtitle(m.description());
            if (i == 0) b.withSection("GAME MODES");
            items.add(b);
        }
        nemesis = MenuButton.toggle("Nemesis", options.isNemesis(), controller::toggleNemesis)
                .withHint("N").withSection("OPTIONS");
        portals = MenuButton.toggle("Portals", options.isPortals(), controller::togglePortals).withHint("P");
        wrap = MenuButton.toggle("Wrap edges", options.isWrap(), controller::toggleWrap).withHint("W");
        items.add(nemesis);
        items.add(portals);
        items.add(wrap);
    }

    void syncToggles() {
        if (nemesis != null) nemesis.on = options.isNemesis();
        if (portals != null) portals.on = options.isPortals();
        if (wrap != null) wrap.on = options.isWrap();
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
        String title = "GAME OVER";
        String info;
        if (game.hasWon()) {
            title = "YOU WIN!";
            info = "Last snake standing";
        } else if (mode.battle()) {
            info = "Position: " + ordinal(game.getPlacement()) + " of " + game.totalSnakes();
        } else {
            info = "Score: " + game.getScoreBoard().getScore();
        }
        popup.show(title, new String[] { info },
                new MenuButton("Play again", controller::restartGame).withHint("Enter"),
                mainMenuButton());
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
