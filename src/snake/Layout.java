package snake;

/** Grid and window geometry shared by every class that draws or positions things. */
public final class Layout {
    private Layout() {}

    public static final int COLS = 20;
    public static final int ROWS = 20;
    public static final int CELL = 32;
    public static final int GRID_W = COLS * CELL;
    public static final int GRID_H = ROWS * CELL;

    /** Size in pixels the obstacle sprite is drawn at. Bigger than CELL: it overflows into neighbouring cells. */
    public static final int OBSTACLE_SPRITE = 48;

    public static final int HUD_H = 50;
    public static final int BORDER = 12;
    public static final int GRID_X = BORDER;
    public static final int GRID_Y = HUD_H;
    public static final int PANEL_W = GRID_W + 2 * BORDER;
    public static final int PANEL_H = HUD_H + GRID_H + BORDER;
}
