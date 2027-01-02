package org.telegram.ui.ActionBar;

import android.graphics.Color;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.R;

/**
 * Google Pixel OS (Android 15/16 Material 3 Expressive) Settings palette and icon styling.
 * Maps settings categories to harmonious Light & Dark circular icon container/glyph color pairs.
 */
public final class PixelSettingsStyle {

    private PixelSettingsStyle() {}

    // Curated Pixel OS Settings circular badge palette: { lightBg, lightGlyph, darkBg, darkGlyph }
    private static final int[][] PALETTE = new int[][] {
            { 0xFF1A73E8, 0xFFFFFFFF, 0xFF1D3E6E, 0xFFA8C7FA }, // 0: Google Blue
            { 0xFF1E8E3E, 0xFFFFFFFF, 0xFF194227, 0xFF81C995 }, // 1: Emerald Green
            { 0xFFE37400, 0xFFFFFFFF, 0xFF4F3014, 0xFFFCC934 }, // 2: Warm Orange
            { 0xFFD93025, 0xFFFFFFFF, 0xFF532224, 0xFFF28B82 }, // 3: Coral Red
            { 0xFF8430CE, 0xFFFFFFFF, 0xFF3E245E, 0xFFD7AEFB }, // 4: Royal Purple
            { 0xFF00897B, 0xFFFFFFFF, 0xFF11403C, 0xFF78D9EC }, // 5: Deep Teal
            { 0xFF0097A7, 0xFFFFFFFF, 0xFF123F4D, 0xFF80DEEA }, // 6: Sky Cyan
            { 0xFF558B2F, 0xFFFFFFFF, 0xFF2B411C, 0xFFC5E1A5 }, // 7: Olive / Kiwi Lime
            { 0xFFD81B60, 0xFFFFFFFF, 0xFF521E36, 0xFFF48FB1 }, // 8: Berry Pink
            { 0xFFEA8600, 0xFFFFFFFF, 0xFF4E3712, 0xFFFDD663 }, // 9: Golden Amber
    };

    private static final int IDX_BLUE = 0;
    private static final int IDX_GREEN = 1;
    private static final int IDX_ORANGE = 2;
    private static final int IDX_RED = 3;
    private static final int IDX_PURPLE = 4;
    private static final int IDX_TEAL = 5;
    private static final int IDX_CYAN = 6;
    private static final int IDX_LIME = 7;
    private static final int IDX_PINK = 8;
    private static final int IDX_AMBER = 9;

    /**
     * Returns { circleBgColor, glyphTintColor } in authentic Pixel OS Settings style.
     */
    public static int[] getIconColors(int resId, int hintColor, boolean isDark, int fallbackAccent) {
        // Nothing OS Design (Beta): monochrome matte circles with Nothing Red accent on primary categories
        if (KiwigramThemeConfig.isNothingDesign()) {
            boolean redAccent = resId == R.drawable.ms_settings_account
                    || resId == R.drawable.ms_settings_notifications
                    || resId == R.drawable.ms_kiwi_palette
                    || resId == R.drawable.ms_kiwi_tune
                    || resId == R.drawable.ms_settings_premium;
            if (redAccent) {
                return new int[]{ KiwigramThemeConfig.NOTHING_RED, 0xFFFFFFFF };
            }
            return isDark ? new int[]{ 0xFF242424, 0xFFFFFFFF } : new int[]{ 0xFF181818, 0xFFFFFFFF };
        }
        int idx = mapKnownIcon(resId);
        if (idx >= 0) {
            return pair(idx, isDark);
        }
        if (hintColor != 0) {
            return pairFromHintColor(hintColor, isDark);
        }
        if (resId != 0) {
            int hash = Math.abs(resId * 0x9E3779B1);
            // Keep sub-settings clean & balanced across Google Pixel's core colors
            int bucket = hash % 8;
            return pair(bucket, isDark);
        }
        return pairFromHintColor(fallbackAccent != 0 ? fallbackAccent : 0xFF1A73E8, isDark);
    }

    private static int[] pair(int idx, boolean isDark) {
        int[] p = PALETTE[Math.max(0, Math.min(PALETTE.length - 1, idx))];
        return isDark ? new int[]{ p[2], p[3] } : new int[]{ p[0], p[1] };
    }

