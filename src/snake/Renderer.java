package snake;

import java.awt.AlphaComposite;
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
import java.util.Set;

public class Renderer {
    private static final Color SNAKE_COLOR = new Color(0, 100, 255);
    private static final Color[] RIVAL_COLORS = {
            new Color(210, 30, 30), new Color(220, 170, 20), new Color(150, 60, 200)
    };
    private static final Color FALLBACK_BACKGROUND = new Color(70, 45, 45);
    private static final Color FALLBACK_FOOD = new Color(200, 30, 30);
    private static final Color FALLBACK_GOLDEN_FOOD = new Color(240, 200, 40);
    private static final Color FALLBACK_BAD_FOOD = new Color(110, 40, 140);
    private static final Color FALLBACK_OBSTACLE = new Color(90, 90, 90);
    private static final Color FALLBACK_EXPLOSION = new Color(255, 140, 30);

    private static final Color FRAME_TINT = new Color(0, 0, 0, 120);

    private static final Color GRID_TINT_LIGHT = new Color(255, 255, 255, 40);
    private static final Color GRID_TINT_DARK = new Color(255, 255, 255, 10);

    private static final Color WARN_BRIGHT = new Color(230, 50, 30, 140);
    private static final Color WARN_DIM = new Color(230, 50, 30, 60);
    private static final int SHRINK_FLASH_MS = 150;   // the warning ring switches between bright and dim this often

    private static final Color COUNTDOWN_TEXT = new Color(255, 238, 190);
    private static final Color COUNTDOWN_SHADOW = new Color(14, 32, 17);

    // One colour per portal pair (Game.PORTAL_MAX_PAIRS = 5), picked to be far apart in hue; the last one is white.
    // Pairs appear in this order, so the first ones are the most different from each other.
    private static final Color[] PORTAL_COLORS = {
            new Color(0, 215, 255), new Color(255, 135, 0), new Color(255, 50, 185),
            new Color(130, 255, 40), new Color(245, 245, 255)
    };
    private static final Color PORTAL_CORE = new Color(10, 10, 30);

    // Fog: the whole grid is dark, then a soft hole is cut around the head (once more for every wrapped copy of it).
    private static final Color FOG_DARK = new Color(0, 0, 0, 250);
    private static final float[] HOLE_STOPS = { 0f, 0.6f, 1f };   // fully clear up to 60% of the radius, then fades
    private static final Color[] HOLE_COLORS = {
            new Color(0, 0, 0, 255), new Color(0, 0, 0, 255), new Color(0, 0, 0, 0)
    };

    private static final double DEATH_SHAKE_PX = 4.5;
    private static final float EXPLOSION_POP_MS = 120f;
    private static final float EXPLOSION_MIN_SCALE = 0.4f;
    private static final float EXPLOSION_MAX_SCALE = 1.15f;

    private static final Shape FRAME_AREA = buildFrameArea();
    private static final Direction[] CLOCKWISE = { Direction.RIGHT, Direction.DOWN, Direction.LEFT, Direction.UP };

    private final Font hudFont = new Font("SansSerif", Font.BOLD, 20);
    private final Font countdownFont = new Font("SansSerif", Font.BOLD, 110);
    private final Assets assets;

    private BufferedImage fogLayer;   // reused every frame
    private boolean wrap;             // set at the start of every render: snakes can cross the grid edges

    public Renderer(Assets assets) {
        this.assets = assets;
    }

    private static Shape buildFrameArea() {
        Path2D.Double area = new Path2D.Double(Path2D.WIND_EVEN_ODD);
        area.append(new Rectangle(0, 0, Layout.PANEL_W, Layout.PANEL_H), false);
        area.append(new Rectangle(Layout.GRID_X, Layout.GRID_Y, Layout.GRID_W, Layout.GRID_H), false);
        return area;
    }

    /**
     * @param countdown seconds left before the game starts; 0 = no countdown is shown
     * @param menuSnake a decorative red snake that moves across the grid (main menu), or null for none
     */
    public void render(Graphics2D g, Game game, Popup popup, boolean inGame, int countdown, Snake menuSnake) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        wrap = game.isWrap() || menuSnake != null;

