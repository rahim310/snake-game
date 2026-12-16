package snake;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;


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
                if (controller.isSettingsOpen()) {
                    settingsKey(key);
                } else if (key == KeyEvent.VK_S) {
                    controller.openSettings();
                } else if (key == KeyEvent.VK_N) {
                    controller.toggleNemesis();
                } else if (key == KeyEvent.VK_P) {
                    controller.togglePortals();
                } else if (key == KeyEvent.VK_W) {
                    controller.toggleWrap();
                } else {
                    int index = key - KeyEvent.VK_1;
                    if (index >= 0 && index < GameModes.ALL.size()) {
                        controller.startGame(GameModes.ALL.get(index));
                    }
                }
                break;

            case COUNTDOWN:
                if (key == KeyEvent.VK_ESCAPE || key == KeyEvent.VK_M) controller.goToMenu();
                break;

            case PLAYING:
                if (key == KeyEvent.VK_ESCAPE) {
                    controller.pauseGame();
                } else {
                    controller.getGame().queueDirection(directionFor(key));
                }
                break;

            case PAUSED:
                if (controller.isSettingsOpen()) {
                    settingsKey(key);
                } else if (key == KeyEvent.VK_ESCAPE) {
                    controller.resumeGame();
                } else if (key == KeyEvent.VK_S) {
                    controller.openSettings();
                } else if (key == KeyEvent.VK_M) {
                    controller.goToMenu();
                }
                break;

            case GAME_OVER:
                if (key == KeyEvent.VK_ENTER) controller.restartGame();
                else if (key == KeyEvent.VK_M) controller.goToMenu();
                break;
            case DYING:
                if (key == KeyEvent.VK_ESCAPE || key == KeyEvent.VK_M) controller.goToMenu();
                break;
        }

    }

    /** Keys of a settings screen: up/down pick a slider, left/right change it, R resets defaults, Esc goes back. */
    private void settingsKey(int key) {
        switch (key) {
            case KeyEvent.VK_UP:
            case KeyEvent.VK_W:
                controller.moveSettingsFocus(-1);
                break;
            case KeyEvent.VK_DOWN:
            case KeyEvent.VK_S:
                controller.moveSettingsFocus(1);
                break;
            case KeyEvent.VK_LEFT:
            case KeyEvent.VK_A:
                controller.adjustSetting(-1);
                break;
            case KeyEvent.VK_RIGHT:
            case KeyEvent.VK_D:
                controller.adjustSetting(1);
                break;
            case KeyEvent.VK_R:
                controller.resetSettings();
                break;
            case KeyEvent.VK_ESCAPE:
            case KeyEvent.VK_BACK_SPACE:
                controller.closeSettings();
                break;
            default:
                break;
        }
    }

    private Direction directionFor(int key) {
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
