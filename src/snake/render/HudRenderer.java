package snake.render;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import snake.core.Layout;
import snake.game.Game;
import snake.ui.PixelStyle;

/** Top bar and countdown. */
final class HudRenderer {
    private static final int SIDE_PAD = 15;

    private final Font hudFont = new Font("SansSerif", Font.BOLD, 20);
    private final Font countdownFont = new Font("SansSerif", Font.BOLD, 110);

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
}
