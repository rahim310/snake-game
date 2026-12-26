package snake.resources;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import snake.storage.Settings;

/** A missing or unsupported sound file is skipped. */
public final class Sounds {
    private Sounds() {}

    public enum Effect {
        EAT("apple.wav"),
        EAT_GOLDEN("enchanted.wav"),
        EAT_BAD("poison.wav"),
        EXPLOSION("explosion.wav"),
        TURN("swish.wav"),
        PORTAL("portal.wav"),
        VICTORY("victory.wav");

        private final String file;

        Effect(String file) { this.file = file; }
    }

    private static final int VOICES = 3;   // how often an effect can overlap itself
    private static final int WARMUP_MS = 60;

    private static final class Voices {
        final Clip[] clips;
        int next;

        Voices(Clip[] clips) { this.clips = clips; }
    }

    /** Swapped in once everything is decoded. Until then play() is silent. */
    private static volatile Map<Effect, Voices> loaded = Collections.emptyMap();
    private static boolean started;

    /** Decodes the sounds on a background thread so the window does not wait for them. */
    public static void loadAsync() {
        Thread t = new Thread(Sounds::load, "sound-loader");
        t.setDaemon(true);
        t.start();
    }

    private static synchronized void load() {
        if (started) return;
        started = true;

        Map<Effect, Voices> map = new EnumMap<>(Effect.class);
        for (Effect e : Effect.values()) {
            Clip[] clips = new Clip[VOICES];
            try {
                for (int i = 0; i < VOICES; i++) clips[i] = openClip(e.file);
                map.put(e, new Voices(clips));
            } catch (Exception ex) {
                for (Clip clip : clips) {
                    if (clip != null) clip.close();
                }
                System.err.println("Could not load " + e.file + " (" + ex.getMessage() + "), playing no sound for it.");
            }
        }
        warmUp(map);
        loaded = map;
    }

    /** Plays every clip silently to wake up the audio backend. */
    private static void warmUp(Map<Effect, Voices> map) {
        List<Clip> playing = new ArrayList<>();
        for (Voices v : map.values()) {
            for (Clip clip : v.clips) {
                FloatControl gain = gainOf(clip);
                if (gain == null) continue;
                gain.setValue(gain.getMinimum());
                clip.setFramePosition(0);
                clip.start();
                playing.add(clip);
            }
        }
        try {
            Thread.sleep(WARMUP_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        for (Clip clip : playing) {
            clip.stop();
            clip.setFramePosition(0);
        }
    }

    public static void play(Effect effect) {
        int volume = Settings.getVolume();
        if (volume <= 0) return;

        Voices voices = loaded.get(effect);
        if (voices == null) return;   // still loading, or the file is missing

        Clip clip = voices.clips[voices.next];
        voices.next = (voices.next + 1) % voices.clips.length;

        applyVolume(clip, volume);
        clip.stop();
        clip.setFramePosition(0);
        clip.start();
    }

    private static void applyVolume(Clip clip, int percent) {
        FloatControl gain = gainOf(clip);
        if (gain == null) return;

        float db = (float) (20.0 * Math.log10(percent / 100.0));
        gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
    }

    private static FloatControl gainOf(Clip clip) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return null;
        return (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
    }

    private static Clip openClip(String name) throws Exception {
        File file = Assets.find(name);
        try (AudioInputStream in = AudioSystem.getAudioInputStream(file)) {
            Clip clip = AudioSystem.getClip();
            clip.open(in);
            return clip;
        }
    }
}
