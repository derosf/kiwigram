package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramAvatarShape;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.Components.Switch;

/**
 * Authentic Google Pixel OS (Android 15/16 Material You Expressive) First-Launch Setup Experience.
 *
 * Step 0: Pixel "Привет" / cycling multilingual welcome with breathing Material 3 Expressive scallop halo + circular Kiwigram emblem.
 * Step 1: Material You Wallpaper & Style — dynamic wallpaper colors toggle, 6 authentic 3-sector Pixel color wheels, live preview, Light/Dark switch.
 * Step 2: Expressive Style — Avatar shape (Circle / Squircle / Cookie / Star), Bottom bar (Material You vs Floating), surface effect (Clean / Blur / Liquid Glass).
 */
public class KiwigramPixelWelcomeActivity extends BaseFragment {

    private static final String PREFS = "kiwigram_pixel_oobe";
    private static final String KEY_DONE = "pixel_oobe_completed_v1";

    private static final int TOTAL_STEPS = 3;

    private static final String[] GREETINGS = new String[]{
            "Привет", "Hello", "Hola", "Bonjour", "Hallo", "Привет"
    };

    private static final String[] PALETTE_NAMES = new String[]{
            "Киви", "Пиксель", "Лаванда", "Бирюза", "Коралл", "Янтарь"
    };
    private static final int[] PALETTE_SEEDS = new int[]{
            0xFF4F8A24,
            0xFF0B57D0,
            0xFF6750A4,
            0xFF006A6A,
            0xFFB3261E,
            0xFFB06000
    };
    private static final String[] SHAPE_LABELS = new String[]{"Круг", "Квадрат", "Печенье", "Звезда"};

    private final boolean launchLoginOnFinish;

    private FrameLayout rootLayout;
    private FrameLayout stepHost;
    private View[] stepViews = new View[TOTAL_STEPS];
    private int currentStep = 0;
    private boolean finished = false;
    private boolean transitioning = false;

    // Top bar & bottom OOBE bar
    private TextView skipTopBtn;
    private TextView themeQuickToggle;
    private TextView leftActionBtn;
    private TextView rightActionBtn;
    private LinearLayout dotsRow;
    private View[] dotViews = new View[TOTAL_STEPS];

    // Step 0 (Welcome)
    private PixelMorphHeroView heroView;
    private TextView greetingTextView;
    private TextView welcomeSubTextView;
    private TextView welcomeBadgeView;
    private int greetingIdx = 0;
    private final Runnable greetingCycleRunnable = this::cycleGreeting;

    // Step 1 (Material You Palette & Theme)
    private FrameLayout palettePreviewCard;
    private View previewInBubble;
    private View previewOutBubble;
    private View previewFab;
    private Switch wallpaperColorsSwitch;
    private LinearLayout wallpaperCard;
    private LinearLayout swatchesRow;
    private TextView lightModePill;
    private TextView darkModePill;
    private LinearLayout themeSegmentBox;

    // Step 2 (Avatar Shape, Bottom Bar, Effect)
    private LinearLayout shapesRow;
    private FrameLayout barMaterialYouCard;
    private FrameLayout barFloatingCard;
    private LinearLayout blurChipsRow;

    public KiwigramPixelWelcomeActivity(boolean launchLoginOnFinish) {
        this.launchLoginOnFinish = launchLoginOnFinish;
    }

