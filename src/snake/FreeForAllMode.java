package snake;

/** Last snake standing: 3 AI snakes, no food, and a wall that closes in at the pace chosen in the settings. */
public class FreeForAllMode implements GameMode {

    private static final int TICK_MS = 160;
    private static final int RIVALS = 3;
    private static final int OBSTACLES = 10;            // there is no food, so the count never grows

    @Override
    public String id() { return "ffa"; }

    @Override
    public String name() { return "Free For All"; }

    @Override
    public String description() { return "Beat 3 AI snakes in a shrinking arena"; }

    @Override
    public int baseDelay(int score) { return TICK_MS; }

    @Override
    public int foodCount() { return 0; }

    @Override
    public int rivalCount() { return RIVALS; }

    @Override
    public boolean rivalsRespawn() { return false; }

    @Override
    public boolean battle() { return true; }

    /** Set in the settings, in real milliseconds: the speed setting does not change it. */
    @Override
    public int shrinkEveryMs() { return Settings.getShrinkMs(); }

    @Override
    public int startObstacles() { return OBSTACLES; }

    @Override
    public boolean acceptsToggles() { return false; }
}
