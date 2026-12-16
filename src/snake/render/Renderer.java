package snake.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import snake.control.MenuSnake;
import snake.core.Snake;
import snake.game.DyingSnake;
import snake.game.Game;
import snake.resources.Assets;
import snake.resources.Skin;
import snake.ui.Popup;

/** Decides what is drawn, in which order. */
public class Renderer {
    private static final int PLAYER_SLOT = -1;
    private static final Color PLAYER_COLOR = new Color(34, 74, 255);
    private static final Color[] RIVAL_COLORS = {   // the sprite blue, tinted like the rival skins
            new Color(255, 12, 12), new Color(255, 202, 12), new Color(177, 12, 255)
    };

    private final Assets assets;
    private final ItemRenderer items;
    private final BoardRenderer board;
    private final DeathRenderer deaths;
    private final HudRenderer hud = new HudRenderer();
    private final FogRenderer fog = new FogRenderer();

    public Renderer(Assets assets) {
        this.assets = assets;
        items = new ItemRenderer(assets);
        board = new BoardRenderer(assets, items);
        deaths = new DeathRenderer(assets);
    }

    /** menuSnake may be null. */
    public void render(Graphics2D g, Game game, Popup popup, boolean inGame, int countdown,
                       boolean awaitingInput, Snake menuSnake) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        SnakeShape shape = new SnakeShape(game.getPortals(), game.isWrap() || menuSnake != null);
        int stepMs = game.getMode().tickDelay(game.getScoreBoard().getScore());

        board.draw(g, game);
        if (inGame) hud.draw(g, game);

        items.drawPortals(g, game.getPortals());
        items.drawObstacles(g, game.getObstacles());   // first: the big sprite must not cover food or snakes
        items.drawFoods(g, game.getFoods(), game.getGoldenFoods());
        items.drawBadFoods(g, game.getBadFoods());
        items.drawFlag(g, game.getFlag());

        List<DyingSnake> dying = game.getDyingSnakes();
        for (DyingSnake d : dying) {
            deaths.drawBody(g, d, skinFor(d.rivalSlot), colorFor(d.rivalSlot), shape);
        }
        for (int i = 0; i < game.getRivalSlots(); i++) {
            Snake rival = game.getRival(i);
            if (rival != null) SnakeRenderer.draw(g, rival, skinFor(i), colorFor(i), shape, stepMs);
        }
        if (game.isPlayerAlive()) {
            SnakeRenderer.draw(g, game.getSnake(), skinFor(PLAYER_SLOT), PLAYER_COLOR, shape, stepMs);
        }
        if (menuSnake != null) {
            SnakeRenderer.draw(g, menuSnake, skinFor(0), colorFor(0), shape, MenuSnake.STEP_MS);
        }
        for (DyingSnake d : dying) {
            deaths.drawExplosion(g, d);
        }

        if (inGame && game.getFogRadius() > 0) fog.draw(g, game, shape, stepMs);
        if (countdown > 0) hud.drawCountdown(g, countdown);
        if (awaitingInput) hud.drawStartHint(g);
        popup.draw(g);
    }

    private Skin skinFor(int slot) {
        return slot < 0 ? assets.player : assets.rivals[slot % assets.rivals.length];
    }

    private static Color colorFor(int slot) {
        return slot < 0 ? PLAYER_COLOR : RIVAL_COLORS[slot % RIVAL_COLORS.length];
    }
}
