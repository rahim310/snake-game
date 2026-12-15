package snake;


public class ClassicMode implements GameMode {

    private static final int START_DELAY_MS = 150;
    private static final int MIN_DELAY_MS = 60;
    private static final double MS_PER_POINT = 0.4;   // 4 ms faster per apple

    @Override
    public String id() { return "classic"; }

    @Override
    public String name() { return "Classic"; }

    @Override
    public int tickDelay(int score) {
        return Math.max(MIN_DELAY_MS, (int) (START_DELAY_MS - score * MS_PER_POINT));
    }
}
