package snake;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Popup {

    private static final String[] NO_LINES = new String[0];

    private static final int WIDTH = 340;
    private static final int TITLE_H = 70;
    private static final int INFO_LINE_H = 28;
    private static final int INFO_GAP = 10;
    private static final int PAD_BOTTOM = 22;

    private static final int BUTTON_W = 280;
    private static final int BUTTON_H = 40;
    private static final int BUTTON_H_SUB = 52;    // a button with a description line
    private static final int BUTTON_GAP = 12;

    private static final int TAB_ROW_W = 280;
    private static final int TAB_H = 34;
    private static final int TAB_GAP = 6;          // between two tabs of a row
    private static final int TAB_BELOW_GAP = 16;   // between the tab row and what follows

    // Toggles are smaller than the normal buttons.
    private static final int TOGGLE_W = 240;
    private static final int TOGGLE_H = 32;
    private static final int TOGGLE_GAP = 8;
    private static final int CHECK = 16;           // checkbox size

    private static final int SECTION_H = 44;       // room for a section header above a button

    private static final int SLIDER_H = 60;
    private static final int SLIDER_PAD = 16;
    private static final int SLIDER_TRACK_Y = 36;
    private static final int TRACK_H = 10;
    private static final int KNOB_W = 10;
    private static final int KNOB_H = 22;

    private static final int BADGE_H = 20;         // key shortcut badge

    private static final Color DIM = new Color(8, 28, 12, 120);

    private static final Color PANEL_OUTLINE = new Color(14, 32, 17);
    private static final Color PANEL_FILL = new Color(36, 74, 40);
    private static final Color PANEL_LIGHT = new Color(72, 128, 66);
    private static final Color PANEL_SHADOW = new Color(24, 52, 28);

    private static final Color BUTTON_OUTLINE = new Color(38, 22, 10);
    private static final Color BUTTON_FILL = new Color(134, 92, 52);
    private static final Color BUTTON_LIGHT = new Color(184, 138, 86);
    private static final Color BUTTON_SHADOW = new Color(96, 62, 34);
    private static final Color BUTTON_HOVER_FILL = new Color(160, 114, 68);
    private static final Color BUTTON_HOVER_LIGHT = new Color(214, 170, 114);

    // Toggles, tabs and sliders are green like the panel (buttons are brown), so the two can never be mixed up.
    private static final Color TOGGLE_FILL = new Color(26, 54, 30);
    private static final Color TOGGLE_LIGHT = new Color(52, 98, 56);
    private static final Color TOGGLE_SHADOW = new Color(16, 36, 20);
    private static final Color TOGGLE_HOVER_FILL = new Color(40, 82, 46);
    private static final Color TOGGLE_HOVER_LIGHT = new Color(84, 140, 78);
    private static final Color CHECK_ON = new Color(240, 200, 70);
    private static final Color CHECK_OFF = new Color(14, 32, 17);

    private static final Color SLIDER_TRACK = new Color(10, 24, 13);
    private static final Color SLIDER_SHINE = new Color(255, 232, 140);

    private static final Color BADGE_FILL = new Color(60, 36, 16);
    private static final Color BADGE_TEXT = new Color(255, 224, 160);
    private static final Color TOGGLE_BADGE_FILL = new Color(14, 32, 17);
    private static final Color TOGGLE_BADGE_TEXT = new Color(200, 226, 180);

    private static final Color TITLE_TEXT = new Color(255, 238, 190);
    private static final Color INFO_TEXT = new Color(208, 228, 190);
    private static final Color HEADER_TEXT = new Color(150, 184, 140);
    private static final Color TOGGLE_TEXT_OFF = new Color(170, 196, 160);
    private static final Color BUTTON_TEXT = new Color(255, 246, 224);
    private static final Color BUTTON_SUB_TEXT = new Color(238, 212, 172);
    private static final Color PANEL_TEXT_SHADOW = new Color(14, 32, 17);
    private static final Color BUTTON_TEXT_SHADOW = new Color(38, 22, 10);

    private final Font titleFont = new Font("SansSerif", Font.BOLD, 32);
    private final Font textFont = new Font("SansSerif", Font.PLAIN, 18);
    private final Font buttonFont = new Font("SansSerif", Font.BOLD, 18);
    private final Font subtitleFont = new Font("SansSerif", Font.PLAIN, 12);
    private final Font toggleFont = new Font("SansSerif", Font.BOLD, 16);
    private final Font headerFont = new Font("SansSerif", Font.BOLD, 14);
    private final Font hintFont = new Font("SansSerif", Font.BOLD, 12);

    /** A section title ("OPTIONS", "AUDIO") with a line on each side. */
    private static final class Header {
        int y;   // vertical centre
        final String text;

        Header(int y, String text) {
            this.y = y;
            this.text = text;
        }
    }

    private boolean visible;
    private String title = "";
    private String[] info = NO_LINES;
    private final List<MenuButton> buttons = new ArrayList<>();
    private final List<Header> headers = new ArrayList<>();
    private final Rectangle box = new Rectangle();
    private MenuButton hovered;
    private MenuButton dragging;   // the slider the mouse is dragging, or null
    private MenuButton focused;    // the slider the keyboard controls, or null

    public void show(String title, String[] info, MenuButton... newButtons) {
        show(title, info, 0, newButtons);
    }

    /** @param minHeight the box is at least this tall (keeps it from jumping in size when the content changes) */
    public void show(String title, String[] info, int minHeight, MenuButton... newButtons) {
        this.title = title;
        this.info = info;
        buttons.clear();
        buttons.addAll(Arrays.asList(newButtons));
        hovered = null;
        dragging = null;
        focused = null;
        visible = true;
        layout(minHeight);
    }

    public void hide() {
        visible = false;
        buttons.clear();
        headers.clear();
        hovered = null;
        dragging = null;
        focused = null;
    }

    public boolean isHovering() { return hovered != null; }

    public MenuButton buttonAt(Point p) {
        for (MenuButton b : buttons) {
            if (b.bounds.contains(p)) return b;
        }
        return null;
    }

    public boolean setHovered(MenuButton b) {
        if (b == hovered) return false;
        hovered = b;
        return true;
    }

    /** The slider the keyboard controls, drawn highlighted. */
    public MenuButton getFocused() { return focused; }

    public void setFocused(MenuButton b) { focused = b; }

    // ---- slider dragging ----

    public void beginDrag(MenuButton slider, int x) {
        dragging = slider;
        focused = slider;
        slider.setValue(slider.valueAt(x));
    }

    public boolean isDragging() { return dragging != null; }

    public void dragTo(int x) {
        if (dragging != null) dragging.setValue(dragging.valueAt(x));
    }

    /** Stops the drag and returns the slider that was being dragged, or null if there was none. */
    public MenuButton endDrag() {
        MenuButton slider = dragging;
        dragging = null;
        return slider;
    }

    private static int widthOf(MenuButton b) {
        return b.kind == MenuButton.Kind.TOGGLE ? TOGGLE_W : BUTTON_W;
    }

    private static int heightOf(MenuButton b) {
        switch (b.kind) {
            case TOGGLE: return TOGGLE_H;
            case TAB:    return TAB_H;
            case SLIDER: return SLIDER_H;
            default:     return b.subtitle.isEmpty() ? BUTTON_H : BUTTON_H_SUB;
        }
    }

    /** Stacks the buttons from top to bottom. Consecutive tabs share one row. A button with a section gets a header above it. */
    private void layout(int minHeight) {
        int infoH = info.length == 0 ? 0 : info.length * INFO_LINE_H + INFO_GAP;

        // First pass: positions relative to the top of the button area.
        headers.clear();
        int offset = 0;
        MenuButton prev = null;
        int i = 0;
        while (i < buttons.size()) {
            MenuButton b = buttons.get(i);

            if (!b.section.isEmpty()) {
                headers.add(new Header(offset + SECTION_H / 2, b.section));
                offset += SECTION_H;
            } else if (prev != null) {
                if (prev.kind == MenuButton.Kind.TAB) {
                    offset += TAB_BELOW_GAP;
                } else {
                    offset += b.kind == MenuButton.Kind.TOGGLE ? TOGGLE_GAP : BUTTON_GAP;
                }
            }

            if (b.kind == MenuButton.Kind.TAB) {
                int j = i;
                while (j < buttons.size() && buttons.get(j).kind == MenuButton.Kind.TAB) j++;
                int n = j - i;
                int tabW = (TAB_ROW_W - (n - 1) * TAB_GAP) / n;
                int rowX = (Layout.PANEL_W - TAB_ROW_W) / 2;
                for (int k = 0; k < n; k++) {
                    buttons.get(i + k).bounds.setBounds(rowX + k * (tabW + TAB_GAP), offset, tabW, TAB_H);
                }
                offset += TAB_H;
                prev = buttons.get(j - 1);
                i = j;
                continue;
            }

            int w = widthOf(b);
            int bh = heightOf(b);
            b.bounds.setBounds((Layout.PANEL_W - w) / 2, offset, w, bh);
            offset += bh;
            prev = b;
            i++;
        }

        int h = Math.max(minHeight, TITLE_H + infoH + offset + PAD_BOTTOM);
        int x = (Layout.PANEL_W - WIDTH) / 2;
        int y = Layout.GRID_Y + (Layout.GRID_H - h) / 2;
        box.setBounds(x, y, WIDTH, h);

        // Second pass: move everything to its place inside the box.
        int top = y + TITLE_H + infoH;
        for (MenuButton b : buttons) {
            b.bounds.y += top;
            if (b.kind == MenuButton.Kind.SLIDER) {
                b.track.setBounds(b.bounds.x + SLIDER_PAD, b.bounds.y + SLIDER_TRACK_Y,
                        b.bounds.width - 2 * SLIDER_PAD, TRACK_H);
            }
        }
        for (Header header : headers) {
            header.y += top;
        }
    }

    public void draw(Graphics2D g) {
        if (!visible) return;

        g.setColor(DIM);
        g.fillRect(Layout.GRID_X, Layout.GRID_Y, Layout.GRID_W, Layout.GRID_H);

        drawPixelBox(g, box, PANEL_OUTLINE, PANEL_FILL, PANEL_LIGHT, PANEL_SHADOW);

        int centerX = box.x + box.width / 2;

        g.setFont(titleFont);
        drawCentered(g, title, centerX, box.y + 46, TITLE_TEXT, PANEL_TEXT_SHADOW, 2);

        // A groove under the title.
        g.setColor(PANEL_SHADOW);
        g.fillRect(box.x + 24, box.y + 56, box.width - 48, 2);
        g.setColor(PANEL_LIGHT);
        g.fillRect(box.x + 24, box.y + 58, box.width - 48, 2);

        g.setFont(textFont);
        for (int i = 0; i < info.length; i++) {
            drawCentered(g, info[i], centerX, box.y + TITLE_H + i * INFO_LINE_H + 20, INFO_TEXT, PANEL_TEXT_SHADOW, 1);
        }

        for (Header header : headers) {
            drawSectionHeader(g, header.text, centerX, header.y);
        }

        for (MenuButton b : buttons) {
            boolean hot = (b == hovered || b == dragging || b == focused);
            switch (b.kind) {
                case TOGGLE: drawToggle(g, b, hot); break;
                case TAB:    drawTab(g, b, hot); break;
                case SLIDER: drawSlider(g, b, hot); break;
                default:     drawButton(g, b, hot); break;
            }
        }
    }

    private void drawButton(Graphics2D g, MenuButton b, boolean hot) {
        Rectangle r = b.bounds;
        drawPixelBox(g, r, BUTTON_OUTLINE,
                hot ? BUTTON_HOVER_FILL : BUTTON_FILL,
                hot ? BUTTON_HOVER_LIGHT : BUTTON_LIGHT,
                BUTTON_SHADOW);

        int centerX = r.x + r.width / 2;
        boolean twoLines = !b.subtitle.isEmpty();

        g.setFont(buttonFont);
        FontMetrics fm = g.getFontMetrics();
        int baseline = twoLines ? r.y + 23 : r.y + (r.height + fm.getAscent() - fm.getDescent()) / 2;
        drawCentered(g, b.label, centerX, baseline, BUTTON_TEXT, BUTTON_TEXT_SHADOW, 1);

        if (twoLines) {
            g.setFont(subtitleFont);
            drawCentered(g, b.subtitle, centerX, r.y + 41, BUTTON_SUB_TEXT, BUTTON_TEXT_SHADOW, 1);
        }

        if (!b.hint.isEmpty()) {
            drawBadge(g, b.hint, r.x + 10, r.y + (r.height - BADGE_H) / 2, BADGE_FILL, BADGE_TEXT);
        }
    }

    /** A green checkbox row: the box is ticked and gold when the option is on. */
    private void drawToggle(Graphics2D g, MenuButton b, boolean hot) {
        Rectangle r = b.bounds;
        drawPixelBox(g, r, PANEL_OUTLINE,
                hot ? TOGGLE_HOVER_FILL : TOGGLE_FILL,
                hot ? TOGGLE_HOVER_LIGHT : TOGGLE_LIGHT,
                TOGGLE_SHADOW);

        int bx = r.x + 12;
        int by = r.y + (r.height - CHECK) / 2;
        g.setColor(PANEL_LIGHT);
        g.fillRect(bx, by, CHECK, CHECK);
        g.setColor(b.on ? CHECK_ON : CHECK_OFF);
        g.fillRect(bx + 2, by + 2, CHECK - 4, CHECK - 4);
        if (b.on) {
            Stroke old = g.getStroke();
            g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(BUTTON_OUTLINE);
            g.drawLine(bx + 4, by + 8, bx + 7, by + 11);
            g.drawLine(bx + 7, by + 11, bx + 12, by + 5);
            g.setStroke(old);
        }

        // The label sits between the checkbox and the key badge on the right.
        int regionLeft = bx + CHECK + 8;
        int regionRight = r.x + r.width - 10;
        if (!b.hint.isEmpty()) {
            int badgeW = badgeWidth(g, b.hint);
            drawBadge(g, b.hint, r.x + r.width - 8 - badgeW, r.y + (r.height - BADGE_H) / 2,
                    TOGGLE_BADGE_FILL, TOGGLE_BADGE_TEXT);
            regionRight = r.x + r.width - 8 - badgeW - 6;
        }

        g.setFont(toggleFont);
        FontMetrics fm = g.getFontMetrics();
        int textCenter = (regionLeft + regionRight) / 2;
        int baseline = r.y + (r.height + fm.getAscent() - fm.getDescent()) / 2;
        drawCentered(g, b.label, textCenter, baseline, b.on ? TITLE_TEXT : TOGGLE_TEXT_OFF, PANEL_TEXT_SHADOW, 1);
    }

    /** The selected tab is brown like a button, the others are green. */
    private void drawTab(Graphics2D g, MenuButton b, boolean hot) {
        Rectangle r = b.bounds;
        if (b.on) {
            drawPixelBox(g, r, BUTTON_OUTLINE, BUTTON_FILL, BUTTON_LIGHT, BUTTON_SHADOW);
        } else {
            drawPixelBox(g, r, PANEL_OUTLINE,
                    hot ? TOGGLE_HOVER_FILL : TOGGLE_FILL,
                    hot ? TOGGLE_HOVER_LIGHT : TOGGLE_LIGHT,
                    TOGGLE_SHADOW);
        }

        g.setFont(toggleFont);
        FontMetrics fm = g.getFontMetrics();
        int baseline = r.y + (r.height + fm.getAscent() - fm.getDescent()) / 2;
        drawCentered(g, b.label, r.x + r.width / 2, baseline,
                b.on ? BUTTON_TEXT : TOGGLE_TEXT_OFF,
                b.on ? BUTTON_TEXT_SHADOW : PANEL_TEXT_SHADOW, 1);
    }

    /** Label and value on top, the bar with a knob below. */
    private void drawSlider(Graphics2D g, MenuButton b, boolean hot) {
        Rectangle r = b.bounds;
        drawPixelBox(g, r, PANEL_OUTLINE,
                hot ? TOGGLE_HOVER_FILL : TOGGLE_FILL,
                hot ? TOGGLE_HOVER_LIGHT : TOGGLE_LIGHT,
                TOGGLE_SHADOW);

        g.setFont(toggleFont);
        FontMetrics fm = g.getFontMetrics();
        int baseline = r.y + 24;

        g.setColor(PANEL_TEXT_SHADOW);
        g.drawString(b.label, r.x + SLIDER_PAD + 1, baseline + 1);
        g.setColor(TITLE_TEXT);
        g.drawString(b.label, r.x + SLIDER_PAD, baseline);

        String value = b.valueText();
        int valueX = r.x + r.width - SLIDER_PAD - fm.stringWidth(value);
        g.setColor(PANEL_TEXT_SHADOW);
        g.drawString(value, valueX + 1, baseline + 1);
        g.setColor(CHECK_ON);
        g.drawString(value, valueX, baseline);

        Rectangle t = b.track;
        g.setColor(PANEL_OUTLINE);
        g.fillRect(t.x - 2, t.y - 2, t.width + 4, t.height + 4);
        g.setColor(SLIDER_TRACK);
        g.fillRect(t.x, t.y, t.width, t.height);

        int fill = Math.round(t.width * b.fraction());
        if (fill > 0) {
            g.setColor(CHECK_ON);
            g.fillRect(t.x, t.y, fill, t.height);
            g.setColor(SLIDER_SHINE);
            g.fillRect(t.x, t.y, fill, 3);
        }

        Rectangle knob = new Rectangle(t.x + fill - KNOB_W / 2, t.y + t.height / 2 - KNOB_H / 2, KNOB_W, KNOB_H);
        drawPixelBox(g, knob, BUTTON_OUTLINE,
                hot ? BUTTON_HOVER_FILL : BUTTON_FILL,
                hot ? BUTTON_HOVER_LIGHT : BUTTON_LIGHT,
                BUTTON_SHADOW);
    }

    /** Small centred title with a line on each side. */
    private void drawSectionHeader(Graphics2D g, String text, int centerX, int centerY) {
        g.setFont(headerFont);
        FontMetrics fm = g.getFontMetrics();
        int half = fm.stringWidth(text) / 2;
        int baseline = centerY + (fm.getAscent() - fm.getDescent()) / 2;
        drawCentered(g, text, centerX, baseline, HEADER_TEXT, PANEL_TEXT_SHADOW, 1);

        int left = box.x + 24;
        int right = box.x + box.width - 24;
        int leftEnd = centerX - half - 10;
        int rightStart = centerX + half + 10;
        g.setColor(PANEL_LIGHT);
        g.fillRect(left, centerY - 1, leftEnd - left, 2);
        g.fillRect(rightStart, centerY - 1, right - rightStart, 2);
    }

    private int badgeWidth(Graphics2D g, String text) {
        return Math.max(BADGE_H, g.getFontMetrics(hintFont).stringWidth(text) + 12);
    }

    /** A small rounded-corner tag with a key name in it. Returns its width. */
    private int drawBadge(Graphics2D g, String text, int x, int y, Color fill, Color textColor) {
        g.setFont(hintFont);
        FontMetrics fm = g.getFontMetrics();
        int w = Math.max(BADGE_H, fm.stringWidth(text) + 12);

        g.setColor(fill);
        g.fillRect(x + 1, y, w - 2, BADGE_H);
        g.fillRect(x, y + 1, w, BADGE_H - 2);

        g.setColor(textColor);
        g.drawString(text, x + (w - fm.stringWidth(text)) / 2,
                y + (BADGE_H + fm.getAscent() - fm.getDescent()) / 2);
        return w;
    }

    private void drawPixelBox(Graphics2D g, Rectangle r, Color outline, Color fill, Color light, Color shadow) {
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

    private void drawCentered(Graphics2D g, String text, int centerX, int baselineY,
                            Color color, Color shadow, int offset) {
        FontMetrics fm = g.getFontMetrics();
        int x = centerX - fm.stringWidth(text) / 2;
        g.setColor(shadow);
        g.drawString(text, x + offset, baselineY + offset);
        g.setColor(color);
        g.drawString(text, x, baselineY);
    }
}
