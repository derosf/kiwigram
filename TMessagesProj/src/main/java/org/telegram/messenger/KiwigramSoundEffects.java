package org.telegram.messenger;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

/**
 * Synthesizes crisp, ultra-short PCM message sound cues (#22) without extra asset bloat:
 * Silent / Soft Click / Kiwi Pop / Pixel Tone.
 */
public final class KiwigramSoundEffects {

    private KiwigramSoundEffects() {}

    /**
     * Returns true if Kiwigram handled (or silenced) the sound, false to let Telegram play its default sound.
     */
    public static boolean playIfCustom(boolean outgoing) {
        int style = KiwigramFeaturesConfig.getMessageSoundStyle();
        if (style == KiwigramFeaturesConfig.SOUND_DEFAULT) {
            return false;
        }
        if (style == KiwigramFeaturesConfig.SOUND_SILENT) {
            return true;
        }
        Utilities.globalQueue.postRunnable(() -> {
            try {
                playSynthesized(style, outgoing);
            } catch (Throwable ignored) {}
        });
        return true;
    }

    public static void playPreview(int style) {
        if (style == KiwigramFeaturesConfig.SOUND_SILENT || style == KiwigramFeaturesConfig.SOUND_DEFAULT) {
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            try {
                playSynthesized(style, true);
            } catch (Throwable ignored) {}
        });
    }

    private static void playSynthesized(int style, boolean outgoing) {
        final int sampleRate = 24000;
        final int durationMs;
        final double fStart;
        final double fEnd;
        final double gain;

        switch (style) {
            case KiwigramFeaturesConfig.SOUND_SOFT_CLICK:
                durationMs = 28;
                fStart = outgoing ? 980.0 : 720.0;
                fEnd = outgoing ? 620.0 : 520.0;
                gain = 0.22;
                break;
            case KiwigramFeaturesConfig.SOUND_KIWI_POP:
                durationMs = 75;
                fStart = outgoing ? 460.0 : 620.0;
                fEnd = outgoing ? 1020.0 : 880.0;
                gain = 0.30;
                break;
            case KiwigramFeaturesConfig.SOUND_PIXEL_TONE:
            default:
                durationMs = 95;
                fStart = outgoing ? 660.0 : 523.25;
                fEnd = outgoing ? 880.0 : 659.25;
                gain = 0.26;
                break;
        }

        int numSamples = (sampleRate * durationMs) / 1000;
        short[] pcm = new short[numSamples];
        double phase = 0.0;
        for (int i = 0; i < numSamples; i++) {
            double t = i / (double) numSamples;
            double freq = fStart + (fEnd - fStart) * t;
            double env = Math.sin(Math.PI * t) * Math.exp(-2.8 * t);
            phase += 2.0 * Math.PI * freq / sampleRate;
            double sample = Math.sin(phase) * env * gain;
            pcm[i] = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, (int) (sample * 32767.0)));
        }

        int minBuf = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
        int bufSize = Math.max(minBuf, pcm.length * 2);
        AudioTrack track = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                .setAudioFormat(new AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build())
                .setBufferSizeInBytes(bufSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build();
        track.write(pcm, 0, pcm.length);
        track.play();
        try {
            Thread.sleep(durationMs + 40);
        } catch (InterruptedException ignored) {}
        track.stop();
        track.release();
    }
}
