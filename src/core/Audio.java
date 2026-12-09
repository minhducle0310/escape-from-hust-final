import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;

// Every sound is synthesised in code
final class Audio {
    enum Sfx { SHOOT, HIT, HURT, JUMP, DASH, PARRY, SPECIAL, COIN, CHECKPOINT, EXPLODE, MENU_MOVE, MENU_SELECT, DEATH, VICTORY, BELL }

    enum Song { MENU, RUN, BOSS }

    private static final float RATE = 22050f;
    private static final AudioFormat FORMAT = new AudioFormat(RATE, 16, 1, true, false);
    private static final int POOL = 4;

    private final Map<Sfx, Clip[]> sounds = new EnumMap<>(Sfx.class);
    private final Map<Song, Clip> songs = new EnumMap<>(Song.class);
    private boolean enabled = true;
    private int musicVolume = 7;
    private int sfxVolume = 8;
    private Song playing;

    Audio() {
        try {
            for (Sfx s : Sfx.values()) {
                byte[] pcm = toBytes(render(s));
                Clip[] pool = new Clip[s == Sfx.SHOOT || s == Sfx.HIT ? POOL * 2 : POOL];
                for (int i = 0; i < pool.length; i++) {
                    pool[i] = AudioSystem.getClip();
                    pool[i].open(FORMAT, pcm, 0, pcm.length);
                }
                sounds.put(s, pool);
            }
        } catch (Exception | LinkageError e) {
            System.err.println("Sound disabled: " + e.getMessage());
            enabled = false;
        }
    }

    void setVolumes(int music, int sfx) {
        musicVolume = music;
        sfxVolume = sfx;
        Clip c = playing == null ? null : songs.get(playing);
        if (c != null) gain(c, music, 0.55);
    }

    void play(Sfx sfx) {
        if (!enabled || sfxVolume == 0) return;
        Clip[] pool = sounds.get(sfx);
        if (pool == null) return;
        for (Clip c : pool) {
            if (!c.isRunning()) {
                gain(c, sfxVolume, sfx == Sfx.SHOOT ? 0.35 : 0.8);
                c.setFramePosition(0);
                c.start();
                return;
            }
        }
    }

