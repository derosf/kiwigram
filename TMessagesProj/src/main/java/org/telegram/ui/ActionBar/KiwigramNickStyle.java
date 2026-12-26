package org.telegram.ui.ActionBar;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.widget.TextView;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.UserConfig;

/**
 * Per-account custom nickname styling engine for Kiwigram:
 * solid custom colors, 2/3-stop gradients, soft drop shadow and neon glow effects.
 * Applies STRICTLY to your own nickname on the active account (never to other users or chats).
 */
public final class KiwigramNickStyle {

    private static final String PREFS = "kiwigram_nick_style_prefs";

    public static final int MODE_DEFAULT = 0;
    public static final int MODE_SOLID = 1;
    public static final int MODE_GRADIENT = 2;

    public static final int GLOW_NONE = 0;
    public static final int GLOW_SHADOW = 1;
    public static final int GLOW_NEON = 2;
    public static final int GLOW_STRONG_NEON = 3;

    public static final String[] GRADIENT_NAMES = new String[]{
            "Киви Неон",
            "Киберпанк",
            "Закат",
            "Океан",
            "Золото",
            "Космос",
            "Радуга",
            "Огонь"
    };

    public static final int[][] GRADIENT_COLORS = new int[][]{
            { 0xFF76FF03, 0xFF00E676, 0xFF00BFA5 }, // Киви Неон
            { 0xFFFF0080, 0xFF7928CA, 0xFF00DFD8 }, // Киберпанк
            { 0xFFFF512F, 0xFFDD2476, 0xFFFFB75E }, // Закат
            { 0xFF00C6FF, 0xFF0072FF, 0xFF56CCF2 }, // Океан
            { 0xFFFFE000, 0xFFFF9800, 0xFFFFD54F }, // Золото
            { 0xFF8E2DE2, 0xFF4A00E0, 0xFFE040FB }, // Космос
            { 0xFFFF4B6E, 0xFFFFC107, 0xFF00E5FF }, // Радуга
            { 0xFFFF1744, 0xFFFF6D00, 0xFFFFEA00 }  // Огонь
    };

    private static final String KEY_MODE = "mode";
    private static final String KEY_SOLID_COLOR = "solid_color";
    private static final String KEY_GRADIENT_IDX = "gradient_idx";
    private static final String KEY_GLOW_MODE = "glow_mode";

