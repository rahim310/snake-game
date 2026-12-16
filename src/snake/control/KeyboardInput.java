package snake.control;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import snake.core.Direction;
import snake.mode.ChallengeDifficulty;
import snake.mode.GameModes;

public class KeyboardInput extends KeyAdapter {

    private final GameController controller;

    public KeyboardInput(GameController controller) {
        this.controller = controller;
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int key = e.getKeyCode();

        switch (controller.getState()) {
            case MENU:
                if (controller.isSettingsOpen()) settingsKey(key);
                else if (controller.getPendingMode() != null) optionsKey(e);
                else menuKey(e);
                break;
            case READY:
                readyKey(key);
                break;
            case PLAYING:
                if (key == KeyEvent.VK_ESCAPE) controller.pauseGame();
                else controller.getGame().queueDirection(directionFor(key));
                break;
            case PAUSED:
                if (controller.isSettingsOpen()) settingsKey(key);
                else pauseKey(key);
                break;
            case GAME_OVER:
                if (key == KeyEvent.VK_ENTER) controller.restartGame();
                else if (key == KeyEvent.VK_M) controller.goToMenu();
                break;
            case COUNTDOWN:
                if (key == KeyEvent.VK_ESCAPE) controller.pauseGame();
                else if (key == KeyEvent.VK_M) controller.goToMenu();
                break;
            case DYING:
                if (key == KeyEvent.VK_ESCAPE || key == KeyEvent.VK_M) controller.goToMenu();
                break;
        }
    }

    private void menuKey(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_S) {
            controller.openSettings();
            return;
        }
        int index = numberIndex(e);
        if (index >= 0 && index < GameModes.ALL.size()) {
            controller.chooseMode(GameModes.ALL.get(index));
        }
    }

    /** Keys of the Endless modifiers popup and the Challenge difficulty popup. */
    private void optionsKey(KeyEvent e) {
        int key = e.getKeyCode();
        if (key == KeyEvent.VK_ESCAPE || key == KeyEvent.VK_BACK_SPACE) {
            controller.closeOptions();
            return;
        }
        if (key == KeyEvent.VK_F) {
            controller.toggleFog();
            return;
        }

        if (controller.getPendingMode().challenge()) {
            ChallengeDifficulty[] levels = ChallengeDifficulty.values();
            int index = numberIndex(e);
            if (index >= 0 && index < levels.length) controller.startChallenge(levels[index]);
            return;
        }

        switch (key) {
            case KeyEvent.VK_N: controller.toggleNemesis(); break;
            case KeyEvent.VK_P: controller.togglePortals(); break;
            case KeyEvent.VK_W: controller.toggleWrap(); break;
            case KeyEvent.VK_ENTER: controller.startGame(controller.getPendingMode()); break;
            default: break;
        }
    }

    private void readyKey(int key) {
        Direction d = directionFor(key);
        if (key == KeyEvent.VK_ESCAPE) controller.pauseGame();
        else if (key == KeyEvent.VK_M) controller.goToMenu();
        else if (d != null) controller.startFromInput(d);
    }

    /** 0 for key 1, 1 for key 2 and so on, from the top row or the number pad. -1 for other keys. */
    private static int numberIndex(KeyEvent e) {
        int key = e.getKeyCode();
        if (key >= KeyEvent.VK_1 && key <= KeyEvent.VK_9) return key - KeyEvent.VK_1;
        if (key >= KeyEvent.VK_NUMPAD1 && key <= KeyEvent.VK_NUMPAD9) return key - KeyEvent.VK_NUMPAD1;

        // With Num Lock off, the pad sends navigation keys instead of digits.
        if (e.getKeyLocation() == KeyEvent.KEY_LOCATION_NUMPAD) {
            if (key == KeyEvent.VK_END) return 0;
            if (key == KeyEvent.VK_DOWN || key == KeyEvent.VK_KP_DOWN) return 1;
            if (key == KeyEvent.VK_PAGE_DOWN) return 2;
        }
        return -1;
    }

    private void pauseKey(int key) {
        if (key == KeyEvent.VK_ESCAPE) controller.resumeGame();
        else if (key == KeyEvent.VK_S) controller.openSettings();
        else if (key == KeyEvent.VK_M) controller.goToMenu();
    }

    private void settingsKey(int key) {
        switch (key) {
            case KeyEvent.VK_R:
                controller.resetSettings();
                break;
            case KeyEvent.VK_ESCAPE:
            case KeyEvent.VK_BACK_SPACE:
                controller.closeSettings();
                break;
            default:
                Direction d = directionFor(key);
                if (d == Direction.UP) controller.moveSettingsFocus(-1);
                else if (d == Direction.DOWN) controller.moveSettingsFocus(1);
                else if (d == Direction.LEFT) controller.adjustSetting(-1);
                else if (d == Direction.RIGHT) controller.adjustSetting(1);
        }
    }

    private static Direction directionFor(int key) {
        switch (key) {
            case KeyEvent.VK_UP:
            case KeyEvent.VK_W:
                return Direction.UP;
            case KeyEvent.VK_DOWN:
            case KeyEvent.VK_S:
                return Direction.DOWN;
            case KeyEvent.VK_LEFT:
            case KeyEvent.VK_A:
                return Direction.LEFT;
            case KeyEvent.VK_RIGHT:
            case KeyEvent.VK_D:
                return Direction.RIGHT;
            default:
                return null;
        }
    }
}
