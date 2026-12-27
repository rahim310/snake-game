package snake.storage;

import java.io.IOException;
import java.util.Properties;
import javax.swing.Timer;

/** Sound volume, game speed, arena shrink timing and AI difficulty, kept across restarts. */
public final class Settings {
    private Settings() {}

    public static final int MIN_SPEED = 50;
    public static final int MAX_SPEED = 150;
    public static final int MIN_FIRST_SHRINK_MS = 5000;
    public static final int MAX_FIRST_SHRINK_MS = 60000;
    public static final int MIN_SHRINK_MS = 3000;
    public static final int MAX_SHRINK_MS = 15000;
    public static final int MIN_AI_LEVEL = 1;
    public static final int MAX_AI_LEVEL = 5;

    private static final PropertiesFile FILE = new PropertiesFile("settings.txt", "Snake settings");
    private static final String VOLUME_KEY = "volume";
    private static final String SPEED_KEY = "speed";
    private static final String FIRST_SHRINK_KEY = "first_shrink";
    private static final String SHRINK_KEY = "shrink";
    private static final String AI_KEY = "ai_level";
    private static final int DEFAULT_VOLUME = 70;
    private static final int DEFAULT_SPEED = 100;
    private static final int DEFAULT_FIRST_SHRINK_MS = 20000;
    private static final int DEFAULT_SHRINK_MS = 5000;
    private static final int DEFAULT_AI_LEVEL = 3;
    private static final int MIN_DELAY_MS = 20;
    private static final int SAVE_DELAY_MS = 400;

    // One entry per AI level. The scale is how often the AI errs, in percent of normal.
    private static final String[] AI_NAMES = { "Very easy", "Easy", "Normal", "Hard", "Expert" };
    private static final int[] AI_MISTAKE_SCALE = { 140, 120, 100, 50, 0 };

    private static final Timer SAVE_TIMER = new Timer(SAVE_DELAY_MS, e -> flush());
    private static boolean dirty;

    private static int volume = DEFAULT_VOLUME;
    private static int speed = DEFAULT_SPEED;
    private static int firstShrinkMs = DEFAULT_FIRST_SHRINK_MS;
    private static int shrinkMs = DEFAULT_SHRINK_MS;
    private static int aiLevel = DEFAULT_AI_LEVEL;

    static {
        SAVE_TIMER.setRepeats(false);
        load();
    }

    public static int getVolume() { return volume; }

    public static void setVolume(int percent) {
        volume = Math.max(0, Math.min(100, percent));
    }

    /** Percent, 100 = normal. */
    public static int getSpeed() { return speed; }

    public static void setSpeed(int percent) {
        speed = Math.max(MIN_SPEED, Math.min(MAX_SPEED, percent));
    }

    /** Time before the arena shrinks for the first time. */
    public static int getFirstShrinkMs() { return firstShrinkMs; }

    public static void setFirstShrinkMs(int ms) {
        firstShrinkMs = Math.max(MIN_FIRST_SHRINK_MS, Math.min(MAX_FIRST_SHRINK_MS, ms));
    }

    /** Time between later shrinks. */
    public static int getShrinkMs() { return shrinkMs; }

    public static void setShrinkMs(int ms) {
        shrinkMs = Math.max(MIN_SHRINK_MS, Math.min(MAX_SHRINK_MS, ms));
    }

    public static int getAiLevel() { return aiLevel; }

    public static void setAiLevel(int level) {
        aiLevel = Math.max(MIN_AI_LEVEL, Math.min(MAX_AI_LEVEL, level));
    }

    public static String aiName(int level) {
        return AI_NAMES[level - MIN_AI_LEVEL];
    }

    public static int getAiMistakeScale() {
        return AI_MISTAKE_SCALE[aiLevel - MIN_AI_LEVEL];
    }

    public static void resetDefaults(boolean includeGameRules) {
        volume = DEFAULT_VOLUME;
        speed = DEFAULT_SPEED;
        if (includeGameRules) {
            firstShrinkMs = DEFAULT_FIRST_SHRINK_MS;
            shrinkMs = DEFAULT_SHRINK_MS;
            aiLevel = DEFAULT_AI_LEVEL;
        }
        save();
    }

    public static int scaleDelay(int ms) {
        return Math.max(MIN_DELAY_MS, Math.round(ms * 100f / speed));
    }

    /** Schedules a write. Key repeat and dragging turn into a single write. */
    public static void save() {
        dirty = true;
        SAVE_TIMER.restart();
    }

    /** Writes right now if a write is pending. */
    public static void flush() {
        SAVE_TIMER.stop();
        if (!dirty) return;
        dirty = false;

        Properties p = new Properties();
        p.setProperty(VOLUME_KEY, String.valueOf(volume));
        p.setProperty(SPEED_KEY, String.valueOf(speed));
        p.setProperty(FIRST_SHRINK_KEY, String.valueOf(firstShrinkMs));
        p.setProperty(SHRINK_KEY, String.valueOf(shrinkMs));
        p.setProperty(AI_KEY, String.valueOf(aiLevel));
        FILE.save(p);
    }

    private static void load() {
        Properties p = new Properties();
        try {
            FILE.load(p);
        } catch (IOException e) {
            return;
        }
        setVolume(PropertiesFile.getInt(p, VOLUME_KEY, DEFAULT_VOLUME));
        setSpeed(PropertiesFile.getInt(p, SPEED_KEY, DEFAULT_SPEED));
        setFirstShrinkMs(PropertiesFile.getInt(p, FIRST_SHRINK_KEY, DEFAULT_FIRST_SHRINK_MS));
        setShrinkMs(PropertiesFile.getInt(p, SHRINK_KEY, DEFAULT_SHRINK_MS));
        setAiLevel(PropertiesFile.getInt(p, AI_KEY, DEFAULT_AI_LEVEL));
    }
}
