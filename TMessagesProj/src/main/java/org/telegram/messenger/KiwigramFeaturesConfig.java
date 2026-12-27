package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.TextUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Central, clean preference store for all Kiwigram Features, Privacy, and extended UI options.
 */
public final class KiwigramFeaturesConfig {

    private static final String PREFS_NAME = "kiwigram_features_prefs";

    // Ghost Mode (#1)
    private static final String KEY_GHOST_ENABLED = "ghost_enabled";
    private static final String KEY_GHOST_NO_READ_MSG = "ghost_no_read_msg";
    private static final String KEY_GHOST_NO_READ_STORIES = "ghost_no_read_stories";
    private static final String KEY_GHOST_NO_TYPING = "ghost_no_typing";
    private static final String KEY_GHOST_OFFLINE = "ghost_offline";

    // Edit History (#2)
    private static final String KEY_SAVE_EDIT_HISTORY = "save_edit_history";

    // Voice & Video (#3, #19)
    private static final String KEY_VOICE_SPEED = "voice_speed_x10"; // 5..30 (0.5x..3.0x)
    private static final String KEY_DISABLE_VOICE_AUTOPLAY = "disable_voice_autoplay";
    private static final String KEY_VIDEO_SEEK_SEC = "video_seek_sec"; // 5, 10, 15, 30

    // Privacy & Confirmations (#4, #5, #14, #16, #18)
    private static final String KEY_HIDE_PHONE = "hide_phone_number";
    private static final String KEY_CONFIRM_STICKER = "confirm_send_sticker";
    private static final String KEY_CONFIRM_CALL = "confirm_voice_call";
    private static final String KEY_STEALTH_SECRET_MEDIA = "stealth_secret_media";
    private static final String KEY_FOCUS_MODE = "focus_mode";
    private static final String KEY_NOTIF_MUTED_WORDS = "notif_muted_words";

    // Quick Replies (#15)
    private static final String KEY_QUICK_REPLIES = "quick_replies_list";

    // Appearance Extras (#8, #9, #10, #11, #12, #20, #21, #22, #23)
    private static final String KEY_CUSTOM_SLOGAN = "custom_settings_slogan";
    private static final String KEY_WEATHER_EFFECT = "weather_effect_mode";
    private static final String KEY_SMOOTH_MSG_ANIM = "smooth_msg_anim";
    private static final String KEY_GLOBAL_UI_FONT = "global_ui_font";
    private static final String KEY_GLOBAL_CUSTOM_FONT_NAME = "global_custom_font_name";
    private static final String KEY_SETTINGS_BG_MODE = "settings_bg_mode";
    private static final String KEY_GLOBAL_CORNER_RADIUS = "global_corner_radius_dp";
    private static final String KEY_AVATAR_GLOW_RING = "avatar_glow_ring";
    private static final String KEY_SOUND_STYLE = "message_sound_style";
    private static final String KEY_ONE_HANDED_MODE = "one_handed_mode";

    // Smart functional tools
    private static final String KEY_SHOW_MSG_SECONDS = "show_msg_seconds";
    private static final String KEY_SHOW_PROFILE_ID_REG = "show_profile_id_reg";
    private static final String KEY_AUTO_SMART_CALC = "auto_smart_calc";
    private static final String KEY_CLEAN_LINK_TRACKERS = "clean_link_trackers";

    public static final int WEATHER_OFF = 0;
    public static final int WEATHER_SNOW = 1;
    public static final int WEATHER_SAKURA = 2;
    public static final int WEATHER_RAIN = 3;
    public static final int WEATHER_STARDUST = 4;

    public static final int UI_FONT_SYSTEM = 0;
    public static final int UI_FONT_NOTHING = 1;
    public static final int UI_FONT_MONOSPACE = 2;
    public static final int UI_FONT_SERIF = 3;
    public static final int UI_FONT_BOLD = 4;
    public static final int UI_FONT_CUSTOM = 5;

    public static final int SETTINGS_BG_DEFAULT = 0;
    public static final int SETTINGS_BG_GRADIENT = 1;
    public static final int SETTINGS_BG_PHOTO = 2;

