package snake.ui;

import java.awt.Rectangle;

/** A clickable popup element: button, checkbox toggle, tab or slider. */
public class MenuButton {

    public enum Kind { BUTTON, TOGGLE, TAB, SLIDER }

    public final String label;
    public final Runnable action;   // sliders: runs when the value is final
    public final Kind kind;
    public final Rectangle bounds = new Rectangle();
    public String hint = "";        // key shortcut badge
    public String subtitle = "";
    public String section = "";     // header drawn above
    public boolean on;              // checked toggle or selected tab

    public MenuButton(String label, Runnable action) {
        this(label, action, Kind.BUTTON);
    }

    MenuButton(String label, Runnable action, Kind kind) {
        this.label = label;
        this.action = action;
        this.kind = kind;
    }

    public static MenuButton toggle(String label, boolean on, Runnable action) {
        MenuButton b = new MenuButton(label, action, Kind.TOGGLE);
        b.on = on;
        return b;
    }

    public static MenuButton tab(String label, boolean selected, Runnable action) {
        MenuButton b = new MenuButton(label, action, Kind.TAB);
        b.on = selected;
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
}
