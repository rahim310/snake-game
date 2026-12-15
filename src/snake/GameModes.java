package snake;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Every game mode. The menu, the 1-9 shortcuts and the score file all read from this list. */
public final class GameModes {
    private GameModes() {}

    public static final List<GameMode> ALL = Collections.unmodifiableList(Arrays.asList(
            new ClassicMode(),
            new ObstacleMode(),
            new NemesisMode(),
            new FreeForAllMode(),
            new PortalsMode(),
            new FogMode()
    ));
}
