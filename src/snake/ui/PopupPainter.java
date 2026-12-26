package snake.ui;

import static snake.ui.PixelStyle.*;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.Transparency;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import snake.core.Layout;

final class PopupPainter {

    private static final int BADGE_H = 20;
    private static final int SLIDER_PAD = 16;
    private static final int APPLE_SCALE = 2;
    private static final int APPLE_W = PixelIcons.width(PixelIcons.APPLE, APPLE_SCALE);
    private static final int APPLE_H = PixelIcons.height(PixelIcons.APPLE, APPLE_SCALE);
    private static final int SWITCH_W = 38;
    private static final int SWITCH_H = 18;
    private static final int SWITCH_KNOB = 12;
    private static final int LIFT = 2;             // hovered buttons rise by this much
    private static final int INTRO_SLIDE = 12;     // pixels the popup rises while it fades in
    private static final int TITLE_EXTRUDE = 3;
    private static final int SHADOW_X = 6;         // drop shadow past the box
    private static final int SHADOW_Y = 8;

    private final Font titleFont = new Font("SansSerif", Font.BOLD, 32);
    private final Font infoFont = new Font("SansSerif", Font.BOLD, 20);
    private final Font buttonFont = new Font("SansSerif", Font.BOLD, 18);
    private final Font subtitleFont = new Font("SansSerif", Font.PLAIN, 12);
    private final Font toggleFont = new Font("SansSerif", Font.BOLD, 16);
    private final Font headerFont = new Font("SansSerif", Font.BOLD, 14);
    private final Font hintFont = new Font("SansSerif", Font.BOLD, 12);

    private BufferedImage panelImage;   // textured panel, redrawn only when the size changes
    private BufferedImage cache;        // the whole popup, redrawn only when its key changes
    private String cacheKey = "";

