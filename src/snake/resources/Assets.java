package snake.resources;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import snake.core.Layout;

public class Assets {

    private static final String DIR = "assets";
    private static final String[] SEARCH_ROOTS = { ".", ".." };
    private static final float[] RIVAL_HUES = { 0f, 0.13f, 0.78f };   // red, gold, purple

    public final BufferedImage background;
    public final BufferedImage apple;
    public final BufferedImage goldenApple;
    public final BufferedImage badApple;
    public final BufferedImage obstacle;
    public final BufferedImage explosion;
    public final Skin player;
    public final Skin[] rivals;
    public final BufferedImage flag;

    public Assets() {
        background = load("background.png", Layout.PANEL_W, Layout.PANEL_H, true);
        apple = loadCell("food.png");
        goldenApple = loadCell("golden_food.png");
        badApple = loadCell("bad_food.png");
        obstacle = load("obstacle.png", Layout.OBSTACLE_SPRITE, Layout.OBSTACLE_SPRITE, false);
        explosion = load("explosion.png", Layout.EXPLOSION_SPRITE, Layout.EXPLOSION_SPRITE, false);
        flag = loadCell("flag.png");
        BufferedImage head = loadCell("head.png");
        BufferedImage body = loadCell("body.png");
        BufferedImage tail = loadCell("tail.png");
        BufferedImage corner = loadCell("bodyCorner.png");

        player = new Skin(head, body, tail, corner);
        rivals = new Skin[RIVAL_HUES.length];
        for (int i = 0; i < rivals.length; i++) {
            float hue = RIVAL_HUES[i];
            rivals[i] = new Skin(SpriteTools.tint(head, hue), SpriteTools.tint(body, hue),
                    SpriteTools.tint(tail, hue), SpriteTools.tint(corner, hue));
        }
    }

    private static BufferedImage loadCell(String name) {
        return load(name, Layout.CELL, Layout.CELL, false);
    }

    private static BufferedImage load(String name, int w, int h, boolean cover) {
        try {
            BufferedImage src = read(name);
            if (src == null) throw new IOException("unsupported image format");
            return SpriteTools.scale(src, w, h, cover);
        } catch (IOException e) {
            System.err.println("Could not load " + name + " (" + e.getMessage() + "), using a placeholder.");
            return null;
        }
    }

    public static BufferedImage read(String name) throws IOException {
        return ImageIO.read(find(name));
    }

    /** Looks in the working directory, its parent, then up from the compiled classes. */
    static File find(String name) throws IOException {
        for (String root : SEARCH_ROOTS) {
            File f = new File(new File(root, DIR), name);
            if (f.isFile()) return f;
        }

        try {
            File dir = new File(Assets.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            while (dir != null) {
                File f = new File(new File(dir, DIR), name);
                if (f.isFile()) return f;
                dir = dir.getParentFile();
            }
        } catch (Exception ignored) {
            // falls through to the error below
        }

        throw new IOException("Could not find " + DIR + "/" + name
                + " (cwd: " + new File("").getAbsolutePath() + ")");
    }
}
