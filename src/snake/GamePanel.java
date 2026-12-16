package snake;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JPanel;
import javax.swing.Timer;

public class GamePanel extends JPanel {

    private static final int FRAME_MS = 10;   // redraw interval: the snakes glide between two game ticks

    private final GameController controller;
    private final Renderer renderer = new Renderer(new Assets());

    public GamePanel() {
        Sounds.load();
        setPreferredSize(new Dimension(Layout.PANEL_W, Layout.PANEL_H));
        setFocusable(true);

        controller = new GameController(this::refresh);
        addKeyListener(new KeyboardInput(controller));

        MouseInput mouse = new MouseInput(controller, this);
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        controller.goToMenu();
        new Timer(FRAME_MS, e -> repaint()).start();
    }

    private void refresh() {
        boolean overButton = controller.getPopup().isHovering();
        setCursor(overButton ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        renderer.render((Graphics2D) g, controller.getGame(), controller.getPopup(),
                controller.getState() != GameState.MENU, controller.getCountdown(), controller.getMenuSnake());
    }
}
