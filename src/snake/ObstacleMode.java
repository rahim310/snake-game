package snake;

public class ObstacleMode implements GameMode {

    private static final int TICK_MS = 150;
    private static final int POINTS_PER_OBSTACLE = 20;   // one more obstacle every 2 apples
    private static final int MAX_OBSTACLES = 25;

    @Override
    public String id() { return "obstacles"; }

    @Override
    public String name() { return "Obstacles"; }

    @Override
    public int tickDelay(int score) { return TICK_MS; }

    @Override
    public void onFoodEaten(Game game) {
        game.clearObstacles();

        int count = Math.min(MAX_OBSTACLES, game.getScoreBoard().getScore() / POINTS_PER_OBSTACLE);
        for (int i = 0; i < count; i++) {
            if (!game.spawnObstacle()) break;
        }
    }
}
