package snake;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;


public class ScoreBoard {
    private static final Path BEST_FILE = Paths.get("best_scores.txt");

    private final Properties bests = new Properties();
    private String key = "";   // mode id plus the active toggles: every combination has its own best
    private int score;

    public ScoreBoard() {
        load();
    }

    public int getScore() { return score; }

    /** Best score of the current mode and toggle combination. */
    public int getBest() {
        try {
            return Integer.parseInt(bests.getProperty(key, "0").trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public void reset(String key) {
        this.key = key;
        score = 0;
    }

    public void add(int points) {
        score += points;
        if (score > getBest()) {
            bests.setProperty(key, String.valueOf(score));
            save();
        }
    }

    private void load() {
        if (!Files.exists(BEST_FILE)) return;
        try (InputStream in = Files.newInputStream(BEST_FILE)) {
            bests.load(in);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void save() {
        try (OutputStream out = Files.newOutputStream(BEST_FILE)) {
            bests.store(out, "Best score per game mode and toggle combination");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
