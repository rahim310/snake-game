package snake.ui;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** Theme colors, pixel art boxes and shadowed text. */
public final class PixelStyle {
    private PixelStyle() {}

    public static final Color DARK_GREEN = new Color(14, 32, 17);
    public static final Color TITLE_TEXT = new Color(255, 238, 190);

    static final Color DARK_BROWN = new Color(38, 22, 10);
    static final Color DIM = new Color(8, 28, 12, 150);
    static final Color PANEL_DROP = new Color(0, 0, 0, 90);
    static final Color BUTTON_DROP = new Color(0, 0, 0, 70);

    static final Color GOLD = new Color(240, 200, 70);
    static final Color GOLD_DARK = new Color(150, 110, 30);
    static final Color RIM = new Color(240, 200, 70, 110);
    static final Color SPECK_LIGHT = new Color(48, 94, 52);
    static final Color SPECK_DARK = new Color(30, 62, 34);

    static final Color SLIDER_TRACK = new Color(10, 24, 13);
    static final Color SLIDER_SHINE = new Color(255, 232, 140);
    static final Color BADGE_FILL = new Color(60, 36, 16);
    static final Color BADGE_TEXT = new Color(255, 224, 160);
    static final Color TOGGLE_BADGE_TEXT = new Color(200, 226, 180);
    static final Color HEADER_TEXT = new Color(150, 184, 140);
    static final Color TOGGLE_TEXT_OFF = new Color(170, 196, 160);
    static final Color BUTTON_TEXT = new Color(255, 246, 224);
    static final Color BUTTON_SUB_TEXT = new Color(238, 212, 172);

    static final Color SWITCH_ON = new Color(86, 170, 70);
    static final Color SWITCH_ON_LIGHT = new Color(140, 220, 100);
    static final Color SWITCH_OFF = new Color(10, 24, 13);
    static final Color KNOB_OFF = new Color(150, 170, 142);
    static final Color KNOB_OFF_SHADOW = new Color(100, 120, 96);

    static final Box PANEL = new Box(DARK_GREEN,
            new Color(36, 74, 40), new Color(72, 128, 66), new Color(24, 52, 28));

    // Wood buttons, apple-red primary buttons, leaf-green toggles/tabs/sliders.
    // A gold outline means "hovered or focused".
    private static final Color WOOD_SHADOW = new Color(96, 62, 34);
    private static final Color GREEN_SHADOW = new Color(16, 36, 20);

    static final Box BUTTON = new Box(DARK_BROWN,
            new Color(134, 92, 52), new Color(184, 138, 86), WOOD_SHADOW);
    static final Box BUTTON_HOT = new Box(GOLD,
            new Color(160, 114, 68), new Color(214, 170, 114), WOOD_SHADOW);
    static final Box GREEN = new Box(DARK_GREEN,
            new Color(26, 54, 30), new Color(52, 98, 56), GREEN_SHADOW);
    static final Box GREEN_HOT = new Box(GOLD,
            new Color(40, 82, 46), new Color(84, 140, 78), GREEN_SHADOW);

    static final class Box {
        final Color outline, fill, light, shadow;

        Box(Color outline, Color fill, Color light, Color shadow) {
            this.outline = outline;
            this.fill = fill;
            this.light = light;
            this.shadow = shadow;
        }

        void draw(Graphics2D g, Rectangle r) {
            g.setColor(outline);
            g.fillRect(r.x + 2, r.y, r.width - 4, r.height);
            g.fillRect(r.x, r.y + 2, r.width, r.height - 4);

            int x = r.x + 2;
            int y = r.y + 2;
            int w = r.width - 4;
            int h = r.height - 4;

            g.setColor(fill);
            g.fillRect(x, y, w, h);
            g.setColor(light);
            g.fillRect(x, y, w, 2);
            g.fillRect(x, y, 2, h);
            g.setColor(shadow);
            g.fillRect(x, y + h - 2, w, 2);
            g.fillRect(x + w - 2, y, 2, h);
        }
    }

    public static void drawShadowed(Graphics2D g, String text, int x, int baseline,
                                    Color color, Color shadow, int offset) {
        g.setColor(shadow);
        g.drawString(text, x + offset, baseline + offset);
        g.setColor(color);
        g.drawString(text, x, baseline);
    }

    static void drawCentered(Graphics2D g, String text, int centerX, int baseline,
                             Color color, Color shadow, int offset) {
        FontMetrics fm = g.getFontMetrics();
        drawShadowed(g, text, centerX - fm.stringWidth(text) / 2, baseline, color, shadow, offset);
    }
}
