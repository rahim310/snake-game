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

    /** The Nemesis modifier adds one more. */
    default int rivalCount() { return 0; }

    default boolean rivalsRespawn() { return true; }

    /** Last snake standing. */
    default boolean battle() { return false; }

    /** Reach the flag through the maze. */
    default boolean challenge() { return false; }

    /** Waits for the first direction key instead of counting down. */
    default boolean startsOnInput() { return false; }

    /** Real milliseconds between arena shrinks, 0 = never. */
    default int shrinkEveryMs() { return 0; }

    default int startObstacles() { return 0; }

    /** Whether the Nemesis, Portals and Wrap modifiers apply. */
    default boolean acceptsModifiers() { return true; }

    /** Whether the Fog modifier applies. */
    default boolean acceptsFog() { return acceptsModifiers(); }
}
