package snake.mode;

public class ChallengeMode implements GameMode {

    private static final int TICK_MS = 180;

    @Override
    public String id() { return "challenge"; }

    @Override
    public String name() { return "Challenge"; }

    @Override
    public String description() { return "Navigate the maze and reach the flag"; }

    @Override
    public int baseDelay(int score) { return TICK_MS; }

    @Override
    public int foodCount() { return 0; }

    @Override
    public boolean challenge() { return true; }

    @Override
    public boolean startsOnInput() { return true; }

    @Override
    public boolean acceptsModifiers() { return false; }

    @Override
    public boolean acceptsFog() { return true; }
}
