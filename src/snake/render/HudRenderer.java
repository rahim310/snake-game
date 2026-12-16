package snake.render;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import snake.core.Layout;
import snake.game.Game;
import snake.ui.PixelStyle;

/** Top bar, countdown and the "press a key" hint. */
final class HudRenderer {
    private static final int SIDE_PAD = 15;
    private static final int HINT_PAD = 16;
    private static final Color HINT_BG = new Color(14, 32, 17, 215);

    private final Font hudFont = new Font("SansSerif", Font.BOLD, 20);
    private final Font countdownFont = new Font("SansSerif", Font.BOLD, 110);
    private final Font hintFont = new Font("SansSerif", Font.BOLD, 16);

    void draw(Graphics2D g, Game game) {
        g.setColor(Color.WHITE);
        g.setFont(hudFont);
        FontMetrics fm = g.getFontMetrics();
        int baseline = (Layout.HUD_H + fm.getAscent() - fm.getDescent()) / 2;

        String left;
        String right;
        if (game.getMode().battle()) {
            left = "Alive: " + game.aliveSnakes() + "/" + game.totalSnakes();
            right = game.canShrink() ? "Shrink: " + game.getSecondsToShrink() + "s" : "Final arena";
        } else if (game.getMode().challenge()) {
            left = "Steps: " + game.getSteps();
            right = game.getChallengeDifficulty().label();
        } else {
            left = "Best: " + game.getScoreBoard().getBest();
            right = "Score: " + game.getScoreBoard().getScore();
        }

        String mode = game.getMode().name();
        g.drawString(left, SIDE_PAD, baseline);
        g.drawString(mode, (Layout.PANEL_W - fm.stringWidth(mode)) / 2, baseline);
        g.drawString(right, Layout.PANEL_W - SIDE_PAD - fm.stringWidth(right), baseline);
    }

    void drawCountdown(Graphics2D g, int seconds) {
        String text = String.valueOf(seconds);
        g.setFont(countdownFont);
        FontMetrics fm = g.getFontMetrics();
        int x = Layout.GRID_X + (Layout.GRID_W - fm.stringWidth(text)) / 2;
        int y = Layout.GRID_Y + Layout.GRID_H / 3 + fm.getAscent() / 2;   // upper third, snakes stay visible
        PixelStyle.drawShadowed(g, text, x, y, PixelStyle.TITLE_TEXT, PixelStyle.DARK_GREEN, 4);
    }

    /** Shown at the bottom of the board while a game waits for its first key. */
    void drawStartHint(Graphics2D g) {
        String text = "Press an arrow key or WASD to start";
        g.setFont(hintFont);
        FontMetrics fm = g.getFontMetrics();

        int w = fm.stringWidth(text) + 2 * HINT_PAD;
        int h = fm.getHeight() + 12;
        int x = Layout.GRID_X + (Layout.GRID_W - w) / 2;
        int y = Layout.GRID_Y + Layout.GRID_H - h - 12;

        g.setColor(HINT_BG);
        g.fillRect(x, y, w, h);
        int baseline = y + (h + fm.getAscent() - fm.getDescent()) / 2;
        PixelStyle.drawShadowed(g, text, x + HINT_PAD, baseline,
                PixelStyle.TITLE_TEXT, PixelStyle.DARK_GREEN, 1);
    }
}
