package snake.control;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import snake.core.Direction;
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
                else menuKey(key);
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
            case DYING:
                if (key == KeyEvent.VK_ESCAPE || key == KeyEvent.VK_M) controller.goToMenu();
                break;
        }
    }

    private void menuKey(int key) {
        switch (key) {
            case KeyEvent.VK_S: controller.openSettings(); break;
            case KeyEvent.VK_N: controller.toggleNemesis(); break;
            case KeyEvent.VK_P: controller.togglePortals(); break;
            case KeyEvent.VK_W: controller.toggleWrap(); break;
            default:
                int index = key - KeyEvent.VK_1;
                if (index >= 0 && index < GameModes.ALL.size()) {
                    controller.startGame(GameModes.ALL.get(index));
                }
        }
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
