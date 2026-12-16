package snake.mode;

public class EndlessMode implements GameMode {

    private static final int START_DELAY_MS = 180;
    private static final int MIN_DELAY_MS = 100;
    private static final double MS_PER_POINT = 0.25;

    @Override
    public String id() { return "endless"; }

    @Override
    public String name() { return "Endless"; }

    @Override
    public String description() { return "Classic snake, it speeds up as you eat"; }

    @Override
    public int baseDelay(int score) {
        return Math.max(MIN_DELAY_MS, (int) (START_DELAY_MS - score * MS_PER_POINT));
    }
}