        drawBackground(g);
        g.setColor(FRAME_TINT);
        g.fill(FRAME_AREA);
        drawGridTint(g);
        drawArenaWalls(g, game);

        if (inGame) drawHud(g, game);

        List<Point[]> portals = game.getPortals();
        int stepMs = game.getMode().tickDelay(game.getScoreBoard().getScore());

        drawPortals(g, portals);
        drawObstacles(g, game.getObstacles());   // before food and snakes: the oversized sprite must not cover them
        drawFoods(g, game.getFoods(), game.getGoldenFoods());
        drawBadFoods(g, game.getBadFoods());

        List<Game.DyingSnake> dyingSnakes = game.getDyingSnakes();
        for (Game.DyingSnake dying : dyingSnakes) {
            drawDyingSnake(g, dying, portals);
        }
        for (int i = 0; i < game.getRivalSlots(); i++) {
            Snake rival = game.getRival(i);
            if (rival == null) continue;
            drawSnake(g, rival, assets.rivals[i % assets.rivals.length],
                    RIVAL_COLORS[i % RIVAL_COLORS.length], portals, stepMs);
        }
        if (game.isPlayerAlive()) {
            drawSnake(g, game.getSnake(), assets.player, SNAKE_COLOR, portals, stepMs);
        }
        if (menuSnake != null) {
            drawSnake(g, menuSnake, assets.rivals[0], RIVAL_COLORS[0], portals, GameController.MENU_SNAKE_MS);
        }
        for (Game.DyingSnake dying : dyingSnakes) {
            drawExplosion(g, dying);
        }

