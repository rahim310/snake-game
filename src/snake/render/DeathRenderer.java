package snake.render;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import snake.core.Layout;
import snake.game.DyingSnake;
import snake.resources.Assets;
import snake.resources.Skin;

/** Shaking, fading bodies and their explosions. */
final class DeathRenderer {
    private static final Color FALLBACK_EXPLOSION = new Color(255, 140, 30);
    private static final double SHAKE_PX = 4.5;
    private static final float POP_MS = 120f;
    private static final float MIN_SCALE = 0.4f;
    private static final float MAX_SCALE = 1.15f;

    private final Assets assets;

    DeathRenderer(Assets assets) {
        this.assets = assets;
    }

    void drawBody(Graphics2D g, DyingSnake dying, Skin skin, Color fallback, SnakeShape shape) {
        float alpha = dying.alpha();
        if (alpha <= 0f) return;

        Graphics2D sg = (Graphics2D) g.create();
        try {
            sg.clipRect(Layout.GRID_X, Layout.GRID_Y, Layout.GRID_W, Layout.GRID_H);
            float elapsed = dying.elapsedMs();
            if (elapsed < DyingSnake.SHAKE_MS) {
                sg.translate(Math.sin(elapsed * 0.09) * SHAKE_PX,
                        Math.cos(elapsed * 0.13) * (SHAKE_PX * 0.6));
            }
            fade(sg, alpha);
            SnakeRenderer.drawStill(sg, dying.snake, skin, fallback, shape);
        } finally {
            sg.dispose();
        }
    }

    void drawExplosion(Graphics2D g, DyingSnake dying) {
        float alpha = dying.alpha();
        if (alpha <= 0f) return;

        Point head = dying.snake.getHead();
        int size = Math.max(1, Math.round(Layout.EXPLOSION_SPRITE * scale(dying.elapsedMs())));
        int offsetX = dying.hitDirection != null ? dying.hitDirection.dx * (Layout.CELL / 2) : 0;
        int offsetY = dying.hitDirection != null ? dying.hitDirection.dy * (Layout.CELL / 2) : 0;
        int x = Layout.cellX(head.x) + (Layout.CELL - size) / 2 + offsetX;
        int y = Layout.cellY(head.y) + (Layout.CELL - size) / 2 + offsetY;

        Graphics2D eg = (Graphics2D) g.create();
        try {
            eg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            fade(eg, alpha);
            if (assets.explosion != null) {
                eg.drawImage(assets.explosion, x, y, size, size, null);
            } else {
                eg.setColor(FALLBACK_EXPLOSION);
                eg.fillOval(x, y, size, size);
            }
        } finally {
            eg.dispose();
        }
    }

    /** Pops in with an ease-out, then keeps growing slowly. */
    private static float scale(float elapsed) {
        if (elapsed < POP_MS) {
            float t = elapsed / POP_MS;
            return MIN_SCALE + (1f - MIN_SCALE) * (1f - (1f - t) * (1f - t));
        }
        float t = Math.min(1f, (elapsed - POP_MS) / (DyingSnake.DURATION_MS - POP_MS));
        return 1f + (MAX_SCALE - 1f) * t;
    }

    private static void fade(Graphics2D g, float alpha) {
        if (alpha < 1f) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
    }
}
