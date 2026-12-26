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
import snake.core.Snake;
import snake.game.Game;
import snake.resources.Assets;
import snake.resources.Sounds;
import snake.ui.Popup;

public class GamePanel extends JPanel {

    // 15 and not 16: a coarse OS timer can round 16 ms up to two of its ticks.
    private static final int FRAME_MS = 15;
    private static final int FLAG_FRAME_MS = 50;
    private static final int FOG_FRAME_MS = 85;   // safely above the mist's 66 ms rebuild interval

    private final GameController controller;
    private final Renderer renderer = new Renderer(new Assets());
    private long lastFrameKey;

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
        new Timer(FRAME_MS, e -> animate()).start();
    }

    /** Writes pending scores and settings, for when the window closes. */
    public void saveAll() {
        controller.saveAll();
    }

    /** Repaints only when a new frame differs. State changes repaint through refresh(). */
    private void animate() {
        long key = frameKey();
        if (key != lastFrameKey) repaint();   // also draws the final frame when motion stops
        lastFrameKey = key;
    }

    /** Changes whenever a new frame is worth drawing. */
    private long frameKey() {
        if (needsFullRate()) return System.nanoTime();

        Game game = controller.getGame();
        Popup popup = controller.getPopup();
        long now = System.currentTimeMillis();
        long key = 0;   // each term only grows, so the sum changes when any of them does
        if (game.getFogRadius() > 0) key += now / FOG_FRAME_MS;
        if (game.getFlag() != null) key += now / FLAG_FRAME_MS;
        if (game.isShrinkWarning()) key += now / BoardRenderer.FLASH_MS;
        if (popup.hasHoppingApple()) key += now / Popup.HOP_MS;
        return key;
    }

    private boolean needsFullRate() {
        GameState state = controller.getState();
        if (state == GameState.MENU || state == GameState.PLAYING || state == GameState.DYING) return true;

        Game game = controller.getGame();
        return controller.getPopup().isFadingIn()
                || !game.getDyingSnakes().isEmpty()
                || isGliding(game);
    }

    /** True while a snake is still finishing its last step. */
    private static boolean isGliding(Game game) {
        int stepMs = game.getMode().tickDelay(game.getScoreBoard().getScore());
        if (game.getSnake().stepProgress(stepMs) < 1f) return true;

        for (int i = 0; i < game.getRivalSlots(); i++) {
            Snake rival = game.getRival(i);
            if (rival != null && rival.stepProgress(stepMs) < 1f) return true;
        }
        return false;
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
