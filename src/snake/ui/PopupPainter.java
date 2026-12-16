package snake.ui;

import static snake.ui.PixelStyle.*;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.util.List;
import java.util.function.Predicate;
import snake.core.Layout;

final class PopupPainter {

    private static final int CHECK = 16;
    private static final int BADGE_H = 20;
    private static final int SLIDER_PAD = 16;
    private static final int KNOB_W = 10;
    private static final int KNOB_H = 22;

    private final Font titleFont = new Font("SansSerif", Font.BOLD, 32);
    private final Font textFont = new Font("SansSerif", Font.PLAIN, 18);
    private final Font buttonFont = new Font("SansSerif", Font.BOLD, 18);
    private final Font subtitleFont = new Font("SansSerif", Font.PLAIN, 12);
    private final Font toggleFont = new Font("SansSerif", Font.BOLD, 16);
    private final Font headerFont = new Font("SansSerif", Font.BOLD, 14);
    private final Font hintFont = new Font("SansSerif", Font.BOLD, 12);

    void paint(Graphics2D g, Rectangle box, String title, String[] info, List<PopupLayout.Header> headers,
               List<MenuButton> buttons, Predicate<MenuButton> isHot) {
        g.setColor(DIM);
        g.fillRect(Layout.GRID_X, Layout.GRID_Y, Layout.GRID_W, Layout.GRID_H);
        PANEL.draw(g, box);

        int centerX = box.x + box.width / 2;

        g.setFont(titleFont);
        drawCentered(g, title, centerX, box.y + 46, TITLE_TEXT, DARK_GREEN, 2);

        // Groove under the title.
        g.setColor(PANEL.shadow);
        g.fillRect(box.x + 24, box.y + 56, box.width - 48, 2);
        g.setColor(PANEL.light);
        g.fillRect(box.x + 24, box.y + 58, box.width - 48, 2);

        g.setFont(textFont);
        for (int i = 0; i < info.length; i++) {
            int y = box.y + PopupLayout.TITLE_H + i * PopupLayout.INFO_LINE_H + 20;
            drawCentered(g, info[i], centerX, y, INFO_TEXT, DARK_GREEN, 1);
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
                default:     drawButton(g, b, hot); break;
            }
        }
    }

    private void drawButton(Graphics2D g, MenuButton b, boolean hot) {
        Rectangle r = b.bounds;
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
            drawBadge(g, b.hint, r.x + 10, r.y + (r.height - BADGE_H) / 2, BADGE_FILL, BADGE_TEXT);
        }
    }

    private void drawToggle(Graphics2D g, MenuButton b, boolean hot) {
        Rectangle r = b.bounds;
        (hot ? GREEN_HOT : GREEN).draw(g, r);

        int bx = r.x + 12;
        int by = r.y + (r.height - CHECK) / 2;
        drawCheckbox(g, bx, by, b.on);

        int regionLeft = bx + CHECK + 8;
        int regionRight = r.x + r.width - 10;
        if (!b.hint.isEmpty()) {
            int badgeW = badgeWidth(g, b.hint);
            drawBadge(g, b.hint, r.x + r.width - 8 - badgeW, r.y + (r.height - BADGE_H) / 2,
                    DARK_GREEN, TOGGLE_BADGE_TEXT);
            regionRight = r.x + r.width - 8 - badgeW - 6;
        }

        g.setFont(toggleFont);
        drawCentered(g, b.label, (regionLeft + regionRight) / 2, middleBaseline(g, r),
                b.on ? TITLE_TEXT : TOGGLE_TEXT_OFF, DARK_GREEN, 1);
    }

    private void drawCheckbox(Graphics2D g, int x, int y, boolean on) {
        g.setColor(PANEL.light);
        g.fillRect(x, y, CHECK, CHECK);
        g.setColor(on ? GOLD : DARK_GREEN);
        g.fillRect(x + 2, y + 2, CHECK - 4, CHECK - 4);
        if (!on) return;

        Stroke old = g.getStroke();
        g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(DARK_BROWN);
        g.drawLine(x + 4, y + 8, x + 7, y + 11);
        g.drawLine(x + 7, y + 11, x + 12, y + 5);
        g.setStroke(old);
    }

    private void drawTab(Graphics2D g, MenuButton b, boolean hot) {
        Rectangle r = b.bounds;
        (b.on ? BUTTON : hot ? GREEN_HOT : GREEN).draw(g, r);

        g.setFont(toggleFont);
        drawCentered(g, b.label, r.x + r.width / 2, middleBaseline(g, r),
                b.on ? BUTTON_TEXT : TOGGLE_TEXT_OFF,
                b.on ? DARK_BROWN : DARK_GREEN, 1);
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

        Rectangle knob = new Rectangle(t.x + fill - KNOB_W / 2, t.y + t.height / 2 - KNOB_H / 2, KNOB_W, KNOB_H);
        (hot ? BUTTON_HOT : BUTTON).draw(g, knob);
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
