package snake;

import java.awt.Rectangle;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/** One clickable element of a popup: a button, a checkbox toggle, a tab or a slider. */
public class MenuButton {

    public enum Kind { BUTTON, TOGGLE, TAB, SLIDER }

    public final String label;

    /** Buttons, toggles and tabs: runs on click. Sliders: runs when the value was set for good (mouse released, key pressed). */
    public final Runnable action;

    public final Kind kind;
    public final Rectangle bounds = new Rectangle();

    /** Sliders only: the bar the knob moves along. Set by the popup layout. */
    public final Rectangle track = new Rectangle();

    /** Key shortcut shown as a small badge ("1", "Esc"). Empty = none. */
    public String hint = "";

    /** Small second line under the label (normal buttons only). Empty = none. */
    public String subtitle = "";

    /** If not empty, a section header with this text is drawn above the button. */
    public String section = "";

    /** Toggles: whether the option is switched on. Tabs: whether the tab is the selected one. */
    public boolean on;

    // Sliders only.
    public int value;
    public int min;
    public int max = 100;
    public int step = 1;
    private IntConsumer onValue;
    private IntFunction<String> format = v -> v + "%";

    public MenuButton(String label, Runnable action) {
        this(label, action, Kind.BUTTON);
    }

    private MenuButton(String label, Runnable action, Kind kind) {
        this.label = label;
        this.action = action;
        this.kind = kind;
    }

    /** A checkbox-style button. The label stays the same; the checkbox shows the state. */
    public static MenuButton toggle(String label, boolean on, Runnable action) {
        MenuButton b = new MenuButton(label, action, Kind.TOGGLE);
        b.on = on;
        return b;
    }

    /** A tab: consecutive tabs in a popup share one row. */
    public static MenuButton tab(String label, boolean selected, Runnable action) {
        MenuButton b = new MenuButton(label, action, Kind.TAB);
        b.on = selected;
        return b;
    }

    /**
     * A horizontal slider.
     * @param step      the value moves in steps of this size (mouse and keys)
     * @param format    turns the value into the text shown next to the label
     * @param onValue   called every time the value changes (while dragging too)
     * @param onRelease called when the value was set for good: the mouse was released after a drag, or a key moved it
     */
    public static MenuButton slider(String label, int min, int max, int step, int value,
                                    IntFunction<String> format, IntConsumer onValue, Runnable onRelease) {
        MenuButton b = new MenuButton(label, onRelease, Kind.SLIDER);
        b.min = min;
        b.max = max;
        b.step = step;
        b.value = Math.max(min, Math.min(max, value));
        b.format = format;
        b.onValue = onValue;
        return b;
    }

    public MenuButton withHint(String hint) {
        this.hint = hint;
        return this;
    }

    public MenuButton withSubtitle(String subtitle) {
        this.subtitle = subtitle;
        return this;
    }

    public MenuButton withSection(String section) {
        this.section = section;
        return this;
    }

    /** Sliders: sets the value (snapped to the step and clamped to min..max) and tells the listener if it changed. */
    public void setValue(int v) {
        int snapped = min + Math.round((v - min) / (float) step) * step;
        int clamped = Math.max(min, Math.min(max, snapped));
        if (clamped == value) return;
        value = clamped;
        if (onValue != null) onValue.accept(value);
    }

    /** Sliders: the value that belongs to the mouse x position. */
    public int valueAt(int x) {
        if (track.width <= 0) return value;
        float f = (x - track.x) / (float) track.width;
        return min + Math.round(f * (max - min));
    }

    /** Sliders: where the value sits between min and max, 0..1. */
    public float fraction() {
        return max == min ? 0f : (value - min) / (float) (max - min);
    }

    /** Sliders: the value as shown on screen. */
    public String valueText() {
        return format.apply(value);
    }
}