    private KiwigramNickStyle() {}

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx != null ? ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE) : null;
    }

    private static String accKey(String base) {
        return base + "_" + KiwigramThemeConfig.getCurrentAccountTag();
    }

    public static int getMode() {
        SharedPreferences p = getPrefs();
        if (p == null) return MODE_DEFAULT;
        int m = p.getInt(accKey(KEY_MODE), MODE_DEFAULT);
        return Math.max(MODE_DEFAULT, Math.min(MODE_GRADIENT, m));
    }

    public static void setMode(int mode) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(accKey(KEY_MODE), Math.max(MODE_DEFAULT, Math.min(MODE_GRADIENT, mode))).apply();
        KiwigramThemeConfig.notifyThemeChanged();
    }

    public static int getSolidColor() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getInt(accKey(KEY_SOLID_COLOR), 0xFF64DD17) : 0xFF64DD17;
    }

    public static void setSolidColor(int color) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit()
                    .putInt(accKey(KEY_SOLID_COLOR), color | 0xFF000000)
                    .putInt(accKey(KEY_MODE), MODE_SOLID)
                    .apply();
        }
        KiwigramThemeConfig.notifyThemeChanged();
    }

    public static int getGradientIndex() {
        SharedPreferences p = getPrefs();
        int idx = p != null ? p.getInt(accKey(KEY_GRADIENT_IDX), 0) : 0;
        return Math.max(0, Math.min(GRADIENT_COLORS.length - 1, idx));
    }

    public static void setGradientIndex(int idx) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit()
                    .putInt(accKey(KEY_GRADIENT_IDX), Math.max(0, Math.min(GRADIENT_COLORS.length - 1, idx)))
                    .putInt(accKey(KEY_MODE), MODE_GRADIENT)
                    .apply();
        }
        KiwigramThemeConfig.notifyThemeChanged();
    }

    public static int getGlowMode() {
        SharedPreferences p = getPrefs();
        if (p == null) return GLOW_NONE;
        return Math.max(GLOW_NONE, Math.min(GLOW_STRONG_NEON, p.getInt(accKey(KEY_GLOW_MODE), GLOW_NONE)));
    }

    public static void setGlowMode(int glow) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(accKey(KEY_GLOW_MODE), Math.max(GLOW_NONE, Math.min(GLOW_STRONG_NEON, glow))).apply();
        KiwigramThemeConfig.notifyThemeChanged();
    }

    public static boolean isActive() {
        return getMode() != MODE_DEFAULT || getGlowMode() != GLOW_NONE;
    }

    public static String getSummary() {
        int m = getMode();
        int g = getGlowMode();
        String base;
        if (m == MODE_GRADIENT) base = GRADIENT_NAMES[getGradientIndex()];
        else if (m == MODE_SOLID) base = KiwigramThemeConfig.toHex(getSolidColor());
        else base = "По умолчанию";
        if (g == GLOW_SHADOW) return base + " • Тень";
        if (g == GLOW_NEON) return base + " • Неон";
        if (g == GLOW_STRONG_NEON) return base + " • Яркий неон";
        return base;
    }

    public static int getGlowColor(int fallbackColor) {
        int m = getMode();
        if (m == MODE_GRADIENT) {
            return GRADIENT_COLORS[getGradientIndex()][0];
        } else if (m == MODE_SOLID) {
            return getSolidColor();
        }
        return fallbackColor != 0 ? fallbackColor : Theme.getColor(Theme.key_featuredStickers_addButton);
    }

    public static void applyToPaint(Paint paint, float textWidthPx, int fallbackColor) {
        if (paint == null) return;
        int m = getMode();
        if (m == MODE_GRADIENT) {
            int[] cols = GRADIENT_COLORS[getGradientIndex()];
            float w = Math.max(dp(48), textWidthPx);
            paint.setShader(new LinearGradient(0f, 0f, w, 0f, cols, null, Shader.TileMode.CLAMP));
            paint.setColor(0xFFFFFFFF);
        } else if (m == MODE_SOLID) {
            paint.setShader(null);
            paint.setColor(getSolidColor());
        } else {
            paint.setShader(null);
            if (fallbackColor != 0) {
                paint.setColor(fallbackColor);
            }
        }

        int glow = getGlowMode();
        if (glow == GLOW_SHADOW) {
            paint.setShadowLayer(dp(3.5f), 0f, dp(1.5f), 0x88000000);
        } else if (glow == GLOW_NEON) {
            int gc = (getGlowColor(fallbackColor) & 0x00FFFFFF) | 0xBB000000;
            paint.setShadowLayer(dp(6f), 0f, 0f, gc);
        } else if (glow == GLOW_STRONG_NEON) {
            int gc = (getGlowColor(fallbackColor) & 0x00FFFFFF) | 0xEE000000;
            paint.setShadowLayer(dp(11f), 0f, 0f, gc);
        } else {
            paint.clearShadowLayer();
        }
    }

    public static void clearFromPaint(Paint paint, int normalColor) {
        if (paint == null) return;
        paint.setShader(null);
        paint.clearShadowLayer();
        if (normalColor != 0) {
            paint.setColor(normalColor);
        }
    }

    public static void applyToTextView(TextView tv, int fallbackColor) {
        if (tv == null) return;
        if (!isActive()) {
            clearFromPaint(tv.getPaint(), fallbackColor);
            tv.setTextColor(fallbackColor);
            tv.invalidate();
            return;
        }
        CharSequence t = tv.getText();
        float w = (t != null && t.length() > 0) ? tv.getPaint().measureText(t, 0, t.length()) : dp(120);
        applyToPaint(tv.getPaint(), w, fallbackColor);
        if (getMode() == MODE_SOLID) {
            tv.setTextColor(getSolidColor());
        } else if (getMode() == MODE_DEFAULT) {
            tv.setTextColor(fallbackColor);
        }
        tv.invalidate();
    }

    public static void applyToSimpleTextView(SimpleTextView tv, int fallbackColor) {
        if (tv == null) return;
        if (!isActive()) {
            clearFromPaint(tv.getPaint(), fallbackColor);
            tv.invalidate();
            return;
        }
        float w = tv.getTextWidth();
        if (w <= 0) {
            CharSequence t = tv.getText();
            w = (t != null && t.length() > 0) ? tv.getPaint().measureText(t, 0, t.length()) : dp(140);
        }
        applyToPaint(tv.getPaint(), w, fallbackColor);
        tv.invalidate();
    }

    /** Resets nickname style ONLY for the currently active account. */
    public static void reset() {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit()
                    .remove(accKey(KEY_MODE))
                    .remove(accKey(KEY_SOLID_COLOR))
                    .remove(accKey(KEY_GRADIENT_IDX))
                    .remove(accKey(KEY_GLOW_MODE))
                    .apply();
        }
        KiwigramThemeConfig.notifyThemeChanged();
    }
}
