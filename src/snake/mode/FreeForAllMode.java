package snake.mode;

import snake.storage.Settings;

public class FreeForAllMode implements GameMode {

    private static final int TICK_MS = 180;
    private static final int RIVALS = 3;
    private static final int OBSTACLES = 10;
    private static final int FOODS = 4;

    @Override
    public String id() { return "ffa"; }

    @Override
    public String name() { return "Free For All"; }

    @Override
    public String description() { return "Beat 3 AI snakes in a shrinking arena"; }

    @Override
    public int baseDelay(int score) { return TICK_MS; }

    @Override
    public int foodCount() { return FOODS; }

    @Override
    public int rivalCount() { return RIVALS; }

    @Override
    public boolean rivalsRespawn() { return false; }

    @Override
    public boolean battle() { return true; }

    @Override
    public int shrinkEveryMs() { return Settings.getShrinkMs(); }

    @Override
    public int startObstacles() { return OBSTACLES; }

    @Override
    public boolean acceptsModifiers() { return false; }
}