    /** intro: 0 when the popup has just opened, 1 once it has settled. */
    void paint(Graphics2D g, Rectangle box, String title, String[] info,
               List<PopupLayout.Header> headers, List<MenuButton> buttons,
               Predicate<MenuButton> isHot, float intro) {
        g.setColor(DIM);
        g.fillRect(Layout.GRID_X, Layout.GRID_Y, Layout.GRID_W, Layout.GRID_H);

        double sx = g.getTransform().getScaleX();   // keeps text sharp on scaled displays
        double sy = g.getTransform().getScaleY();

        // show() always makes new buttons, so their identity covers title, info and labels.
        StringBuilder key = new StringBuilder().append(sx).append(',').append(sy);
        boolean hopping = false;
        for (MenuButton b : buttons) {
            boolean hot = isHot.test(b);
            hopping |= hot && b.kind == MenuButton.Kind.BUTTON;
            key.append(';').append(System.identityHashCode(b)).append(hot).append(b.on);
            if (b instanceof Slider) key.append(((Slider) b).value);
        }
        int bob = hopping ? (int) (System.currentTimeMillis() / Popup.HOP_MS % 2) * 2 : 0;
        String newKey = key.append('|').append(bob).toString();

        if (!newKey.equals(cacheKey)) {
            cacheKey = newKey;
            int w = (int) Math.ceil((box.width + SHADOW_X) * sx);
            int h = (int) Math.ceil((box.height + SHADOW_Y) * sy);
            if (cache == null || cache.getWidth() != w || cache.getHeight() != h) {
                cache = g.getDeviceConfiguration().createCompatibleImage(w, h, Transparency.TRANSLUCENT);
            }
            Graphics2D c = cache.createGraphics();
            try {
                c.setComposite(AlphaComposite.Clear);
                c.fillRect(0, 0, w, h);
                c.setComposite(AlphaComposite.SrcOver);
                c.setRenderingHints(g.getRenderingHints());
                c.scale(sx, sy);
                c.translate(-box.x, -box.y);
                paintContents(c, box, title, info, headers, buttons, isHot, bob);
            } finally {
                c.dispose();
            }
        }

        float eased = 1f - (1f - intro) * (1f - intro) * (1f - intro);
        Graphics2D p = (Graphics2D) g.create();
        try {
            p.translate(box.x, box.y + Math.round((1f - eased) * INTRO_SLIDE));
            p.scale(1 / sx, 1 / sy);
            if (eased < 1f) p.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, eased));
            p.drawImage(cache, 0, 0, null);
        } finally {
            p.dispose();
        }
    }

    private void paintContents(Graphics2D g, Rectangle box, String title, String[] info,
                               List<PopupLayout.Header> headers, List<MenuButton> buttons,
                               Predicate<MenuButton> isHot, int bob) {
        g.setColor(PANEL_DROP);
        g.fillRect(box.x + SHADOW_X, box.y + SHADOW_Y, box.width, box.height);
        drawPanel(g, box);

        int centerX = box.x + box.width / 2;
        drawTitle(g, title, centerX, box.y + 46);
        drawDivider(g, box, centerX);

        g.setFont(infoFont);
        for (int i = 0; i < info.length; i++) {
            int y = box.y + PopupLayout.TITLE_H + i * PopupLayout.INFO_LINE_H + 20;
            drawCentered(g, info[i], centerX, y, TITLE_TEXT, DARK_GREEN, 1);
        }

        for (PopupLayout.Header header : headers) {
            drawSectionHeader(g, box, header);
        }

        for (MenuButton b : buttons) {
            boolean hot = isHot.test(b);
            switch (b.kind) {
                case TOGGLE: drawToggle(g, b, hot); break;
                case TAB:    drawTab(g, b, hot); break;
                case SLIDER: drawSlider(g, (Slider) b, hot); break;
                default:     drawButton(g, b, hot, bob); break;
            }
        }
    }

    // ---- panel -------------------------------------------------------------------------

    private void drawPanel(Graphics2D g, Rectangle box) {
        if (panelImage == null || panelImage.getWidth() != box.width || panelImage.getHeight() != box.height) {
            panelImage = renderPanel(box.width, box.height);
        }
        g.drawImage(panelImage, box.x, box.y, null);
    }

    private static BufferedImage renderPanel(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            PANEL.draw(g, new Rectangle(0, 0, w, h));

            // Grass-like speckles. A fixed seed keeps the pattern the same every time.
            Random rnd = new Random(42);
            for (int y = 6; y < h - 8; y += 4) {
                for (int x = 6; x < w - 8; x += 4) {
                    int roll = rnd.nextInt(100);
                    if (roll < 5) {
                        g.setColor(SPECK_LIGHT);
                        g.fillRect(x, y, 2, 2);
                    } else if (roll < 10) {
                        g.setColor(SPECK_DARK);
                        g.fillRect(x, y, 2, 2);
                    }
                }
            }

            g.setColor(RIM);
            g.fillRect(8, 8, w - 16, 2);
            g.fillRect(8, h - 10, w - 16, 2);
            g.fillRect(8, 8, 2, h - 16);
            g.fillRect(w - 10, 8, 2, h - 16);

            rivet(g, 6, 6);
            rivet(g, w - 12, 6);
            rivet(g, 6, h - 12);
            rivet(g, w - 12, h - 12);
        } finally {
            g.dispose();
        }
        return img;
    }

    private static void rivet(Graphics2D g, int x, int y) {
        g.setColor(DARK_GREEN);
        g.fillRect(x, y, 6, 6);
        g.setColor(GOLD);
        g.fillRect(x + 1, y + 1, 4, 4);
        g.setColor(SLIDER_SHINE);
        g.fillRect(x + 1, y + 1, 2, 2);
    }

    private void drawTitle(Graphics2D g, String text, int centerX, int baseline) {
        g.setFont(titleFont);
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(text);
        int x = centerX - w / 2;

        // Outline and a block of "depth" underneath.
        g.setColor(DARK_BROWN);
        for (int d = 1; d <= TITLE_EXTRUDE; d++) g.drawString(text, x, baseline + d);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) g.drawString(text, x + dx, baseline + dy);
        }

        // Gold face with a cream top half.
        g.setColor(GOLD);
        g.drawString(text, x, baseline);
        Shape old = g.getClip();
        g.clipRect(x - 2, baseline - fm.getAscent(), w + 4, fm.getAscent() / 2 + 2);
        g.setColor(TITLE_TEXT);
        g.drawString(text, x, baseline);
        g.setClip(old);
    }

    private void drawDivider(Graphics2D g, Rectangle box, int centerX) {
        int left = box.x + 24;
        int right = box.x + box.width - 24;
        int gap = 16;
        int y = box.y + 56;

        int leftW = centerX - gap - left;
        int rightW = right - centerX - gap;
        g.setColor(PANEL.shadow);
        g.fillRect(left, y, leftW, 2);
        g.fillRect(centerX + gap, y, rightW, 2);
        g.setColor(PANEL.light);
        g.fillRect(left, y + 2, leftW, 2);
        g.fillRect(centerX + gap, y + 2, rightW, 2);

        PixelIcons.draw(g, PixelIcons.DIAMOND, centerX - 5, y - 3, 2);
    }

    // ---- buttons -----------------------------------------------------------------------

    private void drawButton(Graphics2D g, MenuButton b, boolean hot, int bob) {
        Rectangle r = new Rectangle(b.bounds);
        if (hot) r.translate(0, -LIFT);

        g.setColor(BUTTON_DROP);
        g.fillRect(b.bounds.x + 2, b.bounds.y + 3, b.bounds.width - 4, b.bounds.height);

        (hot ? BUTTON_HOT : BUTTON).draw(g, r);

        int centerX = r.x + r.width / 2;
        boolean twoLines = !b.subtitle.isEmpty();

        g.setFont(buttonFont);
        int baseline = twoLines ? r.y + 23 : middleBaseline(g, r);
        drawCentered(g, b.label, centerX, baseline, BUTTON_TEXT, DARK_BROWN, 1);

        if (twoLines) {
            g.setFont(subtitleFont);
            drawCentered(g, b.subtitle, centerX, r.y + 41, BUTTON_SUB_TEXT, DARK_BROWN, 1);
        }

        if (!b.hint.isEmpty()) {
            drawBadge(g, b.hint, r.x + 10, r.y + (r.height - BADGE_H) / 2,
                    BADGE_FILL, BADGE_TEXT);
        }

        if (hot) {
            PixelIcons.apple(g, r.x + r.width - 10 - APPLE_W,
                    r.y + (r.height - APPLE_H) / 2 - bob, APPLE_SCALE);
        }
    }

    private void drawToggle(Graphics2D g, MenuButton b, boolean hot) {
        Rectangle r = b.bounds;
        (hot ? GREEN_HOT : GREEN).draw(g, r);

        g.setFont(toggleFont);
        drawShadowed(g, b.label, r.x + 14, middleBaseline(g, r),
                b.on ? TITLE_TEXT : TOGGLE_TEXT_OFF, DARK_GREEN, 1);

        int switchX = r.x + r.width - 12 - SWITCH_W;
        int switchY = r.y + (r.height - SWITCH_H) / 2;
        drawSwitch(g, switchX, switchY, b.on);

        if (!b.hint.isEmpty()) {
            int badgeW = badgeWidth(g, b.hint);
            drawBadge(g, b.hint, switchX - 10 - badgeW, r.y + (r.height - BADGE_H) / 2,
                    DARK_GREEN, TOGGLE_BADGE_TEXT);
        }
    }

    private void drawSwitch(Graphics2D g, int x, int y, boolean on) {
        g.setColor(DARK_GREEN);
        g.fillRect(x + 2, y, SWITCH_W - 4, SWITCH_H);
        g.fillRect(x, y + 2, SWITCH_W, SWITCH_H - 4);

        g.setColor(on ? SWITCH_ON : SWITCH_OFF);
        g.fillRect(x + 2, y + 2, SWITCH_W - 4, SWITCH_H - 4);
        if (on) {
            g.setColor(SWITCH_ON_LIGHT);
            g.fillRect(x + 2, y + 2, SWITCH_W - 4, 3);
        }

        int knobX = on ? x + SWITCH_W - 3 - SWITCH_KNOB : x + 3;
        int knobY = y + (SWITCH_H - SWITCH_KNOB) / 2;
        g.setColor(on ? TITLE_TEXT : KNOB_OFF);
        g.fillRect(knobX, knobY, SWITCH_KNOB, SWITCH_KNOB);
        g.setColor(on ? GOLD : KNOB_OFF_SHADOW);
        g.fillRect(knobX, knobY + SWITCH_KNOB - 2, SWITCH_KNOB, 2);
    }

    private void drawTab(Graphics2D g, MenuButton b, boolean hot) {
        Rectangle r = b.bounds;
        (b.on ? (hot ? BUTTON_HOT : BUTTON) : (hot ? GREEN_HOT : GREEN)).draw(g, r);

        g.setFont(toggleFont);
        drawCentered(g, b.label, r.x + r.width / 2, middleBaseline(g, r),
                b.on ? BUTTON_TEXT : TOGGLE_TEXT_OFF,
                b.on ? DARK_BROWN : DARK_GREEN, 1);

        if (b.on) {
            g.setColor(GOLD);
            g.fillRect(r.x + 10, r.y + r.height - 7, r.width - 20, 2);
        }
    }

    private void drawSlider(Graphics2D g, Slider s, boolean hot) {
        Rectangle r = s.bounds;
        (hot ? GREEN_HOT : GREEN).draw(g, r);

        g.setFont(toggleFont);
        int baseline = r.y + 24;
        drawShadowed(g, s.label, r.x + SLIDER_PAD, baseline, TITLE_TEXT, DARK_GREEN, 1);
        String value = s.valueText();
        int valueX = r.x + r.width - SLIDER_PAD - g.getFontMetrics().stringWidth(value);
        drawShadowed(g, value, valueX, baseline, GOLD, DARK_GREEN, 1);

        Rectangle t = s.track;
        g.setColor(DARK_GREEN);
        g.fillRect(t.x - 2, t.y - 2, t.width + 4, t.height + 4);
        g.setColor(SLIDER_TRACK);
        g.fillRect(t.x, t.y, t.width, t.height);

        int fill = Math.round(t.width * s.fraction());
        if (fill > 0) {
            g.setColor(GOLD);
            g.fillRect(t.x, t.y, fill, t.height);
            g.setColor(SLIDER_SHINE);
            g.fillRect(t.x, t.y, fill, 3);
        }

        // The knob is an apple.
        PixelIcons.apple(g, t.x + fill - APPLE_W / 2, t.y + t.height / 2 - APPLE_H / 2, APPLE_SCALE);
    }

    private void drawSectionHeader(Graphics2D g, Rectangle box, PopupLayout.Header header) {
        g.setFont(headerFont);
        FontMetrics fm = g.getFontMetrics();
        int centerX = box.x + box.width / 2;
        int half = fm.stringWidth(header.text) / 2;
        int baseline = header.y + (fm.getAscent() - fm.getDescent()) / 2;
        drawCentered(g, header.text, centerX, baseline, HEADER_TEXT, DARK_GREEN, 1);

        int left = box.x + 24;
        int right = box.x + box.width - 24;
        int leftEnd = centerX - half - 10;
        int rightStart = centerX + half + 10;
        g.setColor(PANEL.light);
        g.fillRect(left, header.y - 1, leftEnd - left, 2);
        g.fillRect(rightStart, header.y - 1, right - rightStart, 2);
    }

    // ---- helpers -----------------------------------------------------------------------

    /** Baseline that centers the current font vertically in r. */
    private static int middleBaseline(Graphics2D g, Rectangle r) {
        FontMetrics fm = g.getFontMetrics();
        return r.y + (r.height + fm.getAscent() - fm.getDescent()) / 2;
    }

    private int badgeWidth(Graphics2D g, String text) {
        return Math.max(BADGE_H, g.getFontMetrics(hintFont).stringWidth(text) + 12);
    }

    private void drawBadge(Graphics2D g, String text, int x, int y, Color fill, Color textColor) {
        int w = badgeWidth(g, text);
        g.setFont(hintFont);
        FontMetrics fm = g.getFontMetrics();

        g.setColor(fill);
        g.fillRect(x + 1, y, w - 2, BADGE_H);
        g.fillRect(x, y + 1, w, BADGE_H - 2);

        g.setColor(textColor);
        g.drawString(text, x + (w - fm.stringWidth(text)) / 2,
                y + (BADGE_H + fm.getAscent() - fm.getDescent()) / 2);
    }
}
