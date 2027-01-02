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
    private static final String KEY_CUSTOM_BG_COLOR = "custom_bg_color";
    private static final String KEY_CUSTOM_HEADER_COLOR = "custom_header_color";
    private static final String KEY_MATERIAL_YOU_MESSAGES = "material_you_messages";
    private static final String KEY_CHAT_WALLPAPER_STYLE = "chat_wallpaper_style";
    private static final String KEY_CHAT_WALLPAPER_PRESET = "chat_wallpaper_preset";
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
    private static final String KEY_MESSAGES_BLUR_MODE = "messages_blur_mode";
    private static final String KEY_PROFILE_BLUR_MODE = "profile_blur_mode";
    private static final String KEY_TRANSPARENCY = "surface_transparency";
    private static final String KEY_MESSAGE_TRANSPARENCY = "message_transparency";
    private static final String KEY_CENTER_TITLE = "center_title";
    private static final String KEY_HIDE_DIVIDERS = "hide_dividers";
    private static final String KEY_BOTTOM_BAR_RADIUS = "bottom_bar_radius_dp";
    private static final String KEY_BOTTOM_BAR_HIDE_LABELS = "bottom_bar_hide_labels";
    private static final String KEY_BOTTOM_BAR_SHOW_CONTACTS = "bottom_bar_show_contacts";
    private static final String KEY_BOTTOM_BAR_SHOW_CALLS_SETTINGS = "bottom_bar_show_calls_settings";
    private static final String KEY_BOTTOM_BAR_SHOW_PROFILE = "bottom_bar_show_profile";
    private static final String KEY_BOTTOM_BAR_BG_COLOR = "bottom_bar_bg_color";
    private static final String KEY_BOTTOM_BAR_ACTIVE_COLOR = "bottom_bar_active_color";
    private static final String KEY_BOTTOM_BAR_INACTIVE_COLOR = "bottom_bar_inactive_color";
    private static final String KEY_AVATAR_SHAPE = "avatar_shape";
    private static final String KEY_MOTION_BLUR = "motion_blur_enabled";
    private static final String KEY_MOTION_BLUR_STRENGTH = "motion_blur_strength";
    private static final String KEY_LG_REFRACT_INTENSITY = "lg_refract_intensity";
    private static final String KEY_LG_REFRACT_INDEX = "lg_refract_index";
    private static final String KEY_LG_EDGE_THICKNESS = "lg_edge_thickness";
    private static final String KEY_LG_RIM_BRIGHTNESS = "lg_rim_brightness";
    private static final String KEY_IN_MESSAGE_FONT = "in_message_font";
    private static final String KEY_OUT_MESSAGE_FONT = "out_message_font";
    private static final String KEY_IN_CUSTOM_FONT_NAME = "in_custom_font_name";
    private static final String KEY_OUT_CUSTOM_FONT_NAME = "out_custom_font_name";
    private static final String KEY_MESSAGE_SHADOW_ENABLED = "message_shadow_enabled";
    private static final String KEY_MESSAGE_SHADOW_STRENGTH = "message_shadow_strength";
    private static final String KEY_SNOWFALL_ENABLED = "snowfall_enabled";
    private static final String KEY_NOTHING_DESIGN = "nothing_design_beta";
    private static final String KEY_LOCAL_PREMIUM = "local_premium_enabled";
    private static final String KEY_PROFILE_BANNER_MODE = "profile_banner_mode";
    private static final String KEY_PROFILE_BANNER_PRESET = "profile_banner_preset";

    public static final int NOTHING_RED = 0xFFD71921;
    public static final int PROFILE_BANNER_AUTO = 0;
    public static final int PROFILE_BANNER_PRESET = 1;
    public static final int PROFILE_BANNER_CUSTOM = 2;

    public static final int MSG_FONT_DEFAULT = 0;
    public static final int MSG_FONT_BOLD = 1;
    public static final int MSG_FONT_MONOSPACE = 2;
    public static final int MSG_FONT_SERIF = 3;
    public static final int MSG_FONT_ITALIC = 4;
    public static final int MSG_FONT_LIGHT = 5;
    public static final int MSG_FONT_CUSTOM = 6;
    public static final int MSG_FONT_COUNT = 7;

    public static final int BLUR_MODE_NONE = 0;
    public static final int BLUR_MODE_BLUR = 1;
    public static final int BLUR_MODE_LIQUID_GLASS = 2;

    public static final int PALETTE_TONAL = 0;
    public static final int PALETTE_VIBRANT = 1;
    public static final int PALETTE_EXPRESSIVE = 2;
    public static final int PALETTE_MONOCHROME = 3;

    public static final int CONTRAST_STANDARD = 0;
    public static final int CONTRAST_MEDIUM = 1;
    public static final int CONTRAST_HIGH = 2;

    public static final int CHAT_LIST_PIXEL_TILES = 0;
    public static final int CHAT_LIST_COMPACT_TILES = 1;
    public static final int CHAT_LIST_CLASSIC = 2;

    public static final int BADGE_PILL = 0;
    public static final int BADGE_OUTLINE = 1;
    public static final int BADGE_DOT = 2;

    // Google Messages / Material You chat wallpaper styles
    public static final int CHAT_WP_STYLE_GRADIENT = 0;
    public static final int CHAT_WP_STYLE_SOLID = 1;
    public static final int CHAT_WP_STYLE_ORBS = 2;
    public static final int CHAT_WP_STYLE_WAVES = 3;
    public static final int CHAT_WP_STYLE_ORIGINAL = 4;
    public static final int CHAT_WP_STYLE_M3_SHAPES = 5;
    public static final int CHAT_WP_STYLE_TOPO = 6;
    public static final int CHAT_WP_STYLE_MESH_GRAIN = 7;
    public static final int CHAT_WP_STYLE_DOT_GRID = 8;
    public static final int CHAT_WP_STYLE_SILK = 9;

    public static final String[] GOOGLE_CHAT_PRESET_NAMES = new String[]{
            "Небо", "Киви", "Лаванда", "Сакура", "Закат",
            "Океан", "Индиго", "Изумруд", "Янтарь", "Графит"
    };
    public static final int[] GOOGLE_CHAT_PRESET_COLORS = new int[]{
            0xFF1A73E8, 0xFF4F8A24, 0xFF7E57C2, 0xFFD81B60, 0xFFE65100,
            0xFF00897B, 0xFF3949AB, 0xFF2E7D32, 0xFFC67C00, 0xFF546E7A
    };

    public static final String HEADER_TITLE_ACCOUNT = "__ACCOUNT__";

    private static final String KEY_MONET_TINT_STRENGTH = "monet_tint_strength";
    private static final String KEY_MONET_PALETTE_STYLE = "monet_palette_style";
    private static final String KEY_MONET_CONTRAST = "monet_contrast_level";
    private static final String KEY_CHAT_LIST_STYLE = "chat_list_style";
    private static final String KEY_CUSTOM_HEADER_TITLE = "custom_chat_header_title";
    private static final String KEY_HIDE_CHATS_SEARCH = "hide_chats_search_bar";
    private static final String KEY_HIDE_CHATS_STORIES = "hide_chats_stories";
    private static final String KEY_UNREAD_BADGE_STYLE = "unread_badge_style";
    private static final String KEY_OUT_BUBBLE_GRADIENT = "out_bubble_gradient_color";
    private static final String KEY_WEATHER_INTENSITY = "weather_intensity";
    private static final String KEY_SQUIGGLY_PROGRESS = "m3_squiggly_progress";
    private static final String KEY_M3_EXPRESSIVE_MORPH = "m3_expressive_morph";
    private static final String KEY_M3_SPRING_ANIMS = "m3_spring_animations";
    private static final String KEY_M3_SMOOTH_TRANSITIONS = "m3_smooth_transitions";
    private static final String KEY_MOTION_CUES = "kiwigram_motion_cues";
    private static final String KEY_M3_MASTER = "m3_master_enabled";
    private static final String KEY_M3_PLAYER = "m3_player_enabled";
    private static final String KEY_PURE_AMOLED = "pure_amoled_black";
    private static final String KEY_FLOATING_CHAT_INPUT = "floating_chat_input";
    private static final String KEY_KIWI_SEND_LOGO = "kiwi_send_button_logo";
    private static final String KEY_HIDE_INPUT_GIFT = "hide_input_gift_btn";
    private static final String KEY_HIDE_INPUT_BOT = "hide_input_bot_btn";
    private static final String KEY_STICKER_SIZE = "sticker_size_percent";
    private static final String KEY_HIDE_STICKER_TIME = "hide_sticker_time";
    private static final String KEY_PROFILE_AVATAR_BLUR = "profile_avatar_blur_cover";
    private static final String KEY_PROFILE_TINT_BANNER = "profile_tint_from_banner";

    private static int monetTintStrength = 100; // 0..200 percent
    private static int monetPaletteStyle = PALETTE_TONAL;
    private static int monetContrastLevel = CONTRAST_STANDARD;
    private static int chatListStyle = CHAT_LIST_PIXEL_TILES;
    private static String customChatHeaderTitle = "";
    private static boolean hideChatsSearchBar = false;
    private static boolean hideChatsStories = false;
    private static int unreadBadgeStyle = BADGE_PILL;
    private static boolean hasOutBubbleGradient = false;
    private static int outBubbleGradientColor = 0xFF1976D2;
    private static int weatherIntensity = 100; // 30..180 percent
    private static boolean materialYouMaster = true;
    private static boolean materialYouPlayer = true;
    private static boolean squigglyProgressBar = true;
    private static boolean m3ExpressiveMorph = true;
    private static boolean m3SpringAnimations = true;
    private static boolean m3SmoothTransitions = true;
    private static boolean motionCuesEnabled = false;
    private static boolean pureAmoledBlack = false;
    private static boolean floatingChatInput = true;
    private static boolean kiwiSendButtonLogo = true;
    private static boolean hideInputGiftButton = false;
    private static boolean hideInputBotButton = false;
    private static int stickerSizePercent = 100;
    private static boolean hideStickerTime = false;
    private static boolean profileAvatarBlurCover = true;
    private static boolean profileTintFromBanner = true;

    public static final int DEFAULT_ACCENT = 0xFF4F8A24;

    private static boolean loaded = false;
    private static boolean hasAnyOverride = false;
    private static boolean hideMessageTail = false;
    private static boolean autoThemeAccent = true;
    private static boolean useWallpaperColors = false;
    private static boolean amoledDark = true;
    private static boolean classicSettingsLayout = false;
    private static int blurMode = BLUR_MODE_NONE;
    private static int messagesBlurMode = BLUR_MODE_NONE;
    private static int profileBlurMode = BLUR_MODE_NONE;
    private static int surfaceTransparency = 0; // 0..85 percent
    private static int messageTransparency = 0; // 0..85 percent
    private static boolean centerTitle = false;
    private static boolean hideDividers = true;
    private static int bottomBarRadiusDp = 28; // 0..32 dp
    private static boolean bottomBarHideLabels = false;
    private static boolean bottomBarMaterialYou = true;
    private static final String KEY_BOTTOM_BAR_MATERIAL_YOU = "bottom_bar_material_you";
    private static int bottomBarTransparency = 0; // 0..80 percent (0 = solid opaque)
    private static final String KEY_BOTTOM_BAR_TRANSPARENCY = "bottom_bar_transparency";
    private static boolean bottomBarShowContacts = true;
    private static boolean bottomBarShowCallsSettings = true;
    private static boolean bottomBarShowProfile = true;
    private static boolean hasBottomBarBgColor = false;
    private static int bottomBarBgColor = 0xFFEFF3FA;
    private static boolean hasBottomBarActiveColor = false;
    private static int bottomBarActiveColor = DEFAULT_ACCENT;
    private static boolean hasBottomBarInactiveColor = false;
    private static int bottomBarInactiveColor = 0xFF707579;
    private static boolean hasCustomBgColor = false;
    private static int customBgColor = 0xFF141820;
    private static boolean hasCustomHeaderColor = false;
    private static int customHeaderColor = 0xFF1A202C;
    private static boolean materialYouMessages = true;
    private static int chatWallpaperStyle = CHAT_WP_STYLE_GRADIENT;
    private static int chatWallpaperPreset = -1; // -1 = follow active accent, 0..9 = Google Messages palette
    private static KiwigramMaterialWallpaperDrawable cachedMaterialWallpaper;

    private static int avatarShape = KiwigramAvatarShape.CIRCLE;
    private static boolean motionBlurEnabled = false;
    private static int motionBlurStrength = 50; // 0..100 percent
    private static int lgRefractIntensity = 100; // 0..200 percent
    private static int lgRefractIndex = 150;     // 100..240 (1.00..2.40 IOR)
    private static int lgEdgeThickness = 100;    // 20..250 percent
    private static int lgRimBrightness = 100;    // 0..200 percent
    private static int inMessageFont = MSG_FONT_DEFAULT;
    private static int outMessageFont = MSG_FONT_DEFAULT;
    private static String inCustomFontName = null;
    private static String outCustomFontName = null;
    private static android.graphics.Typeface cachedInCustomTypeface = null;
    private static android.graphics.Typeface cachedOutCustomTypeface = null;
    private static boolean messageShadowEnabled = false;
    private static int messageShadowStrength = 45; // 10..100 percent
    private static boolean snowfallEnabled = false;
    private static boolean nothingDesign = false;
    private static boolean localPremium = false;
    private static int profileBannerMode = PROFILE_BANNER_AUTO;
    private static int profileBannerPreset = 0;
    private static boolean profileBannerBlendWithBg = true;
    private static boolean profileBannerShowOnOthers = true;
    private static final String KEY_PROFILE_BANNER_BLEND = "profile_banner_blend_bg";
    private static final String KEY_PROFILE_BANNER_OTHERS = "profile_banner_show_others";
    private static android.graphics.Typeface cachedNothingTypeface = null;
    private static android.graphics.Bitmap cachedProfileBannerBitmap = null;
    private static boolean profileBannerBitmapLoaded = false;
    private static String cachedBannerAccountTag = null;

    public static String getCurrentAccountTag() {
        try {
            int acc = org.telegram.messenger.UserConfig.selectedAccount;
            long uid = org.telegram.messenger.UserConfig.getInstance(acc).getClientUserId();
            return uid != 0 ? ("u" + uid) : ("a" + acc);
        } catch (Throwable ignored) {
            return "a0";
        }
    }

    public static void onAccountSwitched() {
        cachedProfileBannerBitmap = null;
        profileBannerBitmapLoaded = false;
        cachedBannerAccountTag = null;
        KiwigramAvatarShape.current = getAvatarShape();
        notifyThemeChanged();
    }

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
        autoThemeAccent = true;
        useWallpaperColors = prefs.getBoolean(KEY_WALLPAPER_COLORS, isWallpaperColorsSupported());
        amoledDark = prefs.getBoolean(KEY_AMOLED_DARK, true);
        classicSettingsLayout = prefs.getBoolean(KEY_CLASSIC_SETTINGS, false);
        blurMode = prefs.getInt(KEY_BLUR_MODE, BLUR_MODE_NONE);
        messagesBlurMode = prefs.getInt(KEY_MESSAGES_BLUR_MODE, BLUR_MODE_NONE);
        profileBlurMode = prefs.getInt(KEY_PROFILE_BLUR_MODE, blurMode);
        surfaceTransparency = prefs.getInt(KEY_TRANSPARENCY, 0);
        messageTransparency = prefs.getInt(KEY_MESSAGE_TRANSPARENCY, 0);
        centerTitle = prefs.getBoolean(KEY_CENTER_TITLE, false);
        hideDividers = prefs.getBoolean(KEY_HIDE_DIVIDERS, true);
        bottomBarRadiusDp = prefs.getInt(KEY_BOTTOM_BAR_RADIUS, 28);
        bottomBarHideLabels = prefs.getBoolean(KEY_BOTTOM_BAR_HIDE_LABELS, false);
        bottomBarMaterialYou = prefs.getBoolean(KEY_BOTTOM_BAR_MATERIAL_YOU, true);
        bottomBarTransparency = Math.max(0, Math.min(80, prefs.getInt(KEY_BOTTOM_BAR_TRANSPARENCY, 0)));
        bottomBarShowContacts = prefs.getBoolean(KEY_BOTTOM_BAR_SHOW_CONTACTS, true);
        bottomBarShowCallsSettings = prefs.getBoolean(KEY_BOTTOM_BAR_SHOW_CALLS_SETTINGS, true);
        bottomBarShowProfile = prefs.getBoolean(KEY_BOTTOM_BAR_SHOW_PROFILE, true);
        hasBottomBarBgColor = prefs.contains(KEY_BOTTOM_BAR_BG_COLOR);
        bottomBarBgColor = prefs.getInt(KEY_BOTTOM_BAR_BG_COLOR, 0xFFEFF3FA);
        hasBottomBarActiveColor = prefs.contains(KEY_BOTTOM_BAR_ACTIVE_COLOR);
        bottomBarActiveColor = prefs.getInt(KEY_BOTTOM_BAR_ACTIVE_COLOR, DEFAULT_ACCENT);
        hasBottomBarInactiveColor = prefs.contains(KEY_BOTTOM_BAR_INACTIVE_COLOR);
        bottomBarInactiveColor = prefs.getInt(KEY_BOTTOM_BAR_INACTIVE_COLOR, 0xFF707579);
        hasCustomBgColor = prefs.contains(KEY_CUSTOM_BG_COLOR);
        customBgColor = prefs.getInt(KEY_CUSTOM_BG_COLOR, 0xFF141820);
        hasCustomHeaderColor = prefs.contains(KEY_CUSTOM_HEADER_COLOR);
        customHeaderColor = prefs.getInt(KEY_CUSTOM_HEADER_COLOR, 0xFF1A202C);
        materialYouMessages = prefs.getBoolean(KEY_MATERIAL_YOU_MESSAGES, true);
        chatWallpaperStyle = Math.max(CHAT_WP_STYLE_GRADIENT, Math.min(CHAT_WP_STYLE_SILK, prefs.getInt(KEY_CHAT_WALLPAPER_STYLE, CHAT_WP_STYLE_GRADIENT)));
        chatWallpaperPreset = Math.max(-1, Math.min(GOOGLE_CHAT_PRESET_COLORS.length - 1, prefs.getInt(KEY_CHAT_WALLPAPER_PRESET, -1)));
        avatarShape = KiwigramAvatarShape.sanitize(prefs.getInt(KEY_AVATAR_SHAPE + "_" + getCurrentAccountTag(), KiwigramAvatarShape.CIRCLE));
        KiwigramAvatarShape.current = avatarShape;
        motionBlurEnabled = prefs.getBoolean(KEY_MOTION_BLUR, false);
        motionBlurStrength = Math.max(0, Math.min(100, prefs.getInt(KEY_MOTION_BLUR_STRENGTH, 50)));
        KiwigramMotionBlur.configure(motionBlurEnabled, motionBlurStrength);
        lgRefractIntensity = Math.max(0, Math.min(200, prefs.getInt(KEY_LG_REFRACT_INTENSITY, 100)));
        lgRefractIndex = Math.max(100, Math.min(240, prefs.getInt(KEY_LG_REFRACT_INDEX, 150)));
        lgEdgeThickness = Math.max(20, Math.min(250, prefs.getInt(KEY_LG_EDGE_THICKNESS, 100)));
        lgRimBrightness = Math.max(0, Math.min(200, prefs.getInt(KEY_LG_RIM_BRIGHTNESS, 100)));
        inMessageFont = sanitizeMessageFont(prefs.getInt(KEY_IN_MESSAGE_FONT, MSG_FONT_DEFAULT));
        outMessageFont = sanitizeMessageFont(prefs.getInt(KEY_OUT_MESSAGE_FONT, MSG_FONT_DEFAULT));
        inCustomFontName = prefs.getString(KEY_IN_CUSTOM_FONT_NAME, null);
        outCustomFontName = prefs.getString(KEY_OUT_CUSTOM_FONT_NAME, null);
        messageShadowEnabled = prefs.getBoolean(KEY_MESSAGE_SHADOW_ENABLED, false);
        messageShadowStrength = Math.max(10, Math.min(100, prefs.getInt(KEY_MESSAGE_SHADOW_STRENGTH, 45)));
        snowfallEnabled = prefs.getBoolean(KEY_SNOWFALL_ENABLED, false);
        nothingDesign = false;
        localPremium = prefs.getBoolean(KEY_LOCAL_PREMIUM, false);
        profileBannerMode = prefs.getInt(KEY_PROFILE_BANNER_MODE, PROFILE_BANNER_AUTO);
        profileBannerPreset = Math.max(0, Math.min(5, prefs.getInt(KEY_PROFILE_BANNER_PRESET, 0)));
        profileBannerBlendWithBg = prefs.getBoolean(KEY_PROFILE_BANNER_BLEND, true);
        profileBannerShowOnOthers = prefs.getBoolean(KEY_PROFILE_BANNER_OTHERS, true);
        pureAmoledBlack = prefs.getBoolean(KEY_PURE_AMOLED, false);
        floatingChatInput = prefs.getBoolean(KEY_FLOATING_CHAT_INPUT, true);
        kiwiSendButtonLogo = prefs.getBoolean(KEY_KIWI_SEND_LOGO, true);
        hideInputGiftButton = prefs.getBoolean(KEY_HIDE_INPUT_GIFT, false);
        hideInputBotButton = prefs.getBoolean(KEY_HIDE_INPUT_BOT, false);
        stickerSizePercent = Math.max(50, Math.min(100, prefs.getInt(KEY_STICKER_SIZE, 100)));
        hideStickerTime = prefs.getBoolean(KEY_HIDE_STICKER_TIME, false);
        profileAvatarBlurCover = prefs.getBoolean(KEY_PROFILE_AVATAR_BLUR, true);
        profileTintFromBanner = prefs.getBoolean(KEY_PROFILE_TINT_BANNER, true);

        monetTintStrength = 100;
        monetPaletteStyle = Math.max(PALETTE_TONAL, Math.min(PALETTE_MONOCHROME, prefs.getInt(KEY_MONET_PALETTE_STYLE, PALETTE_TONAL)));
        monetContrastLevel = CONTRAST_STANDARD;
        chatListStyle = Math.max(CHAT_LIST_PIXEL_TILES, Math.min(CHAT_LIST_CLASSIC, prefs.getInt(KEY_CHAT_LIST_STYLE, CHAT_LIST_PIXEL_TILES)));
        customChatHeaderTitle = prefs.getString(KEY_CUSTOM_HEADER_TITLE, "");
        if (customChatHeaderTitle == null) customChatHeaderTitle = "";
        hideChatsSearchBar = prefs.getBoolean(KEY_HIDE_CHATS_SEARCH, false);
        hideChatsStories = prefs.getBoolean(KEY_HIDE_CHATS_STORIES, false);
        unreadBadgeStyle = Math.max(BADGE_PILL, Math.min(BADGE_DOT, prefs.getInt(KEY_UNREAD_BADGE_STYLE, BADGE_PILL)));
        hasOutBubbleGradient = prefs.contains(KEY_OUT_BUBBLE_GRADIENT);
        outBubbleGradientColor = prefs.getInt(KEY_OUT_BUBBLE_GRADIENT, 0xFF1976D2);
        weatherIntensity = Math.max(30, Math.min(180, prefs.getInt(KEY_WEATHER_INTENSITY, 100)));
        materialYouMaster = prefs.getBoolean(KEY_M3_MASTER, true);
        materialYouPlayer = prefs.getBoolean(KEY_M3_PLAYER, true);
        squigglyProgressBar = prefs.getBoolean(KEY_SQUIGGLY_PROGRESS, true);
        m3ExpressiveMorph = prefs.getBoolean(KEY_M3_EXPRESSIVE_MORPH, true);
        m3SpringAnimations = prefs.getBoolean(KEY_M3_SPRING_ANIMS, true);
        m3SmoothTransitions = prefs.getBoolean(KEY_M3_SMOOTH_TRANSITIONS, true);
        motionCuesEnabled = prefs.getBoolean(KEY_MOTION_CUES, false);

        updateHasAny();
    }

    private static void updateDerivedAccent() {
        accentDarkColor = darkenColor(accentColor, 0.85f);
        accentLightColor = lightenColor(accentColor, 0.16f);
    }

    private static void updateHasAny() {
        hasAnyOverride = true;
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
        return pureAmoledBlack;
    }

    public static void setAmoledDark(boolean enabled) {
        ensureLoaded();
        pureAmoledBlack = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_PURE_AMOLED, enabled).apply();
        updateHasAny();
        notifyThemeChanged();
    }

    public static boolean isFloatingChatInput() {
        ensureLoaded();
        return floatingChatInput;
    }

    public static void setFloatingChatInput(boolean enabled) {
        ensureLoaded();
        floatingChatInput = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_FLOATING_CHAT_INPUT, enabled).apply();
        notifyThemeChanged();
    }

    public static boolean isKiwiSendButtonLogo() {
        ensureLoaded();
        return kiwiSendButtonLogo;
    }

    public static void setKiwiSendButtonLogo(boolean enabled) {
        ensureLoaded();
        kiwiSendButtonLogo = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_KIWI_SEND_LOGO, enabled).apply();
        notifyThemeChanged();
    }

    public static boolean isHideInputGiftButton() {
        ensureLoaded();
        return hideInputGiftButton;
    }

    public static void setHideInputGiftButton(boolean enabled) {
        ensureLoaded();
        hideInputGiftButton = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_HIDE_INPUT_GIFT, enabled).apply();
        notifyThemeChanged();
    }

    public static boolean isHideInputBotButton() {
        ensureLoaded();
        return hideInputBotButton;
    }

    public static void setHideInputBotButton(boolean enabled) {
        ensureLoaded();
        hideInputBotButton = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_HIDE_INPUT_BOT, enabled).apply();
        notifyThemeChanged();
    }

    public static int getStickerSizePercent() {
        ensureLoaded();
        return stickerSizePercent;
    }

    public static void setStickerSizePercent(int percent) {
        ensureLoaded();
        stickerSizePercent = Math.max(50, Math.min(100, percent));
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putInt(KEY_STICKER_SIZE, stickerSizePercent).apply();
        notifyThemeChanged();
    }

    public static boolean isHideStickerTime() {
        ensureLoaded();
        return hideStickerTime;
    }

    public static void setHideStickerTime(boolean enabled) {
        ensureLoaded();
        hideStickerTime = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_HIDE_STICKER_TIME, enabled).apply();
        notifyThemeChanged();
    }

    public static boolean isProfileAvatarBlurCover() {
        ensureLoaded();
        return profileAvatarBlurCover;
    }

    public static void setProfileAvatarBlurCover(boolean enabled) {
        ensureLoaded();
        profileAvatarBlurCover = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_PROFILE_AVATAR_BLUR, enabled).apply();
        notifyThemeChanged();
    }

    public static boolean isProfileTintFromBanner() {
        ensureLoaded();
        return profileTintFromBanner;
    }

    public static void setProfileTintFromBanner(boolean enabled) {
        ensureLoaded();
        profileTintFromBanner = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_PROFILE_TINT_BANNER, enabled).apply();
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
        Theme.ThemeInfo currentTheme = Theme.getCurrentTheme();
        return getSystemWallpaperAccent(currentTheme != null && currentTheme.isDark());
    }

    public static int getSystemWallpaperAccent(boolean dark) {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                if (dark) {
                    int a200 = ctx.getColor(android.R.color.system_accent1_200) | 0xFF000000;
                    int a300 = ctx.getColor(android.R.color.system_accent1_300) | 0xFF000000;
                    return androidx.core.graphics.ColorUtils.blendARGB(a200, a300, 0.35f) | 0xFF000000;
                } else {
                    return ctx.getColor(android.R.color.system_accent1_600) | 0xFF000000;
                }
            } catch (Throwable ignored) {}
        }
        return dark ? lightenColor(DEFAULT_ACCENT, 0.25f) : DEFAULT_ACCENT;
    }

    public static int getSystemWallpaperSurface(boolean dark) {
        return getMonetSurface(dark, 0, getSystemWallpaperAccent(dark));
    }

    /**
     * Authentic Android 12-16 Material You 5-tier Monet tonal surface scale,
     * responsive to Monet Tint Strength (0..200%), Palette Style, and Contrast Level.
     */
    public static int getMonetSurface(boolean dark, int level, int effAccent) {
        ensureLoaded();
        final float tintScale = monetPaletteStyle == PALETTE_MONOCHROME
                ? 0f
                : (monetTintStrength / 100f) * (monetPaletteStyle == PALETTE_EXPRESSIVE ? 1.25f : (monetPaletteStyle == PALETTE_VIBRANT ? 1.15f : 1.0f));
        final float contrastBoost = monetContrastLevel == CONTRAST_HIGH ? 1.35f : (monetContrastLevel == CONTRAST_MEDIUM ? 1.18f : 1.0f);

        Context ctx = ApplicationLoader.applicationContext;
        if (useWallpaperColors && monetPaletteStyle == PALETTE_TONAL && monetTintStrength == 100 && monetContrastLevel == CONTRAST_STANDARD
                && ctx != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                if (dark) {
                    int n1_900 = ctx.getColor(android.R.color.system_neutral1_900) | 0xFF000000;
                    int n2_900 = ctx.getColor(android.R.color.system_neutral2_900) | 0xFF000000;
                    int n2_800 = ctx.getColor(android.R.color.system_neutral2_800) | 0xFF000000;
                    int a2_800 = ctx.getColor(android.R.color.system_accent2_800) | 0xFF000000;
                    switch (level) {
                        case 0:
                            return androidx.core.graphics.ColorUtils.blendARGB(n1_900, n2_900, 0.55f);
                        case 1:
                            return androidx.core.graphics.ColorUtils.blendARGB(n2_900, n2_800, 0.38f);
                        case 2:
                            return androidx.core.graphics.ColorUtils.blendARGB(n2_900, n2_800, 0.65f);
                        case 3:
                            return androidx.core.graphics.ColorUtils.blendARGB(n2_800, a2_800, 0.32f);
                        case 4:
                        default:
                            return androidx.core.graphics.ColorUtils.blendARGB(n2_800, a2_800, 0.52f);
                    }
                } else {
                    int n1_10 = ctx.getColor(android.R.color.system_neutral1_10) | 0xFF000000;
                    int n2_50 = ctx.getColor(android.R.color.system_neutral2_50) | 0xFF000000;
                    int a1_50 = ctx.getColor(android.R.color.system_accent1_50) | 0xFF000000;
                    int a2_100 = ctx.getColor(android.R.color.system_accent2_100) | 0xFF000000;
                    switch (level) {
                        case 0:
                            return androidx.core.graphics.ColorUtils.blendARGB(n2_50, a1_50, 0.45f);
                        case 1:
                            return androidx.core.graphics.ColorUtils.blendARGB(n1_10, a1_50, 0.14f);
                        case 2:
                            return androidx.core.graphics.ColorUtils.blendARGB(n2_50, a2_100, 0.30f);
                        case 3:
                            return androidx.core.graphics.ColorUtils.blendARGB(a1_50, a2_100, 0.42f);
                        case 4:
                        default:
                            return androidx.core.graphics.ColorUtils.blendARGB(a1_50, a2_100, 0.62f);
                    }
                }
            } catch (Throwable ignored) {}
        }
        if (dark) {
            int base;
            float ratio;
            switch (level) {
                case 0:
                    base = monetContrastLevel == CONTRAST_HIGH ? 0xFF08090C : 0xFF101217;
                    ratio = 0.16f;
                    break;
                case 1:
                    base = monetContrastLevel == CONTRAST_HIGH ? 0xFF1A1E26 : 0xFF191D24;
                    ratio = 0.19f;
                    break;
                case 2:
                    base = 0xFF212630;
                    ratio = 0.22f;
                    break;
                case 3:
                    base = 0xFF252B36;
                    ratio = 0.26f;
                    break;
                case 4:
                default:
                    base = 0xFF282F3C;
                    ratio = 0.30f;
                    break;
            }
            float clamped = Math.max(0f, Math.min(0.45f, ratio * tintScale));
            return androidx.core.graphics.ColorUtils.blendARGB(base, effAccent, clamped);
        } else {
            int base;
            float ratio;
            switch (level) {
                case 0:
                    base = monetContrastLevel == CONTRAST_HIGH ? 0xFFE3E8F2 : 0xFFEEF2FA;
                    ratio = 0.17f * contrastBoost;
                    break;
                case 1:
                    base = monetContrastLevel == CONTRAST_HIGH ? 0xFFFFFFFF : 0xFFFCFDFF;
                    ratio = 0.07f;
                    break;
                case 2:
                    base = 0xFFEBEFF8;
                    ratio = 0.15f;
                    break;
                case 3:
                    base = 0xFFE7EDF8;
                    ratio = 0.20f;
                    break;
                case 4:
                default:
                    base = 0xFFE2E9F7;
                    ratio = 0.25f;
                    break;
            }
            float clamped = Math.max(0f, Math.min(0.40f, ratio * tintScale));
            return androidx.core.graphics.ColorUtils.blendARGB(base, effAccent, clamped);
        }
    }

    public static int getPrimaryContainer(boolean dark, int effAccent) {
        ensureLoaded();
        if (monetPaletteStyle == PALETTE_MONOCHROME) {
            return dark ? 0xFF2E3138 : 0xFFE2E5EC;
        }
        Context ctx = ApplicationLoader.applicationContext;
        if (useWallpaperColors && monetPaletteStyle == PALETTE_TONAL && monetTintStrength == 100 && monetContrastLevel == CONTRAST_STANDARD
                && ctx != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                int res = dark ? android.R.color.system_accent1_700 : android.R.color.system_accent1_100;
                return ctx.getColor(res) | 0xFF000000;
            } catch (Throwable ignored) {}
        }
        float tintScale = Math.max(0.25f, Math.min(1.6f, monetTintStrength / 100f));
        return dark
                ? androidx.core.graphics.ColorUtils.blendARGB(0xFF1D222C, effAccent, Math.min(0.62f, 0.36f * tintScale))
                : androidx.core.graphics.ColorUtils.blendARGB(0xFFFFFFFF, effAccent, Math.min(0.45f, 0.22f * tintScale));
    }

    public static int applyPaletteStyleToAccent(int baseAccent, boolean isDark) {
        ensureLoaded();
        if (monetPaletteStyle == PALETTE_MONOCHROME) {
            return isDark ? 0xFFE2E5EC : 0xFF22252A;
        }
        if (monetPaletteStyle == PALETTE_VIBRANT || monetPaletteStyle == PALETTE_EXPRESSIVE) {
            float[] hsv = new float[3];
            Color.colorToHSV(baseAccent, hsv);
            hsv[1] = Math.min(1.0f, hsv[1] * (monetPaletteStyle == PALETTE_EXPRESSIVE ? 1.32f : 1.18f));
            if (isDark) {
                hsv[2] = Math.max(hsv[2], monetPaletteStyle == PALETTE_EXPRESSIVE ? 0.88f : 0.80f);
            }
            return Color.HSVToColor(0xFF, hsv);
        }
        return baseAccent;
    }

    // ==================== PALETTE STUDIO & FULL CUSTOMIZATION GETTERS/SETTERS ====================

    public static int getMonetTintStrength() { ensureLoaded(); return monetTintStrength; }
    public static void setMonetTintStrength(int percent) {
        ensureLoaded();
        monetTintStrength = Math.max(0, Math.min(200, percent));
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(KEY_MONET_TINT_STRENGTH, monetTintStrength).apply();
        notifyThemeChanged();
    }

    public static int getMonetPaletteStyle() { ensureLoaded(); return monetPaletteStyle; }
    public static String getMonetPaletteStyleName(int style) {
        switch (style) {
            case PALETTE_VIBRANT: return "Сочный (Vibrant)";
            case PALETTE_EXPRESSIVE: return "Экспрессивный";
            case PALETTE_MONOCHROME: return "Монохром";
            case PALETTE_TONAL:
            default: return "Стандарт (Pixel)";
        }
    }
    public static void setMonetPaletteStyle(int style) {
        ensureLoaded();
        monetPaletteStyle = Math.max(PALETTE_TONAL, Math.min(PALETTE_MONOCHROME, style));
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(KEY_MONET_PALETTE_STYLE, monetPaletteStyle).apply();
        notifyThemeChanged();
    }

    public static int getMonetContrastLevel() { ensureLoaded(); return monetContrastLevel; }
    public static String getMonetContrastName(int level) {
        switch (level) {
            case CONTRAST_MEDIUM: return "Средний";
            case CONTRAST_HIGH: return "Высокий";
            case CONTRAST_STANDARD:
            default: return "Стандарт";
        }
    }
    public static void setMonetContrastLevel(int level) {
        ensureLoaded();
        monetContrastLevel = Math.max(CONTRAST_STANDARD, Math.min(CONTRAST_HIGH, level));
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(KEY_MONET_CONTRAST, monetContrastLevel).apply();
        notifyThemeChanged();
    }

    public static int getChatListStyle() { ensureLoaded(); return chatListStyle; }
    public static String getChatListStyleName(int style) {
        switch (style) {
            case CHAT_LIST_COMPACT_TILES: return "Компактные плитки";
            case CHAT_LIST_CLASSIC: return "Сплошной (Классика)";
            case CHAT_LIST_PIXEL_TILES:
            default: return "Плитки Pixel OS";
        }
    }
    public static void setChatListStyle(int style) {
        ensureLoaded();
        chatListStyle = Math.max(CHAT_LIST_PIXEL_TILES, Math.min(CHAT_LIST_CLASSIC, style));
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(KEY_CHAT_LIST_STYLE, chatListStyle).apply();
        notifyThemeChanged();
    }

    public static String getCustomChatHeaderTitleRaw() { ensureLoaded(); return customChatHeaderTitle; }
    public static String resolveChatHeaderTitle(int account) {
        ensureLoaded();
        if (customChatHeaderTitle == null || customChatHeaderTitle.isEmpty()) {
            return "Kiwigram";
        }
        if (HEADER_TITLE_ACCOUNT.equals(customChatHeaderTitle)) {
            try {
                org.telegram.tgnet.TLRPC.User u = org.telegram.messenger.UserConfig.getInstance(account).getCurrentUser();
                if (u != null && u.first_name != null && !u.first_name.isEmpty()) {
                    return u.first_name;
                }
            } catch (Throwable ignored) {}
            return "Kiwigram";
        }
        return customChatHeaderTitle;
    }
    public static void setCustomChatHeaderTitle(String title) {
        ensureLoaded();
        customChatHeaderTitle = title != null ? title.trim() : "";
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putString(KEY_CUSTOM_HEADER_TITLE, customChatHeaderTitle).apply();
        notifyThemeChanged();
    }

    public static boolean isHideChatsSearchBar() { ensureLoaded(); return hideChatsSearchBar; }
    public static void setHideChatsSearchBar(boolean hide) {
        ensureLoaded();
        hideChatsSearchBar = hide;
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_HIDE_CHATS_SEARCH, hide).apply();
        notifyThemeChanged();
    }

    public static boolean isHideChatsStories() { ensureLoaded(); return hideChatsStories; }
    public static void setHideChatsStories(boolean hide) {
        ensureLoaded();
        hideChatsStories = hide;
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_HIDE_CHATS_STORIES, hide).apply();
        notifyThemeChanged();
    }

    public static int getUnreadBadgeStyle() { ensureLoaded(); return unreadBadgeStyle; }
    public static String getUnreadBadgeStyleName(int style) {
        switch (style) {
            case BADGE_OUTLINE: return "Контурная пилюля";
            case BADGE_DOT: return "Компактная точка";
            case BADGE_PILL:
            default: return "Пилюля (Стандарт)";
        }
    }
    public static void setUnreadBadgeStyle(int style) {
        ensureLoaded();
        unreadBadgeStyle = Math.max(BADGE_PILL, Math.min(BADGE_DOT, style));
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(KEY_UNREAD_BADGE_STYLE, unreadBadgeStyle).apply();
        notifyThemeChanged();
    }

    public static boolean hasCustomOutBubbleGradient() { ensureLoaded(); return hasOutBubbleGradient; }
    public static int getOutBubbleGradientColor() { ensureLoaded(); return outBubbleGradientColor; }
    public static void setOutBubbleGradientColor(Integer color) {
        ensureLoaded();
        SharedPreferences p = getPrefs();
        if (color == null) {
            hasOutBubbleGradient = false;
            if (p != null) p.edit().remove(KEY_OUT_BUBBLE_GRADIENT).apply();
        } else {
            hasOutBubbleGradient = true;
            outBubbleGradientColor = color | 0xFF000000;
            if (p != null) p.edit().putInt(KEY_OUT_BUBBLE_GRADIENT, outBubbleGradientColor).apply();
        }
        notifyThemeChanged();
    }

    public static int getWeatherIntensity() { ensureLoaded(); return weatherIntensity; }
    public static void setWeatherIntensity(int percent) {
        ensureLoaded();
        weatherIntensity = Math.max(30, Math.min(180, percent));
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putInt(KEY_WEATHER_INTENSITY, weatherIntensity).apply();
        notifyThemeChanged();
    }

    public static int getOnAccentColor(int accent) {
        return androidx.core.graphics.ColorUtils.calculateLuminance(accent) > 0.44 ? 0xFF101318 : 0xFFFFFFFF;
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

    /**
     * Resolves the accent color from the active Telegram theme without falling back to hardcoded kiwi green
     * when ThemeAccent is null or accentColor == 0 (e.g., Blue, Day, Night, Classic, custom .attheme).
     */
    private static int resolveThemeAutoAccent(Theme.ThemeInfo currentTheme, boolean isDark) {
        int candidate = 0;
        if (currentTheme != null) {
            Theme.ThemeAccent accent = currentTheme.getAccent(false);
            if (accent != null && accent.accentColor != 0) {
                candidate = accent.accentColor | 0xFF000000;
            }
        }
        if (candidate == 0) {
            int raw = Theme.getRawThemeColor(Theme.key_featuredStickers_addButton);
            if (raw != 0 && (raw & 0x00FFFFFF) != 0) {
                candidate = raw | 0xFF000000;
            }
        }
        if (candidate == 0) {
            int raw = Theme.getRawThemeColor(Theme.key_windowBackgroundWhiteBlueText4);
            if (raw != 0 && (raw & 0x00FFFFFF) != 0) {
                candidate = raw | 0xFF000000;
            }
        }
        if (candidate == 0) {
            int raw = Theme.getRawThemeColor(Theme.key_actionBarDefault);
            if (raw != 0) {
                float[] hsv = new float[3];
                Color.colorToHSV(raw | 0xFF000000, hsv);
                if (hsv[1] > 0.12f) {
                    candidate = raw | 0xFF000000;
                }
            }
        }
        if (candidate == 0) {
            return DEFAULT_ACCENT;
        }
        if (isDark) {
            float[] hsv = new float[3];
            Color.colorToHSV(candidate, hsv);
            if (hsv[2] < 0.52f) {
                // Brighten the SAME hue instead of replacing with hardcoded green!
                hsv[2] = 0.74f;
                if (hsv[1] > 0.72f) hsv[1] = 0.72f;
                candidate = Color.HSVToColor(0xFF, hsv);
            }
        }
        return candidate;
    }

    /**
     * Called when the user explicitly selects a Telegram theme or theme accent in Chat Settings,
     * so the chosen Telegram theme's accent and outgoing message bubbles actually take effect.
     */
    public static void onTelegramThemeExplicitlySelected() {
        ensureLoaded();
        if (!hasAccent && !useWallpaperColors && autoThemeAccent && !hasCustomBgColor && !hasCustomHeaderColor) {
            return;
        }
        hasAccent = false;
        useWallpaperColors = false;
        autoThemeAccent = true;
        hasCustomBgColor = false;
        hasCustomHeaderColor = false;
        materialYouMessages = true;
        chatWallpaperStyle = CHAT_WP_STYLE_GRADIENT;
        chatWallpaperPreset = -1;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit()
                    .remove(KEY_ACCENT)
                    .remove(KEY_CUSTOM_BG_COLOR)
                    .remove(KEY_CUSTOM_HEADER_COLOR)
                    .putBoolean(KEY_WALLPAPER_COLORS, false)
                    .putBoolean(KEY_AUTO_ACCENT, true)
                    .apply();
        }
        updateHasAny();
    }

    public static boolean hasCustomBgColor() {
        ensureLoaded();
        return hasCustomBgColor;
    }

    public static int getCustomBgColor() {
        ensureLoaded();
        return hasCustomBgColor ? customBgColor : Theme.getColor(Theme.key_windowBackgroundGray);
    }

    public static void setCustomBgColor(Integer color) {
        ensureLoaded();
        SharedPreferences prefs = getPrefs();
        if (color == null) {
            hasCustomBgColor = false;
            if (prefs != null) prefs.edit().remove(KEY_CUSTOM_BG_COLOR).apply();
        } else {
            hasCustomBgColor = true;
            customBgColor = color | 0xFF000000;
            if (prefs != null) prefs.edit().putInt(KEY_CUSTOM_BG_COLOR, customBgColor).apply();
        }
        updateHasAny();
        notifyThemeChanged();
    }

    public static boolean hasCustomHeaderColor() {
        ensureLoaded();
        return hasCustomHeaderColor;
    }

    public static int getCustomHeaderColor() {
        ensureLoaded();
        return hasCustomHeaderColor ? customHeaderColor : Theme.getColor(Theme.key_actionBarDefault);
    }

    public static void setCustomHeaderColor(Integer color) {
        ensureLoaded();
        SharedPreferences prefs = getPrefs();
        if (color == null) {
            hasCustomHeaderColor = false;
            if (prefs != null) prefs.edit().remove(KEY_CUSTOM_HEADER_COLOR).apply();
        } else {
            hasCustomHeaderColor = true;
            customHeaderColor = color | 0xFF000000;
            if (prefs != null) prefs.edit().putInt(KEY_CUSTOM_HEADER_COLOR, customHeaderColor).apply();
        }
        updateHasAny();
        notifyThemeChanged();
    }

    public static boolean isMaterialYouMessages() {
        ensureLoaded();
        return materialYouMaster && materialYouMessages;
    }

    public static void setMaterialYouMessages(boolean enabled) {
        ensureLoaded();
        materialYouMessages = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_MATERIAL_YOU_MESSAGES, enabled).apply();
        notifyThemeChanged();
    }

    public static int getChatWallpaperStyle() {
        ensureLoaded();
        return chatWallpaperStyle;
    }

    public static void setChatWallpaperStyle(int style) {
        ensureLoaded();
        chatWallpaperStyle = Math.max(CHAT_WP_STYLE_GRADIENT, Math.min(CHAT_WP_STYLE_SILK, style));
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putInt(KEY_CHAT_WALLPAPER_STYLE, chatWallpaperStyle).apply();
        notifyThemeChanged();
    }

    public static String getChatWallpaperStyleName(int style) {
        switch (style) {
            case CHAT_WP_STYLE_SOLID: return "Монотон";
            case CHAT_WP_STYLE_ORBS: return "Сферы";
            case CHAT_WP_STYLE_WAVES: return "Волны";
            case CHAT_WP_STYLE_M3_SHAPES: return "Фигуры M3";
            case CHAT_WP_STYLE_TOPO: return "Топография";
            case CHAT_WP_STYLE_MESH_GRAIN: return "Mesh-зерно";
            case CHAT_WP_STYLE_DOT_GRID: return "Сетка точек";
            case CHAT_WP_STYLE_SILK: return "Шёлк";
            case CHAT_WP_STYLE_ORIGINAL: return "Оригинал ТГ";
            case CHAT_WP_STYLE_GRADIENT:
            default: return "Градиент";
        }
    }

    public static int getChatWallpaperPreset() {
        ensureLoaded();
        return chatWallpaperPreset;
    }

    public static void setChatWallpaperPreset(int preset) {
        ensureLoaded();
        chatWallpaperPreset = Math.max(-1, Math.min(GOOGLE_CHAT_PRESET_COLORS.length - 1, preset));
        if (chatWallpaperPreset >= 0 && chatWallpaperStyle == CHAT_WP_STYLE_ORIGINAL) {
            chatWallpaperStyle = CHAT_WP_STYLE_GRADIENT;
        }
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit()
                    .putInt(KEY_CHAT_WALLPAPER_PRESET, chatWallpaperPreset)
                    .putInt(KEY_CHAT_WALLPAPER_STYLE, chatWallpaperStyle)
                    .apply();
        }
        notifyThemeChanged();
    }

    public static String getChatWallpaperSummary() {
        ensureLoaded();
        if (chatWallpaperStyle == CHAT_WP_STYLE_ORIGINAL) {
            return "Оригинал ТГ";
        }
        String palette = chatWallpaperPreset >= 0 && chatWallpaperPreset < GOOGLE_CHAT_PRESET_NAMES.length
                ? GOOGLE_CHAT_PRESET_NAMES[chatWallpaperPreset]
                : "По акценту";
        return palette + " • " + getChatWallpaperStyleName(chatWallpaperStyle);
    }

    public static boolean shouldUseMaterialYouChatWallpaper() {
        ensureLoaded();
        if (chatWallpaperStyle == CHAT_WP_STYLE_ORIGINAL) {
            return false;
        }
        Theme.ThemeInfo currentTheme = Theme.getCurrentTheme();
        boolean isCustomAtTheme = !hasAccent && !useWallpaperColors && !hasCustomBgColor && !hasCustomHeaderColor
                && chatWallpaperPreset < 0 && currentTheme != null && currentTheme.pathToFile != null;
        return !isCustomAtTheme && (materialYouMessages || chatWallpaperPreset >= 0);
    }

    public static KiwigramMaterialWallpaperDrawable getMaterialYouWallpaperDrawable() {
        if (cachedMaterialWallpaper == null) {
            cachedMaterialWallpaper = new KiwigramMaterialWallpaperDrawable();
        }
        return cachedMaterialWallpaper;
    }

    public static boolean isMaterialYouEnabled() {
        ensureLoaded();
        return materialYouMaster;
    }

    public static void setMaterialYouEnabled(boolean enabled) {
        ensureLoaded();
        materialYouMaster = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_M3_MASTER, enabled).apply();
        notifyThemeChanged();
    }

    public static boolean isMaterialYouPlayer() {
        ensureLoaded();
        return materialYouMaster && materialYouPlayer;
    }

    public static boolean isMaterialYouPlayerRaw() {
        ensureLoaded();
        return materialYouPlayer;
    }

    public static void setMaterialYouPlayer(boolean enabled) {
        ensureLoaded();
        materialYouPlayer = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_M3_PLAYER, enabled).apply();
    }

    public static String getMaterialYouSummary() {
        ensureLoaded();
        if (!materialYouMaster) return "Выкл";
        int active = 0;
        if (materialYouMessages) active++;
        if (bottomBarMaterialYou) active++;
        if (materialYouPlayer) active++;
        if (squigglyProgressBar) active++;
        if (m3ExpressiveMorph) active++;
        if (m3SpringAnimations) active++;
        return "Вкл • " + active + " из 6";
    }

    public static boolean isSquigglyProgressBar() {
        ensureLoaded();
        return materialYouMaster && squigglyProgressBar;
    }

    public static boolean isSquigglyProgressBarRaw() {
        ensureLoaded();
        return squigglyProgressBar;
    }

    public static void setSquigglyProgressBar(boolean enabled) {
        ensureLoaded();
        squigglyProgressBar = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_SQUIGGLY_PROGRESS, enabled).apply();
    }

    public static boolean isM3ExpressiveMorph() {
        ensureLoaded();
        return materialYouMaster && m3ExpressiveMorph;
    }

    public static boolean isM3ExpressiveMorphRaw() {
        ensureLoaded();
        return m3ExpressiveMorph;
    }

    public static void setM3ExpressiveMorph(boolean enabled) {
        ensureLoaded();
        m3ExpressiveMorph = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_M3_EXPRESSIVE_MORPH, enabled).apply();
    }

    public static boolean isM3SpringAnimations() {
        ensureLoaded();
        return materialYouMaster && m3SpringAnimations;
    }

    public static boolean isM3SpringAnimationsRaw() {
        ensureLoaded();
        return m3SpringAnimations;
    }

    public static void setM3SpringAnimations(boolean enabled) {
        ensureLoaded();
        m3SpringAnimations = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_M3_SPRING_ANIMS, enabled).apply();
    }

    public static boolean isSmoothTransitions() {
        ensureLoaded();
        return materialYouMaster && m3SmoothTransitions;
    }

    public static boolean isSmoothTransitionsRaw() {
        ensureLoaded();
        return m3SmoothTransitions;
    }

    public static void setSmoothTransitions(boolean enabled) {
        ensureLoaded();
        m3SmoothTransitions = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_M3_SMOOTH_TRANSITIONS, enabled).apply();
    }

    public static boolean isMotionCuesEnabled() {
        ensureLoaded();
        return motionCuesEnabled;
    }

    public static void setMotionCuesEnabled(boolean enabled) {
        ensureLoaded();
        motionCuesEnabled = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_MOTION_CUES, enabled).apply();
        org.telegram.ui.Components.KiwigramMotionCuesOverlay.syncActiveInstance();
    }

    public static int getActiveChatAccentColor(boolean isDark) {
        ensureLoaded();
        if (chatWallpaperPreset >= 0 && chatWallpaperPreset < GOOGLE_CHAT_PRESET_COLORS.length) {
            int base = GOOGLE_CHAT_PRESET_COLORS[chatWallpaperPreset];
            if (isDark) {
                float[] hsv = new float[3];
                Color.colorToHSV(base, hsv);
                if (hsv[2] < 0.68f) {
                    return lightenColor(base, 0.22f);
                }
            }
            return base;
        }
        Theme.ThemeInfo currentTheme = Theme.getCurrentTheme();
        int eff = accentColor;
        if (hasAccent) {
            eff = accentColor;
            if (isDark) {
                float[] hsv = new float[3];
                Color.colorToHSV(eff, hsv);
                if (hsv[2] < 0.62f) {
                    eff = lightenColor(eff, 0.24f);
                }
            }
        } else if (useWallpaperColors && isWallpaperColorsSupported()) {
            eff = getSystemWallpaperAccent(isDark);
        } else {
            eff = resolveThemeAutoAccent(currentTheme, isDark);
        }
        return eff;
    }

    public static int getAccentColor() {
        ensureLoaded();
        if (hasAccent) {
            return accentColor;
        }
        if (useWallpaperColors && isWallpaperColorsSupported()) {
            return getSystemWallpaperAccent();
        }
        Theme.ThemeInfo currentTheme = Theme.getCurrentTheme();
        boolean isDark = currentTheme != null && currentTheme.isDark();
        return resolveThemeAutoAccent(currentTheme, isDark);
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
        return true;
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

    public static String getBlurModeNameFor(int mode) {
        switch (mode) {
            case BLUR_MODE_BLUR:
                return "Блюр";
            case BLUR_MODE_LIQUID_GLASS:
                return "Liquid Glass";
            case BLUR_MODE_NONE:
            default:
                return "Без блюра (Google)";
        }
    }

    public static String getBlurModeName() {
        return getBlurModeNameFor(getBlurMode());
    }

    public static void setBlurMode(int mode) {
        ensureLoaded();
        blurMode = Math.max(BLUR_MODE_NONE, Math.min(BLUR_MODE_LIQUID_GLASS, mode));
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(KEY_BLUR_MODE, blurMode).apply();
        }
        org.telegram.utils.glass.GlassEngine.getCurrentGlassSettings();
        notifyThemeChanged();
    }

    public static int getMessagesBlurMode() {
        return BLUR_MODE_NONE;
    }

    public static String getMessagesBlurModeName() {
        return getBlurModeNameFor(getMessagesBlurMode());
    }

    public static void setMessagesBlurMode(int mode) {
        ensureLoaded();
        messagesBlurMode = Math.max(BLUR_MODE_NONE, Math.min(BLUR_MODE_LIQUID_GLASS, mode));
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(KEY_MESSAGES_BLUR_MODE, messagesBlurMode).apply();
        }
        notifyThemeChanged();
    }

    public static int getProfileBlurMode() {
        ensureLoaded();
        return profileBlurMode;
    }

    public static String getProfileBlurModeName() {
        return getBlurModeNameFor(getProfileBlurMode());
    }

    public static void setProfileBlurMode(int mode) {
        ensureLoaded();
        profileBlurMode = Math.max(BLUR_MODE_NONE, Math.min(BLUR_MODE_LIQUID_GLASS, mode));
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(KEY_PROFILE_BLUR_MODE, profileBlurMode).apply();
        }
        notifyThemeChanged();
    }

    public static int getMessageTransparency() {
        ensureLoaded();
        return messageTransparency;
    }

    public static float getMessageBubbleAlpha() {
        return 1f;
    }

    public static void setMessageTransparency(int percent) {
        ensureLoaded();
        messageTransparency = Math.max(0, Math.min(85, percent));
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(KEY_MESSAGE_TRANSPARENCY, messageTransparency).apply();
        }
        notifyThemeChanged();
    }

    public static boolean isCenterTitle() {
        ensureLoaded();
        return centerTitle;
    }

    public static void setCenterTitle(boolean center) {
        ensureLoaded();
        centerTitle = center;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_CENTER_TITLE, center).apply();
        }
        notifyThemeChanged();
    }

    public static boolean isHideDividers() {
        ensureLoaded();
        return hideDividers;
    }

    public static void setHideDividers(boolean hide) {
        ensureLoaded();
        hideDividers = hide;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_HIDE_DIVIDERS, hide).apply();
        }
        updateHasAny();
        notifyThemeChanged();
    }

    public static int getAvatarShape() {
        ensureLoaded();
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            String k = KEY_AVATAR_SHAPE + "_" + getCurrentAccountTag();
            int s = KiwigramAvatarShape.sanitize(prefs.getInt(k, KiwigramAvatarShape.CIRCLE));
            KiwigramAvatarShape.current = s;
            return s;
        }
        return KiwigramAvatarShape.CIRCLE;
    }

    public static void setAvatarShape(int shape) {
        ensureLoaded();
        avatarShape = KiwigramAvatarShape.sanitize(shape);
        KiwigramAvatarShape.current = avatarShape;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(KEY_AVATAR_SHAPE + "_" + getCurrentAccountTag(), avatarShape).apply();
        }
        notifyThemeChanged();
    }

    public static boolean isMotionBlurEnabled() {
        ensureLoaded();
        return motionBlurEnabled;
    }

    public static void setMotionBlurEnabled(boolean enabled) {
        ensureLoaded();
        motionBlurEnabled = enabled;
        KiwigramMotionBlur.configure(motionBlurEnabled, motionBlurStrength);
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_MOTION_BLUR, enabled).apply();
        }
    }

    public static int getMotionBlurStrength() {
        ensureLoaded();
        return motionBlurStrength;
    }

    public static void setMotionBlurStrength(int percent) {
        ensureLoaded();
        motionBlurStrength = Math.max(0, Math.min(100, percent));
        KiwigramMotionBlur.configure(motionBlurEnabled, motionBlurStrength);
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(KEY_MOTION_BLUR_STRENGTH, motionBlurStrength).apply();
        }
    }

    // --- Liquid Glass fine-tuning ---

    public static int getLiquidGlassRefractIntensity() {
        ensureLoaded();
        return lgRefractIntensity;
    }

    public static float getLiquidGlassRefractIntensityFactor() {
        return getLiquidGlassRefractIntensity() / 100f;
    }

    public static void setLiquidGlassRefractIntensity(int percent) {
        ensureLoaded();
        lgRefractIntensity = Math.max(0, Math.min(200, percent));
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(KEY_LG_REFRACT_INTENSITY, lgRefractIntensity).apply();
        }
        notifyThemeChanged();
    }

    public static int getLiquidGlassRefractIndexInt() {
        ensureLoaded();
        return lgRefractIndex;
    }

    public static float getLiquidGlassRefractIndex() {
        return getLiquidGlassRefractIndexInt() / 100f;
    }

    public static void setLiquidGlassRefractIndexInt(int value) {
        ensureLoaded();
        lgRefractIndex = Math.max(100, Math.min(240, value));
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(KEY_LG_REFRACT_INDEX, lgRefractIndex).apply();
        }
        notifyThemeChanged();
    }

    public static int getLiquidGlassEdgeThickness() {
        ensureLoaded();
        return lgEdgeThickness;
    }

    public static float getLiquidGlassEdgeThicknessFactor() {
        return getLiquidGlassEdgeThickness() / 100f;
    }

    public static void setLiquidGlassEdgeThickness(int percent) {
        ensureLoaded();
        lgEdgeThickness = Math.max(20, Math.min(250, percent));
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(KEY_LG_EDGE_THICKNESS, lgEdgeThickness).apply();
        }
        notifyThemeChanged();
    }

    public static int getLiquidGlassRimBrightness() {
        ensureLoaded();
        return lgRimBrightness;
    }

    public static float getLiquidGlassRimBrightnessFactor() {
        return getLiquidGlassRimBrightness() / 100f;
    }

    public static void setLiquidGlassRimBrightness(int percent) {
        ensureLoaded();
        lgRimBrightness = Math.max(0, Math.min(200, percent));
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(KEY_LG_RIM_BRIGHTNESS, lgRimBrightness).apply();
        }
        notifyThemeChanged();
    }

    public static void resetLiquidGlassDefaults() {
        ensureLoaded();
        lgRefractIntensity = 100;
        lgRefractIndex = 150;
        lgEdgeThickness = 100;
        lgRimBrightness = 100;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit()
                    .putInt(KEY_LG_REFRACT_INTENSITY, 100)
                    .putInt(KEY_LG_REFRACT_INDEX, 150)
                    .putInt(KEY_LG_EDGE_THICKNESS, 100)
                    .putInt(KEY_LG_RIM_BRIGHTNESS, 100)
                    .apply();
        }
        notifyThemeChanged();
    }

    // --- Message fonts, shadows & corner radius ---

    public static int sanitizeMessageFont(int font) {
        return font < 0 || font >= MSG_FONT_COUNT ? MSG_FONT_DEFAULT : font;
    }

    public static String getMessageFontName(int font) {
        switch (font) {
            case MSG_FONT_BOLD: return "Жирный";
            case MSG_FONT_MONOSPACE: return "Моноширинный";
            case MSG_FONT_SERIF: return "С засечками";
            case MSG_FONT_ITALIC: return "Курсив";
            case MSG_FONT_LIGHT: return "Тонкий";
            case MSG_FONT_CUSTOM: return "Свой шрифт";
            default: return "Системный";
        }
    }

    public static String getMessageFontDisplayName(int font, boolean isOut) {
        ensureLoaded();
        if (font == MSG_FONT_CUSTOM) {
            String customName = isOut ? outCustomFontName : inCustomFontName;
            if (customName != null && !customName.isEmpty()) {
                return customName;
            }
            return "Свой шрифт";
        }
        return getMessageFontName(font);
    }

    public static java.io.File getCustomFontFile(boolean isOut) {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) return null;
        java.io.File dir = new java.io.File(ctx.getFilesDir(), "kiwigram_fonts");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return new java.io.File(dir, isOut ? "out_custom.ttf" : "in_custom.ttf");
    }

    public static boolean hasCustomMessageFont(boolean isOut) {
        ensureLoaded();
        java.io.File f = getCustomFontFile(isOut);
        return f != null && f.exists() && f.length() > 64;
    }

    public static String getCustomMessageFontName(boolean isOut) {
        ensureLoaded();
        String n = isOut ? outCustomFontName : inCustomFontName;
        return (n != null && !n.isEmpty()) ? n : "Свой шрифт";
    }

    public static android.graphics.Typeface getCustomMessageTypeface(boolean isOut) {
        ensureLoaded();
        if (isOut && cachedOutCustomTypeface != null) {
            return cachedOutCustomTypeface;
        }
        if (!isOut && cachedInCustomTypeface != null) {
            return cachedInCustomTypeface;
        }
        java.io.File f = getCustomFontFile(isOut);
        if (f != null && f.exists() && f.length() > 64) {
            try {
                android.graphics.Typeface tf = android.graphics.Typeface.createFromFile(f);
                if (tf != null) {
                    if (isOut) {
                        cachedOutCustomTypeface = tf;
                    } else {
                        cachedInCustomTypeface = tf;
                    }
                    return tf;
                }
            } catch (Throwable ignored) {
            }
        }
        return android.graphics.Typeface.DEFAULT;
    }

    /**
     * Imports a user-selected .ttf / .otf font file from a ContentResolver Uri,
     * validates it with Typeface.createFromFile, persists it, and activates it.
     * Returns the display name on success, or null if the file is not a valid font.
     */
    public static String importCustomMessageFont(Context ctx, android.net.Uri uri, boolean isOut) {
        if (ctx == null || uri == null) return null;
        ensureLoaded();
        String displayName = null;
        android.database.Cursor cursor = null;
        try {
            cursor = ctx.getContentResolver().query(uri, new String[]{android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                displayName = cursor.getString(0);
            }
        } catch (Throwable ignored) {
        } finally {
            if (cursor != null) {
                try { cursor.close(); } catch (Throwable ignored) {}
            }
        }
        if (displayName == null || displayName.trim().isEmpty()) {
            displayName = "custom_font.ttf";
        }
        if (displayName.endsWith(".ttf") || displayName.endsWith(".TTF")
                || displayName.endsWith(".otf") || displayName.endsWith(".OTF")) {
            displayName = displayName.substring(0, displayName.length() - 4);
        }

        java.io.File target = getCustomFontFile(isOut);
        if (target == null) return null;
        java.io.File tmp = new java.io.File(target.getParentFile(), (isOut ? "out_tmp_" : "in_tmp_") + System.currentTimeMillis() + ".ttf");
        java.io.InputStream in = null;
        java.io.FileOutputStream out = null;
        try {
            in = ctx.getContentResolver().openInputStream(uri);
            if (in == null) return null;
            out = new java.io.FileOutputStream(tmp);
            byte[] buf = new byte[8192];
            int total = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > 20 * 1024 * 1024) { // 20MB safety cap
                    return null;
                }
                out.write(buf, 0, n);
            }
            out.flush();
            out.close();
            out = null;
            in.close();
            in = null;

            if (total < 64) {
                return null;
            }
            // Validate font with Android Typeface parser
            android.graphics.Typeface tf = android.graphics.Typeface.createFromFile(tmp);
            if (tf == null || tf == android.graphics.Typeface.DEFAULT) {
                return null;
            }
            if (target.exists()) {
                target.delete();
            }
            if (!tmp.renameTo(target)) {
                java.io.FileInputStream fis = new java.io.FileInputStream(tmp);
                java.io.FileOutputStream fos = new java.io.FileOutputStream(target);
                while ((n = fis.read(buf)) > 0) {
                    fos.write(buf, 0, n);
                }
                fos.close();
                fis.close();
            }
            if (isOut) {
                cachedOutCustomTypeface = tf;
                outCustomFontName = displayName;
                outMessageFont = MSG_FONT_CUSTOM;
            } else {
                cachedInCustomTypeface = tf;
                inCustomFontName = displayName;
                inMessageFont = MSG_FONT_CUSTOM;
            }
            SharedPreferences prefs = getPrefs();
            if (prefs != null) {
                prefs.edit()
                        .putInt(isOut ? KEY_OUT_MESSAGE_FONT : KEY_IN_MESSAGE_FONT, MSG_FONT_CUSTOM)
                        .putString(isOut ? KEY_OUT_CUSTOM_FONT_NAME : KEY_IN_CUSTOM_FONT_NAME, displayName)
                        .apply();
            }
            notifyThemeChanged();
            return displayName;
        } catch (Throwable ignored) {
            return null;
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignored) {}
            try { if (out != null) out.close(); } catch (Throwable ignored) {}
            try { if (tmp.exists()) tmp.delete(); } catch (Throwable ignored) {}
        }
    }

    public static android.graphics.Typeface getTypefaceForFont(int font) {
        switch (font) {
            case MSG_FONT_BOLD:
                return org.telegram.messenger.AndroidUtilities.bold();
            case MSG_FONT_MONOSPACE:
                return android.graphics.Typeface.MONOSPACE;
            case MSG_FONT_SERIF:
                return android.graphics.Typeface.SERIF;
            case MSG_FONT_ITALIC:
                return android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.ITALIC);
            case MSG_FONT_LIGHT:
                return android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL);
            default:
                return android.graphics.Typeface.DEFAULT;
        }
    }

    public static int getInMessageFont() {
        ensureLoaded();
        return inMessageFont;
    }

    public static void setInMessageFont(int font) {
        ensureLoaded();
        inMessageFont = sanitizeMessageFont(font);
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(KEY_IN_MESSAGE_FONT, inMessageFont).apply();
        }
        notifyThemeChanged();
    }

    public static int getOutMessageFont() {
        ensureLoaded();
        return outMessageFont;
    }

    public static void setOutMessageFont(int font) {
        ensureLoaded();
        outMessageFont = sanitizeMessageFont(font);
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(KEY_OUT_MESSAGE_FONT, outMessageFont).apply();
        }
        notifyThemeChanged();
    }

    public static int getMessageFontFor(boolean isOut) {
        return isOut ? getOutMessageFont() : getInMessageFont();
    }

    public static android.graphics.Typeface getMessageTypeface(boolean isOut) {
        int font = getMessageFontFor(isOut);
        if (font == MSG_FONT_CUSTOM) {
            return getCustomMessageTypeface(isOut);
        }
        return getTypefaceForFont(font);
    }

    public static boolean isMessageShadowEnabled() {
        ensureLoaded();
        return messageShadowEnabled;
    }

    public static void setMessageShadowEnabled(boolean enabled) {
        ensureLoaded();
        messageShadowEnabled = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_MESSAGE_SHADOW_ENABLED, enabled).apply();
        }
        notifyThemeChanged();
    }

    public static int getMessageShadowStrength() {
        ensureLoaded();
        return messageShadowStrength;
    }

    public static void setMessageShadowStrength(int percent) {
        ensureLoaded();
        messageShadowStrength = Math.max(10, Math.min(100, percent));
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(KEY_MESSAGE_SHADOW_STRENGTH, messageShadowStrength).apply();
        }
        notifyThemeChanged();
    }

    public static int getMessageBubbleRadiusDp() {
        return Math.max(4, Math.min(28, org.telegram.messenger.SharedConfig.bubbleRadius));
    }

    public static void setMessageBubbleRadiusDp(int dpVal) {
        int clamped = Math.max(4, Math.min(28, dpVal));
        org.telegram.messenger.SharedConfig.bubbleRadius = clamped;
        SharedPreferences mainPrefs = org.telegram.messenger.MessagesController.getGlobalMainSettings();
        if (mainPrefs != null) {
            mainPrefs.edit().putInt("bubbleRadius", clamped).apply();
        }
        notifyThemeChanged();
    }

    public static int getBottomBarRadiusDp() {
        ensureLoaded();
        return bottomBarRadiusDp;
    }

    public static void setBottomBarRadiusDp(int dpVal) {
        ensureLoaded();
        bottomBarRadiusDp = Math.max(0, Math.min(32, dpVal));
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(KEY_BOTTOM_BAR_RADIUS, bottomBarRadiusDp).apply();
        }
        notifyThemeChanged();
    }

    public static boolean isBottomBarHideLabels() {
        ensureLoaded();
        return bottomBarHideLabels;
    }

    public static boolean isBottomBarMaterialYou() {
        ensureLoaded();
        return materialYouMaster && bottomBarMaterialYou;
    }

    public static void setBottomBarMaterialYou(boolean materialYou) {
        ensureLoaded();
        bottomBarMaterialYou = materialYou;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_BOTTOM_BAR_MATERIAL_YOU, materialYou).apply();
        }
        notifyThemeChanged();
    }

    public static int getBottomBarTransparency() {
        ensureLoaded();
        return bottomBarTransparency;
    }

    public static int getBottomBarAlpha() {
        int t = Math.max(0, Math.min(80, getBottomBarTransparency()));
        return Math.round(255f * (100 - t) / 100f);
    }

    public static void setBottomBarTransparency(int percent) {
        ensureLoaded();
        bottomBarTransparency = Math.max(0, Math.min(80, percent));
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(KEY_BOTTOM_BAR_TRANSPARENCY, bottomBarTransparency).apply();
        }
        notifyThemeChanged();
    }

    public static void setBottomBarHideLabels(boolean hide) {
        ensureLoaded();
        bottomBarHideLabels = hide;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_BOTTOM_BAR_HIDE_LABELS, hide).apply();
        }
        notifyThemeChanged();
    }

    public static boolean isBottomBarShowContacts() {
        ensureLoaded();
        return bottomBarShowContacts;
    }

    public static void setBottomBarShowContacts(boolean show) {
        ensureLoaded();
        bottomBarShowContacts = show;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_BOTTOM_BAR_SHOW_CONTACTS, show).apply();
        }
        notifyThemeChanged();
    }

    public static boolean isBottomBarShowCallsSettings() {
        ensureLoaded();
        return bottomBarShowCallsSettings;
    }

    public static void setBottomBarShowCallsSettings(boolean show) {
        ensureLoaded();
        bottomBarShowCallsSettings = show;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_BOTTOM_BAR_SHOW_CALLS_SETTINGS, show).apply();
        }
        notifyThemeChanged();
    }

    public static boolean isBottomBarShowProfile() {
        ensureLoaded();
        return bottomBarShowProfile;
    }

    public static void setBottomBarShowProfile(boolean show) {
        ensureLoaded();
        bottomBarShowProfile = show;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_BOTTOM_BAR_SHOW_PROFILE, show).apply();
        }
        notifyThemeChanged();
    }

    public static boolean hasCustomBottomBarBgColor() {
        ensureLoaded();
        return hasBottomBarBgColor;
    }

    public static int getBottomBarBgColor() {
        ensureLoaded();
        return hasBottomBarBgColor ? bottomBarBgColor : Theme.getColor(Theme.key_glass_targetMainTabs, null, true);
    }

    public static void setBottomBarBgColor(Integer color) {
        ensureLoaded();
        SharedPreferences prefs = getPrefs();
        if (color == null) {
            hasBottomBarBgColor = false;
            if (prefs != null) prefs.edit().remove(KEY_BOTTOM_BAR_BG_COLOR).apply();
        } else {
            hasBottomBarBgColor = true;
            bottomBarBgColor = color | 0xFF000000;
            if (prefs != null) prefs.edit().putInt(KEY_BOTTOM_BAR_BG_COLOR, bottomBarBgColor).apply();
        }
        updateHasAny();
        notifyThemeChanged();
    }

    public static boolean hasCustomBottomBarActiveColor() {
        ensureLoaded();
        return hasBottomBarActiveColor;
    }

    public static int getBottomBarActiveColor() {
        ensureLoaded();
        return hasBottomBarActiveColor ? bottomBarActiveColor : getAccentColor();
    }

    public static void setBottomBarActiveColor(Integer color) {
        ensureLoaded();
        SharedPreferences prefs = getPrefs();
        if (color == null) {
            hasBottomBarActiveColor = false;
            if (prefs != null) prefs.edit().remove(KEY_BOTTOM_BAR_ACTIVE_COLOR).apply();
        } else {
            hasBottomBarActiveColor = true;
            bottomBarActiveColor = color | 0xFF000000;
            if (prefs != null) prefs.edit().putInt(KEY_BOTTOM_BAR_ACTIVE_COLOR, bottomBarActiveColor).apply();
        }
        updateHasAny();
        notifyThemeChanged();
    }

    public static boolean hasCustomBottomBarInactiveColor() {
        ensureLoaded();
        return hasBottomBarInactiveColor;
    }

    public static int getBottomBarInactiveColor() {
        ensureLoaded();
        return hasBottomBarInactiveColor ? bottomBarInactiveColor : Theme.getColor(Theme.key_glass_tabUnselected, null, true);
    }

    public static void setBottomBarInactiveColor(Integer color) {
        ensureLoaded();
        SharedPreferences prefs = getPrefs();
        if (color == null) {
            hasBottomBarInactiveColor = false;
            if (prefs != null) prefs.edit().remove(KEY_BOTTOM_BAR_INACTIVE_COLOR).apply();
        } else {
            hasBottomBarInactiveColor = true;
            bottomBarInactiveColor = color | 0xFF000000;
            if (prefs != null) prefs.edit().putInt(KEY_BOTTOM_BAR_INACTIVE_COLOR, bottomBarInactiveColor).apply();
        }
        updateHasAny();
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
        return false;
    }

    public static void setClassicSettingsLayout(boolean classic) {
        // Removed: Kiwigram always uses Material 3 Expressive design
    }

    public static void resetAll() {
        hasAccent = false;
        accentColor = DEFAULT_ACCENT;
        updateDerivedAccent();
        hasCustomBgColor = false;
        hasCustomHeaderColor = false;
        materialYouMessages = true;
        chatWallpaperStyle = CHAT_WP_STYLE_GRADIENT;
        chatWallpaperPreset = -1;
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
        messagesBlurMode = BLUR_MODE_NONE;
        profileBlurMode = BLUR_MODE_NONE;
        surfaceTransparency = 0;
        messageTransparency = 0;
        centerTitle = false;
        hideDividers = true;
        bottomBarRadiusDp = 28;
        bottomBarHideLabels = false;
        bottomBarMaterialYou = true;
        bottomBarTransparency = 0;
        bottomBarShowContacts = true;
        bottomBarShowCallsSettings = true;
        bottomBarShowProfile = true;
        hasBottomBarBgColor = false;
        hasBottomBarActiveColor = false;
        hasBottomBarInactiveColor = false;
        avatarShape = KiwigramAvatarShape.CIRCLE;
        KiwigramAvatarShape.current = avatarShape;
        motionBlurEnabled = false;
        motionBlurStrength = 50;
        KiwigramMotionBlur.configure(false, 50);
        lgRefractIntensity = 100;
        lgRefractIndex = 150;
        lgEdgeThickness = 100;
        lgRimBrightness = 100;
        inMessageFont = MSG_FONT_DEFAULT;
        outMessageFont = MSG_FONT_DEFAULT;
        messageShadowEnabled = false;
        messageShadowStrength = 45;
        snowfallEnabled = false;
        nothingDesign = false;
        profileBannerMode = PROFILE_BANNER_AUTO;
        profileBannerPreset = 0;
        clearProfileBannerFile();
        monetTintStrength = 100;
        monetPaletteStyle = PALETTE_TONAL;
        monetContrastLevel = CONTRAST_STANDARD;
        chatListStyle = CHAT_LIST_PIXEL_TILES;
        customChatHeaderTitle = "";
        hideChatsSearchBar = false;
        hideChatsStories = false;
        unreadBadgeStyle = BADGE_PILL;
        hasOutBubbleGradient = false;
        outBubbleGradientColor = 0xFF1976D2;
        weatherIntensity = 100;
        materialYouMaster = true;
        materialYouPlayer = true;
        squigglyProgressBar = true;
        m3ExpressiveMorph = true;
        m3SpringAnimations = true;
        hasAnyOverride = true;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().clear().apply();
        }
        notifyThemeChanged();
    }

    /**
     * Generates a shareable KiwiScript (.kiwi) v2 config containing the FULL Kiwigram visual setup.
     */
    public static String exportAsKiwiScript() {
        ensureLoaded();
        StringBuilder sb = new StringBuilder();
        sb.append("<plugin name=\"Стиль Kiwigram\" author=\"@derosf\" version=\"2.0\">\n");
        sb.append("  <wallpaper enabled=\"").append(useWallpaperColors).append("\" />\n");
        if (hasAccent) {
            sb.append("  <accent color=\"").append(toHex(accentColor)).append("\" />\n");
        } else if (useWallpaperColors && isWallpaperColorsSupported()) {
            sb.append("  <accent color=\"").append(toHex(getSystemWallpaperAccent())).append("\" />\n");
        } else {
            sb.append("  <accent color=\"").append(toHex(DEFAULT_ACCENT)).append("\" />\n");
        }
        sb.append("  <monet style=\"").append(monetPaletteStyle)
                .append("\" tint=\"").append(monetTintStrength)
                .append("\" contrast=\"").append(monetContrastLevel).append("\" />\n");
        sb.append("  <ui radius=\"").append(org.telegram.messenger.KiwigramFeaturesConfig.getGlobalCornerRadiusDp())
                .append("\" chat-list=\"").append(chatListStyle)
                .append("\" badge=\"").append(unreadBadgeStyle)
                .append("\" blur=\"").append(blurMode)
                .append("\" bar-m3=\"").append(bottomBarMaterialYou)
                .append("\" bar-alpha=\"").append(bottomBarTransparency)
                .append("\" bar-radius=\"").append(bottomBarRadiusDp).append("\" />\n");
        if (customChatHeaderTitle != null && !customChatHeaderTitle.isEmpty()) {
            sb.append("  <header title=\"").append(customChatHeaderTitle.replace("\"", "")).append("\" />\n");
        }
        sb.append("  <weather mode=\"").append(org.telegram.messenger.KiwigramFeaturesConfig.getWeatherEffect())
                .append("\" intensity=\"").append(weatherIntensity).append("\" />\n");
        sb.append("  <bubble");
        if (hasOutBubble) sb.append(" out=\"").append(toHex(outBubbleColor)).append("\"");
        if (hasOutBubbleGradient) sb.append(" out-grad=\"").append(toHex(outBubbleGradientColor)).append("\"");
        if (hasInBubble) sb.append(" in=\"").append(toHex(inBubbleColor)).append("\"");
        if (hasOutText) sb.append(" text-out=\"").append(toHex(outTextColor)).append("\"");
        if (hasInText) sb.append(" text-in=\"").append(toHex(inTextColor)).append("\"");
        sb.append(" radius=\"").append(getMessageBubbleRadiusDp()).append("\"");
        sb.append(" />\n");
        sb.append("  <tail hidden=\"").append(hideMessageTail).append("\" />\n");
        sb.append("  <toast text=\"Оформление Kiwigram применено!\" />\n");
        sb.append("</plugin>");
        return sb.toString();
    }

    public static void notifyThemeChanged() {
        AndroidUtilities.runOnUIThread(() -> {
            Theme.invalidateTheme();
            Theme.applyCommonTheme();
            Theme.applyDialogsTheme();
            Theme.applyProfileTheme();
            Theme.applyChatTheme(false, false);
            ThemeBind.updateAll(true, null);
            if (org.telegram.ui.LaunchActivity.instance != null) {
                org.telegram.ui.LaunchActivity.instance.notifyThemeColorsChanged();
            }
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

        // Never block Telegram's built-in Theme Editor while editing theme colors live
        if (org.telegram.ui.Components.ThemeEditorView.getInstance() != null) {
            return null;
        }

        Theme.ThemeInfo currentTheme = Theme.getCurrentTheme();
        boolean isDark = currentTheme != null && currentTheme.isDark();

        // Hide flat horizontal dividers when enabled
        if (hideDividers && key == Theme.key_divider) {
            return 0x00000000;
        }

        // Explicit user custom top bar / header color (highest priority)
        if (hasCustomHeaderColor) {
            boolean headerIsLight = androidx.core.graphics.ColorUtils.calculateLuminance(customHeaderColor) > 0.48;
            if (key == Theme.key_actionBarDefault
                    || key == Theme.key_actionBarDefaultArchived
                    || key == Theme.key_glass_targetMainTopPanel) {
                return customHeaderColor;
            }
            if (key == Theme.key_actionBarDefaultTitle || key == Theme.key_actionBarDefaultIcon) {
                return headerIsLight ? 0xFF14171A : 0xFFFFFFFF;
            }
            if (key == Theme.key_actionBarDefaultSubtitle) {
                return headerIsLight ? 0xFF53606E : 0xCCFFFFFF;
            }
        }

        // Explicit user custom background color (highest priority for surfaces)
        if (hasCustomBgColor) {
            boolean bgIsLight = androidx.core.graphics.ColorUtils.calculateLuminance(customBgColor) > 0.46;
            if (key == Theme.key_windowBackgroundGray || key == Theme.key_dialogBackgroundGray) {
                return customBgColor;
            }
            if (!hasCustomHeaderColor && (key == Theme.key_actionBarDefault
                    || key == Theme.key_actionBarDefaultArchived
                    || key == Theme.key_glass_targetMainTopPanel)) {
                return customBgColor;
            }
            if (!hasCustomHeaderColor && (key == Theme.key_actionBarDefaultTitle || key == Theme.key_actionBarDefaultIcon)) {
                return bgIsLight ? 0xFF14171A : 0xFFFFFFFF;
            }
            if (!hasCustomHeaderColor && key == Theme.key_actionBarDefaultSubtitle) {
                return bgIsLight ? 0xFF53606E : 0xCCFFFFFF;
            }
            if (key == Theme.key_windowBackgroundWhite) {
                return bgIsLight
                        ? androidx.core.graphics.ColorUtils.blendARGB(customBgColor, 0xFFFFFFFF, 0.55f)
                        : androidx.core.graphics.ColorUtils.blendARGB(customBgColor, 0xFFFFFFFF, 0.08f);
            }
            if (key == Theme.key_dialogBackground
                    || key == Theme.key_actionBarDefaultSubmenuBackground
                    || key == Theme.key_chat_messagePanelBackground) {
                return bgIsLight
                        ? androidx.core.graphics.ColorUtils.blendARGB(customBgColor, 0xFFFFFFFF, 0.42f)
                        : androidx.core.graphics.ColorUtils.blendARGB(customBgColor, 0xFFFFFFFF, 0.12f);
            }
            if (key == Theme.key_chats_pinnedOverlay) {
                return bgIsLight
                        ? androidx.core.graphics.ColorUtils.blendARGB(customBgColor, 0xFF000000, 0.04f)
                        : androidx.core.graphics.ColorUtils.blendARGB(customBgColor, 0xFFFFFFFF, 0.05f);
            }
        }

        // Active accent priority:
        // 1. Custom manually picked color
        // 2. Dynamic wallpaper color (Android 12+)
        // 3. Active Telegram theme accent (auto sync, guarded against near-black colors)
        boolean applyAccent = true;
        int effAccent = accentColor;
        int effDark = accentDarkColor;
        int effLight = accentLightColor;

        if (nothingDesign) {
            effAccent = NOTHING_RED;
            effDark = isDark ? 0xFFFF5259 : 0xFFB81219;
            effLight = 0xFFEF474E;
        } else if (hasAccent) {
            effAccent = accentColor;
            if (isDark) {
                float[] hsv = new float[3];
                Color.colorToHSV(effAccent, hsv);
                if (hsv[2] < 0.62f) {
                    effAccent = lightenColor(effAccent, 0.24f);
                }
            }
            effDark = isDark ? lightenColor(effAccent, 0.16f) : darkenColor(effAccent, 0.85f);
            effLight = lightenColor(effAccent, 0.16f);
        } else if (useWallpaperColors && isWallpaperColorsSupported()) {
            effAccent = getSystemWallpaperAccent(isDark);
            effDark = isDark ? lightenColor(effAccent, 0.10f) : darkenColor(effAccent, 0.85f);
            effLight = lightenColor(effAccent, 0.14f);
        } else if (autoThemeAccent) {
            effAccent = resolveThemeAutoAccent(currentTheme, isDark);
            effDark = isDark ? lightenColor(effAccent, 0.16f) : darkenColor(effAccent, 0.85f);
            effLight = lightenColor(effAccent, 0.16f);
        }
        effAccent = applyPaletteStyleToAccent(effAccent, isDark);
        if (monetPaletteStyle != PALETTE_TONAL) {
            effDark = isDark ? lightenColor(effAccent, 0.14f) : darkenColor(effAccent, 0.85f);
            effLight = lightenColor(effAccent, 0.15f);
        }
        final int onAccent = getOnAccentColor(effAccent);
        final int primaryContainer = getPrimaryContainer(isDark, effAccent);

        // Custom bottom bar colors (always highest priority for bottom navigation bar)
        if (hasBottomBarBgColor && key == Theme.key_glass_targetMainTabs) {
            return bottomBarBgColor;
        }
        if (hasBottomBarActiveColor && (key == Theme.key_glass_tabSelected || key == Theme.key_glass_tabSelectedText)) {
            return bottomBarActiveColor;
        }
        if (hasBottomBarInactiveColor && key == Theme.key_glass_tabUnselected) {
            return bottomBarInactiveColor;
        }

        final boolean customAtThemeSurfaces = !nothingDesign && !hasAccent && !useWallpaperColors
                && !hasCustomBgColor && !hasCustomHeaderColor
                && currentTheme != null && currentTheme.pathToFile != null;

        // Nothing OS Design (Beta) — pure monochrome matte hardware surfaces + Nothing Red
        if (nothingDesign) {
            if (isDark) {
                if (key == Theme.key_windowBackgroundGray
                        || key == Theme.key_dialogBackgroundGray
                        || key == Theme.key_actionBarDefault
                        || key == Theme.key_actionBarDefaultArchived) {
                    return 0xFF000000;
                }
                if (key == Theme.key_windowBackgroundWhite) {
                    return 0xFF121212;
                }
                if (key == Theme.key_dialogBackground
                        || key == Theme.key_actionBarDefaultSubmenuBackground
                        || key == Theme.key_chat_messagePanelBackground
                        || key == Theme.key_glass_targetMainTopPanel
                        || key == Theme.key_glass_targetMainTabs) {
                    return 0xFF161616;
                }
                if (key == Theme.key_chats_pinnedOverlay) {
                    return 0xFF1A1A1A;
                }
                if (key == Theme.key_actionBarDefaultTitle || key == Theme.key_actionBarDefaultIcon) {
                    return 0xFFFFFFFF;
                }
                if (key == Theme.key_actionBarDefaultSubtitle) {
                    return 0xFF9A9A9A;
                }
                if (!hasInBubble && key == Theme.key_chat_inBubble) {
                    return 0xFF1B1B1B;
                }
                if (!hasInBubble && key == Theme.key_chat_inBubbleSelected) {
                    return 0xFF282828;
                }
                if (!hasOutBubble) {
                    if (key == Theme.key_chat_outBubble
                            || key == Theme.key_chat_outBubbleGradient1
                            || key == Theme.key_chat_outBubbleGradient2
                            || key == Theme.key_chat_outBubbleGradient3) {
                        return 0xFF2B2B2B;
                    }
                    if (key == Theme.key_chat_outBubbleGradientAnimated) {
                        return 0;
                    }
                    if (key == Theme.key_chat_outBubbleSelected) {
                        return 0xFF3A3A3A;
                    }
                }
                if (!hideDividers && key == Theme.key_divider) {
                    return 0xFF2A2A2A;
                }
            } else {
                if (key == Theme.key_windowBackgroundGray
                        || key == Theme.key_dialogBackgroundGray
                        || key == Theme.key_actionBarDefault
                        || key == Theme.key_actionBarDefaultArchived) {
                    return 0xFFF2F2F2;
                }
                if (key == Theme.key_windowBackgroundWhite) {
                    return 0xFFFFFFFF;
                }
                if (key == Theme.key_dialogBackground
                        || key == Theme.key_actionBarDefaultSubmenuBackground
                        || key == Theme.key_chat_messagePanelBackground
                        || key == Theme.key_glass_targetMainTopPanel
                        || key == Theme.key_glass_targetMainTabs) {
                    return 0xFFE8E8E8;
                }
                if (key == Theme.key_actionBarDefaultTitle || key == Theme.key_actionBarDefaultIcon) {
                    return 0xFF111111;
                }
                if (key == Theme.key_actionBarDefaultSubtitle) {
                    return 0xFF666666;
                }
                if (key == Theme.key_actionBarDefaultSelector) {
                    return 0x16000000;
                }
                if (!hasInBubble && key == Theme.key_chat_inBubble) {
                    return 0xFFEAEAEA;
                }
                if (!hasInBubble && key == Theme.key_chat_inBubbleSelected) {
                    return 0xFFDCDCDC;
                }
                if (!hasOutBubble) {
                    if (key == Theme.key_chat_outBubble
                            || key == Theme.key_chat_outBubbleGradient1
                            || key == Theme.key_chat_outBubbleGradient2
                            || key == Theme.key_chat_outBubbleGradient3) {
                        return 0xFF1F1F1F;
                    }
                    if (key == Theme.key_chat_outBubbleGradientAnimated) {
                        return 0;
                    }
                    if (key == Theme.key_chat_outBubbleSelected) {
                        return 0xFF333333;
                    }
                }
                if (!hasOutText && key == Theme.key_chat_messageTextOut) {
                    return 0xFFFFFFFF;
                }
            }
        } else if (!customAtThemeSurfaces && isDark) {
            if (pureAmoledBlack && !hasCustomBgColor) {
                if (key == Theme.key_windowBackgroundGray
                        || key == Theme.key_dialogBackgroundGray
                        || key == Theme.key_actionBarDefault
                        || key == Theme.key_actionBarDefaultArchived
                        || key == Theme.key_chat_wallpaper
                        || key == Theme.key_chat_messagePanelBackground
                        || key == Theme.key_glass_targetMainTopPanel) {
                    return 0xFF000000;
                }
                if (key == Theme.key_windowBackgroundWhite
                        || key == Theme.key_dialogBackground
                        || key == Theme.key_actionBarDefaultSubmenuBackground) {
                    return 0xFF0C0E0D;
                }
                if (key == Theme.key_glass_targetMainTabs) {
                    return 0xFF0A0C0B;
                }
                if (key == Theme.key_chats_pinnedOverlay) {
                    return 0xFF080A09;
                }
            }
            if (key == Theme.key_windowBackgroundGray
                    || key == Theme.key_dialogBackgroundGray
                    || key == Theme.key_actionBarDefault
                    || key == Theme.key_actionBarDefaultArchived) {
                return getMonetSurface(true, 0, effAccent);
            }
            if (key == Theme.key_windowBackgroundWhite) {
                return getMonetSurface(true, 1, effAccent);
            }
            if (key == Theme.key_dialogBackground
                    || key == Theme.key_actionBarDefaultSubmenuBackground
                    || key == Theme.key_chat_messagePanelBackground
                    || key == Theme.key_glass_targetMainTopPanel) {
                return getMonetSurface(true, 3, effAccent);
            }
            if (key == Theme.key_glass_targetMainTabs) {
                return getMonetSurface(true, 4, effAccent);
            }
            if (key == Theme.key_chats_pinnedOverlay) {
                return getMonetSurface(true, 2, effAccent);
            }
            if (key == Theme.key_actionBarDefaultTitle || key == Theme.key_actionBarDefaultIcon) {
                return androidx.core.graphics.ColorUtils.blendARGB(0xFFEAEFF8, effAccent, 0.06f);
            }
            if (key == Theme.key_actionBarDefaultSubtitle) {
                return androidx.core.graphics.ColorUtils.blendARGB(0xFFA0A7B5, effAccent, 0.10f);
            }
            if (!hideDividers && key == Theme.key_divider) {
                return androidx.core.graphics.ColorUtils.blendARGB(0xFF2E333D, effAccent, 0.12f);
            }
        } else if (!customAtThemeSurfaces) {
            if (key == Theme.key_windowBackgroundGray
                    || key == Theme.key_dialogBackgroundGray
                    || key == Theme.key_actionBarDefault
                    || key == Theme.key_actionBarDefaultArchived) {
                return getMonetSurface(false, 0, effAccent);
            }
            if (key == Theme.key_windowBackgroundWhite) {
                return getMonetSurface(false, 1, effAccent);
            }
            if (key == Theme.key_dialogBackground
                    || key == Theme.key_actionBarDefaultSubmenuBackground
                    || key == Theme.key_chat_messagePanelBackground
                    || key == Theme.key_glass_targetMainTopPanel) {
                return getMonetSurface(false, 3, effAccent);
            }
            if (key == Theme.key_glass_targetMainTabs) {
                return getMonetSurface(false, 4, effAccent);
            }
            if (key == Theme.key_chats_pinnedOverlay) {
                return getMonetSurface(false, 2, effAccent);
            }
            if (key == Theme.key_actionBarDefaultTitle || key == Theme.key_actionBarDefaultIcon) {
                return androidx.core.graphics.ColorUtils.blendARGB(0xFF1A1C1E, effAccent, 0.08f);
            }
            if (key == Theme.key_actionBarDefaultSubtitle) {
                return androidx.core.graphics.ColorUtils.blendARGB(0xFF5F6368, effAccent, 0.12f);
            }
            if (key == Theme.key_actionBarDefaultSelector) {
                return androidx.core.graphics.ColorUtils.setAlphaComponent(effAccent, 26);
            }
        }

        if (applyAccent) {
            if (key == Theme.key_chats_actionIcon
                    || key == Theme.key_chats_unreadCounterText
                    || key == Theme.key_featuredStickers_buttonText
                    || key == Theme.key_dialogFloatingIcon
                    || key == Theme.key_chat_goDownButtonCounter
                    || key == Theme.key_checkboxSquareCheck
                    || key == Theme.key_dialogCheckboxSquareCheck) {
                return onAccent;
            }
            if (key == Theme.key_chats_unreadCounterMuted) {
                return androidx.core.graphics.ColorUtils.blendARGB(
                        isDark ? 0xFF333946 : 0xFFC5CEE0, effAccent, 0.24f);
            }
            if (key == Theme.key_chat_goDownButton
                    || key == Theme.key_profile_actionBackground) {
                return primaryContainer;
            }
            if (key == Theme.key_profile_actionPressedBackground) {
                return androidx.core.graphics.ColorUtils.blendARGB(primaryContainer, effAccent, 0.22f);
            }
            if (key == Theme.key_profile_actionIcon) {
                return isDark ? effLight : effDark;
            }
            if (key == Theme.key_dialogButtonSelector) {
                return androidx.core.graphics.ColorUtils.setAlphaComponent(effAccent, isDark ? 42 : 28);
            }
            if (key == Theme.key_player_progressBackground) {
                return androidx.core.graphics.ColorUtils.setAlphaComponent(effAccent, isDark ? 64 : 48);
            }
            if (key == Theme.key_undo_background) {
                return isDark
                        ? androidx.core.graphics.ColorUtils.blendARGB(0xFF282E3A, effAccent, 0.22f)
                        : androidx.core.graphics.ColorUtils.blendARGB(0xFF1F2430, effAccent, 0.20f);
            }
            if (key == Theme.key_undo_infoColor) {
                return 0xFFF3F6FC;
            }
            if (key == Theme.key_undo_cancelColor) {
                return isDark ? effAccent : lightenColor(effAccent, 0.28f);
            }
            if (key == Theme.key_chats_actionBackground
                    || key == Theme.key_featuredStickers_addButton
                    || key == Theme.key_featuredStickers_addedIcon
                    || key == Theme.key_chats_unreadCounter
                    || key == Theme.key_chat_goDownButtonCounterBackground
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
                    || key == Theme.key_player_progress
                    || key == Theme.key_chat_inAudioSeekbarFill
                    || key == Theme.key_chat_inVoiceSeekbarFill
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
                    || key == Theme.key_chat_messagePanelVoiceBackground
                    || key == Theme.key_chat_inlineResultIcon
                    || key == Theme.key_chat_botSwitchToInlineText
                    || key == Theme.key_botKeyboard_button_primary
                    || key == Theme.key_chat_msgIvButtonPrimaryIn
                    || key == Theme.key_chat_msgIvButtonPrimaryInPressed
                    || key == Theme.key_chat_msgIvButtonPrimaryOut
                    || key == Theme.key_chat_msgIvButtonPrimaryOutPressed) {
                return effAccent;
            }
            if (key == Theme.key_chat_botKeyboardButtonBackground) {
                return androidx.core.graphics.ColorUtils.setAlphaComponent(effAccent, isDark ? 128 : 76);
            }
            if (key == Theme.key_chat_botKeyboardButtonBackgroundPressed) {
                return androidx.core.graphics.ColorUtils.setAlphaComponent(effAccent, isDark ? 185 : 132);
            }
            if (key == Theme.key_chat_botKeyboardButtonText) {
                return isDark ? 0xFFFFFFFF : effDark;
            }
            if (key == Theme.key_chat_botButtonText) {
                return androidx.core.graphics.ColorUtils.calculateLuminance(effAccent) > 0.48 ? 0xFF1A1C1E : 0xFFFFFFFF;
            }
            if (key == Theme.key_chat_messageLinkIn) {
                return effDark;
            }
            if (!materialYouMessages && key == Theme.key_chat_messageLinkOut) {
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
        if (hasOutBubble || hasOutBubbleGradient) {
            int baseOut = hasOutBubble ? outBubbleColor : primaryContainer;
            if (key == Theme.key_chat_outBubble) {
                return baseOut;
            }
            if (key == Theme.key_chat_outBubbleGradient1) {
                return baseOut;
            }
            if (key == Theme.key_chat_outBubbleGradient2) {
                return hasOutBubbleGradient
                        ? androidx.core.graphics.ColorUtils.blendARGB(baseOut, outBubbleGradientColor, 0.5f)
                        : baseOut;
            }
            if (key == Theme.key_chat_outBubbleGradient3) {
                return hasOutBubbleGradient ? outBubbleGradientColor : baseOut;
            }
            if (key == Theme.key_chat_outBubbleGradientAnimated) {
                return 0;
            }
            if (key == Theme.key_chat_outBubbleSelected) {
                return darkenColor(baseOut, 0.90f);
            }
        } else if (materialYouMessages && !nothingDesign && !customAtThemeSurfaces) {
            final int chatAccent = getActiveChatAccentColor(isDark);
            final int myOutBubble = isDark
                    ? androidx.core.graphics.ColorUtils.blendARGB(0xFF1A2230, chatAccent, 0.72f)
                    : androidx.core.graphics.ColorUtils.blendARGB(chatAccent, 0xFF000000, 0.04f);
            final int myOutGrad2 = isDark
                    ? androidx.core.graphics.ColorUtils.blendARGB(myOutBubble, lightenColor(chatAccent, 0.14f), 0.30f)
                    : androidx.core.graphics.ColorUtils.blendARGB(myOutBubble, darkenColor(chatAccent, 0.92f), 0.35f);
            final int myOutGrad3 = isDark
                    ? androidx.core.graphics.ColorUtils.blendARGB(myOutBubble, darkenColor(chatAccent, 0.82f), 0.40f)
                    : darkenColor(myOutBubble, 0.90f);
            final boolean lightOutBubble = androidx.core.graphics.ColorUtils.calculateLuminance(myOutBubble) > 0.46;
            final int onOutBubble = lightOutBubble ? 0xFF101418 : 0xFFFFFFFF;
            final int onOutBubbleSub = lightOutBubble ? 0xB3101418 : 0xCCFFFFFF;

            if (key == Theme.key_chat_outBubble || key == Theme.key_chat_outBubbleGradient1 || key == Theme.key_chat_compact_outBackground) {
                return myOutBubble;
            }
            if (key == Theme.key_chat_outBubbleGradient2) {
                return myOutGrad2;
            }
            if (key == Theme.key_chat_outBubbleGradient3) {
                return myOutGrad3;
            }
            if (key == Theme.key_chat_outBubbleGradientAnimated) {
                return 0;
            }
            if (key == Theme.key_chat_outBubbleSelected) {
                return darkenColor(myOutBubble, 0.85f);
            }
            if (!hasOutText && key == Theme.key_chat_messageTextOut) {
                return onOutBubble;
            }
            if (key == Theme.key_chat_outTimeText
                    || key == Theme.key_chat_outTimeSelectedText
                    || key == Theme.key_chat_outSentCheck
                    || key == Theme.key_chat_outSentCheckSelected
                    || key == Theme.key_chat_outSentCheckRead
                    || key == Theme.key_chat_outSentCheckReadSelected
                    || key == Theme.key_chat_outSentClock
                    || key == Theme.key_chat_outSentClockSelected
                    || key == Theme.key_chat_outViews
                    || key == Theme.key_chat_outViewsSelected
                    || key == Theme.key_chat_outAudioDurationText
                    || key == Theme.key_chat_outAudioDurationSelectedText
                    || key == Theme.key_chat_outFileInfoText
                    || key == Theme.key_chat_outFileInfoSelectedText) {
                return onOutBubbleSub;
            }
            if (key == Theme.key_chat_outReplyLine
                    || key == Theme.key_chat_outReplyLine2
                    || key == Theme.key_chat_outReplyNameText
                    || key == Theme.key_chat_outReplyMessageText
                    || key == Theme.key_chat_outFileNameText
                    || key == Theme.key_chat_outVoiceSeekbarFill
                    || key == Theme.key_chat_outAudioSeekbarFill) {
                return onOutBubble;
            }
            if (key == Theme.key_chat_outVoiceSeekbar
                    || key == Theme.key_chat_outAudioSeekbar) {
                return androidx.core.graphics.ColorUtils.setAlphaComponent(onOutBubble, 110);
            }
            if (key == Theme.key_chat_messageLinkOut) {
                return lightOutBubble ? darkenColor(chatAccent, 0.65f) : 0xFFFFFFFF;
            }
        }
        if (hasInBubble) {
            if (key == Theme.key_chat_inBubble) {
                return inBubbleColor;
            }
            if (key == Theme.key_chat_inBubbleSelected) {
                return darkenColor(inBubbleColor, 0.92f);
            }
        } else if (materialYouMessages && !nothingDesign && !customAtThemeSurfaces) {
            final int chatAccent = getActiveChatAccentColor(isDark);
            if (key == Theme.key_chat_inBubble) {
                return isDark
                        ? androidx.core.graphics.ColorUtils.blendARGB(0xFF181D26, chatAccent, 0.24f)
                        : androidx.core.graphics.ColorUtils.blendARGB(0xFFFFFFFF, chatAccent, 0.12f);
            }
            if (key == Theme.key_chat_inBubbleSelected) {
                return isDark
                        ? androidx.core.graphics.ColorUtils.blendARGB(0xFF1E2532, chatAccent, 0.34f)
                        : androidx.core.graphics.ColorUtils.blendARGB(0xFFFFFFFF, chatAccent, 0.22f);
            }
            if (key == Theme.key_chat_inReplyLine || key == Theme.key_chat_inReplyNameText) {
                return isDark ? lightenColor(chatAccent, 0.16f) : darkenColor(chatAccent, 0.82f);
            }
            if (key == Theme.key_chat_inTimeText || key == Theme.key_chat_inTimeSelectedText) {
                return isDark
                        ? androidx.core.graphics.ColorUtils.blendARGB(0xFFA0A8B6, chatAccent, 0.28f)
                        : androidx.core.graphics.ColorUtils.blendARGB(0xFF6B7380, chatAccent, 0.32f);
            }
        }
        if (shouldUseMaterialYouChatWallpaper()) {
            final int chatAccent = getActiveChatAccentColor(isDark);
            final int baseWp = isDark ? 0xFF0C0F14 : 0xFFF5F7FC;
            if (key == Theme.key_chat_wallpaper) {
                return androidx.core.graphics.ColorUtils.blendARGB(baseWp, chatAccent, isDark ? 0.18f : 0.17f);
            }
            if (key == Theme.key_chat_wallpaper_gradient_to1
                    || key == Theme.key_chat_wallpaper_gradient_to2
                    || key == Theme.key_chat_wallpaper_gradient_to3) {
                return androidx.core.graphics.ColorUtils.blendARGB(baseWp, chatAccent, isDark ? 0.24f : 0.23f);
            }
        }
        if (hasOutText && key == Theme.key_chat_messageTextOut) {
            return outTextColor;
        }
        if (hasInText && key == Theme.key_chat_messageTextIn) {
            return inTextColor;
        }
        if (!hasOutText && (hasOutBubble || hasOutBubbleGradient) && key == Theme.key_chat_messageTextOut) {
            int refBg = hasOutBubble ? outBubbleColor : primaryContainer;
            return androidx.core.graphics.ColorUtils.calculateLuminance(refBg) > 0.45 ? 0xFF14181F : 0xFFFFFFFF;
        }
        if (!hasInText && hasInBubble && key == Theme.key_chat_messageTextIn) {
            return androidx.core.graphics.ColorUtils.calculateLuminance(inBubbleColor) > 0.45 ? 0xFF14181F : 0xFFFFFFFF;
        }
        return null;
    }

    public static boolean isSnowfallEnabled() {
        ensureLoaded();
        return snowfallEnabled;
    }

    public static void setSnowfallEnabled(boolean enabled) {
        ensureLoaded();
        snowfallEnabled = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_SNOWFALL_ENABLED, enabled).apply();
        }
        notifyThemeChanged();
    }

    public static boolean isNothingDesign() {
        return false;
    }

    public static void setNothingDesign(boolean enabled) {
        nothingDesign = false;
    }

    public static android.graphics.Typeface getNothingTypeface() {
        if (cachedNothingTypeface != null) {
            return cachedNothingTypeface;
        }
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx != null) {
            try {
                cachedNothingTypeface = android.graphics.Typeface.createFromAsset(ctx.getAssets(), "fonts/nothing_dot.ttf");
                return cachedNothingTypeface;
            } catch (Throwable ignored) {}
        }
        return android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);
    }

    public static boolean isLocalPremium() {
        ensureLoaded();
        return localPremium;
    }

    public static void setLocalPremium(boolean enabled) {
        ensureLoaded();
        localPremium = enabled;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_LOCAL_PREMIUM, enabled).apply();
        }
        notifyThemeChanged();
    }

    // ==================== LOCAL PREMIUM PROFILE / NAME COLORS ====================

    private static final String KEY_LP_PROFILE_COLOR_PREFIX = "lp_prof_col_";
    private static final String KEY_LP_PROFILE_EMOJI_PREFIX = "lp_prof_emo_";
    private static final String KEY_LP_NAME_COLOR_PREFIX = "lp_name_col_";
    private static final String KEY_LP_NAME_EMOJI_PREFIX = "lp_name_emo_";

    // Per-userId cached array: [0]=hasProfile(0/1), [1]=profileColor, [2]=profileEmoji, [3]=hasName(0/1), [4]=nameColor, [5]=nameEmoji
    private static volatile boolean lpMapLoaded = false;
    private static final java.util.concurrent.ConcurrentHashMap<Long, long[]> lpUserOverrides = new java.util.concurrent.ConcurrentHashMap<>();

    private static synchronized void ensureLocalPremiumMapLoaded() {
        if (lpMapLoaded) return;
        lpMapLoaded = true;
        SharedPreferences prefs = getPrefs();
        if (prefs == null) return;
        try {
            java.util.Map<String, ?> all = prefs.getAll();
            if (all == null || all.isEmpty()) return;
            for (String k : all.keySet()) {
                if (k == null) continue;
                if (k.startsWith(KEY_LP_PROFILE_COLOR_PREFIX) || k.startsWith(KEY_LP_PROFILE_EMOJI_PREFIX)) {
                    String idStr = k.startsWith(KEY_LP_PROFILE_COLOR_PREFIX)
                            ? k.substring(KEY_LP_PROFILE_COLOR_PREFIX.length())
                            : k.substring(KEY_LP_PROFILE_EMOJI_PREFIX.length());
                    try {
                        long uid = Long.parseLong(idStr);
                        long[] entry = lpUserOverrides.get(uid);
                        if (entry == null) {
                            entry = new long[]{0L, -1L, 0L, 0L, -1L, 0L};
                            lpUserOverrides.put(uid, entry);
                        }
                        entry[0] = 1L;
                        entry[1] = prefs.getInt(KEY_LP_PROFILE_COLOR_PREFIX + uid, -1);
                        entry[2] = prefs.getLong(KEY_LP_PROFILE_EMOJI_PREFIX + uid, 0L);
                    } catch (Throwable ignored) {}
                } else if (k.startsWith(KEY_LP_NAME_COLOR_PREFIX) || k.startsWith(KEY_LP_NAME_EMOJI_PREFIX)) {
                    String idStr = k.startsWith(KEY_LP_NAME_COLOR_PREFIX)
                            ? k.substring(KEY_LP_NAME_COLOR_PREFIX.length())
                            : k.substring(KEY_LP_NAME_EMOJI_PREFIX.length());
                    try {
                        long uid = Long.parseLong(idStr);
                        long[] entry = lpUserOverrides.get(uid);
                        if (entry == null) {
                            entry = new long[]{0L, -1L, 0L, 0L, -1L, 0L};
                            lpUserOverrides.put(uid, entry);
                        }
                        entry[3] = 1L;
                        entry[4] = prefs.getInt(KEY_LP_NAME_COLOR_PREFIX + uid, -1);
                        entry[5] = prefs.getLong(KEY_LP_NAME_EMOJI_PREFIX + uid, 0L);
                    } catch (Throwable ignored) {}
                }
            }
        } catch (Throwable ignored) {}
    }

    public static void saveLocalPremiumProfileColor(long userId, int colorId, long emojiId) {
        if (userId == 0L) return;
        ensureLocalPremiumMapLoaded();
        SharedPreferences prefs = getPrefs();
        String pcKey = KEY_LP_PROFILE_COLOR_PREFIX + userId;
        String peKey = KEY_LP_PROFILE_EMOJI_PREFIX + userId;
        if (colorId < 0 && emojiId == 0L) {
            if (prefs != null) {
                prefs.edit().remove(pcKey).remove(peKey).apply();
            }
            long[] entry = lpUserOverrides.get(userId);
            if (entry != null) {
                entry[0] = 0L;
                entry[1] = -1L;
                entry[2] = 0L;
                if (entry[3] == 0L) lpUserOverrides.remove(userId);
            }
        } else {
            if (prefs != null) {
                prefs.edit().putInt(pcKey, colorId).putLong(peKey, emojiId).apply();
            }
            long[] entry = lpUserOverrides.get(userId);
            if (entry == null) {
                entry = new long[]{0L, -1L, 0L, 0L, -1L, 0L};
                lpUserOverrides.put(userId, entry);
            }
            entry[0] = 1L;
            entry[1] = colorId;
            entry[2] = emojiId;
        }
    }

    public static void saveLocalPremiumNameColor(long userId, int colorId, long emojiId) {
        if (userId == 0L) return;
        ensureLocalPremiumMapLoaded();
        SharedPreferences prefs = getPrefs();
        String ncKey = KEY_LP_NAME_COLOR_PREFIX + userId;
        String neKey = KEY_LP_NAME_EMOJI_PREFIX + userId;
        if (prefs != null) {
            prefs.edit().putInt(ncKey, colorId).putLong(neKey, emojiId).apply();
        }
        long[] entry = lpUserOverrides.get(userId);
        if (entry == null) {
            entry = new long[]{0L, -1L, 0L, 0L, -1L, 0L};
            lpUserOverrides.put(userId, entry);
        }
        entry[3] = 1L;
        entry[4] = colorId;
        entry[5] = emojiId;
    }

    public static boolean hasLocalPremiumProfileOverride(long userId) {
        if (!isLocalPremium() || userId == 0L) return false;
        ensureLocalPremiumMapLoaded();
        long[] entry = lpUserOverrides.get(userId);
        return entry != null && entry[0] == 1L;
    }

    public static int getLocalPremiumProfileColor(long userId) {
        ensureLocalPremiumMapLoaded();
        long[] entry = lpUserOverrides.get(userId);
        return entry != null ? (int) entry[1] : -1;
    }

    public static long getLocalPremiumProfileEmoji(long userId) {
        ensureLocalPremiumMapLoaded();
        long[] entry = lpUserOverrides.get(userId);
        return entry != null ? entry[2] : 0L;
    }

    public static boolean hasLocalPremiumNameOverride(long userId) {
        if (!isLocalPremium() || userId == 0L) return false;
        ensureLocalPremiumMapLoaded();
        long[] entry = lpUserOverrides.get(userId);
        return entry != null && entry[3] == 1L;
    }

    public static int getLocalPremiumNameColor(long userId) {
        ensureLocalPremiumMapLoaded();
        long[] entry = lpUserOverrides.get(userId);
        return entry != null ? (int) entry[4] : -1;
    }

    public static long getLocalPremiumNameEmoji(long userId) {
        ensureLocalPremiumMapLoaded();
        long[] entry = lpUserOverrides.get(userId);
        return entry != null ? entry[5] : 0L;
    }

    // ==================== PROFILE BANNER ====================

    private static final String[] BANNER_PRESET_NAMES = new String[]{
            "Киви лес",
            "Ночной океан",
            "Закат",
            "Неон фиолет",
            "Графит Nothing",
            "Изумруд"
    };

    private static final int[][] BANNER_PRESET_COLORS = new int[][]{
            { 0xFF2E5E14, 0xFF6DA62C }, // Киви лес
            { 0xFF0D2847, 0xFF1E6BB8 }, // Ночной океан
            { 0xFF7A1C3C, 0xFFE66B2C }, // Закат
            { 0xFF2E1259, 0xFF8C3BF2 }, // Неон фиолет
            { 0xFF0A0A0A, 0xFF331416 }, // Графит Nothing
            { 0xFF083B33, 0xFF149E84 }  // Изумруд
    };

    public static int getProfileBannerPresetCount() {
        return BANNER_PRESET_NAMES.length;
    }

    public static String getProfileBannerPresetName(int idx) {
        if (idx < 0 || idx >= BANNER_PRESET_NAMES.length) return BANNER_PRESET_NAMES[0];
        return BANNER_PRESET_NAMES[idx];
    }

    public static int[] getProfileBannerPresetColors(int idx) {
        if (idx < 0 || idx >= BANNER_PRESET_COLORS.length) return BANNER_PRESET_COLORS[0];
        return BANNER_PRESET_COLORS[idx];
    }

    private static String bannerKey(String base) {
        return base + "_" + getCurrentAccountTag();
    }

    public static int getProfileBannerMode() {
        ensureLoaded();
        SharedPreferences prefs = getPrefs();
        return prefs != null ? prefs.getInt(bannerKey(KEY_PROFILE_BANNER_MODE), PROFILE_BANNER_AUTO) : PROFILE_BANNER_AUTO;
    }

    public static int getProfileBannerPreset() {
        ensureLoaded();
        SharedPreferences prefs = getPrefs();
        int idx = prefs != null ? prefs.getInt(bannerKey(KEY_PROFILE_BANNER_PRESET), 0) : 0;
        return Math.max(0, Math.min(BANNER_PRESET_NAMES.length - 1, idx));
    }

    public static boolean hasCustomProfileBanner() {
        return getProfileBannerMode() != PROFILE_BANNER_AUTO;
    }

    public static boolean isProfileBannerBlendWithBg() {
        ensureLoaded();
        SharedPreferences prefs = getPrefs();
        return prefs == null || prefs.getBoolean(bannerKey(KEY_PROFILE_BANNER_BLEND), true);
    }

    public static void setProfileBannerBlendWithBg(boolean blend) {
        ensureLoaded();
        profileBannerBlendWithBg = blend;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putBoolean(bannerKey(KEY_PROFILE_BANNER_BLEND), blend).apply();
        }
        notifyThemeChanged();
    }

    public static boolean isProfileBannerShowOnOthers() {
        return false;
    }

    public static void setProfileBannerShowOnOthers(boolean show) {
        profileBannerShowOnOthers = false;
    }

    public static String getProfileBannerSummary() {
        int mode = getProfileBannerMode();
        if (mode == PROFILE_BANNER_CUSTOM) return "Своё фото";
        if (mode == PROFILE_BANNER_PRESET) return getProfileBannerPresetName(getProfileBannerPreset());
        return "По умолчанию";
    }

    public static void setProfileBannerPreset(int preset) {
        ensureLoaded();
        int clamped = Math.max(0, Math.min(BANNER_PRESET_NAMES.length - 1, preset));
        profileBannerPreset = clamped;
        profileBannerMode = PROFILE_BANNER_PRESET;
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit()
                    .putInt(bannerKey(KEY_PROFILE_BANNER_MODE), PROFILE_BANNER_PRESET)
                    .putInt(bannerKey(KEY_PROFILE_BANNER_PRESET), clamped)
                    .apply();
        }
        notifyThemeChanged();
    }

    public static void clearProfileBanner() {
        ensureLoaded();
        profileBannerMode = PROFILE_BANNER_AUTO;
        clearProfileBannerFile();
        SharedPreferences prefs = getPrefs();
        if (prefs != null) {
            prefs.edit().putInt(bannerKey(KEY_PROFILE_BANNER_MODE), PROFILE_BANNER_AUTO).apply();
        }
        notifyThemeChanged();
    }

    private static java.io.File getProfileBannerFile() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx != null ? new java.io.File(ctx.getFilesDir(), "kiwigram_profile_banner_" + getCurrentAccountTag() + ".jpg") : null;
    }

    private static void clearProfileBannerFile() {
        cachedProfileBannerBitmap = null;
        profileBannerBitmapLoaded = false;
        cachedBannerAccountTag = null;
        try {
            java.io.File f = getProfileBannerFile();
            if (f != null && f.exists()) {
                f.delete();
            }
        } catch (Throwable ignored) {}
    }

    public static boolean importProfileBanner(Context ctx, android.net.Uri uri) {
        if (ctx == null || uri == null) return false;
        try (java.io.InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) return false;
            android.graphics.Bitmap decoded = android.graphics.BitmapFactory.decodeStream(in);
            if (decoded == null) return false;
            int maxDim = 1440;
            int w = decoded.getWidth();
            int h = decoded.getHeight();
            if (w > maxDim || h > maxDim) {
                float scale = maxDim / (float) Math.max(w, h);
                android.graphics.Bitmap scaled = android.graphics.Bitmap.createScaledBitmap(
                        decoded, Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)), true);
                if (scaled != decoded) {
                    decoded.recycle();
                }
                decoded = scaled;
            }
            java.io.File outFile = getProfileBannerFile();
            if (outFile == null) return false;
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(outFile)) {
                decoded.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, fos);
            }
            cachedProfileBannerBitmap = decoded;
            profileBannerBitmapLoaded = true;
            cachedBannerAccountTag = getCurrentAccountTag();
            profileBannerMode = PROFILE_BANNER_CUSTOM;
            SharedPreferences prefs = getPrefs();
            if (prefs != null) {
                prefs.edit().putInt(bannerKey(KEY_PROFILE_BANNER_MODE), PROFILE_BANNER_CUSTOM).apply();
            }
            notifyThemeChanged();
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static android.graphics.Bitmap getProfileBannerBitmap() {
        ensureLoaded();
        if (getProfileBannerMode() != PROFILE_BANNER_CUSTOM) return null;
        String tag = getCurrentAccountTag();
        if (!profileBannerBitmapLoaded || !tag.equals(cachedBannerAccountTag)) {
            profileBannerBitmapLoaded = true;
            cachedBannerAccountTag = tag;
            cachedProfileBannerBitmap = null;
            try {
                java.io.File f = getProfileBannerFile();
                if (f != null && f.exists()) {
                    cachedProfileBannerBitmap = android.graphics.BitmapFactory.decodeFile(f.getAbsolutePath());
                }
            } catch (Throwable ignored) {
                cachedProfileBannerBitmap = null;
            }
        }
        return cachedProfileBannerBitmap;
    }

    public static String toHex(int color) {
        return String.format("#%06X", (0xFFFFFF & color));
    }
}
