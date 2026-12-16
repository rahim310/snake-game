package snake.ui;

import java.awt.Rectangle;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

public final class Slider extends MenuButton {

    public final Rectangle track = new Rectangle();
    public final int step;
    public int value;
    private final int min;
    private final int max;
    private final IntFunction<String> format;
    private final IntConsumer onValue;   // called on every change, also while dragging

    public Slider(String label, int min, int max, int step, int value,
                  IntFunction<String> format, IntConsumer onValue, Runnable onRelease) {
        super(label, onRelease, Kind.SLIDER);
        this.min = min;
        this.max = max;
        this.step = step;
        this.value = clamp(value);
        this.format = format;
        this.onValue = onValue;
    }

    /** Snaps to the step and clamps. */
    public void setValue(int v) {
        int next = clamp(min + Math.round((v - min) / (float) step) * step);
        if (next == value) return;
        value = next;
        onValue.accept(value);
    }

    public int valueAt(int x) {
        if (track.width <= 0) return value;
        float f = (x - track.x) / (float) track.width;
        return min + Math.round(f * (max - min));
    }

    public float fraction() {
        return max == min ? 0f : (value - min) / (float) (max - min);
    }

    public String valueText() {
        return format.apply(value);
    }

    private int clamp(int v) {
        return Math.max(min, Math.min(max, v));
    }
}