    void music(Song song) {
        if (!enabled || song == playing) return;
        stopMusic();
        playing = song;
        Clip clip = songs.get(song);
        if (clip == null) {
            try {
                byte[] pcm = toBytes(compose(song));
                clip = AudioSystem.getClip();
                clip.open(FORMAT, pcm, 0, pcm.length);
                songs.put(song, clip);
            } catch (Exception | LinkageError e) {
                enabled = false;
                return;
            }
        }
        gain(clip, musicVolume, 0.55);
        clip.setFramePosition(0);
        clip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    void stopMusic() {
        if (playing != null && songs.get(playing) != null) songs.get(playing).stop();
        playing = null;
    }

    private static void gain(Clip c, int volume, double scale) {
        try {
            FloatControl g = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
            double linear = Math.max(0.0001, volume / 10.0 * scale);
            float db = (float) (20 * Math.log10(linear));
            g.setValue(Math.max(g.getMinimum(), Math.min(g.getMaximum(), db)));
        } catch (IllegalArgumentException ignored) {
            // No gain control on this device: play at full volume.
        }
    }

    private static double square(double phase, double duty) {
        return (phase % 1.0) < duty ? 1 : -1;
    }

    private static double triangle(double phase) {
        double p = phase % 1.0;
        return p < 0.5 ? 4 * p - 1 : 3 - 4 * p;
    }

    private static double midi(int note) {
        return 440 * Math.pow(2, (note - 69) / 12.0);
    }

    private static void sweep(float[] out, int start, double seconds, double f0, double f1, double duty, double vol) {
        int n = (int) (seconds * RATE);
        double phase = 0;
        for (int i = 0; i < n && start + i < out.length; i++) {
            double t = i / (double) n;
            phase += (f0 + (f1 - f0) * t) / RATE;
            out[start + i] += (float) (square(phase, duty) * vol * (1 - t));
        }
    }

    private static void noise(float[] out, int start, double seconds, double vol, long seed, double smooth) {
        int n = (int) (seconds * RATE);
        Random r = new Random(seed);
        double last = 0;
        for (int i = 0; i < n && start + i < out.length; i++) {
            double t = i / (double) n;
            last = last * smooth + (r.nextDouble() * 2 - 1) * (1 - smooth);
            out[start + i] += (float) (last * vol * (1 - t) * (1 - t));
        }
    }

    private static void tone(float[] out, int start, double seconds, double freq, double vol) {
        int n = (int) (seconds * RATE);
        double phase = 0;
        for (int i = 0; i < n && start + i < out.length; i++) {
            double t = i / (double) n;
            phase += freq / RATE;
            double env = Math.min(1, i / (RATE * 0.004)) * Math.pow(1 - t, 1.5);
            out[start + i] += (float) (square(phase, 0.25) * vol * env);
        }
    }

    private static void bell(float[] out, int start, double seconds, double freq, double vol) {
        double[] ratio = {1.0, 2.0, 2.76, 4.07, 5.4};
        double[] amp = {1.0, 0.55, 0.45, 0.25, 0.15};
        double[] decay = {2.2, 3.0, 4.5, 6.5, 9.0};
        int n = (int) (seconds * RATE);
        for (int i = 0; i < n && start + i < out.length; i++) {
            double t = i / RATE;
            double attack = Math.min(1, i / (RATE * 0.002));
            double v = 0;
            for (int k = 0; k < ratio.length; k++) {
                v += amp[k] * Math.exp(-t * decay[k]) * Math.sin(2 * Math.PI * freq * ratio[k] * t);
            }
            out[start + i] += (float) (v * vol * attack);
        }
    }

    private static float[] buffer(double seconds) {
        return new float[(int) (seconds * RATE)];
    }

    private static int at(double seconds) {
        return (int) (seconds * RATE);
    }

    static float[] render(Sfx s) {
        switch (s) {
            case SHOOT -> { float[] b = buffer(0.05); sweep(b, 0, 0.05, 1200, 700, 0.5, 0.25); return b; }
            case HIT -> { float[] b = buffer(0.08); noise(b, 0, 0.06, 0.5, 1, 0.3); sweep(b, 0, 0.05, 260, 140, 0.5, 0.25); return b; }
            case HURT -> { float[] b = buffer(0.32); sweep(b, 0, 0.3, 520, 110, 0.5, 0.5); noise(b, 0, 0.1, 0.4, 2, 0.2); return b; }
            case JUMP -> { float[] b = buffer(0.1); sweep(b, 0, 0.1, 320, 720, 0.25, 0.3); return b; }
            case DASH -> { float[] b = buffer(0.16); noise(b, 0, 0.16, 0.45, 3, 0.85); return b; }
            case PARRY -> { float[] b = buffer(0.3); tone(b, 0, 0.12, 1319, 0.45); tone(b, at(0.07), 0.22, 1760, 0.45); return b; }
            case SPECIAL -> { float[] b = buffer(0.38); sweep(b, 0, 0.36, 220, 1100, 0.5, 0.4); noise(b, 0, 0.3, 0.3, 4, 0.6); return b; }
            case COIN -> { float[] b = buffer(0.25); tone(b, 0, 0.08, 988, 0.45); tone(b, at(0.07), 0.17, 1319, 0.45); return b; }
            case CHECKPOINT -> {
                float[] b = buffer(0.42);
                int[] notes = {72, 76, 79, 84};
                for (int i = 0; i < notes.length; i++) tone(b, at(i * 0.08), 0.16, midi(notes[i]), 0.35);
                return b;
            }
            case EXPLODE -> { float[] b = buffer(0.5); noise(b, 0, 0.5, 0.7, 5, 0.75); sweep(b, 0, 0.2, 120, 40, 0.5, 0.3); return b; }
            case MENU_MOVE -> { float[] b = buffer(0.04); tone(b, 0, 0.035, 1046, 0.3); return b; }
            case MENU_SELECT -> { float[] b = buffer(0.16); tone(b, 0, 0.07, 784, 0.35); tone(b, at(0.06), 0.1, 1175, 0.35); return b; }
            case DEATH -> {
                float[] b = buffer(0.9);
                int[] notes = {67, 63, 60, 55};
                for (int i = 0; i < notes.length; i++) tone(b, at(i * 0.18), 0.3, midi(notes[i]), 0.4);
                return b;
            }
            case BELL -> {
                float[] b = buffer(1.8);
                bell(b, 0, 1.8, midi(76), 0.42);
                noise(b, 0, 0.03, 0.25, 9, 0.2);          // the clapper's knock
                return b;
            }
            case VICTORY -> {
                float[] b = buffer(1.3);
                int[] notes = {72, 76, 79, 76, 79, 84};
                double[] when = {0, 0.12, 0.24, 0.42, 0.54, 0.7};
                for (int i = 0; i < notes.length; i++) tone(b, at(when[i]), i == notes.length - 1 ? 0.55 : 0.16, midi(notes[i]), 0.4);
                return b;
            }
        }
        return buffer(0.01);
    }

    // Melody, bass and drums on a grid of eighth notes; -1 is a rest
    private record Tune(double bpm, int[] lead, int[] bass, String drums) {}

    private static Tune tune(Song song) {
        return switch (song) {
            case MENU -> new Tune(108,
                notes("69 -1 72 -1 76 74 72 -1 | 65 -1 69 -1 72 74 72 69 | 67 -1 72 -1 76 -1 79 77 | 76 74 72 -1 74 -1 71 -1 |"
                    + "69 -1 72 76 81 -1 79 76 | 77 -1 76 74 72 -1 69 -1 | 67 69 72 -1 74 76 74 72 | 69 -1 -1 -1 -1 -1 -1 -1"),
                notes("45 -1 52 -1 45 -1 52 -1 | 41 -1 48 -1 41 -1 48 -1 | 48 -1 55 -1 48 -1 55 -1 | 43 -1 50 -1 43 -1 50 -1 |"
                    + "45 -1 52 -1 45 -1 52 -1 | 41 -1 48 -1 41 -1 48 -1 | 48 -1 55 -1 43 -1 50 -1 | 45 -1 52 -1 45 -1 -1 -1"),
                "k...h...k...h...");
            case RUN -> new Tune(150,
                notes("72 72 79 -1 77 76 74 -1 | 72 -1 74 76 -1 74 72 -1 | 68 68 75 -1 74 72 70 -1 | 67 -1 70 72 74 -1 71 -1 |"
                    + "72 76 79 84 83 79 76 -1 | 77 -1 76 74 72 -1 74 -1 | 75 74 72 70 68 -1 70 72 | 71 -1 74 -1 79 -1 -1 -1"),
                notes("48 48 60 48 48 60 48 60 | 48 48 60 48 48 60 48 60 | 44 44 56 44 44 56 44 56 | 43 43 55 43 43 55 43 55 |"
                    + "48 48 60 48 48 60 48 60 | 41 41 53 41 41 53 41 53 | 44 44 56 44 46 46 58 46 | 43 43 55 43 43 55 47 50"),
                "k.h.s.h.k.h.s.hh");
            case BOSS -> new Tune(168,
                notes("69 -1 69 72 -1 69 75 74 | 69 -1 69 72 -1 76 75 72 | 65 -1 65 69 -1 65 72 71 | 64 -1 68 71 -1 74 76 -1 |"
                    + "81 79 76 75 74 72 69 -1 | 77 76 72 69 72 -1 74 75 | 76 -1 76 -1 75 -1 74 -1 | 73 74 75 76 -1 -1 -1 -1"),
                notes("45 45 57 45 45 57 45 57 | 45 45 57 45 45 57 45 57 | 41 41 53 41 41 53 41 53 | 40 40 52 40 40 52 44 47 |"
                    + "45 45 57 45 45 57 45 57 | 41 41 53 41 41 53 41 53 | 40 40 52 40 40 52 40 52 | 40 41 42 43 44 45 46 47"),
                "k.hsk.hsk.hskkhs");
        };
    }

    private static int[] notes(String text) {
        String[] parts = text.replace("|", " ").trim().split("\\s+");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) out[i] = Integer.parseInt(parts[i]);
        return out;
    }

