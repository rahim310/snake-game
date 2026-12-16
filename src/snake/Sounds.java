package snake;

import java.io.File;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;

/** Loads the sound effects once and plays them at the volume from Settings. A missing or unsupported file is skipped. */
public final class Sounds {
    private Sounds() {}

    public enum Effect {
        EAT("apple.wav"),
        EAT_GOLDEN("enchanted.wav"),
        EAT_BAD("poison.wav"),
        EXPLOSION("explosion.wav"),
        TURN("swish.wav");

        private final String file;

        Effect(String file) { this.file = file; }
    }

    private static final int VOICES = 3;       // clips per effect: the same effect can overlap itself this many times
    private static final int WARMUP_MS = 60;   // how long the silent warm-up plays

    /** The clips of one effect, used in turn. */
    private static final class Voices {
        final Clip[] clips;
        int next;

        Voices(Clip[] clips) { this.clips = clips; }
    }

    private static final Map<Effect, Voices> LOADED = new EnumMap<>(Effect.class);
    private static boolean loaded;

    /** Decodes every sound up front, so the first apple does not stutter. Safe to call more than once. */
    public static synchronized void load() {
        if (loaded) return;
        loaded = true;

        for (Effect e : Effect.values()) {
            try {
                Clip[] clips = new Clip[VOICES];
                for (int i = 0; i < VOICES; i++) clips[i] = openClip(e.file);
                LOADED.put(e, new Voices(clips));
            } catch (Exception ex) {
                System.err.println("Could not load " + e.file + " (" + ex.getMessage() + "), playing no sound for it.");
            }
        }
        warmUp();
    }

    /** Plays every clip once at the lowest gain so the audio backend is running before the first real sound. */
    private static void warmUp() {
        List<Clip> started = new ArrayList<>();
        for (Voices v : LOADED.values()) {
            for (Clip clip : v.clips) {
                if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) continue;
                FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                gain.setValue(gain.getMinimum());
                clip.setFramePosition(0);
                clip.start();
                started.add(clip);
            }
        }
        try {
            Thread.sleep(WARMUP_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        for (Clip clip : started) {
            clip.stop();
            clip.setFramePosition(0);
        }
    }

    /** Plays the effect from the start, on a free clip if there is one. Does nothing when the volume is 0. */
    public static void play(Effect effect) {
        int volume = Settings.getVolume();
        if (volume <= 0) return;

        load();
        Voices voices = LOADED.get(effect);
        if (voices == null) return;

        Clip clip = voices.clips[voices.next];
        voices.next = (voices.next + 1) % voices.clips.length;

        applyVolume(clip, volume);
        clip.stop();
        clip.setFramePosition(0);
        clip.start();
    }

    /** 100% = the level of the file, below that the gain drops on a decibel scale. */
    private static void applyVolume(Clip clip, int percent) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;

        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float db = (float) (20.0 * Math.log10(percent / 100.0));
        gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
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
