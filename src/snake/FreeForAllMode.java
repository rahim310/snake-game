package snake;

/** Last snake standing: 3 AI snakes, no food, and a wall that closes in every few seconds. */
public class FreeForAllMode implements GameMode {

    private static final int TICK_MS = 160;
    private static final int RIVALS = 3;
    private static final int SHRINK_EVERY_TICKS = 40;   // 6 seconds at 150 ms per tick
    private static final int OBSTACLES = 10;            // there is no food, so the count never grows

    @Override
    public String id() { return "ffa"; }

    @Override
    public String name() { return "Free For All"; }

    @Override
    public int tickDelay(int score) { return TICK_MS; }

    @Override
    public int foodCount() { return 0; }

    @Override
    public int rivalCount() { return RIVALS; }

    @Override
    public boolean rivalsRespawn() { return false; }

    @Override
    public boolean battle() { return true; }

    @Override
    public int shrinkEveryTicks() { return SHRINK_EVERY_TICKS; }

    @Override
    public int startObstacles() { return OBSTACLES; }

    @Override
    public boolean acceptsToggles() { return false; }
}
