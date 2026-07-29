package game.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * Plays short synthesized sine-wave tones. There are no audio assets in this
 * project, so tones are generated on the fly instead of loaded from a file -
 * no licensing questions, no new dependency beyond the JDK's own
 * {@code javax.sound.sampled}.
 */
final class ToneSynthesizer {

    private static final float SAMPLE_RATE = 44100f;

    /** Fires the tone on its own daemon thread so callers (e.g. an EventBus handler) never block. */
    void playAsync(int freqHz, int durationMs) {
        Thread t = new Thread(() -> playSync(freqHz, durationMs), "tone-synth");
        t.setDaemon(true);
        t.start();
    }

    private void playSync(int freqHz, int durationMs) {
        try {
            AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
            byte[] pcm = generateSineWave(freqHz, durationMs);
            try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
                line.open(format);
                line.start();
                line.write(pcm, 0, pcm.length);
                line.drain();
            }
        } catch (Exception e) {
            // Best-effort: a missing/unavailable audio device should never crash the game.
        }
    }

    private byte[] generateSineWave(int freqHz, int durationMs) {
        int sampleCount = (int) (SAMPLE_RATE * durationMs / 1000.0);
        byte[] pcm = new byte[sampleCount * 2];
        for (int i = 0; i < sampleCount; i++) {
            double angle = 2.0 * Math.PI * i * freqHz / SAMPLE_RATE;
            double envelope = Math.min(1.0, Math.min(i, sampleCount - i) / (SAMPLE_RATE * 0.01));
            short sample = (short) (Math.sin(angle) * envelope * Short.MAX_VALUE * 0.6);
            pcm[2 * i] = (byte) (sample & 0xFF);
            pcm[2 * i + 1] = (byte) ((sample >> 8) & 0xFF);
        }
        return pcm;
    }
}
