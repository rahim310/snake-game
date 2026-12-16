package snake.render;

import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.List;
import snake.core.Direction;
import snake.core.Grid;
import snake.resources.Skin;

/** Works out how body cells connect, across wraps and portals. */
final class SnakeShape {
    private static final Direction[] CLOCKWISE = { Direction.RIGHT, Direction.DOWN, Direction.LEFT, Direction.UP };

    private final List<Point[]> portals;
    private final boolean wrap;

    SnakeShape(List<Point[]> portals, boolean wrap) {
        this.portals = portals;
        this.wrap = wrap;
    }

    /** Direction from body cell p to its neighbor in the body. */
    Direction linkDirection(Point p, Point other, boolean otherIsAhead) {
        if (Grid.isAdjacent(p, other, wrap)) return Grid.directionBetween(p, other, wrap);

        // Not touching: the body goes through a portal.
        for (Point[] pair : portals) {
            for (int k = 0; k < 2; k++) {
                Point entrance = pair[k];
                Point exit = pair[1 - k];
                if (otherIsAhead && other.equals(exit) && Grid.isAdjacent(p, entrance, wrap)) {
                    return Grid.directionBetween(p, entrance, wrap);
                }
                if (!otherIsAhead && p.equals(exit) && Grid.isAdjacent(other, entrance, wrap)) {
                    return Grid.directionBetween(other, entrance, wrap).opposite();
                }
            }
        }
        return Direction.RIGHT;
    }

    /** Straight or corner sprite for a middle segment. */
    BufferedImage bodyImage(Skin skin, Point p, Point ahead, Point behind) {
        Direction toAhead = linkDirection(p, ahead, true);
        Direction toBehind = linkDirection(p, behind, false);

        if (skin.bodyCorner != null && !toAhead.isOpposite(toBehind)) {
            int a = clockwiseIndex(toAhead);
            int b = clockwiseIndex(toBehind);
            return skin.bodyCorner[b == (a + 1) % 4 ? a : b];
        }
        return skin.body.get(toAhead);
    }

    private static int clockwiseIndex(Direction d) {
        for (int i = 0; i < 4; i++) {
            if (CLOCKWISE[i] == d) return i;
        }
        return 0;
    }
}
