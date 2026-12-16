package snake;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/** Settings that survive a restart: the sound volume, the game speed and the arena shrink pace. */
public final class Settings {
    private Settings() {}

    public static final int MIN_SPEED = 50;
    public static final int MAX_SPEED = 150;

    public static final int MIN_SHRINK_MS = 3000;
    public static final int MAX_SHRINK_MS = 15000;

    private static final Path FILE = Paths.get("settings.txt");
    private static final String VOLUME_KEY = "volume";
    private static final String SPEED_KEY = "speed";
    private static final String SHRINK_KEY = "shrink";
    private static final int DEFAULT_VOLUME = 70;
    private static final int DEFAULT_SPEED = 100;
    private static final int DEFAULT_SHRINK_MS = 6000;
    private static final int MIN_DELAY_MS = 20;   // however fast the speed setting is, a tick never gets shorter than this

    private static int volume = DEFAULT_VOLUME;
    private static int speed = DEFAULT_SPEED;
    private static int shrinkMs = DEFAULT_SHRINK_MS;

    static { load(); }

    /** Sound volume in percent: 0 = muted, 100 = the level of the sound files. */
    public static int getVolume() { return volume; }

    public static void setVolume(int percent) {
        volume = Math.max(0, Math.min(100, percent));
    }

    /** Game speed in percent: 100 = normal, 200 = twice as fast, 50 = half as fast. */
    public static int getSpeed() { return speed; }

    public static void setSpeed(int percent) {
        speed = Math.max(MIN_SPEED, Math.min(MAX_SPEED, percent));
    }

    /** Milliseconds between two arena shrinks in Free For All (real time, not affected by the speed setting). */
    public static int getShrinkMs() { return shrinkMs; }

    public static void setShrinkMs(int ms) {
        shrinkMs = Math.max(MIN_SHRINK_MS, Math.min(MAX_SHRINK_MS, ms));
    }

    /** Restores every setting to its default value and saves. */
    public static void resetDefaults() {
        resetDefaults(true);
    }

    /** Restores settings to their defaults and saves. Pass false during a game to keep the hidden shrink setting. */
    public static void resetDefaults(boolean includeShrink) {
        volume = DEFAULT_VOLUME;
        speed = DEFAULT_SPEED;
        if (includeShrink) shrinkMs = DEFAULT_SHRINK_MS;
        save();
    }

    /** Applies the speed setting to a delay in milliseconds: 200% halves it, 50% doubles it. */
    public static int scaleDelay(int ms) {
        return Math.max(MIN_DELAY_MS, Math.round(ms * 100f / speed));
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty(VOLUME_KEY, String.valueOf(volume));
        p.setProperty(SPEED_KEY, String.valueOf(speed));
        p.setProperty(SHRINK_KEY, String.valueOf(shrinkMs));
        try (OutputStream out = Files.newOutputStream(FILE)) {
            p.store(out, "Snake settings");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void load() {
        if (!Files.exists(FILE)) return;

        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) {
            p.load(in);
        } catch (IOException e) {
            return;
        }
        setVolume(parse(p, VOLUME_KEY, DEFAULT_VOLUME));
        setSpeed(parse(p, SPEED_KEY, DEFAULT_SPEED));
        setShrinkMs(parse(p, SHRINK_KEY, DEFAULT_SHRINK_MS));
    }

    private static int parse(Properties p, String key, int fallback) {
        try {
            return Integer.parseInt(p.getProperty(key, "").trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
