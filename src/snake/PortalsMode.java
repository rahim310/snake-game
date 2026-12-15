package snake;


/** Classic play with pairs of portals: enter one, come out of the other. */
public class PortalsMode implements GameMode {

    private static final int TICK_MS = 150;
    private static final int PAIRS = 2;

    @Override
    public String id() { return "portals"; }

    @Override
    public String name() { return "Portals"; }

    @Override
    public int tickDelay(int score) { return TICK_MS; }

    @Override
    public int portalPairs() { return PAIRS; }
}
