package snake.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.util.List;
import snake.core.Direction;
import snake.core.Layout;
import snake.core.Snake;

/** Plain squares with eyes, used when a snake sprite is missing. */
final class FallbackSnakeRenderer {
    private FallbackSnakeRenderer() {}

    static void drawStill(Graphics2D g, Snake snake, List<Point> cells, Color color) {
        g.setColor(color);
        for (Point p : cells) fillCell(g, p);
        Point head = snake.getHead();
        drawEyes(g, Layout.cellX(head.x), Layout.cellY(head.y), snake.getDirection());
    }

    static void drawGliding(Graphics2D g, Snake snake, List<Point> cells, Color color,
                            SnakeShape shape, int shift) {
        g.setColor(color);
        int last = cells.size() - 1;
        for (int i = 1; i < last; i++) fillCell(g, cells.get(i));

        drawTail(g, snake, cells, shape, shift);

        Point head = cells.get(0);
        Point neck = cells.get(1);
        Direction headDir = shape.linkDirection(neck, head, true);
        SnakeRenderer.glide(g, neck, head, headDir, shift,
                (x, y) -> g.fillRect(x, y, Layout.CELL, Layout.CELL));
        SnakeRenderer.glide(g, neck, head, headDir, shift,
                (x, y) -> drawEyes(g, x, y, snake.getDirection()));
    }

    private static void drawTail(Graphics2D g, Snake snake, List<Point> cells, SnakeShape shape, int shift) {
        int last = cells.size() - 1;
        Point tail = cells.get(last);
        Point previous = snake.getPreviousTail();
        if (previous == null || previous.equals(tail)) {
            fillCell(g, tail);
            return;
        }

        Direction moveDir = shape.linkDirection(previous, tail, true);
        Direction toAhead = shape.linkDirection(tail, cells.get(last - 1), true);
        if (moveDir == toAhead) {
            SnakeRenderer.glide(g, previous, tail, moveDir, shift,
                    (x, y) -> g.fillRect(x, y, Layout.CELL, Layout.CELL));
            if (shift < Layout.CELL) g.fill(SnakeRenderer.strip(tail, toAhead, Layout.CELL - shift));
        } else {
            fillCell(g, tail);
            SnakeRenderer.inCell(g, previous, () -> g.fillRect(
                    Layout.cellX(previous.x) + moveDir.dx * shift,
                    Layout.cellY(previous.y) + moveDir.dy * shift,
                    Layout.CELL, Layout.CELL));
        }
    }

    private static void fillCell(Graphics2D g, Point p) {
        g.fillRect(Layout.cellX(p.x), Layout.cellY(p.y), Layout.CELL, Layout.CELL);
    }

    private static void drawEyes(Graphics2D g, int x, int y, Direction dir) {
        int cx = x + Layout.CELL / 2;
        int cy = y + Layout.CELL / 2;

        for (int side = -1; side <= 1; side += 2) {
            int ex = cx + dir.dx * 7 - dir.dy * side * 7;
            int ey = cy + dir.dy * 7 + dir.dx * side * 7;
            g.setColor(Color.WHITE);
            g.fillOval(ex - 5, ey - 5, 10, 10);
            g.setColor(Color.BLACK);
            g.fillOval(ex - 2 + dir.dx * 2, ey - 2 + dir.dy * 2, 5, 5);
        }
    }
}
