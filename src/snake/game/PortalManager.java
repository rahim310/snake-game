package snake.game;

import java.awt.Point;
import java.util.Random;
import snake.core.Direction;
import snake.core.Grid;
import snake.core.Layout;
import snake.core.Snake;

final class PortalManager {
    private static final int START_PAIRS = 1;
    private static final int MAX_PAIRS = 5;   // ItemRenderer needs this many portal colors
    private static final int EDGE_MARGIN = 1;
    private static final int MIN_SEPARATION = 8;
    private static final int SAFE_RADIUS = 3;
    private static final int MOVE_EVERY_FOODS = 5;
    private static final int ATTEMPTS = 200;

    private final Board board;
    private final Random random;
    private int pairs;   // 0 = portals are off
    private int foodsSinceMove;
    private boolean moveDue;

    PortalManager(Board board, Random random) {
        this.board = board;
        this.random = random;
    }

    void reset(boolean enabled) {
        pairs = enabled ? START_PAIRS : 0;
        foodsSinceMove = 0;
        moveDue = false;
    }

    void onFoodEaten() {
        if (pairs > 0 && ++foodsSinceMove >= MOVE_EVERY_FOODS) {
            foodsSinceMove = 0;
            moveDue = true;
        }
    }

    /** Waits until every body is out of the portals: drawing them needs the old positions. */
    void moveIfDue() {
        if (!moveDue || anyBodyCrossesPortal()) return;

        moveDue = false;
        pairs = Math.min(MAX_PAIRS, pairs + 1);
        board.portals.clear();
        place();
    }

    void place() {
        for (int i = 0; i < pairs; i++) {
            Point a = randomCell(null);
            Point b = a == null ? null : randomCell(a);
            if (b != null) board.portals.add(new Point[] { a, b });
        }
    }

    private Point randomCell(Point partner) {
        Point head = board.player.getHead();
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            int c = EDGE_MARGIN + random.nextInt(Layout.COLS - 2 * EDGE_MARGIN);
            int r = EDGE_MARGIN + random.nextInt(Layout.ROWS - 2 * EDGE_MARGIN);
            Point p = new Point(c, r);

            if (!board.isFree(p) || !hasOpenSurroundings(p)) continue;
            if (Grid.chebyshev(p, head, board.wrap) <= SAFE_RADIUS) continue;
            if (partner != null && Grid.manhattan(p, partner, board.wrap) < MIN_SEPARATION) continue;
            return p;
        }
        return null;
    }

    /** Keeps the cell in front of an exit safe, whichever way the player comes out. */
    private boolean hasOpenSurroundings(Point p) {
        for (Direction d : Direction.values()) {
            Point n = Grid.step(p, d, board.wrap);
            if (!board.arena.contains(n) || board.obstacles.contains(n) || board.portalExit(n) != null) return false;
        }
        return true;
    }

    private boolean anyBodyCrossesPortal() {
        if (crossesPortal(board.player)) return true;
        for (Snake rival : board.rivals) {
            if (rival != null && crossesPortal(rival)) return true;
        }
        return false;
    }

    private boolean crossesPortal(Snake snake) {
        Point previous = null;
        for (Point p : snake.getBody()) {
            if (previous != null && Grid.manhattan(previous, p, board.wrap) != 1) return true;
            previous = p;
        }
        // The tail is still drawn gliding out of the portal, bent by the cells it left before.
        for (Point left : new Point[] { snake.getTailCameFrom(), snake.getOlderTail() }) {
            if (left == null) break;
            if (Grid.manhattan(previous, left, board.wrap) > 1) return true;
            previous = left;
        }
        return false;
    }
}
