package org.telegram.ui.ActionBar;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.NotificationCenter;

/**
 * Persists and supplies Kiwigram Material You dynamic wallpaper color,
 * Komet-style AMOLED pure black dark mode, auto theme accent sync,
 * custom accent, message bubble/text colors, and bubble tail toggle.
 */
public class KiwigramThemeConfig {

    private static final String PREFS_NAME = "kiwigram_theme_prefs";
    private static final String KEY_ACCENT = "accent_color";
    private static final String KEY_OUT_BUBBLE = "out_bubble_color";
    private static final String KEY_IN_BUBBLE = "in_bubble_color";
    private static final String KEY_OUT_TEXT = "out_text_color";
    private static final String KEY_IN_TEXT = "in_text_color";
    private static final String KEY_HIDE_TAIL = "hide_message_tail";
    private static final String KEY_AUTO_ACCENT = "auto_theme_accent";
    private static final String KEY_WALLPAPER_COLORS = "use_wallpaper_colors";
    private static final String KEY_AMOLED_DARK = "amoled_dark_mode";
    private static final String KEY_CLASSIC_SETTINGS = "classic_settings_layout";
    private static final String KEY_BLUR_MODE = "blur_mode";
    private static final String KEY_TRANSPARENCY = "surface_transparency";

    public static final int BLUR_MODE_NONE = 0;
    public static final int BLUR_MODE_BLUR = 1;
    public static final int BLUR_MODE_LIQUID_GLASS = 2;

    public static final int DEFAULT_ACCENT = 0xFF4F8A24;

    private static boolean loaded = false;
    private static boolean hasAnyOverride = false;
    private static boolean hideMessageTail = false;
    private static boolean autoThemeAccent = true;
    private static boolean useWallpaperColors = false;
    private static boolean amoledDark = true;
    private static boolean classicSettingsLayout = false;
    private static int blurMode = BLUR_MODE_NONE;
    private static int surfaceTransparency = 0; // 0..85 percent

    private static boolean hasAccent;
    private static int accentColor = DEFAULT_ACCENT;
    private static int accentDarkColor = darkenColor(DEFAULT_ACCENT, 0.85f);
    private static int accentLightColor = lightenColor(DEFAULT_ACCENT, 0.16f);

    private static boolean hasOutBubble;
    private static int outBubbleColor;

    private static boolean hasInBubble;
    private static int inBubbleColor;

    private static boolean hasOutText;
    private static int outTextColor;

