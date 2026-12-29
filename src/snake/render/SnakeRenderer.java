package snake.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.RenderingHints;
import java.util.Collections;
import java.util.List;
import snake.core.Direction;
import snake.core.Layout;
import snake.core.Snake;
import snake.resources.Skin;

/**
 * Sprite snakes, gliding between ticks. The body and tail sprites are cut into columns and laid
 * along the snake's path so they bend around corners, while the head sits rigid at the front.
 */
final class SnakeRenderer {
    private SnakeRenderer() {}

    private static final int CELL = Layout.CELL;
    private static final int HALF = Layout.CELL / 2;
    private static final double TURN_RADIUS = 8;

    static void draw(Graphics2D g, Snake snake, Skin skin, Color fallback, SnakeShape shape, int stepMs) {
        int shift = Math.round(snake.stepProgress(stepMs) * CELL);

        if (shift >= CELL || snake.length() < 2) {
            drawStill(g, snake, skin, fallback, shape);
        } else if (!skin.isComplete()) {
            FallbackSnakeRenderer.drawGliding(g, snake, snake.cells(), fallback, shape, shift);
        } else {
            drawSprites(g, snake, skin, shape, shift);
        }
    }

    static void drawStill(Graphics2D g, Snake snake, Skin skin, Color fallback, SnakeShape shape) {
        if (!skin.isComplete()) {
            FallbackSnakeRenderer.drawStill(g, snake, snake.cells(), fallback);
        } else {
            drawSprites(g, snake, skin, shape, CELL);
        }
    }

    /** shift: how far into the current step the snake is, in pixels (CELL = finished). */
    private static void drawSprites(Graphics2D g, Snake snake, Skin skin, SnakeShape shape, int shift) {
        BufferedImage head = skin.head;
        BufferedImage body = skin.body;
        BufferedImage tail = skin.tail;

        // The path, tail end first, led by the cells the tail has just left.
        List<Point> path = snake.cells();
        Collections.reverse(path);
        Point tailCell = path.get(0);
        Point came = snake.getTailCameFrom();
        int history = 0;
        if (came != null) {
            path.add(0, came);
            history++;
            Point older = snake.getOlderTail();
            if (older != null) {
                path.add(0, older);
                history++;
            }
        }
        Point previous = snake.getPreviousTail();
        boolean tailMoving = came != null && previous != null && !previous.equals(tailCell);

        // Positions are pixels along the path: cell k covers [k * CELL, (k + 1) * CELL).
        int last = path.size() - 1;
        int tailStart = tailMoving ? (history - 1) * CELL + shift : history * CELL;
        int headStart = (last - 1) * CELL + shift;

        Direction[] in = new Direction[path.size()];
        Direction[] out = new Direction[path.size()];
        for (int k = 0; k <= last; k++) {
            if (k < last) out[k] = shape.linkDirection(path.get(k), path.get(k + 1), true);
            if (k > 0) in[k] = shape.linkDirection(path.get(k), path.get(k - 1), false).opposite();
        }
        in[0] = out[0];
        out[last] = in[last];

        for (int k = 0; k <= last; k++) {
            int base = k * CELL;
            int side = turnSide(in[k], out[k]);

            for (int i = 0; i < CELL; ) {
                int s = base + i;
                BufferedImage img;
                int col, room;   // source column, and how many columns this sprite has left
                if (s >= headStart) break;
                if (s >= tailStart + CELL) {
                    img = body;
                    col = Math.floorMod(s - headStart, CELL);
                    room = Math.min(CELL - col, headStart - s);
                } else if (s >= tailStart) {
                    img = tail;
                    col = s - tailStart;
                    room = CELL - col;
                } else {
                    i = tailStart - base;   // nothing before the tail
                    continue;
                }
                AffineTransform old = g.getTransform();
                if (side == 0) {   // a whole straight run at once
                    int width = Math.min(room, CELL - i);
                    follow(g, path.get(k), in[k], out[k], i);
                    g.drawImage(img, 0, -HALF, width, HALF, col, 0, col + width, CELL, null);
                    i += width;
                } else {   // one column, drawn 4 px wide so the curve has no cracks
                    follow(g, path.get(k), in[k], out[k], i + 0.5);
                    g.drawImage(img, -2, -HALF, 2, HALF, col, 0, col + 1, CELL, null);
                    i++;
                }
                g.setTransform(old);
            }
        }
        drawHead(g, head, headStart, path, in, out);
    }

    /** +1 clockwise turn, -1 counterclockwise, 0 straight. */
    private static int turnSide(Direction in, Direction out) {
        return in.dx * out.dy - in.dy * out.dx;
    }

    /** Moves g to offset pixels into a cell of the path, with x pointing along the path. */
    private static void follow(Graphics2D g, Point cell, Direction from, Direction to, double offset) {
        double x = Layout.cellX(cell.x) + HALF;
        double y = Layout.cellY(cell.y) + HALF;
        int side = turnSide(from, to);
        if (side == 0) {
            g.translate(x + to.dx * (offset - HALF), y + to.dy * (offset - HALF));
            g.rotate(Math.atan2(to.dy, to.dx));
        } else {   // straight in, a quarter circle, straight out
            double lead = HALF - TURN_RADIUS;   // length of each straight part
            double arc = TURN_RADIUS * (Math.PI / 2);
            double d = offset / CELL * (2 * lead + arc);   // distance travelled through the cell
            double a = Math.max(0, Math.min(1, (d - lead) / arc)) * (Math.PI / 2);
            double f = Math.min(d, lead) - HALF + TURN_RADIUS * Math.sin(a);   // along from
            double t = Math.max(0, d - lead - arc) + TURN_RADIUS * (1 - Math.cos(a));   // along to
            g.translate(x + from.dx * f + to.dx * t, y + from.dy * f + to.dy * t);
            g.rotate(Math.atan2(from.dy, from.dx) + side * a);
        }
    }

    /** The head sits rigid on the end of the body, pointing the way the body ends. */
    private static void drawHead(Graphics2D g, BufferedImage img, int start, List<Point> path,
                                 Direction[] in, Direction[] out) {
        int k = start / CELL;
        Point cell = path.get(k);
        Runnable paint = () -> {
            Graphics2D h = (Graphics2D) g.create();   // keeps the clip
            h.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            follow(h, cell, in[k], out[k], start % CELL);
            h.drawImage(img, 0, -HALF, null);
            h.dispose();
        };

        // Where the next cell really is, if not straight ahead: a wrapped edge or a portal.
        int jumpX = 0;
        int jumpY = 0;
        if (k < path.size() - 1) {
            Point next = path.get(k + 1);
            jumpX = Layout.cellX(next.x) - Layout.cellX(cell.x) - out[k].dx * CELL;
            jumpY = Layout.cellY(next.y) - Layout.cellY(cell.y) - out[k].dy * CELL;
        }
        if (jumpX == 0 && jumpY == 0) {
            paint.run();
            return;
        }
        inCell(g, cell, paint);
        AffineTransform old = g.getTransform();
        g.translate(jumpX, jumpY);
        Point entrance = new Point(cell.x + out[k].dx, cell.y + out[k].dy);
        inCell(g, entrance, paint);
        g.setTransform(old);
    }

    static void inCell(Graphics2D g, Point cell, Runnable draw) {
        Shape old = g.getClip();
        g.clipRect(Layout.cellX(cell.x), Layout.cellY(cell.y), CELL, CELL);
        draw.run();
        g.setClip(old);
    }
}
