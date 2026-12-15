package snake;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class Renderer {
    private static final Color SNAKE_COLOR = new Color(0, 100, 255);
    private static final Color[] RIVAL_COLORS = {
            new Color(210, 30, 30), new Color(220, 170, 20), new Color(150, 60, 200)
    };
    private static final Color FALLBACK_BACKGROUND = new Color(70, 45, 45);
    private static final Color FALLBACK_FOOD = new Color(200, 30, 30);
    private static final Color FALLBACK_OBSTACLE = new Color(90, 90, 90);

    private static final Color FRAME_TINT = new Color(0, 0, 0, 120);

    private static final Color GRID_TINT_LIGHT = new Color(255, 255, 255, 40);
    private static final Color GRID_TINT_DARK = new Color(255, 255, 255, 10);

    private static final Color WARN_BRIGHT = new Color(230, 50, 30, 140);
    private static final Color WARN_DIM = new Color(230, 50, 30, 60);

    private static final Color COUNTDOWN_TEXT = new Color(255, 238, 190);
    private static final Color COUNTDOWN_SHADOW = new Color(14, 32, 17);

    private static final Color[] PORTAL_COLORS = {
            new Color(0, 170, 255), new Color(255, 140, 0), new Color(190, 70, 255), new Color(60, 220, 120)
    };
    private static final Color PORTAL_CORE = new Color(10, 10, 30);

    private static final float[] FOG_STOPS = { 0f, 0.6f, 1f };   // fully clear up to 60% of the radius, then fades
    private static final Color[] FOG_COLORS = {
            new Color(0, 0, 0, 0), new Color(0, 0, 0, 0), new Color(0, 0, 0, 250)
    };

    private static final Shape FRAME_AREA = buildFrameArea();
    private static final Direction[] CLOCKWISE = { Direction.RIGHT, Direction.DOWN, Direction.LEFT, Direction.UP };

    private final Font hudFont = new Font("SansSerif", Font.BOLD, 20);
    private final Font countdownFont = new Font("SansSerif", Font.BOLD, 110);
    private final Assets assets;

    public Renderer(Assets assets) {
        this.assets = assets;
    }

    private static Shape buildFrameArea() {
        Path2D.Double area = new Path2D.Double(Path2D.WIND_EVEN_ODD);
        area.append(new Rectangle(0, 0, Layout.PANEL_W, Layout.PANEL_H), false);
        area.append(new Rectangle(Layout.GRID_X, Layout.GRID_Y, Layout.GRID_W, Layout.GRID_H), false);
        return area;
    }

    /** @param countdown seconds left before the game starts; 0 = no countdown is shown */
    public void render(Graphics2D g, Game game, Popup popup, boolean inGame, int countdown) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        drawBackground(g);
        g.setColor(FRAME_TINT);
        g.fill(FRAME_AREA);
        drawGridTint(g);
        drawArenaWalls(g, game);

        if (inGame) drawHud(g, game);

        List<Point[]> portals = game.getPortals();
        drawPortals(g, portals);
        drawObstacles(g, game.getObstacles());   // before food and snakes: the oversized sprite must not cover them
        drawFoods(g, game.getFoods());
        for (int i = 0; i < game.getRivalSlots(); i++) {
            Snake rival = game.getRival(i);
            if (rival == null) continue;
            drawSnake(g, rival, assets.rivals[i % assets.rivals.length],
                    RIVAL_COLORS[i % RIVAL_COLORS.length], portals);
        }
        drawSnake(g, game.getSnake(), assets.player, SNAKE_COLOR, portals);

        if (inGame && game.getMode().fogRadius() > 0) drawFog(g, game);
        if (countdown > 0) drawCountdown(g, countdown);
        popup.draw(g);
    }

    private static int cellX(int col) { return Layout.GRID_X + col * Layout.CELL; }
    private static int cellY(int row) { return Layout.GRID_Y + row * Layout.CELL; }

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
                if ((c + r) % 2 == 0) {
                    g.setColor(GRID_TINT_LIGHT);
                    g.fillRect(cellX(c), cellY(r), Layout.CELL, Layout.CELL);
                }
                else {
                    g.setColor(GRID_TINT_DARK);
                    g.fillRect(cellX(c), cellY(r), Layout.CELL, Layout.CELL);
                }
            }
        }
    }

    /** Puts a rock on every cell the arena has shrunk past, and flashes the ring that is about to become rocks. */
    private void drawArenaWalls(Graphics2D g, Game game) {
        Rectangle arena = game.getArena();

        for (int c = 0; c < Layout.COLS; c++) {
            for (int r = 0; r < Layout.ROWS; r++) {
                if (!arena.contains(c, r)) drawRock(g, c, r);
            }
        }

        if (game.isShrinkWarning()) {
            int ax = cellX(arena.x);
            int ay = cellY(arena.y);
            int aw = arena.width * Layout.CELL;
            int ah = arena.height * Layout.CELL;

            Path2D.Double ring = new Path2D.Double(Path2D.WIND_EVEN_ODD);
            ring.append(new Rectangle(ax, ay, aw, ah), false);
            ring.append(new Rectangle(ax + Layout.CELL, ay + Layout.CELL,
                    aw - 2 * Layout.CELL, ah - 2 * Layout.CELL), false);
            g.setColor(game.getTicksToShrink() % 2 == 0 ? WARN_BRIGHT : WARN_DIM);
            g.fill(ring);
        }
    }

    /** The obstacle sprite, centred on a cell and overflowing into its neighbours. */
    private void drawRock(Graphics2D g, int col, int row) {
        int offset = (Layout.CELL - Layout.OBSTACLE_SPRITE) / 2;   // negative: centers the bigger sprite on its cell
        int x = cellX(col) + offset;
        int y = cellY(row) + offset;
        if (assets.obstacle != null) {
            g.drawImage(assets.obstacle, x, y, null);
        } else {
            g.setColor(FALLBACK_OBSTACLE);
            g.fillRect(x, y, Layout.OBSTACLE_SPRITE, Layout.OBSTACLE_SPRITE);
        }
    }

    private void drawCountdown(Graphics2D g, int seconds) {
        String text = String.valueOf(seconds);
        g.setFont(countdownFont);
        FontMetrics fm = g.getFontMetrics();
        int x = Layout.GRID_X + (Layout.GRID_W - fm.stringWidth(text)) / 2;
        int y = Layout.GRID_Y + Layout.GRID_H / 3 + fm.getAscent() / 2;   // upper third: keeps the snakes visible

        g.setColor(COUNTDOWN_SHADOW);
        g.drawString(text, x + 4, y + 4);
        g.setColor(COUNTDOWN_TEXT);
        g.drawString(text, x, y);
    }

    private void drawHud(Graphics2D g, Game game) {
        ScoreBoard scoreBoard = game.getScoreBoard();
        g.setColor(Color.WHITE);
        g.setFont(hudFont);
        FontMetrics fm = g.getFontMetrics();
        int baseline = (Layout.HUD_H + fm.getAscent() - fm.getDescent()) / 2;

        String leftText;
        String rightText;
        if (game.getMode().battle()) {
            leftText = "Alive: " + game.aliveSnakes() + "/" + game.totalSnakes();
            rightText = game.canShrink() ? "Shrink: " + game.getSecondsToShrink() + "s" : "Final arena";
        } else {
            leftText = "Best: " + scoreBoard.getBest();
            rightText = "Score: " + scoreBoard.getScore();
        }

        g.drawString(leftText, 15, baseline);

        String modeText = game.getMode().name();
        g.drawString(modeText, (Layout.PANEL_W - fm.stringWidth(modeText)) / 2, baseline);

        g.drawString(rightText, Layout.PANEL_W - 15 - fm.stringWidth(rightText), baseline);
    }

    private void drawPortals(Graphics2D g, List<Point[]> portals) {
        for (int k = 0; k < portals.size(); k++) {
            Color color = PORTAL_COLORS[k % PORTAL_COLORS.length];
            for (Point p : portals.get(k)) {
                drawPortal(g, cellX(p.x), cellY(p.y), color);
            }
        }
    }

    private void drawPortal(Graphics2D g, int x, int y, Color color) {
        int s = Layout.CELL;
        g.setColor(color.darker().darker());
        g.fillOval(x, y, s, s);
        g.setColor(color);
        g.fillOval(x + 3, y + 3, s - 6, s - 6);
        g.setColor(color.brighter());
        g.fillOval(x + 6, y + 6, s - 12, s - 12);
        g.setColor(PORTAL_CORE);
        g.fillOval(x + 9, y + 9, s - 18, s - 18);
    }

    private void drawFoods(Graphics2D g, List<Point> foods) {
        for (Point food : foods) {
            if (assets.apple != null) {
                g.drawImage(assets.apple, cellX(food.x), cellY(food.y), null);
            } else {
                g.setColor(FALLBACK_FOOD);
                g.fillOval(cellX(food.x) + 4, cellY(food.y) + 4, Layout.CELL - 8, Layout.CELL - 8);
            }
        }
    }

    private void drawObstacles(Graphics2D g, Iterable<Point> obstacles) {
        for (Point p : obstacles) {
            drawRock(g, p.x, p.y);
        }
    }

    /** Darkness over the whole grid with a soft hole around the player's head. */
    private void drawFog(Graphics2D g, Game game) {
        Point head = game.getSnake().getHead();
        float cx = cellX(head.x) + Layout.CELL / 2f;
        float cy = cellY(head.y) + Layout.CELL / 2f;
        float radius = game.getMode().fogRadius() * Layout.CELL;

        g.setPaint(new RadialGradientPaint(cx, cy, radius, FOG_STOPS, FOG_COLORS));
        g.fillRect(Layout.GRID_X, Layout.GRID_Y, Layout.GRID_W, Layout.GRID_H);
    }

    private void drawSnake(Graphics2D g, Snake snake, Assets.Skin skin, Color fallbackColor, List<Point[]> portals) {
        if (!skin.isComplete()) {
            drawSnakeFallback(g, snake, fallbackColor);   // a sprite is missing: keep the plain squares
            return;
        }
        List<Point> cells = new ArrayList<>();
        for (Point p : snake.getBody()) cells.add(p);

        int last = cells.size() - 1;
        for (int i = 0; i <= last; i++) {
            Point p = cells.get(i);
            BufferedImage img;

            if (i == 0) {
                img = skin.head.get(snake.getDirection());
            } else if (i == last) {
                img = skin.tail.get(linkDirection(p, cells.get(i - 1), true, portals));
            } else {
                img = bodyImage(skin, p, cells.get(i - 1), cells.get(i + 1), portals);
            }
            g.drawImage(img, cellX(p.x), cellY(p.y), null);
        }
    }

    private static Direction directionBetween(Point from, Point to) {
        int dx = to.x - from.x;
        int dy = to.y - from.y;
        for (Direction d : Direction.values()) {
            if (d.dx == dx && d.dy == dy) return d;
        }
        return Direction.RIGHT;
    }

    private static boolean isAdjacent(Point a, Point b) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y) == 1;
    }

    private static Direction opposite(Direction d) {
        for (Direction o : Direction.values()) {
            if (o.isOpposite(d)) return o;
        }
        return d;
    }

    /**
     * Direction from body cell p towards a neighbouring body cell. Normally the two touch. Across a portal
     * they do not: the snake went straight through it, so the direction is the one that points into
     * the entrance (towards the head) or the one the snake came out of (towards the tail).
     */
    private static Direction linkDirection(Point p, Point other, boolean otherIsAhead, List<Point[]> portals) {
        if (isAdjacent(p, other)) return directionBetween(p, other);

        for (Point[] pair : portals) {
            for (int k = 0; k < 2; k++) {
                Point entrance = pair[k];
                Point exit = pair[1 - k];
                if (otherIsAhead && other.equals(exit) && isAdjacent(p, entrance)) {
                    return directionBetween(p, entrance);
                }
                if (!otherIsAhead && p.equals(exit) && isAdjacent(other, entrance)) {
                    return opposite(directionBetween(other, entrance));
                }
            }
        }
        return Direction.RIGHT;
    }

    private void drawSnakeFallback(Graphics2D g, Snake snake, Color color) {
        g.setColor(color);
        for (Point p : snake.getBody()) {
            g.fillRect(cellX(p.x), cellY(p.y), Layout.CELL, Layout.CELL);
        }

        Point head = snake.getHead();
        Direction dir = snake.getDirection();
        int cx = cellX(head.x) + Layout.CELL / 2;
        int cy = cellY(head.y) + Layout.CELL / 2;

        for (int side = -1; side <= 1; side += 2) {
            int ex = cx + dir.dx * 7 - dir.dy * side * 7;
            int ey = cy + dir.dy * 7 + dir.dx * side * 7;
            g.setColor(Color.WHITE);
            g.fillOval(ex - 5, ey - 5, 10, 10);
            g.setColor(Color.BLACK);
            g.fillOval(ex - 2 + dir.dx * 2, ey - 2 + dir.dy * 2, 5, 5);
        }
    }

    private static int clockwiseIndex(Direction d) {
        for (int i = 0; i < 4; i++) {
            if (CLOCKWISE[i] == d) return i;
        }
        return 0;
    }

    private BufferedImage bodyImage(Assets.Skin skin, Point p, Point ahead, Point behind, List<Point[]> portals) {
        Direction toAhead = linkDirection(p, ahead, true, portals);
        Direction toBehind = linkDirection(p, behind, false, portals);

        if (skin.bodyCorner != null && !toAhead.isOpposite(toBehind)) {
            int a = clockwiseIndex(toAhead);
            int b = clockwiseIndex(toBehind);
            int k = (b == (a + 1) % 4) ? a : b;
            return skin.bodyCorner[k];
        }
        return skin.body.get(toAhead);
    }
}