    private static int[] pairFromHintColor(int hintColor, boolean isDark) {
        int opaque = hintColor | 0xFF000000;
        float[] hsv = new float[3];
        Color.colorToHSV(opaque, hsv);
        if (isDark) {
            float[] bgHsv = new float[]{ hsv[0], Math.min(0.62f, Math.max(0.32f, hsv[1] * 0.72f)), 0.32f };
            float[] fgHsv = new float[]{ hsv[0], Math.min(0.45f, Math.max(0.24f, hsv[1] * 0.45f)), 0.96f };
            return new int[]{ Color.HSVToColor(255, bgHsv), Color.HSVToColor(255, fgHsv) };
        } else {
            float[] bgHsv = new float[]{ hsv[0], Math.min(0.86f, Math.max(0.62f, hsv[1])), Math.min(0.88f, Math.max(0.55f, hsv[2] * 0.92f)) };
            int bg = Color.HSVToColor(255, bgHsv);
            int fg = ColorUtils.calculateLuminance(bg) > 0.56 ? 0xFF1A1C1E : 0xFFFFFFFF;
            return new int[]{ bg, fg };
        }
    }

    private static int mapKnownIcon(int resId) {
        if (resId == 0) return -1;
        // Main Telegram Settings (Material Symbols)
        if (resId == R.drawable.ms_settings_account) return IDX_BLUE;
        if (resId == R.drawable.ms_settings_chat) return IDX_ORANGE;
        if (resId == R.drawable.ms_settings_privacy) return IDX_GREEN;
        if (resId == R.drawable.ms_settings_notifications) return IDX_RED;
        if (resId == R.drawable.ms_settings_data) return IDX_CYAN;
        if (resId == R.drawable.ms_settings_folders) return IDX_BLUE;
        if (resId == R.drawable.ms_settings_devices) return IDX_TEAL;
        if (resId == R.drawable.ms_settings_power) return IDX_LIME;
        if (resId == R.drawable.ms_settings_language) return IDX_PURPLE;
        if (resId == R.drawable.ms_settings_premium || resId == R.drawable.settings_premium) return IDX_PURPLE;
        if (resId == R.drawable.ms_settings_stars || resId == R.drawable.settings_stars) return IDX_AMBER;
        if (resId == R.drawable.ms_settings_business) return IDX_PINK;
        if (resId == R.drawable.ms_settings_gift) return IDX_ORANGE;
        if (resId == R.drawable.ms_settings_help) return IDX_AMBER;
        if (resId == R.drawable.ms_settings_faq) return IDX_CYAN;
        if (resId == R.drawable.ms_settings_features) return IDX_PURPLE;
        if (resId == R.drawable.ms_settings_policy) return IDX_GREEN;

        // Sub-settings Telegram icons (Notifications, Privacy, Data, Accounts)
        if (resId == R.drawable.msg_openprofile) return IDX_BLUE;
        if (resId == R.drawable.msg_groups) return IDX_ORANGE;
        if (resId == R.drawable.msg_channel) return IDX_CYAN;
        if (resId == R.drawable.msg_menu_stories) return IDX_PURPLE;
        if (resId == R.drawable.msg_reactions) return IDX_PINK;
        if (resId == R.drawable.msg2_autodelete) return IDX_ORANGE;
        if (resId == R.drawable.msg2_devices) return IDX_TEAL;
        if (resId == R.drawable.msg2_email) return IDX_BLUE;
        if (resId == R.drawable.msg2_secret) return IDX_GREEN;
        if (resId == R.drawable.msg2_permissions) return IDX_PURPLE;
        if (resId == R.drawable.msg_addbot) return IDX_GREEN;
        if (resId == R.drawable.msg_filled_storageusage) return IDX_BLUE;
        if (resId == R.drawable.msg_filled_datausage) return IDX_GREEN;
        if (resId == R.drawable.msg_filled_sdcard) return IDX_AMBER;

        // Kiwigram Settings (Material Symbols)
        if (resId == R.drawable.ms_kiwi_palette) return IDX_PINK;
        if (resId == R.drawable.ms_kiwi_bottom_bar) return IDX_TEAL;
        if (resId == R.drawable.ms_kiwi_app_icon) return IDX_LIME;
        if (resId == R.drawable.ms_kiwi_transparency) return IDX_CYAN;
        if (resId == R.drawable.ms_kiwi_tune) return IDX_BLUE;
        if (resId == R.drawable.ms_kiwi_autoreply) return IDX_GREEN;
        if (resId == R.drawable.ms_kiwi_deleted) return IDX_RED;
        if (resId == R.drawable.ms_kiwi_games) return IDX_ORANGE;
        return -1;
    }
}
