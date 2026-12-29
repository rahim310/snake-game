package snake.game;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import snake.core.Direction;
import snake.core.Grid;
import snake.core.Layout;
import snake.core.Snake;

final class ObstacleManager {
    private static final int EARLY_OBSTACLES = 10;        // one per food for the first 10 foods
    private static final int FOODS_PER_LATE_OBSTACLE = 2;
    private static final int MAX_OBSTACLES = 30;
    private static final int SAFE_RADIUS = 3;
    private static final int EDGE_MARGIN = 1;
    private static final int CENTER_SAFE_SIZE = 4;

    private final Board board;
    private final Random random;

    ObstacleManager(Board board, Random random) {
        this.board = board;
        this.random = random;
    }

    /** Adds obstacles until there are as many as earned, or the mode's minimum. */
    void refill(int foodsEaten, int minimum, boolean protectCenter) {
        int earned = foodsEaten <= EARLY_OBSTACLES
                ? foodsEaten
                : EARLY_OBSTACLES + (foodsEaten - EARLY_OBSTACLES) / FOODS_PER_LATE_OBSTACLE;
        int count = Math.max(minimum, Math.min(MAX_OBSTACLES, earned));
        while (board.obstacles.size() < count) {
            if (!spawn(protectCenter)) break;
        }
    }

    /** A rock never cuts any cell off from the player. */
    private boolean spawn(boolean protectCenter) {
        Point head = board.player.getHead();
        List<Point> candidates = new ArrayList<>();
        for (Point p : board.freeCells()) {
            if (isOnEdge(p) || nextToPortal(p)) continue;   // next to a portal it could box the exit in
            if (protectCenter && isInCenter(p)) continue;
            if (!nearAnyHead(p)) candidates.add(p);
        }
        Collections.shuffle(candidates, random);

        int reachableNow = Board.count(board.reachable(head, null));
        for (Point p : candidates) {
            // The rock takes its own cell, but no other cell may get cut off.
            if (Board.count(board.reachable(head, p)) >= reachableNow - 1) {
                board.obstacles.add(p);
                return true;
            }
        }
        return false;
    }

    private static boolean isInCenter(Point p) {
        int minX = (Layout.COLS - CENTER_SAFE_SIZE) / 2;
        int minY = (Layout.ROWS - CENTER_SAFE_SIZE) / 2;
        return p.x >= minX && p.x < minX + CENTER_SAFE_SIZE
                && p.y >= minY && p.y < minY + CENTER_SAFE_SIZE;
    }

    private boolean nearAnyHead(Point p) {
        if (Grid.chebyshev(p, board.player.getHead(), board.wrap) <= SAFE_RADIUS) return true;
        for (Snake rival : board.rivals) {
            if (rival != null && Grid.chebyshev(p, rival.getHead(), board.wrap) <= SAFE_RADIUS) return true;
        }
        return false;
    }

    private static boolean isOnEdge(Point p) {
        return p.x < EDGE_MARGIN || p.x >= Layout.COLS - EDGE_MARGIN
                || p.y < EDGE_MARGIN || p.y >= Layout.ROWS - EDGE_MARGIN;
    }

    private boolean nextToPortal(Point p) {
        for (Direction d : Direction.values()) {
            if (board.portalExit(Grid.step(p, d, board.wrap)) != null) return true;
        }
        return false;
    }
}
