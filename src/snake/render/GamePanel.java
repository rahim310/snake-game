package snake.render;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import javax.swing.JPanel;
import javax.swing.Timer;
import snake.control.GameController;
import snake.control.GameState;
import snake.control.KeyboardInput;
import snake.control.MouseInput;
import snake.core.Layout;
import snake.resources.Assets;
import snake.resources.Sounds;

public class GamePanel extends JPanel {

    private static final int FRAME_MS = 10;

    private final GameController controller;
    private final Renderer renderer = new Renderer(new Assets());

    public GamePanel() {
        Sounds.loadAsync();
        setPreferredSize(new Dimension(Layout.PANEL_W, Layout.PANEL_H));
        setFocusable(true);

        controller = new GameController(this::refresh);
        addKeyListener(new KeyboardInput(controller));
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) { controller.autoPause(); }
        });

        MouseInput mouse = new MouseInput(controller, this);
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        controller.goToMenu();
        new Timer(FRAME_MS, e -> repaint()).start();
    }

    /** Writes pending scores and settings, for when the window closes. */
    public void saveAll() {
        controller.saveAll();
    }

    private void refresh() {
        setCursor(controller.getPopup().isHovering()
                ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                : Cursor.getDefaultCursor());
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        GameState state = controller.getState();
        renderer.render((Graphics2D) g, controller.getGame(), controller.getPopup(),
                state != GameState.MENU, controller.getCountdown(),
                state == GameState.READY, controller.getMenuSnake());
    }
}
