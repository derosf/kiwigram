package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.audiofx.BassBoost;
import android.media.audiofx.Equalizer;
import android.media.audiofx.LoudnessEnhancer;
import android.media.audiofx.PresetReverb;
import android.os.Build;

import org.telegram.ui.Components.VideoPlayer;

/**
 * Kiwigram Audio FX Engine:
 * - Vibe modes via ExoPlayer native speed + pitch (Slowed + Reverb, Soft Slowed, Nightcore, Concert Hall)
 * - 5-band Equalizer with presets + custom sliders
 * - Bass Boost (0..100%)
 * Safely bound to ExoPlayer's audioSessionId and automatically bypassed for voice notes.
 */
public final class KiwigramAudioFxEngine {

    public static final int VIBE_NORMAL = 0;
    public static final int VIBE_SLOWED_REVERB = 1;
    public static final int VIBE_SOFT_SLOWED = 2;
    public static final int VIBE_SPED_UP = 3;
    public static final int VIBE_SPED_UP_REVERB = 4;
    public static final int VIBE_NIGHTCORE = 5;
    public static final int VIBE_CONCERT = 6;
    public static final int VIBE_COUNT = 7;

    public static final String[] VIBE_NAMES = new String[]{
            "Обычный",
            "Slowed + Reverb",
            "Мягкий Slowed",
            "Sped Up",
            "Sped Up + Reverb",
            "Nightcore",
            "Концертный зал"
    };

    public static final int EQ_FLAT = 0;
    public static final int EQ_BASS = 1;
    public static final int EQ_POP = 2;
    public static final int EQ_ROCK = 3;
    public static final int EQ_ELECTRO = 4;
    public static final int EQ_VOCAL = 5;
    public static final int EQ_CUSTOM = 6;

    public static final String[] EQ_PRESET_NAMES = new String[]{
            "Обычный", "Бас", "Поп", "Рок", "Электро", "Вокал"
    };

    public static final String[] BAND_LABELS = new String[]{
            "60 Гц", "230 Гц", "910 Гц", "3.6 кГц", "14 кГц"
    };

    // Normalized -100..+100 per band
    private static final int[][] EQ_PRESET_BANDS = new int[][]{
            {0, 0, 0, 0, 0},         // Flat
            {100, 72, -14, 12, 26},  // Heavy Bass
            {-12, 28, 52, 34, -8},   // Pop
            {55, 24, -18, 36, 64},   // Rock
            {78, 42, -6, 42, 60},    // Electro
            {-24, 10, 64, 46, 16}    // Vocal
    };

    private static final String PREFS = "kiwigram_audio_fx";
    private static final String KEY_VIBE = "vibe_mode";
    private static final String KEY_EQ_ENABLED = "eq_enabled";
    private static final String KEY_EQ_PRESET = "eq_preset";
    private static final String KEY_BASS_BOOST = "bass_boost";
    private static final String KEY_VINYL_MODE = "vinyl_mode";
    private static final String KEY_BAND_PREFIX = "eq_band_";

    private static boolean loaded = false;
    private static int vibeMode = VIBE_NORMAL;
    private static boolean eqEnabled = false;
    private static int eqPreset = EQ_FLAT;
    private static int bassBoost = 0; // 0..100
    private static boolean vinylMode = false;
    private static final int[] eqBands = new int[]{0, 0, 0, 0, 0};

    private static int attachedSessionId = 0;
    private static Equalizer equalizer;
    private static BassBoost bassBoostFx;
    private static PresetReverb reverbFx;
    private static LoudnessEnhancer loudnessFx;

