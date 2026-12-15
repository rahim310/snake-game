package snake;

import java.awt.Rectangle;

public class MenuButton {
    public final String label;
    public final Runnable action;
    public final Rectangle bounds = new Rectangle();

    /** Toggles are drawn as checkboxes and grouped under an OPTIONS header, apart from the normal buttons. */
    public final boolean isToggle;

    /** Toggle buttons only: whether the option is currently switched on. */
    public boolean on;

    public MenuButton(String label, Runnable action) {
        this(label, action, false, false);
    }

    private MenuButton(String label, Runnable action, boolean isToggle, boolean on) {
        this.label = label;
        this.action = action;
        this.isToggle = isToggle;
        this.on = on;
    }

    /** A checkbox-style button. The label stays the same; the checkbox shows the state. */
    public static MenuButton toggle(String label, boolean on, Runnable action) {
        return new MenuButton(label, action, true, on);
    }
}