    public static boolean isCompleted() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) return true;
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DONE, false);
    }

    public static void markCompleted() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx != null) {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DONE, true).apply();
        }
    }

    public static void resetCompleted() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx != null) {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DONE, false).apply();
        }
    }

    @Override
    public View createView(Context context) {
        actionBar.setAddToContainer(false);

        rootLayout = new FrameLayout(context);
        rootLayout.setClipChildren(false);

        int topInset = AndroidUtilities.statusBarHeight;
        int bottomInset = Math.max(dp(12), AndroidUtilities.navigationBarHeight);

        // Top bar (skip button on top-left + subtle theme toggle pill on top-right)
        FrameLayout topBar = new FrameLayout(context);
        topBar.setPadding(dp(20), topInset + dp(12), dp(20), dp(4));

        skipTopBtn = new TextView(context);
        skipTopBtn.setText("Пропуск настройки");
        skipTopBtn.setGravity(Gravity.CENTER);
        skipTopBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        skipTopBtn.setTypeface(AndroidUtilities.bold());
        skipTopBtn.setPadding(dp(12), dp(8), dp(12), dp(8));
        ScaleStateListAnimator.apply(skipTopBtn, 0.04f, 1.2f);
        skipTopBtn.setOnClickListener(v -> completeSetup());
        topBar.addView(skipTopBtn, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.START | Gravity.CENTER_VERTICAL));

        themeQuickToggle = new TextView(context);
        themeQuickToggle.setGravity(Gravity.CENTER);
        themeQuickToggle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        themeQuickToggle.setTypeface(AndroidUtilities.bold());
        themeQuickToggle.setPadding(dp(14), dp(8), dp(14), dp(8));
        ScaleStateListAnimator.apply(themeQuickToggle, 0.04f, 1.2f);
        themeQuickToggle.setOnClickListener(v -> toggleDayNight(!Theme.isCurrentThemeDark(), v));
        topBar.addView(themeQuickToggle, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.END | Gravity.CENTER_VERTICAL));

        // Center step container
        stepHost = new FrameLayout(context);
        stepViews[0] = buildWelcomeStep(context);
        stepViews[1] = buildMaterialYouStep(context);
        stepViews[2] = buildStyleStep(context);

        for (int i = 0; i < TOTAL_STEPS; i++) {
            stepViews[i].setVisibility(i == 0 ? View.VISIBLE : View.GONE);
            stepHost.addView(stepViews[i], LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        }

        rootLayout.addView(stepHost, LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT,
                Gravity.FILL, 0, Math.round(topInset / AndroidUtilities.density) + 52, 0, Math.round(bottomInset / AndroidUtilities.density) + 84
        ));
        rootLayout.addView(topBar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP));

        // Bottom Pixel OOBE action bar (Back/Skip • Expressive Step Pills • Next/Start)
        FrameLayout bottomBar = new FrameLayout(context);
        bottomBar.setPadding(dp(20), dp(12), dp(20), bottomInset + dp(14));

        leftActionBtn = new TextView(context);
        leftActionBtn.setGravity(Gravity.CENTER);
        leftActionBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
        leftActionBtn.setTypeface(AndroidUtilities.bold());
        leftActionBtn.setPadding(dp(18), dp(12), dp(18), dp(12));
        ScaleStateListAnimator.apply(leftActionBtn, 0.04f, 1.2f);
        leftActionBtn.setOnClickListener(v -> {
            if (currentStep == 0) {
                completeSetup();
            } else {
                goToStep(currentStep - 1);
            }
        });
        bottomBar.addView(leftActionBtn, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, 48, Gravity.START | Gravity.CENTER_VERTICAL));

        dotsRow = new LinearLayout(context);
        dotsRow.setOrientation(LinearLayout.HORIZONTAL);
        dotsRow.setGravity(Gravity.CENTER);
        for (int i = 0; i < TOTAL_STEPS; i++) {
            View dot = new View(context);
            dotViews[i] = dot;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(i == 0 ? 24 : 8), dp(8));
            lp.setMargins(dp(3.5f), 0, dp(3.5f), 0);
            dotsRow.addView(dot, lp);
        }
        bottomBar.addView(dotsRow, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));

        rightActionBtn = new TextView(context);
        rightActionBtn.setGravity(Gravity.CENTER);
        rightActionBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f);
        rightActionBtn.setTypeface(AndroidUtilities.bold());
        rightActionBtn.setPadding(dp(26), 0, dp(26), 0);
        ScaleStateListAnimator.apply(rightActionBtn, 0.04f, 1.2f);
        rightActionBtn.setOnClickListener(v -> {
            if (currentStep < TOTAL_STEPS - 1) {
                goToStep(currentStep + 1);
            } else {
                completeSetup();
            }
        });
        bottomBar.addView(rightActionBtn, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, 50, Gravity.END | Gravity.CENTER_VERTICAL));

        rootLayout.addView(bottomBar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.BOTTOM));

        fragmentView = rootLayout;
        applyPixelColors();
        updateStepChrome(false);
        playInitialEntrance();
        return fragmentView;
    }

    // ==================== STEP 0: PIXEL "ПРИВЕТ" WELCOME ====================

    private View buildWelcomeStep(Context context) {
        LinearLayout col = new LinearLayout(context);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setPadding(dp(28), dp(12), dp(28), dp(12));

        heroView = new PixelMorphHeroView(context);
        col.addView(heroView, LayoutHelper.createLinear(230, 230, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 26));

        greetingTextView = new TextView(context);
        greetingTextView.setText(GREETINGS[0]);
        greetingTextView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 44);
        greetingTextView.setTypeface(AndroidUtilities.bold());
        greetingTextView.setGravity(Gravity.CENTER);
        greetingTextView.setLetterSpacing(-0.02f);
        col.addView(greetingTextView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 10));

        welcomeSubTextView = new TextView(context);
        welcomeSubTextView.setText("Добро пожаловать в Kiwigram");
        welcomeSubTextView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        welcomeSubTextView.setGravity(Gravity.CENTER);
        welcomeSubTextView.setLineSpacing(dp(3), 1f);
        col.addView(welcomeSubTextView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 18));

        welcomeBadgeView = new TextView(context);
        welcomeBadgeView.setText("Material You  •  Pixel OS");
        welcomeBadgeView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        welcomeBadgeView.setTypeface(AndroidUtilities.bold());
        welcomeBadgeView.setGravity(Gravity.CENTER);
        welcomeBadgeView.setPadding(dp(16), dp(8), dp(16), dp(8));
        col.addView(welcomeBadgeView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));

        return col;
    }

    // ==================== STEP 1: MATERIAL YOU PALETTE & THEME ====================

    private View buildMaterialYouStep(Context context) {
        ScrollView sv = new ScrollView(context);
        sv.setVerticalScrollBarEnabled(false);

        LinearLayout col = new LinearLayout(context);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(24), dp(4), dp(24), dp(16));
        sv.addView(col, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(context);
        title.setTag("step_title");
        title.setText("Цвета Material You");
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 30);
        title.setTypeface(AndroidUtilities.bold());
        title.setLetterSpacing(-0.015f);
        col.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 6));

        TextView sub = new TextView(context);
        sub.setTag("step_sub");
        sub.setText("Интерфейс подстроится под ваши обои или выбранную палитру.");
        sub.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        sub.setLineSpacing(dp(2), 1f);
        col.addView(sub, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 18));

        // Live Material You tonal preview card
        palettePreviewCard = new FrameLayout(context);
        palettePreviewCard.setPadding(dp(18), dp(16), dp(18), dp(16));

        LinearLayout previewBubbles = new LinearLayout(context);
        previewBubbles.setOrientation(LinearLayout.VERTICAL);

        TextView inMsg = new TextView(context);
        inMsg.setTag("preview_in_txt");
        inMsg.setText("Я ем киви 🥝");
        inMsg.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        inMsg.setPadding(dp(14), dp(9), dp(14), dp(9));
        previewInBubble = inMsg;
        previewBubbles.addView(inMsg, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.START, 0, 0, 0, 8));

        TextView outMsg = new TextView(context);
        outMsg.setTag("preview_out_txt");
        outMsg.setText("Круто, это мой любимый фрукт!");
        outMsg.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        outMsg.setTypeface(AndroidUtilities.bold());
        outMsg.setPadding(dp(14), dp(9), dp(14), dp(9));
        previewOutBubble = outMsg;
        previewBubbles.addView(outMsg, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.END));

        palettePreviewCard.addView(previewBubbles, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));

        previewFab = new View(context);
        palettePreviewCard.addView(previewFab, LayoutHelper.createFrame(32, 32, Gravity.START | Gravity.BOTTOM, 0, 0, 0, 0));

        col.addView(palettePreviewCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 128, 0, 0, 0, 14));

        // Dynamic Wallpaper Colors toggle card
        wallpaperCard = new LinearLayout(context);
        wallpaperCard.setOrientation(LinearLayout.HORIZONTAL);
        wallpaperCard.setGravity(Gravity.CENTER_VERTICAL);
        wallpaperCard.setPadding(dp(18), dp(14), dp(16), dp(14));

        LinearLayout wpTextCol = new LinearLayout(context);
        wpTextCol.setOrientation(LinearLayout.VERTICAL);
        TextView wpTitle = new TextView(context);
        wpTitle.setTag("wp_title");
        wpTitle.setText("Цвета под обои");
        wpTitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        wpTitle.setTypeface(AndroidUtilities.bold());
        wpTextCol.addView(wpTitle, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        TextView wpSub = new TextView(context);
        wpSub.setTag("wp_sub");
        wpSub.setText(KiwigramThemeConfig.isWallpaperColorsSupported()
                ? "Динамическая палитра Android 12+"
                : "Доступно на Android 12 и выше");
        wpSub.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        wpTextCol.addView(wpSub, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

        wallpaperCard.addView(wpTextCol, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        wallpaperColorsSwitch = new Switch(context);
        wallpaperColorsSwitch.setColors(Theme.key_switchTrack, Theme.key_switchTrackChecked, Theme.key_windowBackgroundWhite, Theme.key_windowBackgroundWhite);
        wallpaperCard.addView(wallpaperColorsSwitch, LayoutHelper.createLinear(37, 20));
        wallpaperCard.setOnClickListener(v -> {
            if (!KiwigramThemeConfig.isWallpaperColorsSupported()) {
                Toast.makeText(context, "Цвета под обои доступны на Android 12+", Toast.LENGTH_SHORT).show();
                return;
            }
            boolean next = !KiwigramThemeConfig.isUseWallpaperColors();
            KiwigramThemeConfig.setUseWallpaperColors(next);
            wallpaperColorsSwitch.setChecked(next, true);
            applyPixelColors();
        });
        col.addView(wallpaperCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 16));

        // 6 authentic Pixel 3-sector Material You swatches
        TextView palHeader = new TextView(context);
        palHeader.setTag("section_header");
        palHeader.setText("Базовые палитры");
        palHeader.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        palHeader.setTypeface(AndroidUtilities.bold());
        col.addView(palHeader, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 4, 0, 0, 10));

        swatchesRow = new LinearLayout(context);
        swatchesRow.setOrientation(LinearLayout.HORIZONTAL);
        swatchesRow.setGravity(Gravity.CENTER);
        for (int i = 0; i < PALETTE_SEEDS.length; i++) {
            final int seed = PALETTE_SEEDS[i];
            LinearLayout item = new LinearLayout(context);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);

            PixelSwatchView swatch = new PixelSwatchView(context, seed);
            swatch.setTag("swatch_" + i);
            item.addView(swatch, LayoutHelper.createLinear(44, 44));

            TextView lbl = new TextView(context);
            lbl.setTag("swatch_lbl_" + i);
            lbl.setText(PALETTE_NAMES[i]);
            lbl.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
            lbl.setGravity(Gravity.CENTER);
            lbl.setSingleLine(true);
            item.addView(lbl, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 5, 0, 0));

            item.setOnClickListener(v -> {
                playSpringPop(v);
                KiwigramThemeConfig.setAccentColor(seed);
                applyPixelColors();
            });
            swatchesRow.addView(item, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        }
        col.addView(swatchesRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 18));

        // Light / Dark Material 3 Segmented Selector
        TextView themeHeader = new TextView(context);
        themeHeader.setTag("section_header2");
        themeHeader.setText("Тема оформления");
        themeHeader.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        themeHeader.setTypeface(AndroidUtilities.bold());
        col.addView(themeHeader, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 4, 0, 0, 10));

        themeSegmentBox = new LinearLayout(context);
        themeSegmentBox.setOrientation(LinearLayout.HORIZONTAL);
        themeSegmentBox.setPadding(dp(4), dp(4), dp(4), dp(4));

        lightModePill = new TextView(context);
        lightModePill.setText("☀  Светлая");
        lightModePill.setGravity(Gravity.CENTER);
        lightModePill.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        lightModePill.setTypeface(AndroidUtilities.bold());
        lightModePill.setOnClickListener(v -> {
            if (Theme.isCurrentThemeDark()) toggleDayNight(false, v);
        });
        themeSegmentBox.addView(lightModePill, LayoutHelper.createLinear(0, 44, 1f, 0, 0, 3, 0));

        darkModePill = new TextView(context);
        darkModePill.setText("🌙  Тёмная");
        darkModePill.setGravity(Gravity.CENTER);
        darkModePill.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        darkModePill.setTypeface(AndroidUtilities.bold());
        darkModePill.setOnClickListener(v -> {
            if (!Theme.isCurrentThemeDark()) toggleDayNight(true, v);
        });
        themeSegmentBox.addView(darkModePill, LayoutHelper.createLinear(0, 44, 1f, 3, 0, 0, 0));

        col.addView(themeSegmentBox, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        return sv;
    }

    // ==================== STEP 2: EXPRESSIVE SHAPES & BOTTOM BAR ====================

    private View buildStyleStep(Context context) {
        ScrollView sv = new ScrollView(context);
        sv.setVerticalScrollBarEnabled(false);

        LinearLayout col = new LinearLayout(context);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(24), dp(4), dp(24), dp(16));
        sv.addView(col, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(context);
        title.setTag("step_title");
        title.setText("Ваш стиль");
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 30);
        title.setTypeface(AndroidUtilities.bold());
        title.setLetterSpacing(-0.015f);
        col.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 6));

        TextView sub = new TextView(context);
        sub.setTag("step_sub");
        sub.setText("Всё это можно изменить позже в «Настройках Kiwigram».");
        sub.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        sub.setLineSpacing(dp(2), 1f);
        col.addView(sub, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 20));

        // 1. Avatar Shapes
        TextView shHeader = new TextView(context);
        shHeader.setTag("section_header");
        shHeader.setText("Форма аватарок");
        shHeader.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        shHeader.setTypeface(AndroidUtilities.bold());
        col.addView(shHeader, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 4, 0, 0, 10));

        shapesRow = new LinearLayout(context);
        shapesRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < KiwigramAvatarShape.COUNT; i++) {
            final int shape = i;
            LinearLayout item = new LinearLayout(context);
            item.setTag("shape_card_" + i);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setPadding(dp(6), dp(10), dp(6), dp(10));

            AvatarShapeTile tile = new AvatarShapeTile(context, shape);
            tile.setTag("shape_tile_" + i);
            item.addView(tile, LayoutHelper.createLinear(50, 50));

            TextView lbl = new TextView(context);
            lbl.setTag("shape_lbl_" + i);
            lbl.setText(SHAPE_LABELS[i]);
            lbl.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
            lbl.setSingleLine(true);
            lbl.setGravity(Gravity.CENTER);
            item.addView(lbl, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 6, 0, 0));

            item.setOnClickListener(v -> {
                playSpringPop(v);
                KiwigramThemeConfig.setAvatarShape(shape);
                applyPixelColors();
            });
            shapesRow.addView(item, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, i == 0 ? 0 : 4, 0, i == KiwigramAvatarShape.COUNT - 1 ? 0 : 4, 0));
        }
        col.addView(shapesRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 20));

        // 2. Bottom Bar Style (Material You vs Floating)
        TextView barHeader = new TextView(context);
        barHeader.setTag("section_header2");
        barHeader.setText("Нижняя панель");
        barHeader.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        barHeader.setTypeface(AndroidUtilities.bold());
        col.addView(barHeader, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 4, 0, 0, 10));

        LinearLayout barRow = new LinearLayout(context);
        barRow.setOrientation(LinearLayout.HORIZONTAL);

        barMaterialYouCard = createBarOptionCard(context, "Material You", "Закреплена внизу", true);
        barMaterialYouCard.setOnClickListener(v -> {
            playSpringPop(v);
            KiwigramThemeConfig.setBottomBarMaterialYou(true);
            applyPixelColors();
        });
        barRow.addView(barMaterialYouCard, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 0, 0, 6, 0));

        barFloatingCard = createBarOptionCard(context, "Плавающая", "Парящая пилюля", false);
        barFloatingCard.setOnClickListener(v -> {
            playSpringPop(v);
            KiwigramThemeConfig.setBottomBarMaterialYou(false);
            applyPixelColors();
        });
        barRow.addView(barFloatingCard, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 6, 0, 0, 0));

        col.addView(barRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 20));

        // 3. Surface Effect (Clean Material You / Blur / Liquid Glass)
        TextView effHeader = new TextView(context);
        effHeader.setTag("section_header3");
        effHeader.setText("Эффект панелей");
        effHeader.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        effHeader.setTypeface(AndroidUtilities.bold());
        col.addView(effHeader, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 4, 0, 0, 10));

        blurChipsRow = new LinearLayout(context);
        blurChipsRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] modes = new String[]{"Чистый", "Блюр", "Liquid Glass"};
        for (int i = 0; i < modes.length; i++) {
            final int m = i;
            TextView chip = new TextView(context);
            chip.setTag("blur_chip_" + i);
            chip.setText(modes[i]);
            chip.setGravity(Gravity.CENTER);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
            chip.setSingleLine(true);
            chip.setOnClickListener(v -> {
                playSpringPop(v);
                KiwigramThemeConfig.setBlurMode(m);
                applyPixelColors();
            });
            blurChipsRow.addView(chip, LayoutHelper.createLinear(0, 44, 1f, i == 0 ? 0 : 4, 0, i == modes.length - 1 ? 0 : 4, 0));
        }
        col.addView(blurChipsRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        return sv;
    }

    private FrameLayout createBarOptionCard(Context context, String title, String subtitle, boolean docked) {
        FrameLayout card = new FrameLayout(context);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));

        LinearLayout inner = new LinearLayout(context);
        inner.setOrientation(LinearLayout.VERTICAL);

        // Mini schematic preview of docked vs floating bar
        FrameLayout mini = new FrameLayout(context);
        mini.setTag("mini_box");
        mini.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(12));
            }
        });
        mini.setClipToOutline(true);

        View miniBar = new View(context);
        miniBar.setTag("mini_bar");
        if (docked) {
            mini.addView(miniBar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 18, Gravity.BOTTOM));
        } else {
            mini.addView(miniBar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 16, Gravity.BOTTOM, 10, 0, 10, 6));
        }
        inner.addView(mini, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 50, 0, 0, 0, 10));

        TextView t = new TextView(context);
        t.setTag("card_title");
        t.setText(title);
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        t.setTypeface(AndroidUtilities.bold());
        inner.addView(t, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        TextView s = new TextView(context);
        s.setTag("card_sub");
        s.setText(subtitle);
        s.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        inner.addView(s, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

        card.addView(inner, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return card;
    }

    // ==================== NAVIGATION & TRANSITIONS ====================

    private void goToStep(int next) {
        if (transitioning || next == currentStep || next < 0 || next >= TOTAL_STEPS) return;
        transitioning = true;
        final boolean forward = next > currentStep;
        final View outView = stepViews[currentStep];
        final View inView = stepViews[next];
        final float shift = dp(42) * (forward ? 1f : -1f);

        currentStep = next;
        updateStepChrome(true);
        applyPixelColors();

        inView.setVisibility(View.VISIBLE);
        inView.setAlpha(0f);
        inView.setTranslationX(shift);

        outView.animate()
                .alpha(0f)
                .translationX(-shift * 0.65f)
                .setDuration(220)
                .setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT)
                .withEndAction(() -> {
                    outView.setVisibility(View.GONE);
                    outView.setTranslationX(0f);
                    outView.setAlpha(1f);
                })
                .start();

        inView.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(320)
                .setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT)
                .withEndAction(() -> transitioning = false)
                .start();
    }

    private void updateStepChrome(boolean animated) {
        leftActionBtn.setText("Назад");
        leftActionBtn.setVisibility(currentStep == 0 ? View.INVISIBLE : View.VISIBLE);
        if (skipTopBtn != null) {
            skipTopBtn.setVisibility(View.VISIBLE);
        }
        if (currentStep == 0) {
            rightActionBtn.setText("Начать");
        } else if (currentStep < TOTAL_STEPS - 1) {
            rightActionBtn.setText("Далее");
        } else {
            rightActionBtn.setText(launchLoginOnFinish ? "Войти" : "Готово");
        }

        for (int i = 0; i < TOTAL_STEPS; i++) {
            final View dot = dotViews[i];
            final int targetW = dp(i == currentStep ? 26 : 8);
            if (animated) {
                ValueAnimator va = ValueAnimator.ofInt(dot.getLayoutParams().width, targetW);
                va.setDuration(260);
                va.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
                va.addUpdateListener(a -> {
                    dot.getLayoutParams().width = (int) a.getAnimatedValue();
                    dot.requestLayout();
                });
                va.start();
            } else {
                dot.getLayoutParams().width = targetW;
                dot.requestLayout();
            }
        }
    }

    private void completeSetup() {
        if (finished) return;
        finished = true;
        markCompleted();
        if (launchLoginOnFinish) {
            if (org.telegram.messenger.UserConfig.getInstance(currentAccount).isClientActivated()) {
                int freeAcc = org.telegram.messenger.UserConfig.MAX_ACCOUNT_COUNT - 1;
                for (int a = 0; a < org.telegram.messenger.UserConfig.MAX_ACCOUNT_COUNT; a++) {
                    if (!org.telegram.messenger.UserConfig.getInstance(a).isClientActivated()) {
                        freeAcc = a;
                        break;
                    }
                }
                presentFragment(new LoginActivity(freeAcc), true);
            } else {
                presentFragment(new LoginActivity(), true);
            }
        } else {
            finishFragment();
        }
    }

    private void toggleDayNight(boolean toDark, View anchor) {
        if (DialogsActivity.switchingTheme) return;
        DialogsActivity.switchingTheme = true;
        Theme.ThemeInfo themeInfo = Theme.getTheme(toDark ? "Night" : "Blue");
        Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_NONE;
        Theme.saveAutoNightThemeConfig();
        Theme.cancelAutoNightThemeCallbacks();
        int[] pos = new int[2];
        anchor.getLocationInWindow(pos);
        pos[0] += anchor.getMeasuredWidth() / 2;
        pos[1] += anchor.getMeasuredHeight() / 2;
        NotificationCenter.getGlobalInstance().postNotificationName(
                NotificationCenter.needSetDayNightTheme, themeInfo, false, pos, -1, toDark, anchor);
    }

    private void playInitialEntrance() {
        if (heroView != null) {
            heroView.setScaleX(0.84f);
            heroView.setScaleY(0.84f);
            heroView.setAlpha(0f);
            heroView.animate().scaleX(1f).scaleY(1f).alpha(1f)
                    .setDuration(520)
                    .setInterpolator(CubicBezierInterpolator.EASE_OUT_BACK)
                    .start();
        }
        if (greetingTextView != null) {
            greetingTextView.setAlpha(0f);
            greetingTextView.setTranslationY(dp(18));
            greetingTextView.animate().alpha(1f).translationY(0f)
                    .setStartDelay(120).setDuration(420)
                    .setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT)
                    .start();
        }
        if (welcomeSubTextView != null) {
            welcomeSubTextView.setAlpha(0f);
            welcomeSubTextView.setTranslationY(dp(14));
            welcomeSubTextView.animate().alpha(1f).translationY(0f)
                    .setStartDelay(200).setDuration(420)
                    .setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT)
                    .start();
        }
        if (welcomeBadgeView != null) {
            welcomeBadgeView.setAlpha(0f);
            welcomeBadgeView.setTranslationY(dp(10));
            welcomeBadgeView.animate().alpha(1f).translationY(0f)
                    .setStartDelay(280).setDuration(420)
                    .setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT)
                    .start();
        }
    }

    private void cycleGreeting() {
        if (finished || greetingTextView == null) return;
        if (currentStep == 0) {
            greetingIdx = (greetingIdx + 1) % GREETINGS.length;
            final String nextText = GREETINGS[greetingIdx];
            greetingTextView.animate()
                    .alpha(0f)
                    .translationY(-dp(10))
                    .setDuration(220)
                    .setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT)
                    .withEndAction(() -> {
                        if (finished || greetingTextView == null) return;
                        greetingTextView.setText(nextText);
                        greetingTextView.setTranslationY(dp(12));
                        greetingTextView.animate()
                                .alpha(1f)
                                .translationY(0f)
                                .setDuration(300)
                                .setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT)
                                .start();
                    })
                    .start();
        }
        AndroidUtilities.runOnUIThread(greetingCycleRunnable, 2800);
    }

    // ==================== MATERIAL YOU DYNAMIC COLORING ====================

    private void applyPixelColors() {
        if (rootLayout == null) return;
        final boolean isDark = Theme.isCurrentThemeDark();
        final int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        final int baseBg = isDark ? 0xFF111318 : 0xFFF7F9FC;
        final int surface = ColorUtils.blendARGB(baseBg, accent, isDark ? 0.06f : 0.04f);
        final int surfaceCard = ColorUtils.blendARGB(isDark ? 0xFF1B1E25 : 0xFFFFFFFF, accent, isDark ? 0.10f : 0.05f);
        final int primaryContainer = ColorUtils.blendARGB(isDark ? 0xFF1F242D : 0xFFFFFFFF, accent, isDark ? 0.28f : 0.16f);
        final int textPrimary = isDark ? 0xFFECEFF4 : 0xFF1A1C1E;
        final int textSecondary = isDark ? 0xFFA7B0BE : 0xFF5A606A;
        final int onAccent = ColorUtils.calculateLuminance(accent) > 0.58f ? 0xFF101318 : 0xFFFFFFFF;

        rootLayout.setBackgroundColor(surface);

        // Top quick theme pill & skip button
        if (skipTopBtn != null) {
            skipTopBtn.setTextColor(textSecondary);
        }
        themeQuickToggle.setText(isDark ? "☀ Светлая" : "🌙 Тёмная");
        themeQuickToggle.setTextColor(textPrimary);
        GradientDrawable toggleBg = new GradientDrawable();
        toggleBg.setCornerRadius(dp(20));
        toggleBg.setColor(surfaceCard);
        themeQuickToggle.setBackground(toggleBg);

        // Bottom OOBE buttons & dots
        leftActionBtn.setTextColor(accent);
        GradientDrawable leftBg = new GradientDrawable();
        leftBg.setCornerRadius(dp(24));
        leftBg.setColor(ColorUtils.setAlphaComponent(accent, isDark ? 26 : 16));
        leftActionBtn.setBackground(leftBg);

        rightActionBtn.setTextColor(onAccent);
        GradientDrawable rightBg = new GradientDrawable();
        rightBg.setCornerRadius(dp(26));
        rightBg.setColor(accent);
        rightActionBtn.setBackground(rightBg);

        for (int i = 0; i < TOTAL_STEPS; i++) {
            GradientDrawable d = new GradientDrawable();
            d.setCornerRadius(dp(4));
            d.setColor(i == currentStep ? accent : ColorUtils.setAlphaComponent(textSecondary, 75));
            dotViews[i].setBackground(d);
        }

        // Step 0 colors
        if (heroView != null) heroView.updateColors(accent, primaryContainer, isDark);
        if (greetingTextView != null) greetingTextView.setTextColor(textPrimary);
        if (welcomeSubTextView != null) welcomeSubTextView.setTextColor(textSecondary);
        if (welcomeBadgeView != null) {
            welcomeBadgeView.setTextColor(accent);
            GradientDrawable badgeBg = new GradientDrawable();
            badgeBg.setCornerRadius(dp(18));
            badgeBg.setColor(primaryContainer);
            welcomeBadgeView.setBackground(badgeBg);
        }

        // Step 1 colors
        tintStepHeaders(stepViews[1], textPrimary, textSecondary, accent);
        if (palettePreviewCard != null) {
            GradientDrawable pcBg = new GradientDrawable();
            pcBg.setCornerRadius(dp(28));
            pcBg.setColor(primaryContainer);
            palettePreviewCard.setBackground(pcBg);
        }
        if (previewInBubble instanceof TextView) {
            TextView tv = (TextView) previewInBubble;
            tv.setTextColor(textPrimary);
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(dp(18));
            gd.setColor(surfaceCard);
            tv.setBackground(gd);
        }
        if (previewOutBubble instanceof TextView) {
            TextView tv = (TextView) previewOutBubble;
            tv.setTextColor(onAccent);
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(dp(18));
            gd.setColor(accent);
            tv.setBackground(gd);
        }
        if (previewFab != null) {
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(dp(11));
            gd.setColor(ColorUtils.blendARGB(accent, isDark ? 0xFFFFFFFF : 0xFF000000, 0.22f));
            previewFab.setBackground(gd);
        }
        if (wallpaperCard != null) {
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(dp(24));
            gd.setColor(surfaceCard);
            wallpaperCard.setBackground(gd);
            TextView wt = wallpaperCard.findViewWithTag("wp_title");
            TextView ws = wallpaperCard.findViewWithTag("wp_sub");
            if (wt != null) wt.setTextColor(textPrimary);
            if (ws != null) ws.setTextColor(textSecondary);
        }
        if (wallpaperColorsSwitch != null) {
            wallpaperColorsSwitch.setChecked(KiwigramThemeConfig.isUseWallpaperColors(), false);
        }
        boolean useWp = KiwigramThemeConfig.isUseWallpaperColors();
        int curAccent = KiwigramThemeConfig.hasCustomAccent() ? (KiwigramThemeConfig.getAccentColor() | 0xFF000000) : 0;
        for (int i = 0; i < PALETTE_SEEDS.length; i++) {
            boolean sel = !useWp && curAccent == PALETTE_SEEDS[i];
            View sv = swatchesRow != null ? swatchesRow.findViewWithTag("swatch_" + i) : null;
            if (sv instanceof PixelSwatchView) ((PixelSwatchView) sv).setSelectedState(sel, isDark);
            View lv = swatchesRow != null ? swatchesRow.findViewWithTag("swatch_lbl_" + i) : null;
            if (lv instanceof TextView) {
                TextView tv = (TextView) lv;
                tv.setTextColor(sel ? accent : textSecondary);
                tv.setTypeface(sel ? AndroidUtilities.bold() : null);
            }
        }
        if (themeSegmentBox != null) {
            GradientDrawable segBg = new GradientDrawable();
            segBg.setCornerRadius(dp(24));
            segBg.setColor(surfaceCard);
            themeSegmentBox.setBackground(segBg);

            stylePill(lightModePill, !isDark, accent, onAccent, textPrimary);
            stylePill(darkModePill, isDark, accent, onAccent, textPrimary);
        }

        // Step 2 colors
        tintStepHeaders(stepViews[2], textPrimary, textSecondary, accent);
        int curShape = KiwigramThemeConfig.getAvatarShape();
        for (int i = 0; i < KiwigramAvatarShape.COUNT; i++) {
            boolean sel = (i == curShape);
            View card = shapesRow != null ? shapesRow.findViewWithTag("shape_card_" + i) : null;
            if (card != null) {
                GradientDrawable gd = new GradientDrawable();
                gd.setCornerRadius(dp(22));
                gd.setColor(sel ? primaryContainer : surfaceCard);
                if (sel) gd.setStroke(dp(2), accent);
                card.setBackground(gd);
            }
            View tile = shapesRow != null ? shapesRow.findViewWithTag("shape_tile_" + i) : null;
            if (tile instanceof AvatarShapeTile) ((AvatarShapeTile) tile).update(accent, sel);
            View lbl = shapesRow != null ? shapesRow.findViewWithTag("shape_lbl_" + i) : null;
            if (lbl instanceof TextView) {
                TextView tv = (TextView) lbl;
                tv.setTextColor(sel ? accent : textPrimary);
                tv.setTypeface(sel ? AndroidUtilities.bold() : null);
            }
        }

        boolean matYou = KiwigramThemeConfig.isBottomBarMaterialYou();
        styleBarCard(barMaterialYouCard, matYou, true, accent, surfaceCard, primaryContainer, textPrimary, textSecondary, isDark);
        styleBarCard(barFloatingCard, !matYou, false, accent, surfaceCard, primaryContainer, textPrimary, textSecondary, isDark);

        int blurMode = KiwigramThemeConfig.getBlurMode();
        for (int i = 0; i < 3; i++) {
            View v = blurChipsRow != null ? blurChipsRow.findViewWithTag("blur_chip_" + i) : null;
            if (v instanceof TextView) {
                boolean sel = (i == blurMode);
                TextView tv = (TextView) v;
                tv.setTextColor(sel ? onAccent : textPrimary);
                tv.setTypeface(sel ? AndroidUtilities.bold() : null);
                GradientDrawable gd = new GradientDrawable();
                gd.setCornerRadius(dp(22));
                gd.setColor(sel ? accent : surfaceCard);
                tv.setBackground(gd);
            }
        }

        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needCheckSystemBarColors, true);
    }

    private void tintStepHeaders(View root, int textPrimary, int textSecondary, int accent) {
        if (root == null) return;
        View t = root.findViewWithTag("step_title");
        if (t instanceof TextView) ((TextView) t).setTextColor(textPrimary);
        View s = root.findViewWithTag("step_sub");
        if (s instanceof TextView) ((TextView) s).setTextColor(textSecondary);
        for (String tag : new String[]{"section_header", "section_header2", "section_header3"}) {
            View h = root.findViewWithTag(tag);
            if (h instanceof TextView) ((TextView) h).setTextColor(accent);
        }
    }

    private void stylePill(TextView pill, boolean selected, int accent, int onAccent, int textPrimary) {
        if (pill == null) return;
        pill.setTextColor(selected ? onAccent : textPrimary);
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(20));
        gd.setColor(selected ? accent : Color.TRANSPARENT);
        pill.setBackground(gd);
    }

    private void styleBarCard(FrameLayout card, boolean selected, boolean docked,
                              int accent, int surfaceCard, int primaryContainer,
                              int textPrimary, int textSecondary, boolean isDark) {
        if (card == null) return;
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(22));
        bg.setColor(selected ? primaryContainer : surfaceCard);
        if (selected) bg.setStroke(dp(2), accent);
        card.setBackground(bg);

        View miniBox = card.findViewWithTag("mini_box");
        if (miniBox != null) {
            GradientDrawable mb = new GradientDrawable();
            mb.setCornerRadius(dp(12));
            mb.setColor(ColorUtils.setAlphaComponent(textPrimary, isDark ? 20 : 12));
            miniBox.setBackground(mb);
        }
        View miniBar = card.findViewWithTag("mini_bar");
        if (miniBar != null) {
            GradientDrawable barBg = new GradientDrawable();
            barBg.setCornerRadius(docked ? 0 : dp(8));
            barBg.setColor(selected ? accent : ColorUtils.setAlphaComponent(textPrimary, 75));
            miniBar.setBackground(barBg);
        }
        View t = card.findViewWithTag("card_title");
        if (t instanceof TextView) ((TextView) t).setTextColor(selected ? accent : textPrimary);
        View s = card.findViewWithTag("card_sub");
        if (s instanceof TextView) ((TextView) s).setTextColor(textSecondary);
    }

    private static void playSpringPop(View v) {
        if (v == null) return;
        v.setScaleX(0.90f);
        v.setScaleY(0.90f);
        SpringAnimation sx = new SpringAnimation(v, DynamicAnimation.SCALE_X, 1f);
        SpringAnimation sy = new SpringAnimation(v, DynamicAnimation.SCALE_Y, 1f);
        sx.setSpring(new SpringForce(1f).setStiffness(420f).setDampingRatio(0.56f));
        sy.setSpring(new SpringForce(1f).setStiffness(420f).setDampingRatio(0.56f));
        sx.start();
        sy.start();
    }

    @Override
    public void onThemeColorsChanged() {
        applyPixelColors();
    }

    @SuppressLint("SourceLockedOrientationActivity")
    @Override
    public void onResume() {
        super.onResume();
        AndroidUtilities.lockOrientation(getParentActivity(), ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        applyPixelColors();
        if (heroView != null) heroView.startAnim();
        AndroidUtilities.cancelRunOnUIThread(greetingCycleRunnable);
        AndroidUtilities.runOnUIThread(greetingCycleRunnable, 2800);
    }

    @Override
    public void onPause() {
        super.onPause();
        AndroidUtilities.unlockOrientation(getParentActivity());
        if (heroView != null) heroView.stopAnim();
        AndroidUtilities.cancelRunOnUIThread(greetingCycleRunnable);
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        finished = true;
        if (heroView != null) heroView.stopAnim();
        AndroidUtilities.cancelRunOnUIThread(greetingCycleRunnable);
    }

    @Override
    public boolean onBackPressed(boolean invoked) {
        if (currentStep > 0) {
            if (invoked) goToStep(currentStep - 1);
            return false;
        }
        if (!launchLoginOnFinish) {
            if (invoked) markCompleted();
            return true;
        }
        return super.onBackPressed(invoked);
    }

    @Override
    public boolean isLightStatusBar() {
        return !Theme.isCurrentThemeDark();
    }

    // ==================== CUSTOM PIXEL MATERIAL YOU VIEWS ====================

    /** Breathing & gently rotating Material 3 Expressive scallop halo with circular Kiwigram emblem. */
    private static class PixelMorphHeroView extends FrameLayout {
        private final Paint outerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint innerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path scallopPath = new Path();
        private final RectF rect = new RectF();
        private ValueAnimator rotAnim;
        private float angle = 0f;
        private float pulse = 0f;

        PixelMorphHeroView(Context context) {
            super(context);
            setWillNotDraw(false);

            ImageView logo = new ImageView(context);
            logo.setImageResource(R.drawable.settings_kiwigram);
            logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
            logo.setOutlineProvider(org.telegram.messenger.utils.ViewOutlineProviderImpl.BOUNDS_OVAL);
            logo.setClipToOutline(true);
            addView(logo, LayoutHelper.createFrame(108, 108, Gravity.CENTER));
        }

        void updateColors(int accent, int primaryContainer, boolean isDark) {
            outerPaint.setColor(primaryContainer);
            innerPaint.setColor(ColorUtils.setAlphaComponent(accent, isDark ? 65 : 40));
            dotPaint.setColor(ColorUtils.setAlphaComponent(accent, isDark ? 120 : 90));
            invalidate();
        }

        void startAnim() {
            if (rotAnim != null) return;
            rotAnim = ValueAnimator.ofFloat(0f, 360f);
            rotAnim.setDuration(26000);
            rotAnim.setRepeatCount(ValueAnimator.INFINITE);
            rotAnim.setInterpolator(new LinearInterpolator());
            rotAnim.addUpdateListener(a -> {
                angle = (float) a.getAnimatedValue();
                pulse = (float) Math.sin(Math.toRadians(angle * 4f));
                invalidate();
            });
            rotAnim.start();
        }

        void stopAnim() {
            if (rotAnim != null) {
                rotAnim.cancel();
                rotAnim = null;
            }
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float baseR = Math.min(getWidth(), getHeight()) * 0.45f;
            float r = baseR * (1f + 0.025f * pulse);

            // Rotating Material 3 Expressive 12-lobe scallop
            canvas.save();
            canvas.rotate(angle, cx, cy);
            rect.set(cx - r, cy - r, cx + r, cy + r);
            KiwigramAvatarShape.buildPath(scallopPath, rect, KiwigramAvatarShape.COOKIE);
            canvas.drawPath(scallopPath, outerPaint);
            canvas.restore();

            // Soft inner concentric ring
            canvas.drawCircle(cx, cy, dp(64) + dp(2) * pulse, innerPaint);

            // Subtle orbiting Pixel accent dots
            double rad1 = Math.toRadians(angle * 1.5f - 35);
            double rad2 = Math.toRadians(angle * 1.5f + 145);
            canvas.drawCircle(cx + (float) Math.cos(rad1) * (baseR + dp(6)), cy + (float) Math.sin(rad1) * (baseR + dp(6)), dp(5), dotPaint);
            canvas.drawCircle(cx + (float) Math.cos(rad2) * (baseR + dp(4)), cy + (float) Math.sin(rad2) * (baseR + dp(4)), dp(3.5f), dotPaint);
        }
    }

    /** Authentic Google Pixel Wallpaper & Style 3-sector Material You color wheel. */
    private static class PixelSwatchView extends View {
        private final int seed;
        private final Paint topPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint blPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint brPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint checkBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint checkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval = new RectF();
        private boolean selected;

        PixelSwatchView(Context context, int seed) {
            super(context);
            this.seed = seed;
            topPaint.setColor(seed);
            blPaint.setColor(ColorUtils.blendARGB(seed, 0xFFFFFFFF, 0.58f));
            brPaint.setColor(ColorUtils.blendARGB(seed, 0xFF000000, 0.34f));
            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeWidth(dp(2.4f));
            checkPaint.setStyle(Paint.Style.STROKE);
            checkPaint.setStrokeWidth(dp(2.2f));
            checkPaint.setStrokeCap(Paint.Cap.ROUND);
            checkPaint.setStrokeJoin(Paint.Join.ROUND);
        }

        void setSelectedState(boolean sel, boolean isDark) {
            selected = sel;
            ringPaint.setColor(seed);
            checkBgPaint.setColor(isDark ? 0xFF15181F : 0xFFFFFFFF);
            checkPaint.setColor(seed);
            invalidate();
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            float pad = selected ? dp(4.5f) : dp(2f);
            oval.set(pad, pad, getWidth() - pad, getHeight() - pad);
            // Top half: primary seed
            canvas.drawArc(oval, 180, 180, true, topPaint);
            // Bottom-left quarter: light tonal container
            canvas.drawArc(oval, 90, 90, true, blPaint);
            // Bottom-right quarter: deep accent
            canvas.drawArc(oval, 0, 90, true, brPaint);

            if (selected) {
                float r = Math.min(getWidth(), getHeight()) / 2f - dp(1.5f);
                canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, r, ringPaint);
                float cx = getWidth() / 2f, cy = getHeight() / 2f;
                canvas.drawCircle(cx, cy, dp(9.5f), checkBgPaint);
                canvas.drawLine(cx - dp(4f), cy + dp(0.3f), cx - dp(1f), cy + dp(3.3f), checkPaint);
                canvas.drawLine(cx - dp(1f), cy + dp(3.3f), cx + dp(4.5f), cy - dp(3f), checkPaint);
            }
        }
    }

    private static class AvatarShapeTile extends View {
        private final int shape;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rect = new RectF();

        AvatarShapeTile(Context context, int shape) {
            super(context);
            this.shape = shape;
        }

        void update(int accent, boolean selected) {
            fill.setColor(selected ? accent : ColorUtils.setAlphaComponent(accent, 95));
            invalidate();
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            float p = dp(4);
            rect.set(p, p, getWidth() - p, getHeight() - p);
            KiwigramAvatarShape.buildPath(path, rect, shape);
            canvas.drawPath(path, fill);
        }
    }
}
