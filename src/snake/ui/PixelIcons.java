package snake.ui;

import java.awt.Color;
import java.awt.Graphics2D;

/** Tiny hand-drawn sprites for the menu, drawn as scaled squares so they stay crisp. */
final class PixelIcons {
    private PixelIcons() {}

    static final String[] APPLE = {
        "....bll..",
        "....bl...",
        ".ooobooo.",
        "orrrrrrro",
        "orhhrrrro",
        "orhrrrrro",
        "orrrrrrro",
        "orrrrrrro",
        ".orrrrro.",
        "..ooooo..",
    };

    static final String[] DIAMOND = {
        "..k..",
        ".kgk.",
        "kgggk",
        ".kgk.",
        "..k..",
    };

    private static final Color OUTLINE = new Color(86, 14, 22);
    private static final Color RED = new Color(214, 48, 44);
    private static final Color SHINE = new Color(255, 150, 130);
    private static final Color STEM = new Color(110, 70, 36);
    private static final Color LEAF = new Color(104, 190, 64);

    static int width(String[] sprite, int scale) { return sprite[0].length() * scale; }

    static int height(String[] sprite, int scale) { return sprite.length * scale; }

    static void apple(Graphics2D g, int x, int y, int scale) {
        draw(g, APPLE, x, y, scale);
    }

    static void draw(Graphics2D g, String[] sprite, int x, int y, int scale) {
        for (int r = 0; r < sprite.length; r++) {
            for (int c = 0; c < sprite[r].length(); c++) {
                Color color = colorOf(sprite[r].charAt(c));
                if (color == null) continue;
                g.setColor(color);
                g.fillRect(x + c * scale, y + r * scale, scale, scale);
            }
        }
    }

    private static Color colorOf(char c) {
        switch (c) {
            case 'o': return OUTLINE;
            case 'r': return RED;
            case 'h': return SHINE;
            case 'b': return STEM;
            case 'l': return LEAF;
            case 'g': return PixelStyle.GOLD;
            case 'k': return PixelStyle.GOLD_DARK;
            default:  return null;
        }
    }
}
