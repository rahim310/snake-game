package snake;

/** Classic play, but you only see the area around your head. */
public class FogMode implements GameMode {

    private static final int TICK_MS = 150;
    private static final int VISIBLE_CELLS = 4;

    @Override
    public String id() { return "fog"; }

    @Override
    public String name() { return "Fog of War"; }

    @Override
    public int tickDelay(int score) { return TICK_MS; }

    @Override
    public int fogRadius() { return VISIBLE_CELLS; }
}
