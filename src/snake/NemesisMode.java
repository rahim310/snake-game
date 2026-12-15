package snake;


public class NemesisMode implements GameMode {

    private static final int TICK_MS = 150;

    @Override
    public String id() { return "nemesis"; }

    @Override
    public String name() { return "Nemesis"; }

    @Override
    public int tickDelay(int score) { return TICK_MS; }

    @Override
    public int foodCount() { return 2; }

    @Override
    public int rivalCount() { return 1; }
}
