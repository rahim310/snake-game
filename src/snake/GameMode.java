package snake;


public interface GameMode {
    /** Unique, stable key used in the best-score file. Changing it loses that mode's best. */
    String id();

    /** Name shown on the menu button and in the HUD. */
    String name();

    /** One short line shown under the name on the menu button. */
    default String description() { return ""; }

    /** Milliseconds between two moves at the given score, at normal speed. */
    int baseDelay(int score);

    /** Milliseconds between two moves at the given score, with the player's speed setting applied. */
    default int tickDelay(int score) { return Settings.scaleDelay(baseDelay(score)); }

    /** How many food items are on the map at once. 0 = no food. */
    default int foodCount() { return 1; }

    /** How many AI-controlled snakes play in this mode (the Nemesis toggle adds one more). */
    default int rivalCount() { return 0; }

    /** Whether a dead AI snake comes back after a while. */
    default boolean rivalsRespawn() { return true; }

    /**
     * Last snake standing. The AI snakes fight for survival (BattleAI) instead of racing for food,
     * the player wins when every AI snake is dead, and the game over popup shows the player's position.
     */
    default boolean battle() { return false; }

    /**
     * Milliseconds between two arena shrinks (the outer ring of cells becomes a wall). 0 = the arena never shrinks.
     * Real time: the speed setting does not change it.
     */
    default int shrinkEveryMs() { return 0; }

    /** How many cells around the player's head are visible. 0 = no fog. */
    default int fogRadius() { return 0; }

    /**
     * Obstacles that are on the map from the start. Every mode also gets one more obstacle
     * per 2 apples eaten (see Game), so this only matters for modes without food.
     */
    default int startObstacles() { return 0; }

    /** Whether the menu toggles (Nemesis, Portals) apply to this mode. */
    default boolean acceptsToggles() { return true; }
}
