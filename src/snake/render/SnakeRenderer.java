package snake.render;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import snake.core.Direction;
import snake.core.Layout;
import snake.core.Snake;
import snake.resources.Skin;

/** Sprite snakes, gliding between ticks. */
final class SnakeRenderer {
    private SnakeRenderer() {}

    private static final int DIRECTIONS = Direction.values().length;

    /** Rotated corners, built on first use. Per sprite: one slot per [toAhead][toBehind][shift]. */
    private static final Map<BufferedImage, BufferedImage[]> CORNER_FRAMES = new HashMap<>();

    interface CellPainter {
        void paint(int x, int y);
    }

    static void draw(Graphics2D g, Snake snake, Skin skin, Color fallback, SnakeShape shape, int stepMs) {
        List<Point> cells = snake.cells();
        int shift = Math.round(snake.stepProgress(stepMs) * Layout.CELL);

        if (shift >= Layout.CELL || cells.size() < 2) {
            drawStill(g, snake, skin, fallback, shape);
        } else if (!skin.isComplete()) {
            FallbackSnakeRenderer.drawGliding(g, snake, cells, fallback, shape, shift);
        } else {
            drawGliding(g, snake, cells, skin, shape, shift);
        }
    }

    static void drawStill(Graphics2D g, Snake snake, Skin skin, Color fallback, SnakeShape shape) {
        List<Point> cells = snake.cells();
        if (!skin.isComplete()) {
            FallbackSnakeRenderer.drawStill(g, snake, cells, fallback);
            return;
        }

        int last = cells.size() - 1;
        for (int i = 0; i <= last; i++) {
            Point p = cells.get(i);
            BufferedImage img;
            if (i == 0) {
                img = skin.head.get(snake.getDirection());
            } else if (i == last) {
                img = skin.tail.get(shape.linkDirection(p, cells.get(i - 1), true));
            } else {
                img = shape.bodyImage(skin, p, cells.get(i - 1), cells.get(i + 1));
            }
            drawAt(g, img, p);
        }
    }

    private static void drawGliding(Graphics2D g, Snake snake, List<Point> cells, Skin skin,
                                    SnakeShape shape, int shift) {
        for (int i = 2; i < cells.size() - 1; i++) {
            Point p = cells.get(i);
            Direction toAhead = shape.linkDirection(p, cells.get(i - 1), true);
            Direction toBehind = shape.linkDirection(p, cells.get(i + 1), false);
            BufferedImage img = shape.bodyImage(skin, p, cells.get(i - 1), cells.get(i + 1));
            if (toAhead.isOpposite(toBehind)) {
                inCell(g, p, () -> drawScrollingBody(g, img, p, toAhead, shift));
            } else if (skin.bodyCorner != null) {
                drawScrollingCorner(g, img, p, toAhead, toBehind, shift);
            } else {
                drawAt(g, img, p);
            }
        }
        drawTail(g, snake, cells, skin, shape, shift);
        drawNeckAndHead(g, snake, cells, skin, shape, shift);
    }

    private static void drawTail(Graphics2D g, Snake snake, List<Point> cells, Skin skin,
                                 SnakeShape shape, int shift) {
        int last = cells.size() - 1;
        Point tail = cells.get(last);
        Point previous = snake.getPreviousTail();
        Direction toAhead = shape.linkDirection(tail, cells.get(last - 1), true);

        if (previous == null || previous.equals(tail)) {   // grew on this tick
            drawAt(g, skin.tail.get(toAhead), tail);
            return;
        }

        Direction moveDir = shape.linkDirection(previous, tail, true);
        BufferedImage img = skin.tail.get(moveDir);
        CellPainter painter = (x, y) -> g.drawImage(img, x, y, null);

        if (moveDir == toAhead) {
            if (last >= 2) {
                Shape old = g.getClip();
                g.clip(strip(tail, toAhead, Layout.CELL - shift));
                drawScrollingBody(g, skin.body.get(toAhead), tail, toAhead, shift);
                g.setClip(old);
            }
            glide(g, previous, tail, moveDir, shift, painter);
        } else {
            if (last >= 2) {
                Direction toBehind = shape.linkDirection(tail, previous, false);
                BufferedImage cornerImg = shape.bodyImage(skin, tail, cells.get(last - 1), previous);
                if (skin.bodyCorner != null) {
                    drawScrollingCorner(g, cornerImg, tail, toAhead, toBehind, shift);
                } else {
                    drawAt(g, cornerImg, tail);
                }
            }
            inCell(g, previous, () -> painter.paint(
                    Layout.cellX(previous.x) + moveDir.dx * shift,
                    Layout.cellY(previous.y) + moveDir.dy * shift));
        }
    }