    private KiwigramAudioFxEngine() {}

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx != null ? ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE) : null;
    }

    public static void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        SharedPreferences p = getPrefs();
        if (p == null) return;
        vibeMode = Math.max(0, Math.min(VIBE_COUNT - 1, p.getInt(KEY_VIBE, VIBE_NORMAL)));
        eqEnabled = p.getBoolean(KEY_EQ_ENABLED, false);
        eqPreset = Math.max(0, Math.min(EQ_CUSTOM, p.getInt(KEY_EQ_PRESET, EQ_FLAT)));
        bassBoost = Math.max(0, Math.min(100, p.getInt(KEY_BASS_BOOST, 0)));
        vinylMode = p.getBoolean(KEY_VINYL_MODE, false);
        for (int i = 0; i < 5; i++) {
            eqBands[i] = Math.max(-100, Math.min(100, p.getInt(KEY_BAND_PREFIX + i, 0)));
        }
    }

    public static int getVibeMode() {
        ensureLoaded();
        return vibeMode;
    }

    public static void setVibeMode(int mode) {
        ensureLoaded();
        vibeMode = Math.max(0, Math.min(VIBE_COUNT - 1, mode));
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(KEY_VIBE, vibeMode).apply();
        MediaController.getInstance().applyKiwigramAudioFx();
    }

    public static boolean isEqEnabled() {
        ensureLoaded();
        return eqEnabled;
    }

    public static void setEqEnabled(boolean enabled) {
        ensureLoaded();
        eqEnabled = enabled;
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_EQ_ENABLED, eqEnabled).apply();
        MediaController.getInstance().applyKiwigramAudioFx();
    }

    public static int getEqPreset() {
        ensureLoaded();
        return eqPreset;
    }

    public static void setEqPreset(int preset) {
        ensureLoaded();
        eqPreset = Math.max(0, Math.min(EQ_CUSTOM, preset));
        if (eqPreset < EQ_PRESET_BANDS.length) {
            System.arraycopy(EQ_PRESET_BANDS[eqPreset], 0, eqBands, 0, 5);
            eqEnabled = (eqPreset != EQ_FLAT);
        }
        SharedPreferences p = getPrefs();
        if (p != null) {
            SharedPreferences.Editor e = p.edit()
                    .putInt(KEY_EQ_PRESET, eqPreset)
                    .putBoolean(KEY_EQ_ENABLED, eqEnabled);
            for (int i = 0; i < 5; i++) {
                e.putInt(KEY_BAND_PREFIX + i, eqBands[i]);
            }
            e.apply();
        }
        MediaController.getInstance().applyKiwigramAudioFx();
    }

    public static int getBandValue(int index) {
        ensureLoaded();
        if (index < 0 || index >= 5) return 0;
        return eqBands[index];
    }

    public static void setBandValue(int index, int value) {
        ensureLoaded();
        if (index < 0 || index >= 5) return;
        eqBands[index] = Math.max(-100, Math.min(100, value));
        eqPreset = EQ_CUSTOM;
        eqEnabled = true;
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit()
                    .putInt(KEY_BAND_PREFIX + index, eqBands[index])
                    .putInt(KEY_EQ_PRESET, eqPreset)
                    .putBoolean(KEY_EQ_ENABLED, true)
                    .apply();
        }
        MediaController.getInstance().applyKiwigramAudioFx();
    }

    public static int getBassBoost() {
        ensureLoaded();
        return bassBoost;
    }

    public static void setBassBoost(int value) {
        ensureLoaded();
        bassBoost = Math.max(0, Math.min(100, value));
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(KEY_BASS_BOOST, bassBoost).apply();
        MediaController.getInstance().applyKiwigramAudioFx();
    }

    public static boolean isVinylMode() {
        ensureLoaded();
        return vinylMode;
    }

    public static void setVinylMode(boolean enabled) {
        ensureLoaded();
        vinylMode = enabled;
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_VINYL_MODE, vinylMode).apply();
    }

    public static boolean isAnyEffectActive() {
        ensureLoaded();
        return vibeMode != VIBE_NORMAL || eqEnabled || bassBoost > 0;
    }

    public static void resetAll() {
        ensureLoaded();
        vibeMode = VIBE_NORMAL;
        eqEnabled = false;
        eqPreset = EQ_FLAT;
        bassBoost = 0;
        for (int i = 0; i < 5; i++) eqBands[i] = 0;
        SharedPreferences p = getPrefs();
        if (p != null) {
            SharedPreferences.Editor e = p.edit()
                    .putInt(KEY_VIBE, VIBE_NORMAL)
                    .putBoolean(KEY_EQ_ENABLED, false)
                    .putInt(KEY_EQ_PRESET, EQ_FLAT)
                    .putInt(KEY_BASS_BOOST, 0);
            for (int i = 0; i < 5; i++) e.putInt(KEY_BAND_PREFIX + i, 0);
            e.apply();
        }
        MediaController.getInstance().applyKiwigramAudioFx();
    }

    public static float getVibeSpeed() {
        ensureLoaded();
        switch (vibeMode) {
            case VIBE_SLOWED_REVERB: return 0.85f;
            case VIBE_SOFT_SLOWED: return 0.92f;
            case VIBE_SPED_UP:
            case VIBE_SPED_UP_REVERB: return 1.15f;
            case VIBE_NIGHTCORE: return 1.24f;
            default: return 1.0f;
        }
    }

    public static float getVibePitch() {
        ensureLoaded();
        switch (vibeMode) {
            case VIBE_SLOWED_REVERB: return 0.85f;
            case VIBE_SOFT_SLOWED: return 0.92f;
            case VIBE_SPED_UP:
            case VIBE_SPED_UP_REVERB: return 1.12f;
            case VIBE_NIGHTCORE: return 1.22f;
            default: return 1.0f;
        }
    }

    private static short getVibeReverbPreset() {
        switch (vibeMode) {
            case VIBE_SLOWED_REVERB:
            case VIBE_CONCERT:
                return PresetReverb.PRESET_LARGEHALL;
            case VIBE_SOFT_SLOWED:
            case VIBE_SPED_UP_REVERB:
                return PresetReverb.PRESET_MEDIUMROOM;
            default:
                return PresetReverb.PRESET_NONE;
        }
    }

    /**
     * Attaches and applies all active audio effects to the currently playing music VideoPlayer.
     */
    public static void applyToMusicPlayer(VideoPlayer vp, float defaultMusicSpeed) {
        ensureLoaded();
        if (vp == null) return;
        try {
            if (vibeMode != VIBE_NORMAL) {
                vp.setPlaybackSpeedAndPitch(getVibeSpeed(), getVibePitch());
            } else {
                float sp = Math.round(defaultMusicSpeed * 10f) / 10f;
                if (sp <= 0.1f) sp = 1.0f;
                vp.setPlaybackSpeedAndPitch(sp, 1.0f);
            }
        } catch (Throwable ignored) {}

        int sessionId = vp.getAudioSessionId();
        if (sessionId == 0) {
            return;
        }
        boolean needsFx = eqEnabled || bassBoost > 0 || getVibeReverbPreset() != PresetReverb.PRESET_NONE;
        if (!needsFx && attachedSessionId == 0) {
            return;
        }
        ensureEffectsForSession(sessionId);
        applyHardwareEffects(true);
    }

    /**
     * Disables music audio effects when playing voice messages so voices sound natural.
     */
    public static void bypassForVoice() {
        applyHardwareEffects(false);
    }

    public static void releaseEffects() {
        attachedSessionId = 0;
        try {
            if (equalizer != null) {
                equalizer.setEnabled(false);
                equalizer.release();
            }
        } catch (Throwable ignored) {}
        equalizer = null;
        try {
            if (bassBoostFx != null) {
                bassBoostFx.setEnabled(false);
                bassBoostFx.release();
            }
        } catch (Throwable ignored) {}
        bassBoostFx = null;
        try {
            if (reverbFx != null) {
                reverbFx.setEnabled(false);
                reverbFx.release();
            }
        } catch (Throwable ignored) {}
        reverbFx = null;
        try {
            if (loudnessFx != null) {
                loudnessFx.setEnabled(false);
                loudnessFx.release();
            }
        } catch (Throwable ignored) {}
        loudnessFx = null;
    }

    private static void ensureEffectsForSession(int sessionId) {
        if (sessionId == 0) return;
        if (attachedSessionId != sessionId) {
            releaseEffects();
            attachedSessionId = sessionId;
        }
        if (equalizer == null && (eqEnabled || bassBoost > 0)) {
            try {
                equalizer = new Equalizer(0, sessionId);
            } catch (Throwable ignored) {
                equalizer = null;
            }
        }
        if (bassBoostFx == null && bassBoost > 0) {
            try {
                bassBoostFx = new BassBoost(0, sessionId);
            } catch (Throwable ignored) {
                bassBoostFx = null;
            }
        }
        if (loudnessFx == null && bassBoost > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            try {
                loudnessFx = new LoudnessEnhancer(sessionId);
            } catch (Throwable ignored) {
                loudnessFx = null;
            }
        }
        if (reverbFx == null && getVibeReverbPreset() != PresetReverb.PRESET_NONE) {
            try {
                reverbFx = new PresetReverb(0, sessionId);
            } catch (Throwable ignored) {
                reverbFx = null;
            }
        }
    }

    private static void applyHardwareEffects(boolean allowMusicFx) {
        try {
            if (equalizer != null) {
                boolean on = allowMusicFx && (eqEnabled || bassBoost > 0);
                equalizer.setEnabled(on);
                if (on) {
                    short numBands = equalizer.getNumberOfBands();
                    short[] range = equalizer.getBandLevelRange();
                    short minLvl = range != null && range.length >= 2 ? range[0] : -1500;
                    short maxLvl = range != null && range.length >= 2 ? range[1] : 1500;
                    // Extra sub-bass + punch shelf when Bass Boost is active so bass truly thumps
                    final int[] bassCurve = new int[]{
                            Math.round(bassBoost * 1.00f),
                            Math.round(bassBoost * 0.72f),
                            -Math.round(bassBoost * 0.16f),
                            -Math.round(bassBoost * 0.08f),
                            Math.round(bassBoost * 0.12f)
                    };
                    for (short b = 0; b < numBands; b++) {
                        int mappedIdx = numBands <= 1 ? 0 : Math.min(4, Math.round(b * 4f / (numBands - 1)));
                        int norm = (eqEnabled ? eqBands[mappedIdx] : 0) + (bassBoost > 0 ? bassCurve[mappedIdx] : 0);
                        norm = Math.max(-100, Math.min(100, norm));
                        short lvl = norm >= 0
                                ? (short) Math.round(norm / 100f * maxLvl)
                                : (short) Math.round(-norm / 100f * minLvl);
                        equalizer.setBandLevel(b, lvl);
                    }
                }
            }
        } catch (Throwable ignored) {}

        try {
            if (bassBoostFx != null) {
                boolean on = allowMusicFx && bassBoost > 0;
                bassBoostFx.setEnabled(on);
                if (on && bassBoostFx.getStrengthSupported()) {
                    short strength = (short) Math.max(0, Math.min(1000, bassBoost * 10));
                    bassBoostFx.setStrength(strength);
                }
            }
        } catch (Throwable ignored) {}

        try {
            if (loudnessFx != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                boolean on = allowMusicFx && bassBoost > 0;
                if (on) {
                    // Up to +6.5 dB punchy headroom boost proportional to Bass Boost slider
                    loudnessFx.setTargetGain(Math.round(bassBoost * 6.5f));
                }
                loudnessFx.setEnabled(on);
            }
        } catch (Throwable ignored) {}

        try {
            if (reverbFx != null) {
                short preset = allowMusicFx ? getVibeReverbPreset() : PresetReverb.PRESET_NONE;
                boolean on = preset != PresetReverb.PRESET_NONE;
                if (on) {
                    reverbFx.setPreset(preset);
                }
                reverbFx.setEnabled(on);
            }
        } catch (Throwable ignored) {}
    }
}
