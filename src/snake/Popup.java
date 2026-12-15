package snake;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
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

    private static final Color TITLE_TEXT = new Color(255, 238, 190);
    private static final Color INFO_TEXT = new Color(208, 228, 190);
    private static final Color BUTTON_TEXT = new Color(255, 246, 224);
    private static final Color PANEL_TEXT_SHADOW = new Color(14, 32, 17);
    private static final Color BUTTON_TEXT_SHADOW = new Color(38, 22, 10);

    private final Font titleFont = new Font("SansSerif", Font.BOLD, 32);
    private final Font textFont = new Font("SansSerif", Font.PLAIN, 18);
    private final Font buttonFont = new Font("SansSerif", Font.BOLD, 18);

    private boolean visible;
    private String title = "";
    private String[] info = new String[0];
    private final List<MenuButton> buttons = new ArrayList<>();
    private final Rectangle box = new Rectangle();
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

    private void layout() {
        int infoH = info.length == 0 ? 0 : info.length * INFO_LINE_H + INFO_GAP;
        int n = buttons.size();
        int buttonsH = n == 0 ? 0 : n * BUTTON_H + (n - 1) * BUTTON_GAP;

        int h = TITLE_H + infoH + buttonsH + PAD_BOTTOM;
        int x = (Layout.PANEL_W - WIDTH) / 2;
        int y = Layout.GRID_Y + (Layout.GRID_H - h) / 2;
        box.setBounds(x, y, WIDTH, h);

        int by = y + TITLE_H + infoH;
        for (MenuButton b : buttons) {
            b.bounds.setBounds((Layout.PANEL_W - BUTTON_W) / 2, by, BUTTON_W, BUTTON_H);
            by += BUTTON_H + BUTTON_GAP;
        }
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

        g.setFont(buttonFont);
        FontMetrics fm = g.getFontMetrics();
        for (MenuButton b : buttons) {
            boolean hot = (b == hovered);
            drawPixelBox(g, b.bounds, BUTTON_OUTLINE,
                    hot ? BUTTON_HOVER_FILL : BUTTON_FILL,
                    hot ? BUTTON_HOVER_LIGHT : BUTTON_LIGHT,
                    BUTTON_SHADOW);

            int baseline = b.bounds.y + (b.bounds.height + fm.getAscent() - fm.getDescent()) / 2;
            drawCentered(g, b.label, b.bounds.x + b.bounds.width / 2, baseline, BUTTON_TEXT, BUTTON_TEXT_SHADOW, 1);
        }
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