        if (inGame && game.getMode().fogRadius() > 0) drawFog(g, game, stepMs);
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
                } else {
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
            // Flashes on the clock, not on the tick count: the tick length depends on the speed setting.
            g.setColor((System.currentTimeMillis() / SHRINK_FLASH_MS) % 2 == 0 ? WARN_BRIGHT : WARN_DIM);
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

    private void drawFoods(Graphics2D g, List<Point> foods, Set<Point> golden) {
        for (Point food : foods) {
            boolean isGolden = golden.contains(food);
            BufferedImage sprite = isGolden ? assets.goldenApple : assets.apple;
            if (sprite != null) {
                g.drawImage(sprite, cellX(food.x), cellY(food.y), null);
            } else {
                g.setColor(isGolden ? FALLBACK_GOLDEN_FOOD : FALLBACK_FOOD);
                g.fillOval(cellX(food.x) + 4, cellY(food.y) + 4, Layout.CELL - 8, Layout.CELL - 8);
            }
        }
    }

    private void drawBadFoods(Graphics2D g, List<Point> badFoods) {
        for (Point food : badFoods) {
            if (assets.badApple != null) {
                g.drawImage(assets.badApple, cellX(food.x), cellY(food.y), null);
            } else {
                g.setColor(FALLBACK_BAD_FOOD);
                g.fillOval(cellX(food.x) + 4, cellY(food.y) + 4, Layout.CELL - 8, Layout.CELL - 8);
            }
        }
    }

    private void drawObstacles(Graphics2D g, Iterable<Point> obstacles) {
        for (Point p : obstacles) {
            drawRock(g, p.x, p.y);
        }
    }

    /**
     * Darkness over the whole grid with a soft hole around the player's head. It is drawn on its own layer
     * so that, with wrap, the hole can also appear on the opposite edge when the head is near one.
     */
    private void drawFog(Graphics2D g, Game game, int stepMs) {
        if (fogLayer == null) {
            fogLayer = new BufferedImage(Layout.GRID_W, Layout.GRID_H, BufferedImage.TYPE_INT_ARGB);
        }
        Graphics2D f = fogLayer.createGraphics();
        f.setComposite(AlphaComposite.Src);
        f.setColor(FOG_DARK);
        f.fillRect(0, 0, Layout.GRID_W, Layout.GRID_H);

        f.setComposite(AlphaComposite.DstOut);   // every hole erases darkness
        float[] headPos = visualHeadCenter(game.getSnake(), game.isPlayerAlive(), game.getPortals(), stepMs);
        float radius = game.getMode().fogRadius() * Layout.CELL;
        int copies = game.isWrap() ? 1 : 0;      // with wrap, the grid is repeated one step in every direction
        for (int ox = -copies; ox <= copies; ox++) {
            for (int oy = -copies; oy <= copies; oy++) {
                float cx = headPos[0] + ox * Layout.GRID_W;
                float cy = headPos[1] + oy * Layout.GRID_H;
                f.setPaint(new RadialGradientPaint(cx, cy, radius, HOLE_STOPS, HOLE_COLORS));
                f.fillRect(Math.round(cx - radius), Math.round(cy - radius),
                        Math.round(2 * radius), Math.round(2 * radius));
            }
        }
        f.dispose();

        g.drawImage(fogLayer, Layout.GRID_X, Layout.GRID_Y, null);
    }

    /** Gliding head center in grid-local pixels so the fog hole moves smoothly with the head. */
    private float[] visualHeadCenter(Snake snake, boolean alive, List<Point[]> portals, int stepMs) {
        Point head = snake.getHead();
        float cx = head.x * Layout.CELL + Layout.CELL / 2f;
        float cy = head.y * Layout.CELL + Layout.CELL / 2f;

        float progress = snake.stepProgress(stepMs);
        if (!alive || progress >= 1f || snake.length() < 2) {
            return new float[] { cx, cy };
        }

        Point neck = null;
        int idx = 0;
        for (Point p : snake.getBody()) {
            if (idx++ == 1) {
                neck = p;
                break;
            }
        }
        if (neck == null) return new float[] { cx, cy };

        Direction dir = linkDirection(neck, head, true, portals);
        float remaining = (1f - progress) * Layout.CELL;
        return new float[] { cx - dir.dx * remaining, cy - dir.dy * remaining };
    }

    private void drawDyingSnake(Graphics2D g, Game.DyingSnake dying, List<Point[]> portals) {
        float alpha = dying.alpha();
        if (alpha <= 0f) return;

        Assets.Skin skin;
        Color fallbackColor;
        if (dying.rivalSlot < 0) {
            skin = assets.player;
            fallbackColor = SNAKE_COLOR;
        } else {
            skin = assets.rivals[dying.rivalSlot % assets.rivals.length];
            fallbackColor = RIVAL_COLORS[dying.rivalSlot % RIVAL_COLORS.length];
        }

        Graphics2D sg = (Graphics2D) g.create();
        try {
            sg.clipRect(Layout.GRID_X, Layout.GRID_Y, Layout.GRID_W, Layout.GRID_H);
            float elapsed = dying.elapsedMs();
            if (elapsed < Game.DyingSnake.SHAKE_MS) {
                double ox = Math.sin(elapsed * 0.09) * DEATH_SHAKE_PX;
                double oy = Math.cos(elapsed * 0.13) * (DEATH_SHAKE_PX * 0.6);
                sg.translate(ox, oy);
            }
            if (alpha < 1f) {
                sg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            }
            List<Point> cells = new ArrayList<>();
            for (Point p : dying.snake.getBody()) cells.add(p);
            drawSnakeStatic(sg, dying.snake, cells, skin, fallbackColor, portals);
        } finally {
            sg.dispose();
        }
    }

    /** Explosion at the impact edge of the dying snake's head: pops in quickly, then expands and fades out with the snake. */
    private void drawExplosion(Graphics2D g, Game.DyingSnake dying) {
        float alpha = dying.alpha();
        if (alpha <= 0f) return;

        Point head = dying.snake.getHead();
        if (head == null) return;

        float elapsed = dying.elapsedMs();
        float scale;
        if (elapsed < EXPLOSION_POP_MS) {
            float t = elapsed / EXPLOSION_POP_MS;
            float easeOut = 1f - (1f - t) * (1f - t);
            scale = EXPLOSION_MIN_SCALE + (1f - EXPLOSION_MIN_SCALE) * easeOut;
        } else {
            float t = Math.min(1f, (elapsed - EXPLOSION_POP_MS) / (Game.DyingSnake.DURATION_MS - EXPLOSION_POP_MS));
            scale = 1f + (EXPLOSION_MAX_SCALE - 1f) * t;
        }

        int size = Math.max(1, Math.round(Layout.EXPLOSION_SPRITE * scale));
        int offsetX = dying.hitDirection != null ? dying.hitDirection.dx * (Layout.CELL / 2) : 0;
        int offsetY = dying.hitDirection != null ? dying.hitDirection.dy * (Layout.CELL / 2) : 0;
        int x = cellX(head.x) + (Layout.CELL - size) / 2 + offsetX;
        int y = cellY(head.y) + (Layout.CELL - size) / 2 + offsetY;

        Graphics2D eg = (Graphics2D) g.create();
        try {
            eg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            if (alpha < 1f) {
                eg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            }
            if (assets.explosion != null) {
                eg.drawImage(assets.explosion, x, y, size, size, null);
            } else {
                eg.setColor(FALLBACK_EXPLOSION);
                eg.fillOval(x, y, size, size);
            }
        } finally {
            eg.dispose();
        }
    }

    private void drawSnake(Graphics2D g, Snake snake, Assets.Skin skin, Color fallbackColor,
                           List<Point[]> portals, int stepMs) {
        List<Point> cells = new ArrayList<>();
        for (Point p : snake.getBody()) cells.add(p);

        int shift = Math.round(snake.stepProgress(stepMs) * Layout.CELL);
        boolean gliding = shift < Layout.CELL && cells.size() >= 2;

        if (!gliding) {
            drawSnakeStatic(g, snake, cells, skin, fallbackColor, portals);
            return;
        }
        if (!skin.isComplete()) {
            drawSnakeFallbackGliding(g, snake, cells, fallbackColor, portals, shift);
            return;
        }

        int last = cells.size() - 1;

        // 1. Stationary middle segments between neck and tail.
        for (int i = 2; i < last; i++) {
            Point p = cells.get(i);
            BufferedImage img = bodyImage(skin, p, cells.get(i - 1), cells.get(i + 1), portals);
            g.drawImage(img, cellX(p.x), cellY(p.y), null);
        }

        // 2. Tail: stays put if the snake grew on this tick, otherwise glides from previousTail.
        Point tail = cells.get(last);
        Point prevTail = snake.getPreviousTail();
        boolean tailMoved = prevTail != null && !prevTail.equals(tail);
        Direction tailToAhead = linkDirection(tail, cells.get(last - 1), true, portals);

        if (!tailMoved) {
            g.drawImage(skin.tail.get(tailToAhead), cellX(tail.x), cellY(tail.y), null);
        } else {
            Direction tailMoveDir = linkDirection(prevTail, tail, true, portals);
            BufferedImage tailImg = skin.tail.get(tailMoveDir);
            if (tailMoveDir == tailToAhead) {
                if (last >= 2) {
                    drawSpriteStrip(g, skin.body.get(tailToAhead), tail, tailToAhead, Layout.CELL - shift);
                }
                drawGlidingSprite(g, tailImg, prevTail, tail, tailMoveDir, shift);
            } else {
                if (last >= 2) {
                    BufferedImage cornerImg = bodyImage(skin, tail, cells.get(last - 1), prevTail, portals);
                    g.drawImage(cornerImg, cellX(tail.x), cellY(tail.y), null);
                }
                drawClippedToCell(g, tailImg,
                        cellX(prevTail.x) + tailMoveDir.dx * shift,
                        cellY(prevTail.y) + tailMoveDir.dy * shift,
                        prevTail);
            }
        }

        // 3. Neck (old head cell), revealed behind the gliding head.
        Point head = cells.get(0);
        Point neck = cells.get(1);
        Direction headDir = linkDirection(neck, head, true, portals);
        if (last >= 2) {
            Point behindNeck = cells.get(2);
            Direction neckBehindDir = linkDirection(neck, behindNeck, false, portals);
            BufferedImage neckImg = bodyImage(skin, neck, head, behindNeck, portals);
            if (headDir.isOpposite(neckBehindDir)) {
                int depth = Math.min(Layout.CELL, shift + Layout.CELL / 2);
                drawSpriteStrip(g, neckImg, neck, neckBehindDir, depth);
            } else {
                g.drawImage(neckImg, cellX(neck.x), cellY(neck.y), null);
            }
        }

        // 4. Head gliding from neck to head, drawn last so it sits cleanly over the neck.
        drawGlidingSprite(g, skin.head.get(snake.getDirection()), neck, head, headDir, shift);
    }

    private void drawSnakeStatic(Graphics2D g, Snake snake, List<Point> cells,
                                 Assets.Skin skin, Color fallbackColor, List<Point[]> portals) {
        if (!skin.isComplete()) {
            g.setColor(fallbackColor);
            for (Point p : cells) {
                g.fillRect(cellX(p.x), cellY(p.y), Layout.CELL, Layout.CELL);
            }
            Point head = snake.getHead();
            drawFallbackEyes(g, cellX(head.x), cellY(head.y), snake.getDirection());
            return;
        }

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

    /**
     * Draws a sprite gliding from {@code from} to {@code to} along {@code dir}.
     * Splitting it into the leaving half in {@code from} and the entering half in {@code to}
     * handles normal steps, wrapped edges, and portals uniformly.
     */
    private void drawGlidingSprite(Graphics2D g, BufferedImage img, Point from, Point to, Direction dir, int shift) {
        drawClippedToCell(g, img, cellX(from.x) + dir.dx * shift, cellY(from.y) + dir.dy * shift, from);
        int rem = Layout.CELL - shift;
        drawClippedToCell(g, img, cellX(to.x) - dir.dx * rem, cellY(to.y) - dir.dy * rem, to);
    }

    private void drawClippedToCell(Graphics2D g, BufferedImage img, int x, int y, Point cell) {
        Shape oldClip = g.getClip();
        g.clipRect(cellX(cell.x), cellY(cell.y), Layout.CELL, Layout.CELL);
        g.drawImage(img, x, y, null);
        g.setClip(oldClip);
    }

    /** Draws only the {@code depth}-pixel strip of {@code img} anchored to {@code edge} of {@code cell}. */
    private void drawSpriteStrip(Graphics2D g, BufferedImage img, Point cell, Direction edge, int depth) {
        if (depth <= 0) return;
        int x = cellX(cell.x);
        int y = cellY(cell.y);
        int cx = x, cy = y, cw = Layout.CELL, ch = Layout.CELL;
        switch (edge) {
            case LEFT:  cw = depth; break;
            case RIGHT: cx = x + Layout.CELL - depth; cw = depth; break;
            case UP:    ch = depth; break;
            case DOWN:  cy = y + Layout.CELL - depth; ch = depth; break;
        }
        Shape oldClip = g.getClip();
        g.clipRect(cx, cy, cw, ch);
        g.drawImage(img, x, y, null);
        g.setClip(oldClip);
    }

    /** A grid difference d along an axis of the given size. With wrap, the short way round the edge counts. */
    private int wrapDelta(int d, int size) {
        if (!wrap) return d;
        if (d > size / 2) return d - size;
        if (d < -size / 2) return d + size;
        return d;
    }

    private Direction directionBetween(Point from, Point to) {
        int dx = wrapDelta(to.x - from.x, Layout.COLS);
        int dy = wrapDelta(to.y - from.y, Layout.ROWS);
        for (Direction d : Direction.values()) {
            if (d.dx == dx && d.dy == dy) return d;
        }
        return Direction.RIGHT;
    }

    /** Cells that touch, also across a grid edge when wrap is on. */
    private boolean isAdjacent(Point a, Point b) {
        int dx = wrapDelta(b.x - a.x, Layout.COLS);
        int dy = wrapDelta(b.y - a.y, Layout.ROWS);
        return Math.abs(dx) + Math.abs(dy) == 1;
    }

    private static Direction opposite(Direction d) {
        for (Direction o : Direction.values()) {
            if (o.isOpposite(d)) return o;
        }
        return d;
    }

    /**
     * Direction from body cell p towards a neighbouring body cell. Normally the two touch (across a wrapped edge too).
     * Across a portal they do not: the snake went straight through it, so the direction is the one that points into
     * the entrance (towards the head) or the one the snake came out of (towards the tail).
     */
    private Direction linkDirection(Point p, Point other, boolean otherIsAhead, List<Point[]> portals) {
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

    private void drawSnakeFallbackGliding(Graphics2D g, Snake snake, List<Point> cells, Color color,
                                          List<Point[]> portals, int shift) {
        g.setColor(color);
        int last = cells.size() - 1;
        for (int i = 1; i < last; i++) {
            Point p = cells.get(i);
            g.fillRect(cellX(p.x), cellY(p.y), Layout.CELL, Layout.CELL);
        }

        Point tail = cells.get(last);
        Point prevTail = snake.getPreviousTail();
        boolean tailMoved = prevTail != null && !prevTail.equals(tail);
        if (!tailMoved) {
            g.fillRect(cellX(tail.x), cellY(tail.y), Layout.CELL, Layout.CELL);
        } else {
            Direction tailMoveDir = linkDirection(prevTail, tail, true, portals);
            Direction tailToAhead = linkDirection(tail, cells.get(last - 1), true, portals);
            if (tailMoveDir == tailToAhead) {
                fillGlidingRect(g, prevTail, tail, tailMoveDir, shift);
                fillStrip(g, tail, tailToAhead, Layout.CELL - shift);
            } else {
                g.fillRect(cellX(tail.x), cellY(tail.y), Layout.CELL, Layout.CELL);
                fillClippedRect(g, cellX(prevTail.x) + tailMoveDir.dx * shift,
                        cellY(prevTail.y) + tailMoveDir.dy * shift, prevTail);
            }
        }

        Point head = cells.get(0);
        Point neck = cells.get(1);
        Direction headDir = linkDirection(neck, head, true, portals);
        fillGlidingRect(g, neck, head, headDir, shift);

        Direction facing = snake.getDirection();
        drawFallbackEyesClipped(g, cellX(neck.x) + headDir.dx * shift, cellY(neck.y) + headDir.dy * shift, facing, neck);
        int rem = Layout.CELL - shift;
        drawFallbackEyesClipped(g, cellX(head.x) - headDir.dx * rem, cellY(head.y) - headDir.dy * rem, facing, head);
    }

    private void fillGlidingRect(Graphics2D g, Point from, Point to, Direction dir, int shift) {
        fillClippedRect(g, cellX(from.x) + dir.dx * shift, cellY(from.y) + dir.dy * shift, from);
        int rem = Layout.CELL - shift;
        fillClippedRect(g, cellX(to.x) - dir.dx * rem, cellY(to.y) - dir.dy * rem, to);
    }

    private void fillClippedRect(Graphics2D g, int x, int y, Point cell) {
        Shape oldClip = g.getClip();
        g.clipRect(cellX(cell.x), cellY(cell.y), Layout.CELL, Layout.CELL);
        g.fillRect(x, y, Layout.CELL, Layout.CELL);
        g.setClip(oldClip);
    }

    private void fillStrip(Graphics2D g, Point cell, Direction edge, int depth) {
        if (depth <= 0) return;
        int x = cellX(cell.x);
        int y = cellY(cell.y);
        switch (edge) {
            case LEFT:  g.fillRect(x, y, depth, Layout.CELL); break;
            case RIGHT: g.fillRect(x + Layout.CELL - depth, y, depth, Layout.CELL); break;
            case UP:    g.fillRect(x, y, Layout.CELL, depth); break;
            case DOWN:  g.fillRect(x, y + Layout.CELL - depth, Layout.CELL, depth); break;
        }
    }

    private void drawFallbackEyesClipped(Graphics2D g, int x, int y, Direction dir, Point cell) {
        Shape oldClip = g.getClip();
        g.clipRect(cellX(cell.x), cellY(cell.y), Layout.CELL, Layout.CELL);
        drawFallbackEyes(g, x, y, dir);
        g.setClip(oldClip);
    }

    private void drawFallbackEyes(Graphics2D g, int x, int y, Direction dir) {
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
