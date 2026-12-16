package snake.storage;

import java.io.IOException;
import java.util.Properties;

/** Current score, and the best score of each mode and toggle combination. */
public class ScoreBoard {
    private final PropertiesFile file =
            new PropertiesFile("best_scores.txt", "Best score per game mode and toggle combination");
    private final Properties bests = new Properties();
    private String key = "";
    private int score;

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

    public void reset(String key) {
        this.key = key;
        score = 0;
    }

    public void add(int points) {
        score += points;
        if (score > getBest()) {
            bests.setProperty(key, String.valueOf(score));
            file.save(bests);
        }
    }
}
