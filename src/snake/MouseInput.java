package snake;

import java.awt.Component;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.SwingUtilities;


/** Clicks and hover on the popup's buttons. */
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

        MenuButton button = controller.getPopup().buttonAt(e.getPoint());
        if (button != null) button.action.run();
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
