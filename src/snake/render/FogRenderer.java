package snake.render;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Iterator;
import snake.core.Direction;
import snake.core.Layout;
import snake.core.Snake;
import snake.game.Game;

/** Gray mist with a soft hole around the player's head. */
final class FogRenderer {
    private static final Color FOG = new Color(214, 219, 224, 246);

    private static final int W = Layout.GRID_W;
    private static final int H = Layout.GRID_H;

    // The mist is composed at half resolution and upscaled only when it is rebuilt.
    private static final float HALF = 0.5f;
    private static final int BUF_W = W / 2;
    private static final int BUF_H = H / 2;
    private static final long MIST_INTERVAL_NS = 66_000_000L;   // ~15 fps

    // Slow puffs drifting over the fog so it does not look like a flat sheet.
    private static final int PUFFS = 8;
    private static final float PUFF_RADIUS_HALF = 170f * HALF;
    private static final float[] PUFF_STOPS = { 0f, 1f };
    private static final Color[] PUFF_LIGHT = fade(new Color(255, 255, 255, 110));
    private static final Color[] PUFF_DARK = fade(new Color(168, 176, 188, 110));

    private static final float[] HOLE_STOPS = { 0f, 0.6f, 1f };
    private static final Color[] HOLE_COLORS = {
            new Color(0, 0, 0, 255), new Color(0, 0, 0, 255), new Color(0, 0, 0, 0)
    };

    private final BufferedImage low = newImage(BUF_W, BUF_H);
    private final BufferedImage mist = newImage(W, H);
    private final BufferedImage puffLight =
            makeRadialSprite(PUFF_RADIUS_HALF, PUFF_STOPS, PUFF_LIGHT);
    private final BufferedImage puffDark =
            makeRadialSprite(PUFF_RADIUS_HALF, PUFF_STOPS, PUFF_DARK);

    private long mistTime;
    private boolean mistReady;

    private int cachedFogRadius = -1;
    private BufferedImage holeSprite;

    // One composed patch per tile: with wrap, up to four tiles contain part of the hole.
    private BufferedImage[][] patches;
    private int lastHx;
    private int lastHy;
    private boolean lastWrap;

    private final int[] xs = new int[4];
    private final int[] ys = new int[4];
    private final float[] headPos = new float[2];

