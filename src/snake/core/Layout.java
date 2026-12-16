package snake.core;

/** Grid and window geometry. */
public final class Layout {
    private Layout() {}

    public static final int COLS = 20;
    public static final int ROWS = 20;
    public static final int CELL = 32;
    public static final int GRID_W = COLS * CELL;
    public static final int GRID_H = ROWS * CELL;

    // Sprite sizes bigger than a cell: they overflow into the neighbours.
    public static final int OBSTACLE_SPRITE = 48;
    public static final int EXPLOSION_SPRITE = 64;

    public static final int HUD_H = 50;
    public static final int BORDER = 12;
    public static final int GRID_X = BORDER;
    public static final int GRID_Y = HUD_H;
    public static final int PANEL_W = GRID_W + 2 * BORDER;
    public static final int PANEL_H = HUD_H + GRID_H + BORDER;

    public static int cellX(int col) { return GRID_X + col * CELL; }

    public static int cellY(int row) { return GRID_Y + row * CELL; }
}
