package snake;


public interface GameMode {
    /** Unique, stable key used in the best-score file. Changing it loses that mode's best. */
    String id();

    /** Name shown on the menu button and in the HUD. */
    String name();

    /** Milliseconds between two moves at the given score. */
    int tickDelay(int score);

    /** How many food items are on the map at once. 0 = no food. */
    default int foodCount() { return 1; }

    /** How many AI-controlled snakes play in this mode. */
    default int rivalCount() { return 0; }

    /** Whether a dead AI snake comes back after a while. */
    default boolean rivalsRespawn() { return true; }

    /**
     * Last snake standing. The AI snakes fight for survival (BattleAI) instead of racing for food,
     * the player wins when every AI snake is dead, and the game over popup shows the player's position.
     */
    default boolean battle() { return false; }

    /** Ticks between two arena shrinks (the outer ring of cells becomes a wall). 0 = the arena never shrinks. */
    default int shrinkEveryTicks() { return 0; }

    /** How many pairs of teleporting portals are on the map. */
    default int portalPairs() { return 0; }

    /** How many cells around the player's head are visible. 0 = no fog. */
    default int fogRadius() { return 0; }

    /** Called after the snake ate and the new food was placed. */
    default void onFoodEaten(Game game) {}
}
