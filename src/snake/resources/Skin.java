package snake.resources;

import java.awt.image.BufferedImage;

/** One set of snake sprites. A field is null if its image is missing. */
public final class Skin {
    public final BufferedImage head;
    public final BufferedImage body;
    public final BufferedImage tail;

    Skin(BufferedImage head, BufferedImage body, BufferedImage tail) {
        this.head = head;
        this.body = body;
        this.tail = tail;
    }

    public boolean isComplete() {
        return head != null && body != null && tail != null;
    }
}
