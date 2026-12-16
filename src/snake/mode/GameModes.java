package snake.mode;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The menu and the number shortcuts follow this order. */
public final class GameModes {
    private GameModes() {}

    public static final List<GameMode> ALL = Collections.unmodifiableList(Arrays.asList(
            new EndlessMode(),
            new ChallengeMode(),
            new FreeForAllMode()
    ));
}
