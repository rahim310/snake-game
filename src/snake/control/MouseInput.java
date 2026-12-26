package snake.control;

import java.awt.Component;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.SwingUtilities;
import snake.ui.MenuButton;
import snake.ui.Popup;
import snake.ui.Slider;

public class MouseInput extends MouseAdapter {

    private final GameController controller;
    private final Component view;

    public MouseInput(GameController controller, Component view) {
        this.controller = controller;
        this.view = view;
    }

    @Override
    public void mousePressed(MouseEvent e) {
        view.requestFocusInWindow();
        if (!SwingUtilities.isLeftMouseButton(e)) return;

        Popup popup = controller.getPopup();
        MenuButton button = popup.buttonAt(e.getPoint());
        if (button instanceof Slider) {
            popup.beginDrag((Slider) button, e.getX());
            controller.viewChanged();
        } else if (button != null) {
            button.action.run();
        }
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        Popup popup = controller.getPopup();
        if (!popup.isDragging()) return;

        popup.dragTo(e.getX());
        controller.viewChanged();
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        if (!SwingUtilities.isLeftMouseButton(e)) return;
        Slider slider = controller.getPopup().endDrag();
        if (slider != null) {
            slider.action.run();
            controller.viewChanged();
        }
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        updateHover(e.getPoint());
    }

    @Override
    public void mouseExited(MouseEvent e) {
        updateHover(null);
    }

    private void updateHover(Point p) {
        Popup popup = controller.getPopup();
        if (popup.setHovered(p == null ? null : popup.buttonAt(p))) {
            controller.viewChanged();
        }
    }
}
