package snake;

import java.awt.Rectangle;

public class MenuButton {
    public final String label;
    public final Runnable action;
    public final Rectangle bounds = new Rectangle();

    public MenuButton(String label, Runnable action) {
        this.label = label;
        this.action = action;
    }
}