    private static void drawNeckAndHead(Graphics2D g, Snake snake, List<Point> cells, Skin skin,
                                        SnakeShape shape, int shift) {
        Point head = cells.get(0);
        Point neck = cells.get(1);
        Direction headDir = shape.linkDirection(neck, head, true);

        if (cells.size() > 2) {
            Point behind = cells.get(2);
            Direction toBehind = shape.linkDirection(neck, behind, false);
            BufferedImage neckImg = shape.bodyImage(skin, neck, head, behind);
            if (headDir.isOpposite(toBehind)) {
                Shape old = g.getClip();
                g.clip(strip(neck, toBehind, Math.min(Layout.CELL, shift + Layout.CELL / 2)));
                drawScrollingBody(g, neckImg, neck, headDir, shift);
                g.setClip(old);
            } else if (skin.bodyCorner != null) {
                drawScrollingCorner(g, neckImg, neck, headDir, toBehind, shift);
            } else {
                drawAt(g, neckImg, neck);
            }
        }

        BufferedImage headImg = skin.head.get(snake.getDirection());
        glide(g, neck, head, headDir, shift, (x, y) -> g.drawImage(headImg, x, y, null));
    }

    private static void drawScrollingBody(Graphics2D g, BufferedImage img, Point cell,
                                          Direction dir, int shift) {
        int x = Layout.cellX(cell.x);
        int y = Layout.cellY(cell.y);
        int rest = Layout.CELL - shift;
        g.drawImage(img, x + dir.dx * shift, y + dir.dy * shift, null);
        g.drawImage(img, x - dir.dx * rest, y - dir.dy * rest, null);
    }

    private static void drawScrollingCorner(Graphics2D g, BufferedImage img, Point cell,
                                            Direction toAhead, Direction toBehind, int shift) {
        if (toAhead == toBehind || toAhead.isOpposite(toBehind)) {
            drawAt(g, img, cell);
            return;
        }
        BufferedImage[] frames = CORNER_FRAMES.computeIfAbsent(img,
                k -> new BufferedImage[DIRECTIONS * DIRECTIONS * Layout.CELL]);
        int i = (toAhead.ordinal() * DIRECTIONS + toBehind.ordinal()) * Layout.CELL + shift;
        if (frames[i] == null) frames[i] = renderCorner(img, toAhead, toBehind, shift);
        drawAt(g, frames[i], cell);
    }

    private static BufferedImage renderCorner(BufferedImage img, Direction toAhead,
                                              Direction toBehind, int shift) {
        int px = (toAhead.dx + toBehind.dx > 0) ? Layout.CELL : 0;
        int py = (toAhead.dy + toBehind.dy > 0) ? Layout.CELL : 0;
        int sign = -(toBehind.dx * toAhead.dy - toBehind.dy * toAhead.dx);
        double angle = sign * (shift / (double) Layout.CELL) * (Math.PI / 2);

        BufferedImage frame = new BufferedImage(Layout.CELL, Layout.CELL, BufferedImage.TYPE_INT_ARGB);
        Graphics2D cg = frame.createGraphics();
        try {
            cg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            cg.setComposite(AlphaComposite.Src);
            cg.drawImage(img, 0, 0, null);

            cg.setComposite(AlphaComposite.SrcAtop);
            drawRotated(cg, img, px, py, angle);
            drawRotated(cg, img, px, py, angle - sign * (Math.PI / 2));
        } finally {
            cg.dispose();
        }
        return frame;
    }

    private static void drawRotated(Graphics2D g, BufferedImage img, int px, int py, double angle) {
        AffineTransform old = g.getTransform();
        g.rotate(angle, px, py);
        g.drawImage(img, 0, 0, null);
        g.setTransform(old);
    }

    private static void drawAt(Graphics2D g, BufferedImage img, Point cell) {
        g.drawImage(img, Layout.cellX(cell.x), Layout.cellY(cell.y), null);
    }

    /** Draws the leaving half in from and the entering half in to, so wraps and portals work. */
    static void glide(Graphics2D g, Point from, Point to, Direction dir, int shift, CellPainter painter) {
        inCell(g, from, () -> painter.paint(
                Layout.cellX(from.x) + dir.dx * shift, Layout.cellY(from.y) + dir.dy * shift));
        int rest = Layout.CELL - shift;
        inCell(g, to, () -> painter.paint(
                Layout.cellX(to.x) - dir.dx * rest, Layout.cellY(to.y) - dir.dy * rest));
    }

    static void inCell(Graphics2D g, Point cell, Runnable draw) {
        Shape old = g.getClip();
        g.clipRect(Layout.cellX(cell.x), Layout.cellY(cell.y), Layout.CELL, Layout.CELL);
        draw.run();
        g.setClip(old);
    }

    /** The part of a cell that is depth pixels wide, against one edge. */
    static Rectangle strip(Point cell, Direction edge, int depth) {
        Rectangle r = new Rectangle(Layout.cellX(cell.x), Layout.cellY(cell.y), Layout.CELL, Layout.CELL);
        switch (edge) {
            case LEFT:  r.width = depth; break;
            case RIGHT: r.x += Layout.CELL - depth; r.width = depth; break;
            case UP:    r.height = depth; break;
            case DOWN:  r.y += Layout.CELL - depth; r.height = depth; break;
        }
        return r;
    }
}
