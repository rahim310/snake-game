package snake.resources;

import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;
import snake.core.Direction;

/** One set of snake sprites. A field is null if its image is missing. */
public final class Skin {
    private static final int CORNER_OFFSET = 2;

    public final Map<Direction, BufferedImage> head;
    public final Map<Direction, BufferedImage> body;
    public final Map<Direction, BufferedImage> tail;
    public final BufferedImage[] bodyCorner;

    Skin(BufferedImage head, BufferedImage body, BufferedImage tail, BufferedImage corner) {
        this.head = rotatedSet(head);
        this.body = rotatedSet(body);
        this.tail = rotatedSet(tail);
        this.bodyCorner = cornerSet(corner);
    }

    public boolean isComplete() {
        return head != null && body != null && tail != null;
    }

    private static Map<Direction, BufferedImage> rotatedSet(BufferedImage base) {
        if (base == null) return null;

        Map<Direction, BufferedImage> map = new EnumMap<>(Direction.class);
        for (Direction d : Direction.values()) {
            map.put(d, SpriteTools.rotate(base, Math.atan2(d.dy, d.dx)));
        }
        return map;
    }

    private static BufferedImage[] cornerSet(BufferedImage base) {
        if (base == null) return null;

        BufferedImage[] out = new BufferedImage[4];
        for (int k = 0; k < 4; k++) {
            out[k] = SpriteTools.rotate(base, (k + CORNER_OFFSET) * Math.PI / 2);
        }
        return out;
    }
}
