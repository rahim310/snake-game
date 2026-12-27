package snake.control;

import java.util.ArrayList;
import java.util.List;
import snake.resources.Sounds;
import snake.storage.Settings;
import snake.ui.MenuButton;
import snake.ui.Popup;
import snake.ui.Slider;

/** The settings sliders: menu tab, pause screen and the Free For All popup. */
final class SettingsScreen {
    private static final int VOLUME_STEP = 5;
    private static final int SPEED_STEP = 10;
    private static final int FIRST_SHRINK_STEP = 1000;
    private static final int SHRINK_STEP = 100;

    private final Popup popup;
    private final List<Slider> sliders = new ArrayList<>();
    private Slider sound;
    private Slider speed;
    private Slider difficulty;
    private int previewedVolume;

    SettingsScreen(Popup popup) {
        this.popup = popup;
    }

    void clear() {
        sliders.clear();
        sound = null;
        speed = null;
        difficulty = null;
    }

    /** No difficulty slider during a game: a running game keeps its rules. */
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
            difficulty = new Slider("AI difficulty", Settings.MIN_AI_LEVEL, Settings.MAX_AI_LEVEL, 1,
                    Settings.getAiLevel(), Settings::aiName, Settings::setAiLevel, Settings::save);
            add(items, difficulty);
        }

        items.add(new MenuButton("Reset defaults", onReset).withHint("R"));
    }

    /** The arena timing sliders of Free For All. */
    void addShrinkTo(List<MenuButton> items) {
        clear();

        Slider first = new Slider("Initial shrink", Settings.MIN_FIRST_SHRINK_MS,
                Settings.MAX_FIRST_SHRINK_MS, FIRST_SHRINK_STEP, Settings.getFirstShrinkMs(),
                v -> (v / 1000) + "s", Settings::setFirstShrinkMs, Settings::save);
        first.withSection("ARENA");
        Slider every = new Slider("Shrink every", Settings.MIN_SHRINK_MS, Settings.MAX_SHRINK_MS,
                SHRINK_STEP, Settings.getShrinkMs(),
                v -> (v / 1000) + "." + (v % 1000) / 100 + "s", Settings::setShrinkMs, Settings::save);
        add(items, first);
        add(items, every);
    }

    private void add(List<MenuButton> items, Slider slider) {
        sliders.add(slider);
        items.add(slider);
    }

    void focusFirst() {
        if (!sliders.isEmpty()) popup.setFocused(sliders.get(0));
    }

    /** Left/Right on the focused slider. Does nothing if another button has the focus. */
    void adjust(int direction) {
        if (!(popup.getFocused() instanceof Slider)) return;
        Slider slider = (Slider) popup.getFocused();

        slider.setValue(slider.value + direction * slider.step);
        slider.action.run();
    }

    void reset(boolean includeGameRules) {
        Settings.resetDefaults(includeGameRules);
        previewedVolume = Settings.getVolume();
        if (sound != null) sound.value = Settings.getVolume();
        if (speed != null) speed.value = Settings.getSpeed();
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
