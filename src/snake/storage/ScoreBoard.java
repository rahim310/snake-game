package snake.storage;

import java.io.IOException;
import java.util.Properties;

/** Current score, the best score of each mode and toggle combination, and the win streaks. */
public class ScoreBoard {
    private static final String STREAK_KEY = "ffa_streak";
    private static final String BEST_STREAK_KEY = "ffa_best_streak";

    private final PropertiesFile file =
            new PropertiesFile("best_scores.txt", "Best score per game mode and toggle combination");
    private final Properties bests = new Properties();
    private String key = "";
    private int score;
    private int bestAtStart;   // the saved best when this game began
    private boolean dirty;     // a new best is waiting to be written

    public ScoreBoard() {
        try {
            file.load(bests);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public int getScore() { return score; }

    public int getBest() {
        return PropertiesFile.getInt(bests, key, 0);
    }

    /** True if this game set a new best, even if the score dropped afterwards (poison). */
    public boolean isNewBest() { return getBest() > bestAtStart; }

    /** Free For All wins in a row. */
    public int getStreak() {
        return PropertiesFile.getInt(bests, STREAK_KEY, 0);
    }

    public int getBestStreak() {
        return PropertiesFile.getInt(bests, BEST_STREAK_KEY, 0);
    }

    /** A win extends the streak, a loss ends it. Written right away. */
    public void recordResult(boolean won) {
        int streak = won ? getStreak() + 1 : 0;
        bests.setProperty(STREAK_KEY, String.valueOf(streak));
        if (streak > getBestStreak()) bests.setProperty(BEST_STREAK_KEY, String.valueOf(streak));
        dirty = true;
        saveIfNeeded();
    }

    public void reset(String key) {
        this.key = key;
        score = 0;
        bestAtStart = getBest();
    }

    public void add(int points) {
        score += points;
        if (score > getBest()) {
            bests.setProperty(key, String.valueOf(score));
            dirty = true;   // written later, not on every apple
        }
    }

    public void saveIfNeeded() {
        if (!dirty) return;
        file.save(bests);
        dirty = false;
    }
}