    public static final int SOUND_DEFAULT = 0;
    public static final int SOUND_SILENT = 1;
    public static final int SOUND_SOFT_CLICK = 2;
    public static final int SOUND_KIWI_POP = 3;
    public static final int SOUND_PIXEL_TONE = 4;

    private static Typeface cachedGlobalCustomTypeface;
    private static Bitmap cachedSettingsBgBitmap;
    private static boolean settingsBgBitmapLoaded;

    private KiwigramFeaturesConfig() {}

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx != null ? ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) : null;
    }

    private static void notifyUi() {
        org.telegram.ui.ActionBar.KiwigramThemeConfig.notifyThemeChanged();
    }

    // ==================== #1 GHOST MODE ====================

    public static boolean isGhostMode() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_GHOST_ENABLED, false);
    }

    public static void setGhostMode(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_GHOST_ENABLED, v).apply();
    }

    public static boolean isGhostDontReadMessages() {
        SharedPreferences p = getPrefs();
        return isGhostMode() && (p == null || p.getBoolean(KEY_GHOST_NO_READ_MSG, true));
    }

    public static boolean isGhostDontReadMessagesRaw() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_GHOST_NO_READ_MSG, true);
    }

    public static void setGhostDontReadMessages(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_GHOST_NO_READ_MSG, v).apply();
    }

    public static boolean isGhostDontReadStories() {
        SharedPreferences p = getPrefs();
        return isGhostMode() && (p == null || p.getBoolean(KEY_GHOST_NO_READ_STORIES, true));
    }

    public static boolean isGhostDontReadStoriesRaw() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_GHOST_NO_READ_STORIES, true);
    }

    public static void setGhostDontReadStories(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_GHOST_NO_READ_STORIES, v).apply();
    }

    public static boolean isGhostHideTyping() {
        SharedPreferences p = getPrefs();
        return isGhostMode() && (p == null || p.getBoolean(KEY_GHOST_NO_TYPING, true));
    }

    public static boolean isGhostHideTypingRaw() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_GHOST_NO_TYPING, true);
    }

    public static void setGhostHideTyping(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_GHOST_NO_TYPING, v).apply();
    }

    public static boolean isGhostOfflineStatus() {
        SharedPreferences p = getPrefs();
        return isGhostMode() && (p == null || p.getBoolean(KEY_GHOST_OFFLINE, true));
    }

    public static boolean isGhostOfflineStatusRaw() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_GHOST_OFFLINE, true);
    }

    public static void setGhostOfflineStatus(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_GHOST_OFFLINE, v).apply();
    }

    // Speed Boost (Download & Upload acceleration)
    private static final String KEY_SPEED_BOOST = "speed_boost_mode";
    public static final int SPEED_BOOST_OFF = 0;
    public static final int SPEED_BOOST_FAST = 1;
    public static final int SPEED_BOOST_EXTREME = 2;

    public static int getSpeedBoostMode() {
        SharedPreferences p = getPrefs();
        return p != null ? Math.max(SPEED_BOOST_OFF, Math.min(SPEED_BOOST_EXTREME, p.getInt(KEY_SPEED_BOOST, SPEED_BOOST_FAST))) : SPEED_BOOST_FAST;
    }

    public static void setSpeedBoostMode(int mode) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(KEY_SPEED_BOOST, Math.max(SPEED_BOOST_OFF, Math.min(SPEED_BOOST_EXTREME, mode))).apply();
    }

    public static String getSpeedBoostName() {
        switch (getSpeedBoostMode()) {
            case SPEED_BOOST_FAST: return "Быстрая (x2)";
            case SPEED_BOOST_EXTREME: return "Максимальная (Турбо)";
            default: return "Стандарт";
        }
    }

    // ==================== #3 & #19 VOICE / VIDEO ====================

    public static float getVoiceSpeed() {
        SharedPreferences p = getPrefs();
        int x10 = p != null ? p.getInt(KEY_VOICE_SPEED, 10) : 10;
        return Math.max(5, Math.min(30, x10)) / 10f;
    }

    public static void setVoiceSpeed(float speed) {
        int x10 = Math.max(5, Math.min(30, Math.round(speed * 10f)));
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(KEY_VOICE_SPEED, x10).apply();
    }

    public static boolean isDisableNextVoiceAutoplay() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_DISABLE_VOICE_AUTOPLAY, false);
    }

    public static void setDisableNextVoiceAutoplay(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_DISABLE_VOICE_AUTOPLAY, v).apply();
    }

    public static int getVideoSeekSeconds() {
        SharedPreferences p = getPrefs();
        int s = p != null ? p.getInt(KEY_VIDEO_SEEK_SEC, 10) : 10;
        return Math.max(5, Math.min(30, s));
    }

    public static void setVideoSeekSeconds(int sec) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(KEY_VIDEO_SEEK_SEC, Math.max(5, Math.min(30, sec))).apply();
    }

    // ==================== #4, #5, #14, #16, #18 PRIVACY & FOCUS ====================

    public static boolean isHidePhoneNumber() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_HIDE_PHONE, false);
    }

    public static void setHidePhoneNumber(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_HIDE_PHONE, v).apply();
        notifyUi();
    }

    public static boolean isConfirmSendSticker() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_CONFIRM_STICKER, false);
    }

    public static void setConfirmSendSticker(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_CONFIRM_STICKER, v).apply();
    }

    public static boolean isConfirmVoiceCall() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_CONFIRM_CALL, false);
    }

    public static void setConfirmVoiceCall(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_CONFIRM_CALL, v).apply();
    }

    public static boolean isStealthSecretMedia() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_STEALTH_SECRET_MEDIA, false);
    }

    public static void setStealthSecretMedia(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_STEALTH_SECRET_MEDIA, v).apply();
    }

    public static boolean isFocusMode() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_FOCUS_MODE, false);
    }

    public static void setFocusMode(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_FOCUS_MODE, v).apply();
        notifyUi();
    }

    public static String getNotifMutedWords() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getString(KEY_NOTIF_MUTED_WORDS, "") : "";
    }

    public static void setNotifMutedWords(String words) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putString(KEY_NOTIF_MUTED_WORDS, words == null ? "" : words.trim()).apply();
    }

    public static boolean isNotificationMutedByWords(CharSequence text) {
        String raw = getNotifMutedWords();
        if (TextUtils.isEmpty(raw) || TextUtils.isEmpty(text)) return false;
        String lower = text.toString().toLowerCase(java.util.Locale.ROOT);
        for (String w : raw.split(",")) {
            String t = w.trim().toLowerCase(java.util.Locale.ROOT);
            if (!t.isEmpty() && lower.contains(t)) {
                return true;
            }
        }
        return false;
    }

    // ==================== #15 QUICK REPLIES ====================

    private static final String DEFAULT_QUICK_REPLIES = "Сейчас перезвоню\nУже в пути 🚗\nСпасибо!\nНапишу чуть позже";

    public static List<String> getQuickReplies() {
        SharedPreferences p = getPrefs();
        String raw = p != null ? p.getString(KEY_QUICK_REPLIES, DEFAULT_QUICK_REPLIES) : DEFAULT_QUICK_REPLIES;
        ArrayList<String> list = new ArrayList<>();
        if (!TextUtils.isEmpty(raw)) {
            for (String line : raw.split("\n")) {
                String t = line.trim();
                if (!t.isEmpty()) list.add(t);
            }
        }
        return list;
    }

    public static String getQuickRepliesRaw() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getString(KEY_QUICK_REPLIES, DEFAULT_QUICK_REPLIES) : DEFAULT_QUICK_REPLIES;
    }

    public static void setQuickRepliesRaw(String raw) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putString(KEY_QUICK_REPLIES, TextUtils.isEmpty(raw) ? DEFAULT_QUICK_REPLIES : raw.trim()).apply();
        }
    }

    // ==================== #8 CUSTOM SLOGAN (PER ACCOUNT) ====================

    private static String sloganKey() {
        return KEY_CUSTOM_SLOGAN + "_" + org.telegram.ui.ActionBar.KiwigramThemeConfig.getCurrentAccountTag();
    }

    public static String getCustomSettingsSlogan() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getString(sloganKey(), "") : "";
    }

    public static void setCustomSettingsSlogan(String slogan) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putString(sloganKey(), slogan == null ? "" : slogan.trim()).apply();
        notifyUi();
    }

    // ==================== #9 WEATHER EFFECTS ====================

    public static int getWeatherEffect() {
        SharedPreferences p = getPrefs();
        if (p != null && p.contains(KEY_WEATHER_EFFECT)) {
            return Math.max(WEATHER_OFF, Math.min(WEATHER_STARDUST, p.getInt(KEY_WEATHER_EFFECT, WEATHER_OFF)));
        }
        return org.telegram.ui.ActionBar.KiwigramThemeConfig.isSnowfallEnabled() ? WEATHER_SNOW : WEATHER_OFF;
    }

    public static void setWeatherEffect(int mode) {
        int clamped = Math.max(WEATHER_OFF, Math.min(WEATHER_STARDUST, mode));
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(KEY_WEATHER_EFFECT, clamped).apply();
        org.telegram.ui.ActionBar.KiwigramThemeConfig.setSnowfallEnabled(clamped != WEATHER_OFF);
    }

    public static String getWeatherEffectName(int mode) {
        switch (mode) {
            case WEATHER_SNOW: return "Снег ❄️";
            case WEATHER_SAKURA: return "Сакура 🌸";
            case WEATHER_RAIN: return "Дождь 🌧️";
            case WEATHER_STARDUST: return "Звёзды ✨";
            default: return "Выкл";
        }
    }

    // ==================== #10 SMOOTH MESSAGE ANIMATIONS ====================

    public static boolean isSmoothMessageAnimations() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_SMOOTH_MSG_ANIM, true);
    }

    public static void setSmoothMessageAnimations(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_SMOOTH_MSG_ANIM, v).apply();
    }

    // ==================== #11 GLOBAL UI FONT ====================

    public static int getGlobalUiFont() {
        SharedPreferences p = getPrefs();
        return p != null ? Math.max(UI_FONT_SYSTEM, Math.min(UI_FONT_CUSTOM, p.getInt(KEY_GLOBAL_UI_FONT, UI_FONT_SYSTEM))) : UI_FONT_SYSTEM;
    }

    public static void setGlobalUiFont(int font) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(KEY_GLOBAL_UI_FONT, Math.max(UI_FONT_SYSTEM, Math.min(UI_FONT_CUSTOM, font))).apply();
        AndroidUtilities.clearTypefaceCache();
        notifyUi();
    }

    public static String getGlobalUiFontName() {
        switch (getGlobalUiFont()) {
            case UI_FONT_MONOSPACE: return "Моноширинный";
            case UI_FONT_SERIF: return "С засечками";
            case UI_FONT_BOLD: return "Жирный";
            case UI_FONT_CUSTOM:
                SharedPreferences p = getPrefs();
                String n = p != null ? p.getString(KEY_GLOBAL_CUSTOM_FONT_NAME, null) : null;
                return TextUtils.isEmpty(n) ? "Свой шрифт" : n;
            default: return "Системный";
        }
    }

    public static Typeface getGlobalUiTypefaceOverride() {
        return getGlobalUiTypeface(false);
    }

    public static Typeface getGlobalUiTypeface(boolean bold) {
        int mode = getGlobalUiFont();
        Typeface base;
        switch (mode) {
            case UI_FONT_MONOSPACE:
                base = Typeface.MONOSPACE;
                break;
            case UI_FONT_SERIF:
                base = Typeface.SERIF;
                break;
            case UI_FONT_BOLD:
                return Typeface.DEFAULT_BOLD;
            case UI_FONT_CUSTOM:
                if (cachedGlobalCustomTypeface == null) {
                    Context ctx = ApplicationLoader.applicationContext;
                    if (ctx != null) {
                        File f = new File(ctx.getFilesDir(), "kiwigram_global_ui_font.ttf");
                        if (f.exists()) {
                            try {
                                cachedGlobalCustomTypeface = Typeface.createFromFile(f);
                            } catch (Throwable ignored) {}
                        }
                    }
                }
                base = cachedGlobalCustomTypeface;
                break;
            default:
                return null;
        }
        if (base == null) return null;
        return bold ? Typeface.create(base, Typeface.BOLD) : base;
    }

    public static void applyGlobalUiFont(android.widget.TextView tv, boolean bold) {
        if (tv == null) return;
        Typeface tf = getGlobalUiTypeface(bold);
        if (tf != null) {
            tv.setTypeface(tf);
        } else {
            tv.setTypeface(bold ? AndroidUtilities.bold() : Typeface.DEFAULT);
        }
    }

    public static String importGlobalUiFont(Context ctx, Uri uri) {
        if (ctx == null || uri == null) return null;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            File out = new File(ctx.getFilesDir(), "kiwigram_global_ui_font.ttf");
            try (FileOutputStream fos = new FileOutputStream(out)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
            }
            Typeface tf = Typeface.createFromFile(out);
            if (tf == null) return null;
            cachedGlobalCustomTypeface = tf;
            String name = "Свой шрифт";
            try (android.database.Cursor c = ctx.getContentResolver().query(uri, null, null, null, null)) {
                if (c != null && c.moveToFirst()) {
                    int idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                    if (idx >= 0) {
                        String raw = c.getString(idx);
                        if (!TextUtils.isEmpty(raw)) name = raw.replaceAll("\\.(ttf|otf|TTF|OTF)$", "");
                    }
                }
            } catch (Throwable ignored) {}
            SharedPreferences p = getPrefs();
            if (p != null) {
                p.edit().putString(KEY_GLOBAL_CUSTOM_FONT_NAME, name).putInt(KEY_GLOBAL_UI_FONT, UI_FONT_CUSTOM).apply();
            }
            AndroidUtilities.clearTypefaceCache();
            notifyUi();
            return name;
        } catch (Throwable ignored) {
            return null;
        }
    }

    // ==================== #12 SETTINGS BACKGROUND ====================

    public static int getSettingsBgMode() {
        return SETTINGS_BG_DEFAULT;
    }

    public static void setSettingsBgMode(int mode) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(KEY_SETTINGS_BG_MODE, mode).apply();
        notifyUi();
    }

    public static String getSettingsBgSummary() {
        switch (getSettingsBgMode()) {
            case SETTINGS_BG_GRADIENT: return "Мягкий градиент";
            case SETTINGS_BG_PHOTO: return "Своё фото";
            default: return "По умолчанию";
        }
    }

    public static boolean importSettingsBgPhoto(Context ctx, Uri uri) {
        if (ctx == null || uri == null) return false;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) return false;
            Bitmap bmp = BitmapFactory.decodeStream(in);
            if (bmp == null) return false;
            int maxDim = 1280;
            if (bmp.getWidth() > maxDim || bmp.getHeight() > maxDim) {
                float s = maxDim / (float) Math.max(bmp.getWidth(), bmp.getHeight());
                Bitmap sc = Bitmap.createScaledBitmap(bmp, Math.max(1, Math.round(bmp.getWidth() * s)), Math.max(1, Math.round(bmp.getHeight() * s)), true);
                if (sc != bmp) bmp.recycle();
                bmp = sc;
            }
            File f = new File(ctx.getFilesDir(), "kiwigram_settings_bg.jpg");
            try (FileOutputStream fos = new FileOutputStream(f)) {
                bmp.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            }
            cachedSettingsBgBitmap = bmp;
            settingsBgBitmapLoaded = true;
            setSettingsBgMode(SETTINGS_BG_PHOTO);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static Bitmap getSettingsBgBitmap() {
        if (getSettingsBgMode() != SETTINGS_BG_PHOTO) return null;
        if (!settingsBgBitmapLoaded) {
            settingsBgBitmapLoaded = true;
            Context ctx = ApplicationLoader.applicationContext;
            if (ctx != null) {
                File f = new File(ctx.getFilesDir(), "kiwigram_settings_bg.jpg");
                if (f.exists()) {
                    try {
                        cachedSettingsBgBitmap = BitmapFactory.decodeFile(f.getAbsolutePath());
                    } catch (Throwable ignored) {}
                }
            }
        }
        return cachedSettingsBgBitmap;
    }

    // ==================== #20 GLOBAL CORNER RADIUS ====================

    public static int getGlobalCornerRadiusDp() {
        SharedPreferences p = getPrefs();
        if (p != null && p.contains(KEY_GLOBAL_CORNER_RADIUS)) {
            return Math.max(4, Math.min(32, p.getInt(KEY_GLOBAL_CORNER_RADIUS, 24)));
        }
        return org.telegram.ui.ActionBar.KiwigramThemeConfig.isNothingDesign() ? 16 : 24;
    }

    public static void setGlobalCornerRadiusDp(int dpVal) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(KEY_GLOBAL_CORNER_RADIUS, Math.max(4, Math.min(32, dpVal))).apply();
        notifyUi();
    }

    // ==================== #21 AVATAR GLOW RING ====================

    public static boolean isAvatarGlowRing() {
        return false;
    }

    public static void setAvatarGlowRing(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_AVATAR_GLOW_RING, v).apply();
        notifyUi();
    }

    // ==================== #22 CUSTOM MESSAGE SOUNDS ====================

    public static int getMessageSoundStyle() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getInt(KEY_SOUND_STYLE, SOUND_DEFAULT) : SOUND_DEFAULT;
    }

    public static void setMessageSoundStyle(int style) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(KEY_SOUND_STYLE, style).apply();
    }

    public static String getMessageSoundStyleName() {
        switch (getMessageSoundStyle()) {
            case SOUND_SILENT: return "Без звука";
            case SOUND_SOFT_CLICK: return "Тихий клик";
            case SOUND_KIWI_POP: return "Киви-поп";
            case SOUND_PIXEL_TONE: return "Pixel тон";
            default: return "Стандарт";
        }
    }

    // ==================== #23 ONE-HANDED MODE ====================

    public static boolean isOneHandedMode() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_ONE_HANDED_MODE, false);
    }

    public static void setOneHandedMode(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_ONE_HANDED_MODE, v).apply();
        notifyUi();
    }

    // ==================== SMART FUNCTIONAL TOOLS ====================

    public static boolean isShowMessageSeconds() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_SHOW_MSG_SECONDS, false);
    }

    public static void setShowMessageSeconds(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_SHOW_MSG_SECONDS, v).apply();
        notifyUi();
    }

    public static boolean isShowProfileIdAndRegDate() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_SHOW_PROFILE_ID_REG, true);
    }

    public static void setShowProfileIdAndRegDate(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_SHOW_PROFILE_ID_REG, v).apply();
    }

    public static boolean isAutoSmartCalc() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_AUTO_SMART_CALC, true);
    }

    public static void setAutoSmartCalc(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_AUTO_SMART_CALC, v).apply();
    }

    public static boolean isCleanLinkTrackers() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_CLEAN_LINK_TRACKERS, true);
    }

    public static void setCleanLinkTrackers(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_CLEAN_LINK_TRACKERS, v).apply();
    }

    public static void resetAppearanceExtras() {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit()
                    .remove(KEY_CUSTOM_SLOGAN)
                    .remove(sloganKey())
                    .remove(KEY_WEATHER_EFFECT)
                    .remove(KEY_GLOBAL_UI_FONT)
                    .remove(KEY_GLOBAL_CUSTOM_FONT_NAME)
                    .remove(KEY_SETTINGS_BG_MODE)
                    .remove(KEY_GLOBAL_CORNER_RADIUS)
                    .remove(KEY_AVATAR_GLOW_RING)
                    .remove(KEY_SOUND_STYLE)
                    .remove(KEY_ONE_HANDED_MODE)
                    .apply();
        }
        cachedGlobalCustomTypeface = null;
        cachedSettingsBgBitmap = null;
        settingsBgBitmapLoaded = false;
    }
}
