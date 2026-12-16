package snake;

import java.awt.Component;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.SwingUtilities;


/** Clicks, hover and slider dragging on the popup's buttons. */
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
        if (button == null) return;

        if (button.kind == MenuButton.Kind.SLIDER) {
            popup.beginDrag(button, e.getX());
            controller.viewChanged();
        } else {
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
        MenuButton slider = controller.getPopup().endDrag();
        if (slider != null) {
            slider.action.run();   // the sample sound at the new volume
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
        MenuButton button = (p == null) ? null : popup.buttonAt(p);
        if (popup.setHovered(button)) {
            controller.viewChanged();
        }
    }
}
