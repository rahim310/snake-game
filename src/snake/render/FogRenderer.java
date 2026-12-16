package snake.render;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;
import snake.core.Direction;
import snake.core.Layout;
import snake.core.Snake;
import snake.game.Game;

/** Darkness with a soft hole around the player's head. */
final class FogRenderer {
    private static final Color DARK = new Color(0, 0, 0, 250);
    private static final float[] HOLE_STOPS = { 0f, 0.6f, 1f };
    private static final Color[] HOLE_COLORS = {
            new Color(0, 0, 0, 255), new Color(0, 0, 0, 255), new Color(0, 0, 0, 0)
    };

    private final BufferedImage layer =
            new BufferedImage(Layout.GRID_W, Layout.GRID_H, BufferedImage.TYPE_INT_ARGB);

    void draw(Graphics2D g, Game game, SnakeShape shape, int stepMs) {
        Graphics2D f = layer.createGraphics();
        f.setComposite(AlphaComposite.Src);
        f.setColor(DARK);
        f.fillRect(0, 0, Layout.GRID_W, Layout.GRID_H);

        f.setComposite(AlphaComposite.DstOut);
        float[] head = headCenter(game.getSnake(), game.isPlayerAlive(), shape, stepMs);
        float radius = game.getMode().fogRadius() * Layout.CELL;
        int copies = game.isWrap() ? 1 : 0;   // with wrap, the hole also shows on the opposite edge
        for (int ox = -copies; ox <= copies; ox++) {
            for (int oy = -copies; oy <= copies; oy++) {
                float cx = head[0] + ox * Layout.GRID_W;
                float cy = head[1] + oy * Layout.GRID_H;
                f.setPaint(new RadialGradientPaint(cx, cy, radius, HOLE_STOPS, HOLE_COLORS));
                f.fillRect(Math.round(cx - radius), Math.round(cy - radius),
                        Math.round(2 * radius), Math.round(2 * radius));
            }
        }
        f.dispose();

        g.drawImage(layer, Layout.GRID_X, Layout.GRID_Y, null);
    }

    /** Head center in grid pixels, following the glide. */
    private float[] headCenter(Snake snake, boolean alive, SnakeShape shape, int stepMs) {
        Point head = snake.getHead();
        float cx = head.x * Layout.CELL + Layout.CELL / 2f;
        float cy = head.y * Layout.CELL + Layout.CELL / 2f;

        float progress = snake.stepProgress(stepMs);
        if (!alive || progress >= 1f || snake.length() < 2) return new float[] { cx, cy };

        Direction dir = shape.linkDirection(snake.cells().get(1), head, true);
        float remaining = (1f - progress) * Layout.CELL;
        return new float[] { cx - dir.dx * remaining, cy - dir.dy * remaining };
    }
}