    static float[] compose(Song song) {
        Tune t = tune(song);
        double eighth = 60.0 / t.bpm() / 2;
        int steps = t.lead().length;
        float[] out = new float[(int) (steps * eighth * RATE)];
        for (int i = 0; i < steps; i++) {
            int start = at(i * eighth);
            if (t.lead()[i] >= 0) {
                int len = 1;
                while (i + len < steps && t.lead()[i + len] < 0 && len < 4) len++;
                voice(out, start, eighth * len * 0.92, midi(t.lead()[i]), 0.16, true);
            }
            if (t.bass()[i] >= 0) voice(out, start, eighth * 0.9, midi(t.bass()[i]), 0.2, false);
            char d = t.drums().charAt(i % t.drums().length());
            if (d == 'k') kick(out, start);
            if (d == 's') noise(out, start, 0.09, 0.22, i, 0.4);
            if (d == 'h') noise(out, start, 0.03, 0.08, i * 7L, 0.05);
        }
        return out;
    }

    private static void voice(float[] out, int start, double seconds, double freq, double vol, boolean lead) {
        int n = (int) (seconds * RATE);
        double phase = 0;
        for (int i = 0; i < n && start + i < out.length; i++) {
            double t = i / (double) n;
            double vib = lead && t > 0.4 ? Math.sin(i / RATE * 2 * Math.PI * 5.5) * 0.006 : 0;
            phase += freq * (1 + vib) / RATE;
            double env = Math.min(1, i / (RATE * 0.005)) * (lead ? (1 - 0.5 * t) : (1 - t * 0.8));
            double s = lead ? square(phase, 0.25) * 0.7 + square(phase * 1.003, 0.5) * 0.3 : triangle(phase);
            out[start + i] += (float) (s * vol * env);
        }
    }

    private static void kick(float[] out, int start) {
        int n = at(0.12);
        double phase = 0;
        for (int i = 0; i < n && start + i < out.length; i++) {
            double t = i / (double) n;
            phase += (140 - 100 * t) / RATE;
            out[start + i] += (float) (Math.sin(phase * 2 * Math.PI) * 0.45 * (1 - t));
        }
    }

    private static byte[] toBytes(float[] samples) {
        byte[] out = new byte[samples.length * 2];
        for (int i = 0; i < samples.length; i++) {
            int v = (int) Math.max(-32767, Math.min(32767, samples[i] * 32767 * 0.9));
            out[i * 2] = (byte) v;
            out[i * 2 + 1] = (byte) (v >> 8);
        }
        return out;
    }
}
