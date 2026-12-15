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
    private GameMode mode;
    private int score;

    public ScoreBoard() {
        load();
    }

    public int getScore() { return score; }

    /** Best score of the current mode. */
    public int getBest() { return getBest(mode); }

    public int getBest(GameMode m) {
        if (m == null) return 0;
        try {
            return Integer.parseInt(bests.getProperty(m.id(), "0").trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public void reset(GameMode mode) {
        this.mode = mode;
        score = 0;
    }

    public void add(int points) {
        score += points;
        if (score > getBest()) {
            bests.setProperty(mode.id(), String.valueOf(score));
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
            bests.store(out, "Best score per game mode");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
