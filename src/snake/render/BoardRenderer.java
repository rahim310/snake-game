package snake.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Transparency;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import snake.core.Layout;
import snake.game.Game;
import snake.resources.Assets;

/** Background, frame, checker tint, arena walls and rocks. */
final class BoardRenderer {
    private static final Color FALLBACK_BACKGROUND = new Color(86, 137, 62);
    private static final Color FRAME_TINT = new Color(0, 0, 0, 120);
    private static final Color GRID_TINT_LIGHT = new Color(255, 255, 255, 40);
    private static final Color GRID_TINT_DARK = new Color(255, 255, 255, 10);
    private static final Color WARN_BRIGHT = new Color(230, 50, 30, 140);
    private static final Color WARN_DIM = new Color(230, 50, 30, 60);
    static final int FLASH_MS = 150;

    private static final Shape FRAME_AREA = ring(
            new Rectangle(0, 0, Layout.PANEL_W, Layout.PANEL_H),
            new Rectangle(Layout.GRID_X, Layout.GRID_Y, Layout.GRID_W, Layout.GRID_H));

    private final Assets assets;
    private final ItemRenderer items;

    private BufferedImage cache;   // rebuilt only when the arena or the rocks change
    private final Rectangle cachedArena = new Rectangle();
    private final Set<Point> cachedObstacles = new HashSet<>();

    BoardRenderer(Assets assets, ItemRenderer items) {
        this.assets = assets;
        this.items = items;
    }

    void draw(Graphics2D g, Game game) {
        Rectangle arena = game.getArena();
        Set<Point> obstacles = game.getObstacles();
        if (cache == null || !arena.equals(cachedArena) || !cachedObstacles.equals(obstacles)) {
            rebuild(g, arena, obstacles);
        }
        g.drawImage(cache, 0, 0, null);
        if (game.isShrinkWarning()) drawWarning(g, arena);
    }

    private void rebuild(Graphics2D screen, Rectangle arena, Set<Point> obstacles) {
        if (cache == null) {
            cache = screen.getDeviceConfiguration()
                    .createCompatibleImage(Layout.PANEL_W, Layout.PANEL_H, Transparency.OPAQUE);
        }
        cachedArena.setBounds(arena);
        cachedObstacles.clear();
        cachedObstacles.addAll(obstacles);

        Graphics2D g = cache.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            drawBackground(g);
            g.setColor(FRAME_TINT);
            g.fill(FRAME_AREA);
            drawGridTint(g);
            drawWalls(g, arena);
            items.drawObstacles(g, obstacles);
        } finally {
            g.dispose();
        }
    }

    private void drawBackground(Graphics2D g) {
        if (assets.background != null) {
            g.drawImage(assets.background, 0, 0, null);
        } else {
            g.setColor(FALLBACK_BACKGROUND);
            g.fillRect(0, 0, Layout.PANEL_W, Layout.PANEL_H);
        }
    }

    private void drawGridTint(Graphics2D g) {
        for (int c = 0; c < Layout.COLS; c++) {
            for (int r = 0; r < Layout.ROWS; r++) {
                g.setColor((c + r) % 2 == 0 ? GRID_TINT_LIGHT : GRID_TINT_DARK);
                g.fillRect(Layout.cellX(c), Layout.cellY(r), Layout.CELL, Layout.CELL);
            }
        }
    }

    private void drawWalls(Graphics2D g, Rectangle arena) {
        for (int c = 0; c < Layout.COLS; c++) {
            for (int r = 0; r < Layout.ROWS; r++) {
                if (!arena.contains(c, r)) items.drawRock(g, c, r);
            }
        }
    }

    private void drawWarning(Graphics2D g, Rectangle arena) {
        Rectangle outer = new Rectangle(Layout.cellX(arena.x), Layout.cellY(arena.y),
                arena.width * Layout.CELL, arena.height * Layout.CELL);
        Rectangle inner = new Rectangle(outer);
        inner.grow(-Layout.CELL, -Layout.CELL);
        // Flashes on the clock: tick length depends on the speed setting.
        g.setColor((System.currentTimeMillis() / FLASH_MS) % 2 == 0 ? WARN_BRIGHT : WARN_DIM);
        g.fill(ring(outer, inner));
    }

    private static Shape ring(Rectangle outer, Rectangle inner) {
        Path2D.Double path = new Path2D.Double(Path2D.WIND_EVEN_ODD);
        path.append(outer, false);
        path.append(inner, false);
        return path;
    }
}
