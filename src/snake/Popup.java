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

    private static final int WIDTH = 300;
    private static final int TITLE_H = 70;
    private static final int INFO_LINE_H = 28;
    private static final int INFO_GAP = 10;
    private static final int PAD_BOTTOM = 24;
    private static final int BUTTON_W = 230;
    private static final int BUTTON_H = 40;
    private static final int BUTTON_GAP = 12;

    // Toggles are smaller than the normal buttons, and sit under their own header.
    private static final int TOGGLE_W = 190;
    private static final int TOGGLE_H = 32;
    private static final int TOGGLE_GAP = 8;
    private static final int SECTION_H = 44;       // room for the header between the last button and the first toggle
    private static final int CHECK = 16;           // checkbox size
    private static final String TOGGLE_HEADER = "OPTIONS";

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

    // Toggles are green like the panel (buttons are brown), so the two can never be mixed up.
    private static final Color TOGGLE_FILL = new Color(26, 54, 30);
    private static final Color TOGGLE_LIGHT = new Color(52, 98, 56);
    private static final Color TOGGLE_SHADOW = new Color(16, 36, 20);
    private static final Color TOGGLE_HOVER_FILL = new Color(40, 82, 46);
    private static final Color TOGGLE_HOVER_LIGHT = new Color(84, 140, 78);
    private static final Color CHECK_ON = new Color(240, 200, 70);
    private static final Color CHECK_OFF = new Color(14, 32, 17);

    private static final Color TITLE_TEXT = new Color(255, 238, 190);
    private static final Color INFO_TEXT = new Color(208, 228, 190);
    private static final Color HEADER_TEXT = new Color(150, 184, 140);
    private static final Color TOGGLE_TEXT_OFF = new Color(170, 196, 160);
    private static final Color BUTTON_TEXT = new Color(255, 246, 224);
    private static final Color PANEL_TEXT_SHADOW = new Color(14, 32, 17);
    private static final Color BUTTON_TEXT_SHADOW = new Color(38, 22, 10);

    private final Font titleFont = new Font("SansSerif", Font.BOLD, 32);
    private final Font textFont = new Font("SansSerif", Font.PLAIN, 18);
    private final Font buttonFont = new Font("SansSerif", Font.BOLD, 18);
    private final Font toggleFont = new Font("SansSerif", Font.BOLD, 16);
    private final Font headerFont = new Font("SansSerif", Font.BOLD, 14);

    private boolean visible;
    private String title = "";
    private String[] info = new String[0];
    private final List<MenuButton> buttons = new ArrayList<>();
    private final Rectangle box = new Rectangle();
    private int headerY = -1;   // vertical centre of the OPTIONS header, -1 if the popup has no toggles
    private MenuButton hovered;

    public void show(String title, String[] info, MenuButton... newButtons) {
        this.title = title;
        this.info = info;
        buttons.clear();
        buttons.addAll(Arrays.asList(newButtons));
        hovered = null;
        visible = true;
        layout();
    }

    public void hide() {
        visible = false;
        buttons.clear();
        hovered = null;
        headerY = -1;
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

    /** Normal buttons first, then (if there are any) a header and the toggles. Toggles must come last in the list. */
    private void layout() {
        int infoH = info.length == 0 ? 0 : info.length * INFO_LINE_H + INFO_GAP;

        // First pass: stack the buttons from 0 down and remember where the header goes.
        int offset = 0;
        int headerOffset = -1;
        MenuButton prev = null;
        for (MenuButton b : buttons) {
            if (prev != null) {
                if (b.isToggle && !prev.isToggle) {
                    headerOffset = offset + SECTION_H / 2;
                    offset += SECTION_H;
                } else {
                    offset += b.isToggle ? TOGGLE_GAP : BUTTON_GAP;
                }
            }
            int w = b.isToggle ? TOGGLE_W : BUTTON_W;
            int bh = b.isToggle ? TOGGLE_H : BUTTON_H;
            b.bounds.setBounds((Layout.PANEL_W - w) / 2, offset, w, bh);
            offset += bh;
            prev = b;
        }

        int h = TITLE_H + infoH + offset + PAD_BOTTOM;
        int x = (Layout.PANEL_W - WIDTH) / 2;
        int y = Layout.GRID_Y + (Layout.GRID_H - h) / 2;
        box.setBounds(x, y, WIDTH, h);

        // Second pass: move everything to its place inside the box.
        int top = y + TITLE_H + infoH;
        for (MenuButton b : buttons) {
            b.bounds.y += top;
        }
        headerY = headerOffset < 0 ? -1 : top + headerOffset;
    }

    public void draw(Graphics2D g) {
        if (!visible) return;

        g.setColor(DIM);
        g.fillRect(Layout.GRID_X, Layout.GRID_Y, Layout.GRID_W, Layout.GRID_H);

        drawPixelBox(g, box, PANEL_OUTLINE, PANEL_FILL, PANEL_LIGHT, PANEL_SHADOW);

        int centerX = box.x + box.width / 2;

        g.setFont(titleFont);
        drawCentered(g, title, centerX, box.y + 48, TITLE_TEXT, PANEL_TEXT_SHADOW, 2);

        g.setFont(textFont);
        for (int i = 0; i < info.length; i++) {
            drawCentered(g, info[i], centerX, box.y + TITLE_H + i * INFO_LINE_H + 20, INFO_TEXT, PANEL_TEXT_SHADOW, 1);
        }

        if (headerY >= 0) drawSectionHeader(g, TOGGLE_HEADER, centerX, headerY);

        for (MenuButton b : buttons) {
            boolean hot = (b == hovered);
            if (b.isToggle) drawToggle(g, b, hot);
            else drawButton(g, b, hot);
        }
    }

    private void drawButton(Graphics2D g, MenuButton b, boolean hot) {
        drawPixelBox(g, b.bounds, BUTTON_OUTLINE,
                hot ? BUTTON_HOVER_FILL : BUTTON_FILL,
                hot ? BUTTON_HOVER_LIGHT : BUTTON_LIGHT,
                BUTTON_SHADOW);

        g.setFont(buttonFont);
        FontMetrics fm = g.getFontMetrics();
        int baseline = b.bounds.y + (b.bounds.height + fm.getAscent() - fm.getDescent()) / 2;
        drawCentered(g, b.label, b.bounds.x + b.bounds.width / 2, baseline, BUTTON_TEXT, BUTTON_TEXT_SHADOW, 1);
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

        g.setFont(toggleFont);
        FontMetrics fm = g.getFontMetrics();
        int textCenter = (bx + CHECK + r.x + r.width) / 2;
        int baseline = r.y + (r.height + fm.getAscent() - fm.getDescent()) / 2;
        drawCentered(g, b.label, textCenter, baseline, b.on ? TITLE_TEXT : TOGGLE_TEXT_OFF, PANEL_TEXT_SHADOW, 1);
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
