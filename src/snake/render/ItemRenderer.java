package snake.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Set;
import snake.core.Layout;
import snake.resources.Assets;

/** Food, rocks, portals and the Challenge flag. */
final class ItemRenderer {
    private static final Color FALLBACK_FOOD = new Color(180, 15, 15);
    private static final Color FALLBACK_GOLDEN_FOOD = new Color(251, 218, 51);
    private static final Color FALLBACK_BAD_FOOD = new Color(98, 2, 149);
    private static final Color FALLBACK_OBSTACLE = new Color(110, 107, 118);
    private static final Color PORTAL_CORE = new Color(10, 10, 30);
    private static final Color FALLBACK_FLAG_DARK = Color.BLACK;   // also the pole
    private static final Color FALLBACK_FLAG_LIGHT = new Color(225, 225, 225);
    private static final int FLAG_COLS = 4;
    private static final int FLAG_ROWS = 3;
    private static final int FLAG_SQUARE = 5;
    private static final Color[] PORTAL_COLORS = {   // one per pair
            new Color(0, 215, 255), new Color(255, 135, 0), new Color(255, 50, 185),
            new Color(130, 255, 40), new Color(245, 245, 255)
    };
    private static final Color[] GLOW_COLORS = {
            new Color(255, 225, 120, 85), new Color(255, 225, 120, 0)
    };
    private static final float[] GLOW_STOPS = { 0f, 1f };
    private static final float GLOW_RADIUS = Layout.CELL * 1.3f;
    private static final double GLOW_PULSE_MS = 1800.0;

    private final Assets assets;

    ItemRenderer(Assets assets) {
        this.assets = assets;
    }

    void drawPortals(Graphics2D g, List<Point[]> portals) {
        for (int k = 0; k < portals.size(); k++) {
            Color color = PORTAL_COLORS[k % PORTAL_COLORS.length];
            for (Point p : portals.get(k)) {
                drawPortal(g, Layout.cellX(p.x), Layout.cellY(p.y), color);
            }
        }
    }

    private void drawPortal(Graphics2D g, int x, int y, Color color) {
        Color[] rings = { color.darker().darker(), color, color.brighter(), PORTAL_CORE };
        for (int i = 0; i < rings.length; i++) {
            int inset = 3 * i;
            g.setColor(rings[i]);
            g.fillOval(x + inset, y + inset, Layout.CELL - 2 * inset, Layout.CELL - 2 * inset);
        }
    }

    void drawObstacles(Graphics2D g, Set<Point> obstacles) {
        for (Point p : obstacles) drawRock(g, p.x, p.y);
    }

    void drawRock(Graphics2D g, int col, int row) {
        int offset = (Layout.CELL - Layout.OBSTACLE_SPRITE) / 2;   // negative: centers the bigger sprite
        int x = Layout.cellX(col) + offset;
        int y = Layout.cellY(row) + offset;
        if (assets.obstacle != null) {
            g.drawImage(assets.obstacle, x, y, null);
        } else {
            g.setColor(FALLBACK_OBSTACLE);
            g.fillRect(x, y, Layout.OBSTACLE_SPRITE, Layout.OBSTACLE_SPRITE);
        }
    }

    void drawFoods(Graphics2D g, List<Point> foods, Set<Point> golden) {
        for (Point food : foods) {
            if (golden.contains(food)) {
                drawFood(g, food, assets.goldenApple, FALLBACK_GOLDEN_FOOD);
            } else {
                drawFood(g, food, assets.apple, FALLBACK_FOOD);
            }
        }
    }

    void drawBadFoods(Graphics2D g, List<Point> badFoods) {
        for (Point food : badFoods) drawFood(g, food, assets.badApple, FALLBACK_BAD_FOOD);
    }

    private void drawFood(Graphics2D g, Point cell, BufferedImage sprite, Color fallback) {
        int x = Layout.cellX(cell.x);
        int y = Layout.cellY(cell.y);
        if (sprite != null) {
            g.drawImage(sprite, x, y, null);
        } else {
            g.setColor(fallback);
            g.fillOval(x + 4, y + 4, Layout.CELL - 8, Layout.CELL - 8);
        }
    }

    void drawFlag(Graphics2D g, Point cell) {
        if (cell == null) return;

        drawFlagGlow(g, cell);

        int x = Layout.cellX(cell.x);
        int y = Layout.cellY(cell.y);
        if (assets.flag != null) {
            g.drawImage(assets.flag, x, y, null);
            return;
        }
        g.setColor(FALLBACK_FLAG_DARK);
        g.fillRect(x + 8, y + 4, 3, Layout.CELL - 8);
        for (int c = 0; c < FLAG_COLS; c++) {
            for (int r = 0; r < FLAG_ROWS; r++) {
                g.setColor((c + r) % 2 == 0 ? FALLBACK_FLAG_DARK : FALLBACK_FLAG_LIGHT);
                g.fillRect(x + 11 + c * FLAG_SQUARE, y + 4 + r * FLAG_SQUARE, FLAG_SQUARE, FLAG_SQUARE);
            }
        }
    }

    /** A soft warm light under the flag, breathing slowly. Clipped so it never spills onto the HUD. */
    private void drawFlagGlow(Graphics2D g, Point cell) {
        float cx = Layout.cellX(cell.x) + Layout.CELL / 2f;
        float cy = Layout.cellY(cell.y) + Layout.CELL / 2f;
        double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() * 2 * Math.PI / GLOW_PULSE_MS);
        float radius = GLOW_RADIUS * (float) (0.9 + 0.1 * pulse);

        Graphics2D gg = (Graphics2D) g.create();
        try {
            gg.clipRect(Layout.GRID_X, Layout.GRID_Y, Layout.GRID_W, Layout.GRID_H);
            gg.setPaint(new RadialGradientPaint(cx, cy, radius, GLOW_STOPS, GLOW_COLORS));
            gg.fillRect(Math.round(cx - radius), Math.round(cy - radius),
                    Math.round(2 * radius), Math.round(2 * radius));
        } finally {
            gg.dispose();
        }
    }
}
