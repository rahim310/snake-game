package snake.ui;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The popup's contents and interaction state. */
public class Popup {

    public static final String[] NO_INFO = new String[0];

    private final PopupPainter painter = new PopupPainter();
    private final List<MenuButton> buttons = new ArrayList<>();
    private final List<PopupLayout.Header> headers = new ArrayList<>();
    private final Rectangle box = new Rectangle();
    private boolean visible;
    private String title = "";
    private String[] info = NO_INFO;
    private MenuButton hovered;
    private Slider dragging;
    private Slider focused;   // controlled by the keyboard

    public void show(String title, String[] info, MenuButton... newButtons) {
        show(title, info, 0, newButtons);
    }

    public void show(String title, String[] info, int minHeight, MenuButton... newButtons) {
        hide();
        this.title = title;
        this.info = info;
        buttons.addAll(Arrays.asList(newButtons));
        visible = true;
        PopupLayout.arrange(buttons, info.length, minHeight, box, headers);
    }

    public void hide() {
        visible = false;
        buttons.clear();
        headers.clear();
        hovered = null;
        dragging = null;
        focused = null;
    }

    public void draw(Graphics2D g) {
        if (!visible) return;
        painter.paint(g, box, title, info, headers, buttons,
                b -> b == hovered || b == dragging || b == focused);
    }

    public boolean isHovering() { return hovered != null; }

    public MenuButton buttonAt(Point p) {
        for (MenuButton b : buttons) {
            if (b.bounds.contains(p)) return b;
        }
        return null;
    }

    /** Returns true if the hovered button changed. */
    public boolean setHovered(MenuButton b) {
        if (b == hovered) return false;
        hovered = b;
        return true;
    }

    public Slider getFocused() { return focused; }

    public void setFocused(Slider s) { focused = s; }

    public void beginDrag(Slider slider, int x) {
        dragging = slider;
        focused = slider;
        slider.setValue(slider.valueAt(x));
    }

    public boolean isDragging() { return dragging != null; }

    public void dragTo(int x) {
        if (dragging != null) dragging.setValue(dragging.valueAt(x));
    }

    /** Returns the slider that was being dragged, or null. */
    public Slider endDrag() {
        Slider slider = dragging;
        dragging = null;
        return slider;
    }
}
