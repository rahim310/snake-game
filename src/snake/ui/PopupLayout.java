package snake.ui;

import java.awt.Rectangle;
import java.util.List;
import snake.core.Layout;

/** Stacks the buttons top to bottom. Consecutive tabs share a row. */
final class PopupLayout {
    private PopupLayout() {}

    static final int TITLE_H = 70;
    static final int INFO_LINE_H = 28;

    private static final int WIDTH = 340;
    private static final int INFO_GAP = 10;
    private static final int PAD_BOTTOM = 22;
    private static final int BUTTON_W = 280;
    private static final int BUTTON_H = 40;
    private static final int BUTTON_H_SUB = 52;
    private static final int BUTTON_GAP = 12;
    private static final int TAB_ROW_W = 280;
    private static final int TAB_H = 34;
    private static final int TAB_GAP = 6;
    private static final int TAB_BELOW_GAP = 16;
    private static final int TOGGLE_W = 240;
    private static final int TOGGLE_H = 32;
    private static final int TOGGLE_GAP = 8;
    private static final int SECTION_H = 44;
    private static final int SLIDER_H = 60;
    private static final int SLIDER_PAD = 16;
    private static final int SLIDER_TRACK_Y = 36;
    private static final int TRACK_H = 10;

    static final class Header {
        int y;   // vertical center
        final String text;

        Header(int y, String text) {
            this.y = y;
            this.text = text;
        }
    }

    static void arrange(List<MenuButton> buttons, int infoLines, int minHeight,
                        Rectangle box, List<Header> headers) {
        int infoH = infoLines == 0 ? 0 : infoLines * INFO_LINE_H + INFO_GAP;

        // Positions relative to the top of the button area.
        int offset = 0;
        MenuButton prev = null;
        int i = 0;
        while (i < buttons.size()) {
            MenuButton b = buttons.get(i);

            if (!b.section.isEmpty()) {
                headers.add(new Header(offset + SECTION_H / 2, b.section));
                offset += SECTION_H;
            } else if (prev != null) {
                offset += gapBetween(prev, b);
            }

            if (b.kind == MenuButton.Kind.TAB) {
                int end = i;
                while (end < buttons.size() && buttons.get(end).kind == MenuButton.Kind.TAB) end++;
                arrangeTabs(buttons.subList(i, end), offset);
                offset += TAB_H;
                prev = buttons.get(end - 1);
                i = end;
                continue;
            }

            int w = widthOf(b);
            int h = heightOf(b);
            b.bounds.setBounds((Layout.PANEL_W - w) / 2, offset, w, h);
            offset += h;
            prev = b;
            i++;
        }

        int height = Math.max(minHeight, TITLE_H + infoH + offset + PAD_BOTTOM);
        box.setBounds((Layout.PANEL_W - WIDTH) / 2, Layout.GRID_Y + (Layout.GRID_H - height) / 2, WIDTH, height);
        moveInto(buttons, headers, box.y + TITLE_H + infoH);
    }

    private static void arrangeTabs(List<MenuButton> tabs, int y) {
        int n = tabs.size();
        int w = (TAB_ROW_W - (n - 1) * TAB_GAP) / n;
        int x = (Layout.PANEL_W - TAB_ROW_W) / 2;
        for (int k = 0; k < n; k++) {
            tabs.get(k).bounds.setBounds(x + k * (w + TAB_GAP), y, w, TAB_H);
        }
    }

    private static void moveInto(List<MenuButton> buttons, List<Header> headers, int top) {
        for (MenuButton b : buttons) {
            b.bounds.y += top;
            if (b instanceof Slider) {
                ((Slider) b).track.setBounds(b.bounds.x + SLIDER_PAD, b.bounds.y + SLIDER_TRACK_Y,
                        b.bounds.width - 2 * SLIDER_PAD, TRACK_H);
            }
        }
        for (Header header : headers) {
            header.y += top;
        }
    }

    private static int gapBetween(MenuButton prev, MenuButton next) {
        if (prev.kind == MenuButton.Kind.TAB) return TAB_BELOW_GAP;
        return next.kind == MenuButton.Kind.TOGGLE ? TOGGLE_GAP : BUTTON_GAP;
    }

    private static int widthOf(MenuButton b) {
        return b.kind == MenuButton.Kind.TOGGLE ? TOGGLE_W : BUTTON_W;
    }

    private static int heightOf(MenuButton b) {
        switch (b.kind) {
            case TOGGLE: return TOGGLE_H;
            case SLIDER: return SLIDER_H;
            default:     return b.subtitle.isEmpty() ? BUTTON_H : BUTTON_H_SUB;
        }
    }
}
