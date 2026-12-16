package snake.control;

import java.util.ArrayList;
import java.util.List;
import snake.resources.Sounds;
import snake.storage.Settings;
import snake.ui.MenuButton;
import snake.ui.Popup;
import snake.ui.Slider;

/** The settings sliders, shared by the menu tab and the pause screen. */
final class SettingsScreen {
    private static final int VOLUME_STEP = 5;
    private static final int SPEED_STEP = 10;
    private static final int SHRINK_STEP = 400;

    private final Popup popup;
    private final List<Slider> sliders = new ArrayList<>();
    private Slider sound;
    private Slider speed;
    private Slider shrink;
    private Slider difficulty;
    private int previewedVolume;

    SettingsScreen(Popup popup) {
        this.popup = popup;
    }

    void clear() {
        sliders.clear();
        sound = null;
        speed = null;
        shrink = null;
        difficulty = null;
    }

    /** No shrink or difficulty sliders during a game: a running game keeps its rules. */
    void addTo(List<MenuButton> items, boolean gameInProgress, Runnable onReset) {
        clear();

        previewedVolume = Settings.getVolume();
        sound = new Slider("Sound", 0, 100, VOLUME_STEP, Settings.getVolume(),
                v -> v == 0 ? "Muted" : v + "%", Settings::setVolume, this::volumeReleased);
        sound.withSection("AUDIO");
        speed = new Slider("Speed", Settings.MIN_SPEED, Settings.MAX_SPEED, SPEED_STEP,
                Settings.getSpeed(), v -> v + "%", Settings::setSpeed, Settings::save);
        speed.withSection("GAMEPLAY");
        add(items, sound);
        add(items, speed);

        if (!gameInProgress) {
            shrink = new Slider("Arena shrink", Settings.MIN_SHRINK_MS, Settings.MAX_SHRINK_MS,
                    SHRINK_STEP, Settings.getShrinkMs(),
                    v -> (v / 1000) + "." + (v % 1000) / 100 + "s", Settings::setShrinkMs, Settings::save);
            add(items, shrink);

            difficulty = new Slider("AI difficulty", Settings.MIN_AI_LEVEL, Settings.MAX_AI_LEVEL, 1,
                    Settings.getAiLevel(), Settings::aiName, Settings::setAiLevel, Settings::save);
            add(items, difficulty);
        }

        items.add(new MenuButton("Reset defaults", onReset).withHint("R"));
    }

    private void add(List<MenuButton> items, Slider slider) {
        sliders.add(slider);
        items.add(slider);
    }

    void focusFirst() {
        if (!sliders.isEmpty()) popup.setFocused(sliders.get(0));
    }

    void moveFocus(int direction) {
        if (sliders.isEmpty()) return;

        if (popup.getFocused() == null) {
            popup.setFocused(sliders.get(direction > 0 ? 0 : sliders.size() - 1));
            return;
        }
        int i = Math.max(0, sliders.indexOf(popup.getFocused()));
        popup.setFocused(sliders.get(Math.floorMod(i + direction, sliders.size())));
    }

    void adjust(int direction) {
        Slider slider = popup.getFocused();
        if (slider == null) return;

        slider.setValue(slider.value + direction * slider.step);
        slider.action.run();
    }

    void reset(boolean includeGameRules) {
        Settings.resetDefaults(includeGameRules);
        previewedVolume = Settings.getVolume();
        if (sound != null) sound.value = Settings.getVolume();
        if (speed != null) speed.value = Settings.getSpeed();
        if (shrink != null) shrink.value = Settings.getShrinkMs();
        if (difficulty != null) difficulty.value = Settings.getAiLevel();
    }

    /** Previews the new volume, only if it changed. */
    private void volumeReleased() {
        Settings.save();
        if (Settings.getVolume() == previewedVolume) return;

        previewedVolume = Settings.getVolume();
        Sounds.play(Sounds.Effect.TURN);
    }
}
