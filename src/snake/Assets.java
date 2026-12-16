package snake;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

import java.util.EnumMap;
import java.util.Map;

public class Assets {

    /** One complete set of snake sprites. Fields are null if the source image is missing. */
    public static final class Skin {
        public final Map<Direction, BufferedImage> head;
        public final Map<Direction, BufferedImage> body;
        public final Map<Direction, BufferedImage> tail;
        public final BufferedImage[] bodyCorner;

        Skin(BufferedImage head, BufferedImage body, BufferedImage tail, BufferedImage corner) {
            this.head = rotatedSet(head);
            this.body = rotatedSet(body);
            this.tail = rotatedSet(tail);
            this.bodyCorner = cornerSet(corner);
        }

        /** False if a sprite is missing: the renderer then falls back to plain squares. */
        public boolean isComplete() {
            return head != null && body != null && tail != null;
        }
    }

    private static final String ASSETS_DIR = "assets";
    private static final String[] SEARCH_ROOTS = { ".", ".." };

    private static final int CORNER_OFFSET = 2;
    private static final float[] RIVAL_HUES = { 0f, 0.13f, 0.78f };   // red, gold, purple: one per AI snake
    private static final float TINT_MIN_SATURATION = 0.2f;            // greyer pixels (eyes, outlines) keep their colour

    public final BufferedImage background;
    public final BufferedImage apple;
    public final BufferedImage goldenApple;
    public final BufferedImage badApple;
    public final BufferedImage obstacle;
    public final BufferedImage explosion;
    public final Skin player;
    public final Skin[] rivals;

    public Assets() {
        background = load("background.png", Layout.PANEL_W, Layout.PANEL_H, true);
        apple = load("food.png", Layout.CELL, Layout.CELL, false);
        goldenApple = load("golden_food.png", Layout.CELL, Layout.CELL, false);
        badApple = load("bad_food.png", Layout.CELL, Layout.CELL, false);
        obstacle = load("obstacle.png", Layout.OBSTACLE_SPRITE, Layout.OBSTACLE_SPRITE, false);
        explosion = load("explosion.png", Layout.EXPLOSION_SPRITE, Layout.EXPLOSION_SPRITE, false);

        BufferedImage head = load("head.png", Layout.CELL, Layout.CELL, false);
        BufferedImage body = load("body.png", Layout.CELL, Layout.CELL, false);
        BufferedImage tail = load("tail.png", Layout.CELL, Layout.CELL, false);
        BufferedImage corner = load("bodyCorner.png", Layout.CELL, Layout.CELL, false);

        player = new Skin(head, body, tail, corner);
        rivals = new Skin[RIVAL_HUES.length];
        for (int i = 0; i < rivals.length; i++) {
            float hue = RIVAL_HUES[i];
            rivals[i] = new Skin(tint(head, hue), tint(body, hue), tint(tail, hue), tint(corner, hue));
        }
    }

    private static BufferedImage load(String name, int w, int h, boolean cover) {
        try {
            BufferedImage src = read(name);
            if (src == null) throw new IOException("unsupported image format");
            return scale(src, w, h, cover);
        } catch (IOException e) {
            System.err.println("Could not load " + name + " (" + e.getMessage() + "), using a placeholder.");
            return null;
        }
    }

    static BufferedImage read(String name) throws IOException {
        return ImageIO.read(find(name));
    }

    /** Locates assets/name next to the working directory, its parent, or the compiled classes. */
    static File find(String name) throws IOException {
        for (String root : SEARCH_ROOTS) {
            File f = new File(new File(root, ASSETS_DIR), name);
            if (f.isFile()) return f;
        }

        try {
            File dir = new File(Assets.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            while (dir != null) {
                File f = new File(new File(dir, ASSETS_DIR), name);
                if (f.isFile()) return f;
                dir = dir.getParentFile();
            }
        } catch (Exception ignored) {
        }

        throw new IOException("Could not find " + ASSETS_DIR + "/" + name
                + " (cwd: " + new File("").getAbsolutePath() + ")");
    }

    private static BufferedImage scale(BufferedImage src, int w, int h, boolean cover) {
        int dw = w;
        int dh = h;
        if (cover) {
            double s = Math.max((double) w / src.getWidth(), (double) h / src.getHeight());
            dw = (int) Math.ceil(src.getWidth() * s);
            dh = (int) Math.ceil(src.getHeight() * s);
        }

        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
        g.dispose();
        return out;
    }

    /** Copy of src with every saturated pixel shifted to the given hue. Alpha is kept. */
    private static BufferedImage tint(BufferedImage src, float hue) {
        if (src == null) return null;

        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        float[] hsb = new float[3];
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                int argb = src.getRGB(x, y);
                int alpha = argb >>> 24;
                Color.RGBtoHSB((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, hsb);

                if (alpha != 0 && hsb[1] > TINT_MIN_SATURATION) {
                    int rgb = Color.HSBtoRGB(hue, Math.min(1f, hsb[1] * 1.1f), hsb[2]);
                    out.setRGB(x, y, (alpha << 24) | (rgb & 0xFFFFFF));
                } else {
                    out.setRGB(x, y, argb);
                }
            }
        }
        return out;
    }

    private static Map<Direction, BufferedImage> rotatedSet(BufferedImage base) {
        if (base == null) return null;

        Map<Direction, BufferedImage> map = new EnumMap<>(Direction.class);
        for (Direction d : Direction.values()) {
            map.put(d, rotate(base, d));
        }
        return map;
    }

    private static BufferedImage[] cornerSet(BufferedImage base) {
        if (base == null) return null;

        BufferedImage[] out = new BufferedImage[4];
        for (int k = 0; k < 4; k++) {
            out[k] = rotate(base, (k + CORNER_OFFSET) * Math.PI / 2);
        }
        return out;
    }

    private static BufferedImage rotate(BufferedImage src, Direction d) {
        return rotate(src, Math.atan2(d.dy, d.dx));
    }

    private static BufferedImage rotate(BufferedImage src, double angle) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.rotate(angle, src.getWidth() / 2.0, src.getHeight() / 2.0);
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return out;
    }
}
