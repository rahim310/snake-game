package snake.mode;

import snake.storage.Settings;

public interface GameMode {
    /** Key in the best score file. Changing it loses that mode's best. */
    String id();

    String name();

    default String description() { return ""; }

    /** Milliseconds per move at normal speed. */
    int baseDelay(int score);

    default int tickDelay(int score) { return Settings.scaleDelay(baseDelay(score)); }

    default int foodCount() { return 1; }

    /** The Nemesis toggle adds one more. */
    default int rivalCount() { return 0; }

    default boolean rivalsRespawn() { return true; }

    /** Last snake standing. */
    default boolean battle() { return false; }

    /** Real milliseconds between arena shrinks, 0 = never. */
    default int shrinkEveryMs() { return 0; }

    /** Visible radius in cells, 0 = no fog. */
    default int fogRadius() { return 0; }

    default int startObstacles() { return 0; }

    /** Whether the menu toggles apply. */
    default boolean acceptsToggles() { return true; }
}