    private static boolean hasInText;
    private static int inTextColor;

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) {
            return null;
        }
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static void ensureLoaded() {
        if (loaded) {
            return;
        }
        SharedPreferences prefs = getPrefs();
        if (prefs == null) {
            return;
        }
        loaded = true;
        hasAccent = prefs.contains(KEY_ACCENT);
        accentColor = prefs.getInt(KEY_ACCENT, DEFAULT_ACCENT);
        updateDerivedAccent();

        hasOutBubble = prefs.contains(KEY_OUT_BUBBLE);
        outBubbleColor = prefs.getInt(KEY_OUT_BUBBLE, 0xFFE6F4D7);

        hasInBubble = prefs.contains(KEY_IN_BUBBLE);
        inBubbleColor = prefs.getInt(KEY_IN_BUBBLE, 0xFFFFFFFF);

        hasOutText = prefs.contains(KEY_OUT_TEXT);
        outTextColor = prefs.getInt(KEY_OUT_TEXT, 0xFF1A1D21);

        hasInText = prefs.contains(KEY_IN_TEXT);
        inTextColor = prefs.getInt(KEY_IN_TEXT, 0xFF1A1D21);

        hideMessageTail = prefs.getBoolean(KEY_HIDE_TAIL, false);
        autoThemeAccent = prefs.getBoolean(KEY_AUTO_ACCENT, true);
        useWallpaperColors = prefs.getBoolean(KEY_WALLPAPER_COLORS, false);
        amoledDark = prefs.getBoolean(KEY_AMOLED_DARK, true);
        classicSettingsLayout = prefs.getBoolean(KEY_CLASSIC_SETTINGS, false);
        blurMode = prefs.getInt(KEY_BLUR_MODE, BLUR_MODE_NONE);
        surfaceTransparency = prefs.getInt(KEY_TRANSPARENCY, 0);

        updateHasAny();
    }

    private static void updateDerivedAccent() {
        accentDarkColor = darkenColor(accentColor, 0.85f);
        accentLightColor = lightenColor(accentColor, 0.16f);
    }

    private static void updateHasAny() {
        hasAnyOverride = hasAccent || hasOutBubble || hasInBubble || hasOutText || hasInText
                || autoThemeAccent || useWallpaperColors || amoledDark;
    }

    public static int darkenColor(int color, float factor) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[2] = Math.max(0f, Math.min(1f, hsv[2] * factor));
        return Color.HSVToColor(Color.alpha(color), hsv);
    }

    public static int lightenColor(int color, float amount) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[1] = Math.max(0f, hsv[1] * (1f - amount * 0.5f));
        hsv[2] = Math.max(0f, Math.min(1f, hsv[2] + (1f - hsv[2]) * amount));
        return Color.HSVToColor(Color.alpha(color), hsv);
    }

    public static boolean isAmoledDark() {
        ensureLoaded();
        return amoledDark;
    }

    public static void setAmoledDark(boolean enabled) {
        ensureLoaded();
        amoledDark = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_AMOLED_DARK, enabled).apply();
        }
        updateHasAny();
        notifyThemeChanged();
    }

    public static boolean isWallpaperColorsSupported() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;
    }

    public static boolean isUseWallpaperColors() {
        ensureLoaded();
        return useWallpaperColors && isWallpaperColorsSupported();
    }

    public static int getSystemWallpaperAccent() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                return ctx.getColor(android.R.color.system_accent1_600) | 0xFF000000;
            } catch (Throwable ignored) {}
        }
        return DEFAULT_ACCENT;
    }

    public static int getSystemWallpaperSurface(boolean dark) {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                int res = dark ? android.R.color.system_neutral1_900 : android.R.color.system_accent1_50;
                return ctx.getColor(res) | 0xFF000000;
            } catch (Throwable ignored) {}
        }
        return dark ? 0xFF000000 : 0xFFF0F4EB;
    }

    public static void setUseWallpaperColors(boolean enabled) {
        ensureLoaded();
        useWallpaperColors = enabled && isWallpaperColorsSupported();
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            SharedPreferences.Editor ed = prefs.edit().putBoolean(KEY_WALLPAPER_COLORS, useWallpaperColors);
            if (useWallpaperColors) {
                hasAccent = false;
                autoThemeAccent = false;
                ed.remove(KEY_ACCENT).putBoolean(KEY_AUTO_ACCENT, false);
            }
            ed.apply();
        }
        updateHasAny();
        notifyThemeChanged();
    }

    public static boolean hasCustomAccent() {
        ensureLoaded();
        return hasAccent;
    }

    public static int getAccentColor() {
        ensureLoaded();
        if (useWallpaperColors && isWallpaperColorsSupported()) {
            return getSystemWallpaperAccent();
        }
        return accentColor;
    }

    public static boolean hasCustomOutBubble() {
        ensureLoaded();
        return hasOutBubble;
    }

    public static int getOutBubbleColor() {
        ensureLoaded();
        return hasOutBubble ? outBubbleColor : Theme.getColor(Theme.key_chat_outBubble, null, true);
    }

    public static boolean hasCustomInBubble() {
        ensureLoaded();
        return hasInBubble;
    }

    public static int getInBubbleColor() {
        ensureLoaded();
        return hasInBubble ? inBubbleColor : Theme.getColor(Theme.key_chat_inBubble, null, true);
    }

    public static boolean hasCustomOutText() {
        ensureLoaded();
        return hasOutText;
    }

    public static int getOutTextColor() {
        ensureLoaded();
        return hasOutText ? outTextColor : Theme.getColor(Theme.key_chat_messageTextOut, null, true);
    }

    public static boolean hasCustomInText() {
        ensureLoaded();
        return hasInText;
    }

    public static int getInTextColor() {
        ensureLoaded();
        return hasInText ? inTextColor : Theme.getColor(Theme.key_chat_messageTextIn, null, true);
    }

    public static void setAccentColor(Integer color) {
        ensureLoaded();
        SharedPreferences prefs = getPrefs();
        if (color == null) {
            hasAccent = false;
            accentColor = DEFAULT_ACCENT;
            autoThemeAccent = true;
            useWallpaperColors = false;
            if (prefs != null) {
                prefs.edit()
                        .remove(KEY_ACCENT)
                        .putBoolean(KEY_AUTO_ACCENT, true)
                        .putBoolean(KEY_WALLPAPER_COLORS, false)
                        .apply();
            }
        } else {
            hasAccent = true;
            accentColor = color | 0xFF000000;
            autoThemeAccent = false;
            useWallpaperColors = false;
            if (prefs != null) {
                prefs.edit()
                        .putInt(KEY_ACCENT, accentColor)
                        .putBoolean(KEY_AUTO_ACCENT, false)
                        .putBoolean(KEY_WALLPAPER_COLORS, false)
                        .apply();
            }
        }
        updateDerivedAccent();
        updateHasAny();
        notifyThemeChanged();
    }

    public static void setOutBubbleColor(Integer color) {
        ensureLoaded();
        SharedPreferences prefs = getPrefs();
        if (color == null) {
            hasOutBubble = false;
            if (prefs != null) prefs.edit().remove(KEY_OUT_BUBBLE).apply();
        } else {
            hasOutBubble = true;
            outBubbleColor = color | 0xFF000000;
            if (prefs != null) prefs.edit().putInt(KEY_OUT_BUBBLE, outBubbleColor).apply();
        }
        updateHasAny();
        notifyThemeChanged();
    }

    public static void setInBubbleColor(Integer color) {
        ensureLoaded();
        SharedPreferences prefs = getPrefs();
        if (color == null) {
            hasInBubble = false;
            if (prefs != null) prefs.edit().remove(KEY_IN_BUBBLE).apply();
        } else {
            hasInBubble = true;
            inBubbleColor = color | 0xFF000000;
            if (prefs != null) prefs.edit().putInt(KEY_IN_BUBBLE, inBubbleColor).apply();
        }
        updateHasAny();
        notifyThemeChanged();
    }

    public static void setOutTextColor(Integer color) {
        ensureLoaded();
        SharedPreferences prefs = getPrefs();
        if (color == null) {
            hasOutText = false;
            if (prefs != null) prefs.edit().remove(KEY_OUT_TEXT).apply();
        } else {
            hasOutText = true;
            outTextColor = color | 0xFF000000;
            if (prefs != null) prefs.edit().putInt(KEY_OUT_TEXT, outTextColor).apply();
        }
        updateHasAny();
        notifyThemeChanged();
    }

    public static void setInTextColor(Integer color) {
        ensureLoaded();
        SharedPreferences prefs = getPrefs();
        if (color == null) {
            hasInText = false;
            if (prefs != null) prefs.edit().remove(KEY_IN_TEXT).apply();
        } else {
            hasInText = true;
            inTextColor = color | 0xFF000000;
            if (prefs != null) prefs.edit().putInt(KEY_IN_TEXT, inTextColor).apply();
        }
        updateHasAny();
        notifyThemeChanged();
    }

    public static boolean isHideMessageTail() {
        ensureLoaded();
        return hideMessageTail;
    }

    public static void setHideMessageTail(boolean hide) {
        ensureLoaded();
        hideMessageTail = hide;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_HIDE_TAIL, hide).apply();
        }
        notifyThemeChanged();
    }

    public static boolean isAutoThemeAccent() {
        ensureLoaded();
        return autoThemeAccent;
    }

    public static void setAutoThemeAccent(boolean auto) {
        ensureLoaded();
        autoThemeAccent = auto;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            SharedPreferences.Editor ed = prefs.edit().putBoolean(KEY_AUTO_ACCENT, auto);
            if (auto) {
                hasAccent = false;
                useWallpaperColors = false;
                ed.remove(KEY_ACCENT).putBoolean(KEY_WALLPAPER_COLORS, false);
            }
            ed.apply();
        }
        updateHasAny();
        notifyThemeChanged();
    }

    public static int getBlurMode() {
        ensureLoaded();
        return blurMode;
    }

    public static String getBlurModeName() {
        switch (getBlurMode()) {
            case BLUR_MODE_BLUR:
                return "Блюр";
            case BLUR_MODE_LIQUID_GLASS:
                return "Liquid Glass";
            case BLUR_MODE_NONE:
            default:
                return "Без блюра (Google)";
        }
    }

    public static void setBlurMode(int mode) {
        ensureLoaded();
        blurMode = Math.max(BLUR_MODE_NONE, Math.min(BLUR_MODE_LIQUID_GLASS, mode));
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(KEY_BLUR_MODE, blurMode).apply();
        }
        notifyThemeChanged();
    }

    public static int getSurfaceTransparency() {
        ensureLoaded();
        return surfaceTransparency;
    }

    public static int getSurfaceAlpha() {
        int t = Math.max(0, Math.min(85, getSurfaceTransparency()));
        return Math.round(255f * (100 - t) / 100f);
    }

    public static void setSurfaceTransparency(int percent) {
        ensureLoaded();
        surfaceTransparency = Math.max(0, Math.min(85, percent));
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(KEY_TRANSPARENCY, surfaceTransparency).apply();
        }
        notifyThemeChanged();
    }

    public static boolean isClassicSettingsLayout() {
        ensureLoaded();
        return classicSettingsLayout;
    }

    public static void setClassicSettingsLayout(boolean classic) {
        ensureLoaded();
        classicSettingsLayout = classic;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_CLASSIC_SETTINGS, classic).apply();
        }
        notifyThemeChanged();
    }

    public static void resetAll() {
        hasAccent = false;
        accentColor = DEFAULT_ACCENT;
        updateDerivedAccent();
        hasOutBubble = false;
        hasInBubble = false;
        hasOutText = false;
        hasInText = false;
        hideMessageTail = false;
        autoThemeAccent = true;
        useWallpaperColors = false;
        amoledDark = true;
        classicSettingsLayout = false;
        blurMode = BLUR_MODE_NONE;
        surfaceTransparency = 0;
        hasAnyOverride = true;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().clear().apply();
        }
        notifyThemeChanged();
    }

    /**
     * Generates a shareable KiwiScript (.kiwi) config containing the current colors.
     */
    public static String exportAsKiwiScript() {
        ensureLoaded();
        StringBuilder sb = new StringBuilder();
        sb.append("<plugin name=\"Мой конфиг Kiwigram\" author=\"@derosf\" version=\"1.0\">\n");
        sb.append("  <amoled enabled=\"").append(amoledDark).append("\" />\n");
        sb.append("  <wallpaper enabled=\"").append(useWallpaperColors).append("\" />\n");
        if (hasAccent) {
            sb.append("  <accent color=\"").append(toHex(accentColor)).append("\" />\n");
        } else if (useWallpaperColors && isWallpaperColorsSupported()) {
            sb.append("  <accent color=\"").append(toHex(getSystemWallpaperAccent())).append("\" />\n");
        } else {
            sb.append("  <accent color=\"").append(toHex(DEFAULT_ACCENT)).append("\" />\n");
        }
        sb.append("  <bubble");
        if (hasOutBubble) sb.append(" out=\"").append(toHex(outBubbleColor)).append("\"");
        if (hasInBubble) sb.append(" in=\"").append(toHex(inBubbleColor)).append("\"");
        if (hasOutText) sb.append(" text-out=\"").append(toHex(outTextColor)).append("\"");
        if (hasInText) sb.append(" text-in=\"").append(toHex(inTextColor)).append("\"");
        sb.append(" />\n");
        sb.append("  <tail hidden=\"").append(hideMessageTail).append("\" />\n");
        sb.append("  <toast text=\"Конфиг Kiwigram применён!\" />\n");
        sb.append("</plugin>");
        return sb.toString();
    }

    public static void notifyThemeChanged() {
        AndroidUtilities.runOnUIThread(() -> {
            Theme.applyCommonTheme();
            Theme.applyDialogsTheme();
            Theme.applyProfileTheme();
            Theme.applyChatTheme(false, false);
            NotificationCenter.getGlobalInstance().postNotificationName(
                    NotificationCenter.didSetNewTheme,
                    false,
                    false
            );
        });
    }

    public static Integer getOverrideColor(int key) {
        if (!loaded) {
            ensureLoaded();
        }
        if (!hasAnyOverride) {
            return null;
        }

        Theme.ThemeInfo currentTheme = Theme.getCurrentTheme();
        boolean isDark = currentTheme != null && currentTheme.isDark();

        // Hide flat horizontal dividers in Material 3 Expressive segmented tiles mode
        if (!classicSettingsLayout && key == Theme.key_divider) {
            return 0x00000000;
        }

        // AMOLED pure black background surfaces (does not touch accent colors)
        if (amoledDark && isDark) {
            if (key == Theme.key_windowBackgroundGray
                    || key == Theme.key_dialogBackgroundGray
                    || key == Theme.key_actionBarDefault
                    || key == Theme.key_actionBarDefaultArchived
                    || key == Theme.key_chat_messagePanelBackground) {
                return 0xFF000000;
            }
            if (key == Theme.key_windowBackgroundWhite
                    || key == Theme.key_dialogBackground) {
                return 0xFF141414;
            }
            if (key == Theme.key_chats_pinnedOverlay) {
                return 0xFF1C1C1C;
            }
            if (key == Theme.key_chat_inBubble && !hasInBubble) {
                return 0xFF161616;
            }
            if (key == Theme.key_chat_inBubbleSelected && !hasInBubble) {
                return 0xFF222222;
            }
            if (key == Theme.key_divider) {
                return 0xFF1E1E1E;
            }
        }

        // Dynamic Material You wallpaper surface (light mode when AMOLED isn't overriding dark)
        if (useWallpaperColors && isWallpaperColorsSupported() && !isDark
                && (key == Theme.key_windowBackgroundGray || key == Theme.key_dialogBackgroundGray)) {
            return getSystemWallpaperSurface(false);
        }

        // Active accent priority:
        // 1. Custom manually picked color
        // 2. Dynamic wallpaper color (Android 12+)
        // 3. Active Telegram theme accent (auto sync, guarded against near-black colors)
        boolean applyAccent = false;
        int effAccent = accentColor;
        int effDark = accentDarkColor;
        int effLight = accentLightColor;

        if (hasAccent) {
            applyAccent = true;
        } else if (useWallpaperColors && isWallpaperColorsSupported()) {
            applyAccent = true;
            effAccent = getSystemWallpaperAccent();
            effDark = isDark ? lightenColor(effAccent, 0.22f) : darkenColor(effAccent, 0.85f);
            effLight = lightenColor(effAccent, 0.16f);
        } else if (autoThemeAccent && currentTheme != null) {
            Theme.ThemeAccent accent = currentTheme.getAccent(false);
            if (accent != null && accent.accentColor != 0) {
                int candidate = accent.accentColor | 0xFF000000;
                float[] hsv = new float[3];
                Color.colorToHSV(candidate, hsv);
                if (isDark && hsv[2] < 0.35f) {
                    candidate = DEFAULT_ACCENT;
                }
                applyAccent = true;
                effAccent = candidate;
                effDark = isDark ? lightenColor(effAccent, 0.22f) : darkenColor(effAccent, 0.85f);
                effLight = lightenColor(effAccent, 0.16f);
            }
        }

        // Google Messages Material 3 tonal surface container colors for nav bar & light canvas
        if (key == Theme.key_glass_targetMainTabs || key == Theme.key_glass_targetMainTopPanel) {
            int base = isDark ? 0xFF1A1C1E : 0xFFEFF3FA;
            return androidx.core.graphics.ColorUtils.blendARGB(base, effAccent, isDark ? 0.09f : 0.06f);
        }
        if (!isDark && !useWallpaperColors
                && (key == Theme.key_windowBackgroundGray || key == Theme.key_dialogBackgroundGray)) {
            return androidx.core.graphics.ColorUtils.blendARGB(0xFFF0F4F9, effAccent, 0.04f);
        }

        if (applyAccent) {
            if (key == Theme.key_chats_actionBackground
                    || key == Theme.key_featuredStickers_addButton
                    || key == Theme.key_featuredStickers_addedIcon
                    || key == Theme.key_chats_unreadCounter
                    || key == Theme.key_chats_archiveBackground
                    || key == Theme.key_switchTrackChecked
                    || key == Theme.key_switch2TrackChecked
                    || key == Theme.key_checkboxSquareBackground
                    || key == Theme.key_radioBackgroundChecked
                    || key == Theme.key_dialogCheckboxSquareBackground
                    || key == Theme.key_dialogRadioBackgroundChecked
                    || key == Theme.key_dialogRoundCheckBox
                    || key == Theme.key_dialogFloatingButton
                    || key == Theme.key_dialogInputFieldActivated
                    || key == Theme.key_windowBackgroundWhiteInputFieldActivated
                    || key == Theme.key_fastScrollActive
                    || key == Theme.key_avatar_backgroundArchivedHidden
                    || key == Theme.key_inappPlayerPlayPause
                    || key == Theme.key_returnToCallBackground
                    || key == Theme.key_sharedMedia_startStopLoadIcon
                    || key == Theme.key_dialog_liveLocationProgress
                    || key == Theme.key_windowBackgroundWhiteBlueIcon
                    || key == Theme.key_windowBackgroundWhiteBlueText2
                    || key == Theme.key_windowBackgroundWhiteBlueText4
                    || key == Theme.key_windowBackgroundWhiteBlueText6
                    || key == Theme.key_chat_attachCheckBoxBackground
                    || key == Theme.key_chat_attachActiveTab
                    || key == Theme.key_dialogTextBlue2
                    || key == Theme.key_dialogTextBlue4
                    || key == Theme.key_chats_nameArchived
                    || key == Theme.key_glass_tabSelected
                    || key == Theme.key_glass_tabSelectedText
                    || key == Theme.key_telegram_color
                    || key == Theme.key_chat_messagePanelSend
                    || key == Theme.key_chat_inlineResultIcon
                    || key == Theme.key_chat_botSwitchToInlineText
                    || key == Theme.key_botKeyboard_button_primary
                    || key == Theme.key_chat_msgIvButtonPrimaryIn
                    || key == Theme.key_chat_msgIvButtonPrimaryInPressed
                    || key == Theme.key_chat_msgIvButtonPrimaryOut
                    || key == Theme.key_chat_msgIvButtonPrimaryOutPressed
                    || key == Theme.key_chat_inReplyLine
                    || key == Theme.key_chat_outReplyLine
                    || key == Theme.key_chat_outReplyLine2) {
                return effAccent;
            }
            if (key == Theme.key_chat_botKeyboardButtonBackground) {
                return androidx.core.graphics.ColorUtils.setAlphaComponent(effAccent, isDark ? 90 : 56);
            }
            if (key == Theme.key_chat_botKeyboardButtonBackgroundPressed) {
                return androidx.core.graphics.ColorUtils.setAlphaComponent(effAccent, isDark ? 150 : 105);
            }
            if (key == Theme.key_chat_botKeyboardButtonText) {
                return isDark ? 0xFFFFFFFF : effDark;
            }
            if (key == Theme.key_chat_messageLinkIn || key == Theme.key_chat_messageLinkOut) {
                return effDark;
            }
            if (key == Theme.key_featuredStickers_addButton2
                    || key == Theme.key_featuredStickers_unread
                    || key == Theme.key_chats_tabUnreadActiveBackground) {
                return effLight;
            }
            if (key == Theme.key_featuredStickers_addButtonPressed
                    || key == Theme.key_chats_actionPressedBackground
                    || key == Theme.key_windowBackgroundWhiteBlueButton
                    || key == Theme.key_windowBackgroundWhiteBlueText
                    || key == Theme.key_windowBackgroundWhiteBlueText3
                    || key == Theme.key_windowBackgroundWhiteBlueText5
                    || key == Theme.key_windowBackgroundWhiteBlueText7
                    || key == Theme.key_featuredStickers_removeButtonText
                    || key == Theme.key_windowBackgroundWhiteValueText
                    || key == Theme.key_windowBackgroundWhiteLinkText
                    || key == Theme.key_windowBackgroundWhiteBlueHeader
                    || key == Theme.key_dialogTopBackground
                    || key == Theme.key_dialogButton
                    || key == Theme.key_dialogTextLink
                    || key == Theme.key_dialogTextBlue
                    || key == Theme.key_actionBarTabActiveText
                    || key == Theme.key_actionBarTabLine
                    || key == Theme.key_chats_nameMessage
                    || key == Theme.key_chats_attachMessage
                    || key == Theme.key_chats_actionMessage) {
                return effDark;
            }
        }
        if (hasOutBubble) {
            if (key == Theme.key_chat_outBubble
                    || key == Theme.key_chat_outBubbleGradient1
                    || key == Theme.key_chat_outBubbleGradient2
                    || key == Theme.key_chat_outBubbleGradient3) {
                return outBubbleColor;
            }
            if (key == Theme.key_chat_outBubbleGradientAnimated) {
                return 0;
            }
            if (key == Theme.key_chat_outBubbleSelected) {
                return darkenColor(outBubbleColor, 0.90f);
            }
        }
        if (hasInBubble) {
            if (key == Theme.key_chat_inBubble) {
                return inBubbleColor;
            }
            if (key == Theme.key_chat_inBubbleSelected) {
                return darkenColor(inBubbleColor, 0.92f);
            }
        }
        if (hasOutText && key == Theme.key_chat_messageTextOut) {
            return outTextColor;
        }
        if (hasInText && key == Theme.key_chat_messageTextIn) {
            return inTextColor;
        }
        return null;
    }

    public static String toHex(int color) {
        return String.format("#%06X", (0xFFFFFF & color));
    }
}
