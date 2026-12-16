package snake.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Set;
import snake.core.Layout;
import snake.resources.Assets;

/** Food, rocks and portals. */
final class ItemRenderer {
    private static final Color FALLBACK_FOOD = new Color(200, 30, 30);
    private static final Color FALLBACK_GOLDEN_FOOD = new Color(240, 200, 40);
    private static final Color FALLBACK_BAD_FOOD = new Color(110, 40, 140);
    private static final Color FALLBACK_OBSTACLE = new Color(90, 90, 90);
    private static final Color PORTAL_CORE = new Color(10, 10, 30);
    private static final Color FALLBACK_FLAG = new Color(220, 40, 40);
    private static final Color FALLBACK_POLE = new Color(230, 230, 230);
    private static final Color[] PORTAL_COLORS = {   // one per pair
            new Color(0, 215, 255), new Color(255, 135, 0), new Color(255, 50, 185),
            new Color(130, 255, 40), new Color(245, 245, 255)
    };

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

        int x = Layout.cellX(cell.x);
        int y = Layout.cellY(cell.y);
        if (assets.flag != null) {
            g.drawImage(assets.flag, x, y, null);
            return;
        }
        g.setColor(FALLBACK_POLE);
        g.fillRect(x + 8, y + 4, 3, Layout.CELL - 8);
        g.setColor(FALLBACK_FLAG);
        g.fillPolygon(new int[] { x + 11, x + 26, x + 11 }, new int[] { y + 4, y + 10, y + 16 }, 3);
    }
}
