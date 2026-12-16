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

    SettingsScreen(Popup popup) {
        this.popup = popup;
    }

    void clear() {
        sliders.clear();
        sound = null;
        speed = null;
        shrink = null;
    }

    /** No shrink slider during a game: a running game keeps its pace. */
    void addTo(List<MenuButton> items, boolean gameInProgress, Runnable onReset) {
        clear();

        sound = new Slider("Sound", 0, 100, VOLUME_STEP, Settings.getVolume(),
                v -> v == 0 ? "Muted" : v + "%", Settings::setVolume, SettingsScreen::volumeReleased);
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

        int i = Math.max(0, sliders.indexOf(popup.getFocused()));
        popup.setFocused(sliders.get(Math.floorMod(i + direction, sliders.size())));
    }

    void adjust(int direction) {
        Slider slider = popup.getFocused();
        if (slider == null) return;

        slider.setValue(slider.value + direction * slider.step);
        slider.action.run();
    }

    void reset(boolean includeShrink) {
        Settings.resetDefaults(includeShrink);
        if (sound != null) sound.value = Settings.getVolume();
        if (speed != null) speed.value = Settings.getSpeed();
        if (shrink != null) shrink.value = Settings.getShrinkMs();
    }

    private static void volumeReleased() {
        Settings.save();
        Sounds.play(Sounds.Effect.EAT);   // sample at the new volume
    }
}
