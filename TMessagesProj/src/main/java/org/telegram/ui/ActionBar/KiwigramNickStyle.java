package org.telegram.ui.ActionBar;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.UserConfig;

/**
 * Per-account custom nickname styling engine for Kiwigram:
 * solid custom colors, 2/3-stop gradients, realistic soft drop shadow and unclipped neon bloom.
 * Applies consistently to your own nickname across Profile, Settings, Account Switcher, and Preview.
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

    private static String getAccountTag(int account) {
        try {
            long uid = UserConfig.getInstance(account).getClientUserId();
            return uid != 0 ? ("u" + uid) : ("a" + account);
        } catch (Throwable ignored) {
            return "a" + account;
        }
    }

    private static String accKey(String base) {
        return base + "_" + KiwigramThemeConfig.getCurrentAccountTag();
    }

    private static String accKeyFor(String base, int account) {
        return base + "_" + getAccountTag(account);
    }

    public static int getMode() {
        return getModeForAccount(UserConfig.selectedAccount);
    }

    public static int getModeForAccount(int account) {
        SharedPreferences p = getPrefs();
        if (p == null) return MODE_DEFAULT;
        int m = p.getInt(accKeyFor(KEY_MODE, account), MODE_DEFAULT);
        return Math.max(MODE_DEFAULT, Math.min(MODE_GRADIENT, m));
    }

    public static void setMode(int mode) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(accKey(KEY_MODE), Math.max(MODE_DEFAULT, Math.min(MODE_GRADIENT, mode))).apply();
        KiwigramThemeConfig.notifyThemeChanged();
    }

    public static int getSolidColor() {
        return getSolidColorForAccount(UserConfig.selectedAccount);
    }

    public static int getSolidColorForAccount(int account) {
        SharedPreferences p = getPrefs();
        return p != null ? p.getInt(accKeyFor(KEY_SOLID_COLOR, account), 0xFF64DD17) : 0xFF64DD17;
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
        return getGradientIndexForAccount(UserConfig.selectedAccount);
    }

    public static int getGradientIndexForAccount(int account) {
        SharedPreferences p = getPrefs();
        int idx = p != null ? p.getInt(accKeyFor(KEY_GRADIENT_IDX, account), 0) : 0;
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
        return getGlowModeForAccount(UserConfig.selectedAccount);
    }

    public static int getGlowModeForAccount(int account) {
        SharedPreferences p = getPrefs();
        if (p == null) return GLOW_NONE;
        return Math.max(GLOW_NONE, Math.min(GLOW_STRONG_NEON, p.getInt(accKeyFor(KEY_GLOW_MODE, account), GLOW_NONE)));
    }

    public static void setGlowMode(int glow) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(accKey(KEY_GLOW_MODE), Math.max(GLOW_NONE, Math.min(GLOW_STRONG_NEON, glow))).apply();
        KiwigramThemeConfig.notifyThemeChanged();
    }

    public static boolean isActive() {
        return isActiveForAccount(UserConfig.selectedAccount);
    }

    public static boolean isActiveForAccount(int account) {
        return getModeForAccount(account) != MODE_DEFAULT || getGlowModeForAccount(account) != GLOW_NONE;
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

    public static int getGlowColorForAccount(int account, int fallbackColor) {
        int m = getModeForAccount(account);
        if (m == MODE_GRADIENT) {
            int[] cols = GRADIENT_COLORS[getGradientIndexForAccount(account)];
            return ColorUtils.blendARGB(cols[0], cols[cols.length > 1 ? 1 : 0], 0.45f);
        } else if (m == MODE_SOLID) {
            return getSolidColorForAccount(account);
        }
        return fallbackColor != 0 ? fallbackColor : Theme.getColor(Theme.key_featuredStickers_addButton);
    }

    public static int getGlowColor(int fallbackColor) {
        return getGlowColorForAccount(UserConfig.selectedAccount, fallbackColor);
    }

    private static void disableParentClippingForGlow(View v) {
        if (v == null) return;
        // Hardware-accelerated rendering avoids LAYER_TYPE_SOFTWARE's hard rectangular bitmap cutoff!
        if (v.getLayerType() == View.LAYER_TYPE_SOFTWARE) {
            v.setLayerType(View.LAYER_TYPE_NONE, null);
        }
        ViewParent parent = v.getParent();
        for (int depth = 0; depth < 2 && parent instanceof ViewGroup; depth++) {
            ViewGroup vg = (ViewGroup) parent;
            vg.setClipChildren(false);
            vg.setClipToPadding(false);
            parent = vg.getParent();
        }
    }

    public static void applyToPaint(Paint paint, float textWidthPx, int fallbackColor) {
        applyToPaintForAccount(paint, UserConfig.selectedAccount, 0f, textWidthPx, fallbackColor);
    }

    public static void applyToPaintForAccount(Paint paint, int account, float textWidthPx, int fallbackColor) {
        applyToPaintForAccount(paint, account, 0f, textWidthPx, fallbackColor);
    }

    public static void applyToPaintForAccount(Paint paint, int account, float x0, float x1, int fallbackColor) {
        if (paint == null) return;
        int m = getModeForAccount(account);
        if (m == MODE_GRADIENT) {
            int[] cols = GRADIENT_COLORS[getGradientIndexForAccount(account)];
            float endX = Math.max(x0 + dp(32), x1);
            paint.setShader(new LinearGradient(x0, 0f, endX, 0f, cols, null, Shader.TileMode.CLAMP));
            paint.setColor(0xFFFFFFFF);
        } else if (m == MODE_SOLID) {
            paint.setShader(null);
            paint.setColor(getSolidColorForAccount(account));
        } else {
            paint.setShader(null);
            if (fallbackColor != 0) {
                paint.setColor(fallbackColor);
            }
        }

        int glow = getGlowModeForAccount(account);
        if (glow == GLOW_SHADOW) {
            paint.setShadowLayer(dp(3.2f), 0f, dp(1.5f), 0x66000000);
        } else if (glow == GLOW_NEON) {
            int gc = ColorUtils.setAlphaComponent(getGlowColorForAccount(account, fallbackColor), 165);
            paint.setShadowLayer(dp(9f), 0f, 0f, gc);
        } else if (glow == GLOW_STRONG_NEON) {
            int gc = ColorUtils.setAlphaComponent(getGlowColorForAccount(account, fallbackColor), 220);
            paint.setShadowLayer(dp(15f), 0f, 0f, gc);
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

    private static final int TAG_NICK_LAYOUT_HOOK = 0x5A3F1901;

    public static void applyToTextView(TextView tv, int fallbackColor) {
        applyToTextViewForAccount(tv, UserConfig.selectedAccount, fallbackColor);
    }

    public static void applyToTextViewForAccount(TextView tv, int account, int fallbackColor) {
        if (tv == null) return;
        if (!isActiveForAccount(account)) {
            clearFromPaint(tv.getPaint(), fallbackColor);
            tv.setTextColor(fallbackColor);
            tv.invalidate();
            return;
        }
        int m = getModeForAccount(account);
        // Set TextView's mCurTextColor FIRST so it never overwrites the gradient shader or solid color on draw!
        if (m == MODE_GRADIENT) {
            tv.setTextColor(0xFFFFFFFF);
        } else if (m == MODE_SOLID) {
            tv.setTextColor(getSolidColorForAccount(account));
        } else {
            tv.setTextColor(fallbackColor);
        }
        if (getGlowModeForAccount(account) != GLOW_NONE) {
            disableParentClippingForGlow(tv);
        }
        applyTextViewBoundsShader(tv, account, fallbackColor);
        Object existing = tv.getTag(TAG_NICK_LAYOUT_HOOK);
        if (existing instanceof int[]) {
            int[] state = (int[]) existing;
            state[0] = account;
            state[1] = fallbackColor;
        } else {
            final int[] state = new int[]{account, fallbackColor};
            tv.setTag(TAG_NICK_LAYOUT_HOOK, state);
            tv.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                if (v instanceof TextView) {
                    applyTextViewBoundsShader((TextView) v, state[0], state[1]);
                }
            });
        }
        tv.invalidate();
    }

    private static void applyTextViewBoundsShader(TextView tv, int account, int fallbackColor) {
        if (!isActiveForAccount(account)) {
            clearFromPaint(tv.getPaint(), fallbackColor);
            return;
        }
        float x0 = 0f;
        float x1;
        android.text.Layout layout = tv.getLayout();
        if (layout != null && layout.getLineCount() > 0) {
            x0 = layout.getLineLeft(0);
            x1 = layout.getLineRight(0);
        } else {
            CharSequence t = tv.getText();
            float textW = (t != null && t.length() > 0) ? tv.getPaint().measureText(t, 0, t.length()) : dp(120);
            int availW = tv.getWidth() - tv.getCompoundPaddingLeft() - tv.getCompoundPaddingRight();
            if (availW > textW && (tv.getGravity() & android.view.Gravity.HORIZONTAL_GRAVITY_MASK) == android.view.Gravity.CENTER_HORIZONTAL) {
                x0 = (availW - textW) * 0.5f;
            }
            x1 = x0 + textW;
        }
        applyToPaintForAccount(tv.getPaint(), account, x0, x1, fallbackColor);
    }

    public static void applyToSimpleTextView(SimpleTextView tv, int fallbackColor) {
        applyToSimpleTextViewForAccount(tv, UserConfig.selectedAccount, fallbackColor);
    }

    public static void applyToSimpleTextViewForAccount(SimpleTextView tv, int account, int fallbackColor) {
        if (tv == null) return;
        if (!isActiveForAccount(account)) {
            clearFromPaint(tv.getPaint(), fallbackColor);
            tv.invalidate();
            return;
        }
        if (getGlowModeForAccount(account) != GLOW_NONE) {
            disableParentClippingForGlow(tv);
        }
        float w = tv.getTextWidth();
        if (w <= 0) {
            CharSequence t = tv.getText();
            w = (t != null && t.length() > 0) ? tv.getPaint().measureText(t, 0, t.length()) : dp(140);
        }
        applyToPaintForAccount(tv.getPaint(), account, 0f, w, fallbackColor);
        Object existing = tv.getTag(TAG_NICK_LAYOUT_HOOK);
        if (existing instanceof int[]) {
            int[] state = (int[]) existing;
            state[0] = account;
            state[1] = fallbackColor;
        } else {
            final int[] state = new int[]{account, fallbackColor};
            tv.setTag(TAG_NICK_LAYOUT_HOOK, state);
            tv.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                if (v instanceof SimpleTextView && isActiveForAccount(state[0])) {
                    SimpleTextView stv = (SimpleTextView) v;
                    float tw = stv.getTextWidth();
                    if (tw > 0) {
                        applyToPaintForAccount(stv.getPaint(), state[0], 0f, tw, state[1]);
                        stv.invalidate();
                    }
                }
            });
        }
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
