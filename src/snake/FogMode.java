package snake;

/** Classic play, but you only see the area around your head. */
public class FogMode implements GameMode {

    private static final int TICK_MS = 160;
    private static final int VISIBLE_CELLS = 6;

    @Override
    public String id() { return "fog"; }

    @Override
    public String name() { return "Fog of War"; }

    @Override
    public String description() { return "You only see the area around your head"; }

    @Override
    public int baseDelay(int score) { return TICK_MS; }

    @Override
    public int fogRadius() { return VISIBLE_CELLS; }
}