    void draw(Graphics2D g, Game game, SnakeShape shape, int stepMs) {
        boolean mistChanged = updateMist();
        ensureHoleSprite(game.getFogRadius());
        if (holeSprite == null) {
            g.drawImage(mist, Layout.GRID_X, Layout.GRID_Y, null);
            return;
        }

        float[] head = headCenter(game.getSnake(), game.isPlayerAlive(), shape, stepMs);
        int size = holeSprite.getWidth();
        int hx = Math.round(head[0]) - size / 2;
        int hy = Math.round(head[1]) - size / 2;
        boolean wrap = game.isWrap();
        if (wrap) {
            hx = Math.floorMod(hx, W);
            hy = Math.floorMod(hy, H);
        }

        boolean stale = mistChanged || hx != lastHx || hy != lastHy || wrap != lastWrap;
        lastHx = hx;
        lastHy = hy;
        lastWrap = wrap;

        boolean outerX = cut(xs, hx, size, W, wrap);
        boolean outerY = cut(ys, hy, size, H, wrap);

        // 3x3 tiles that never overlap: only those crossing the hole need compositing.
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                int x = xs[i], y = ys[j];
                int w = xs[i + 1] - x, h = ys[j + 1] - y;
                if (w <= 0 || h <= 0) continue;

                boolean holeX = outerX ? i != 1 : i == 1;
                boolean holeY = outerY ? j != 1 : j == 1;
                if (holeX && holeY) {
                    if (patches[i][j] == null) {
                        patches[i][j] = newImage(Math.min(size, W), Math.min(size, H));
                    }
                    if (stale) composePatch(patches[i][j], x, y, w, h, hx, hy, wrap);
                    blit(g, patches[i][j], 0, 0, Layout.GRID_X + x, Layout.GRID_Y + y, w, h);
                } else {
                    blit(g, mist, x, y, Layout.GRID_X + x, Layout.GRID_Y + y, w, h);
                }
            }
        }
    }

    private void composePatch(BufferedImage patch, int x, int y, int w, int h,
                              int hx, int hy, boolean wrap) {
        Graphics2D p = patch.createGraphics();
        p.setComposite(AlphaComposite.Src);
        blit(p, mist, x, y, 0, 0, w, h);
        p.setComposite(AlphaComposite.DstOut);
        int copies = wrap ? 1 : 0;   // with wrap, the hole also shows on the opposite edge
        for (int ox = -copies; ox <= copies; ox++) {
            for (int oy = -copies; oy <= copies; oy++) {
                p.drawImage(holeSprite, hx + ox * W - x, hy + oy * H - y, null);
            }
        }
        p.dispose();
    }

    private static void blit(Graphics2D g, BufferedImage img,
                             int sx, int sy, int dx, int dy, int w, int h) {
        g.drawImage(img, dx, dy, dx + w, dy + h, sx, sy, sx + w, sy + h, null);
    }

    /**
     * Splits [0, len) at the hole's edges into three segments.
     * Returns true if the hole wraps, meaning the two outer segments contain it.
     */
    private static boolean cut(int[] c, int pos, int size, int len, boolean wrap) {
        c[0] = 0;
        c[3] = len;
        if (size >= len) {
            c[1] = 0;
            c[2] = len;
            return false;
        }
        if (wrap && pos + size > len) {
            c[1] = pos + size - len;
            c[2] = pos;
            return true;
        }
        c[1] = Math.max(0, Math.min(len, pos));
        c[2] = Math.max(0, Math.min(len, pos + size));
        return false;
    }

    /** Returns true if the mist was rebuilt. */
    private boolean updateMist() {
        long now = System.nanoTime();
        if (mistReady && now - mistTime < MIST_INTERVAL_NS) return false;
        mistReady = true;
        mistTime = now;

        Graphics2D f = low.createGraphics();
        f.setComposite(AlphaComposite.Src);
        f.setColor(FOG);
        f.fillRect(0, 0, BUF_W, BUF_H);
        f.setComposite(AlphaComposite.SrcOver);
        drawPuffs(f);
        f.dispose();

        Graphics2D m = mist.createGraphics();
        m.setComposite(AlphaComposite.Src);
        m.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        m.drawImage(low, 0, 0, W, H, null);
        m.dispose();
        return true;
    }

    private void drawPuffs(Graphics2D f) {
        double t = System.currentTimeMillis() / 1000.0;
        int halfW = puffLight.getWidth() / 2;
        int halfH = puffLight.getHeight() / 2;
        for (int i = 0; i < PUFFS; i++) {
            float cx = (float) (BUF_W * (0.5 + 0.5 * Math.sin(t * 0.11 * (1 + i * 0.37) + i * 2.1)));
            float cy = (float) (BUF_H * (0.5 + 0.5 * Math.cos(t * 0.09 * (1 + i * 0.29) + i * 1.3)));
            BufferedImage sprite = i % 2 == 0 ? puffLight : puffDark;
            f.drawImage(sprite, Math.round(cx - halfW), Math.round(cy - halfH), null);
        }
    }

    private void ensureHoleSprite(int fogRadius) {
        if (fogRadius == cachedFogRadius) return;
        cachedFogRadius = fogRadius;
        lastHx = Integer.MIN_VALUE;   // forces the patches to be composed again
        patches = new BufferedImage[3][3];
        float radius = fogRadius * Layout.CELL;
        holeSprite = radius <= 0f ? null : makeRadialSprite(radius, HOLE_STOPS, HOLE_COLORS);
    }

    private static BufferedImage newImage(int w, int h) {
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
    }

    private static BufferedImage makeRadialSprite(float radius, float[] stops, Color[] colors) {
        int half = Math.max(1, (int) Math.ceil(radius)) + 1;   // transparent border
        int size = half * 2 + 1;
        BufferedImage img = newImage(size, size);
        Graphics2D g = img.createGraphics();
        g.setPaint(new RadialGradientPaint(half, half, radius, stops, colors));
        g.fillRect(0, 0, size, size);
        g.dispose();
        return img;
    }

    private static Color[] fade(Color c) {
        return new Color[] { c, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0) };
    }

    /** Head center in grid pixels, following the glide. */
    private float[] headCenter(Snake snake, boolean alive, SnakeShape shape, int stepMs) {
        Point head = snake.getHead();
        float cx = head.x * Layout.CELL + Layout.CELL / 2f;
        float cy = head.y * Layout.CELL + Layout.CELL / 2f;

        float progress = snake.stepProgress(stepMs);
        if (!alive || progress >= 1f || snake.length() < 2) {
            headPos[0] = cx;
            headPos[1] = cy;
            return headPos;
        }

        Iterator<Point> it = snake.getBody().iterator();
        it.next();
        Point second = it.next();
        Direction dir = shape.linkDirection(second, head, true);
        float remaining = (1f - progress) * Layout.CELL;
        headPos[0] = cx - dir.dx * remaining;
        headPos[1] = cy - dir.dy * remaining;
        return headPos;
    }
}
