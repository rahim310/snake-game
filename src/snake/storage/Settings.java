package snake.storage;

import java.io.IOException;
import java.util.Properties;

/** Sound volume, game speed and arena shrink pace, kept across restarts. */
public final class Settings {
    private Settings() {}

    public static final int MIN_SPEED = 50;
    public static final int MAX_SPEED = 150;
    public static final int MIN_SHRINK_MS = 3000;
    public static final int MAX_SHRINK_MS = 15000;

    private static final PropertiesFile FILE = new PropertiesFile("settings.txt", "Snake settings");
    private static final String VOLUME_KEY = "volume";
    private static final String SPEED_KEY = "speed";
    private static final String SHRINK_KEY = "shrink";
    private static final int DEFAULT_VOLUME = 70;
    private static final int DEFAULT_SPEED = 100;
    private static final int DEFAULT_SHRINK_MS = 6000;
    private static final int MIN_DELAY_MS = 20;

    private static int volume = DEFAULT_VOLUME;
    private static int speed = DEFAULT_SPEED;
    private static int shrinkMs = DEFAULT_SHRINK_MS;

    static { load(); }

    public static int getVolume() { return volume; }

    public static void setVolume(int percent) {
        volume = Math.max(0, Math.min(100, percent));
    }

    /** Percent, 100 = normal. */
    public static int getSpeed() { return speed; }

    public static void setSpeed(int percent) {
        speed = Math.max(MIN_SPEED, Math.min(MAX_SPEED, percent));
    }

    public static int getShrinkMs() { return shrinkMs; }

    public static void setShrinkMs(int ms) {
        shrinkMs = Math.max(MIN_SHRINK_MS, Math.min(MAX_SHRINK_MS, ms));
    }

    public static void resetDefaults(boolean includeShrink) {
        volume = DEFAULT_VOLUME;
        speed = DEFAULT_SPEED;
        if (includeShrink) shrinkMs = DEFAULT_SHRINK_MS;
        save();
    }

    public static int scaleDelay(int ms) {
        return Math.max(MIN_DELAY_MS, Math.round(ms * 100f / speed));
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty(VOLUME_KEY, String.valueOf(volume));
        p.setProperty(SPEED_KEY, String.valueOf(speed));
        p.setProperty(SHRINK_KEY, String.valueOf(shrinkMs));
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
        setShrinkMs(PropertiesFile.getInt(p, SHRINK_KEY, DEFAULT_SHRINK_MS));
    }
}
