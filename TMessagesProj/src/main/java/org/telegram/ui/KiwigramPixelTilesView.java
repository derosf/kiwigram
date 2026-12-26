package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.QrShare.QrShareActivity;

import java.util.ArrayList;

/**
 * Authentic Google Pixel OS (Android 15/16 Material You Expressive) Quick-Settings Tiles
 * and Action Chips for Kiwigram Settings & main Telegram Settings.
 */
public class KiwigramPixelTilesView extends LinearLayout {

    private static final int MODE_KIWIGRAM_HUB = 0;
    private static final int MODE_SETTINGS_QUICK = 1;

    private final int mode;
    private final BaseFragment parentFragment;
    private final ArrayList<TileHolder> tiles = new ArrayList<>();
    private final ArrayList<ChipHolder> chips = new ArrayList<>();
    private boolean entrancePlayed;

    private static class TileHolder {
        View root;
        FrameLayout iconBadge;
        ImageView iconView;
        TextView titleView;
        TextView subtitleView;
        int id;
    }

    private static class ChipHolder {
        LinearLayout root;
        TextView labelView;
        int id;
    }

    private static final int TILE_DARK_MODE = 1;
    private static final int TILE_WALLPAPER = 2;
    private static final int TILE_GLASS = 3;
    private static final int TILE_BOTTOM_BAR = 4;

    private static final int QUICK_KIWIGRAM = 10;
    private static final int QUICK_THEME = 11;
    private static final int QUICK_QR = 12;
    private static final int QUICK_SAVED = 13;

    private static final int CHIP_COLORS = 20;
    private static final int CHIP_GHOST = 21;
    private static final int CHIP_SNOW = 22;
    private static final int CHIP_WIZARD = 23;

    public static KiwigramPixelTilesView createKiwigramHubTiles(Context context, BaseFragment fragment) {
        return new KiwigramPixelTilesView(context, fragment, MODE_KIWIGRAM_HUB);
    }

    public static KiwigramPixelTilesView createSettingsQuickTiles(Context context, BaseFragment fragment) {
        return new KiwigramPixelTilesView(context, fragment, MODE_SETTINGS_QUICK);
    }

    private KiwigramPixelTilesView(Context context, BaseFragment fragment, int mode) {
        super(context);
        this.parentFragment = fragment;
        this.mode = mode;
        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);

        if (mode == MODE_KIWIGRAM_HUB) {
            setPadding(dp(12), dp(6), dp(12), dp(6));
            buildHubGrid(context);
            buildHubChips(context);
        } else {
            setPadding(dp(12), dp(6), dp(12), dp(8));
            buildSettingsStrip(context);
        }
        updateColors();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateColors();
        if (!entrancePlayed) {
            entrancePlayed = true;
            playPixelEntrance();
        }
    }

    private void playPixelEntrance() {
        OvershootInterpolator spring = new OvershootInterpolator(0.9f);
        int delay = 0;
        for (TileHolder t : tiles) {
            t.root.setAlpha(0f);
            t.root.setScaleX(0.92f);
            t.root.setScaleY(0.92f);
            t.root.setTranslationY(dp(10));
            t.root.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .translationY(0f)
                    .setDuration(320)
                    .setStartDelay(delay)
                    .setInterpolator(spring)
                    .start();
            delay += 38;
        }
        for (ChipHolder c : chips) {
            c.root.setAlpha(0f);
            c.root.setTranslationY(dp(8));
            c.root.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(280)
                    .setStartDelay(delay)
                    .setInterpolator(spring)
                    .start();
            delay += 28;
        }
    }

    private void buildHubGrid(Context context) {
        LinearLayout row1 = new LinearLayout(context);
        row1.setOrientation(HORIZONTAL);
        row1.setClipChildren(false);
        addView(row1, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        addQuickSettingsTile(context, row1, TILE_DARK_MODE, R.drawable.msg_theme, "Тёмная тема", true);
        addQuickSettingsTile(context, row1, TILE_WALLPAPER, R.drawable.msg_palette, "Цвет обоев", false);

        LinearLayout row2 = new LinearLayout(context);
        row2.setOrientation(HORIZONTAL);
        row2.setClipChildren(false);
        addView(row2, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        addQuickSettingsTile(context, row2, TILE_GLASS, R.drawable.msg_photo_blur, "Стекло", true);
        addQuickSettingsTile(context, row2, TILE_BOTTOM_BAR, R.drawable.ms_kiwi_tune, "Панель", false);
    }

    private void addQuickSettingsTile(Context context, LinearLayout row, int id, int iconRes, String title, boolean leftTile) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setClickable(true);
        card.setFocusable(true);
        ScaleStateListAnimator.apply(card, 0.035f, 1.25f);

        FrameLayout iconBadge = new FrameLayout(context);
        ImageView iv = new ImageView(context);
        iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        iv.setImageResource(iconRes);
        iconBadge.addView(iv, LayoutHelper.createFrame(22, 22, Gravity.CENTER));
        card.addView(iconBadge, LayoutHelper.createLinear(40, 40, Gravity.CENTER_VERTICAL, 0, 0, 12, 0));

        LinearLayout textCol = new LinearLayout(context);
        textCol.setOrientation(VERTICAL);
        textCol.setGravity(Gravity.CENTER_VERTICAL);

        TextView titleTv = new TextView(context);
        titleTv.setText(title);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setSingleLine(true);
        titleTv.setEllipsize(TextUtils.TruncateAt.END);
        textCol.addView(titleTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextView subTv = new TextView(context);
        subTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        subTv.setSingleLine(true);
        subTv.setEllipsize(TextUtils.TruncateAt.END);
        textCol.addView(subTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 1, 0, 0));

        card.addView(textCol, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        row.addView(card, LayoutHelper.createLinear(0, 74, 1f, leftTile ? 0 : 5, 0, leftTile ? 5 : 0, 0));

        TileHolder holder = new TileHolder();
        holder.root = card;
        holder.iconBadge = iconBadge;
        holder.iconView = iv;
        holder.titleView = titleTv;
        holder.subtitleView = subTv;
        holder.id = id;
        tiles.add(holder);

        card.setOnClickListener(v -> onTileClick(id, v));
    }

    private void buildHubChips(Context context) {
        HorizontalScrollView hsv = new HorizontalScrollView(context);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setOverScrollMode(OVER_SCROLL_ALWAYS);
        hsv.setClipToPadding(false);

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        hsv.addView(row, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        addChip(context, row, CHIP_COLORS, "🎨 Цвета");
        addChip(context, row, CHIP_GHOST, "👻 Призрак");
        addChip(context, row, CHIP_SNOW, "❄️ Снег");
        addChip(context, row, CHIP_WIZARD, "✨ Pixel Мастер");

        addView(hsv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 2));
    }

    private void addChip(Context context, LinearLayout row, int id, String text) {
        LinearLayout chip = new LinearLayout(context);
        chip.setOrientation(HORIZONTAL);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(14), dp(8), dp(14), dp(8));
        chip.setClickable(true);
        chip.setFocusable(true);
        ScaleStateListAnimator.apply(chip, 0.04f, 1.25f);

        TextView tv = new TextView(context);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setSingleLine(true);
        chip.addView(tv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        row.addView(chip, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 38, 0, 0, 8, 0));

        ChipHolder holder = new ChipHolder();
        holder.root = chip;
        holder.labelView = tv;
        holder.id = id;
        chips.add(holder);

        chip.setOnClickListener(v -> onChipClick(id, v));
    }

    private void buildSettingsStrip(Context context) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(HORIZONTAL);
        row.setClipChildren(false);
        addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        addCompactTile(context, row, QUICK_KIWIGRAM, R.drawable.ms_kiwi_palette, "Kiwigram", true, false);
        addCompactTile(context, row, QUICK_THEME, R.drawable.msg_theme, "Тема", false, false);
        addCompactTile(context, row, QUICK_QR, R.drawable.msg_qrcode, "QR-код", false, false);
        addCompactTile(context, row, QUICK_SAVED, R.drawable.msg_saved, "Избранное", false, true);
    }

    private void addCompactTile(Context context, LinearLayout row, int id, int iconRes, String title, boolean first, boolean last) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(6), dp(10), dp(6), dp(10));
        card.setClickable(true);
        card.setFocusable(true);
        ScaleStateListAnimator.apply(card, 0.04f, 1.25f);

        FrameLayout iconBadge = new FrameLayout(context);
        ImageView iv = new ImageView(context);
        iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        iv.setImageResource(iconRes);
        iconBadge.addView(iv, LayoutHelper.createFrame(22, 22, Gravity.CENTER));
        card.addView(iconBadge, LayoutHelper.createLinear(34, 34, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 4));

        TextView tv = new TextView(context);
        tv.setText(title);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setGravity(Gravity.CENTER);
        card.addView(tv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        row.addView(card, LayoutHelper.createLinear(0, 70, 1f, first ? 0 : 4, 0, last ? 0 : 4, 0));

        TileHolder holder = new TileHolder();
        holder.root = card;
        holder.iconBadge = iconBadge;
        holder.iconView = iv;
        holder.titleView = tv;
        holder.id = id;
        tiles.add(holder);

        card.setOnClickListener(v -> onTileClick(id, v));
    }

    private void onTileClick(int id, View anchor) {
        if (parentFragment == null) return;
        switch (id) {
            case TILE_DARK_MODE:
            case QUICK_THEME:
                toggleDarkLightTheme(anchor);
                AndroidUtilities.runOnUIThread(this::updateColors, 120);
                break;
            case TILE_WALLPAPER:
                if (KiwigramThemeConfig.isWallpaperColorsSupported()) {
                    KiwigramThemeConfig.setUseWallpaperColors(!KiwigramThemeConfig.isUseWallpaperColors());
                    updateColors();
                } else {
                    parentFragment.presentFragment(new KiwigramAppearanceActivity());
                }
                break;
            case TILE_GLASS: {
                int next = (KiwigramThemeConfig.getBlurMode() + 1) % 3;
                KiwigramThemeConfig.setBlurMode(next);
                updateColors();
                break;
            }
            case TILE_BOTTOM_BAR:
                KiwigramThemeConfig.setBottomBarMaterialYou(!KiwigramThemeConfig.isBottomBarMaterialYou());
                updateColors();
                break;
            case QUICK_KIWIGRAM:
                parentFragment.presentFragment(new KiwigramSettingsActivity());
                break;
            case QUICK_QR: {
                Bundle args = new Bundle();
                args.putLong("user_id", UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId());
                args.putBoolean(QrShareActivity.ARG_IMMEDIATE, true);
                parentFragment.presentFragment(new QrShareActivity(args));
                break;
            }
            case QUICK_SAVED: {
                Bundle args = new Bundle();
                args.putLong("user_id", UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId());
                parentFragment.presentFragment(new ChatActivity(args));
                break;
            }
        }
    }

    private void onChipClick(int id, View anchor) {
        if (parentFragment == null) return;
        switch (id) {
            case CHIP_COLORS:
                parentFragment.presentFragment(new KiwigramAppearanceActivity());
                break;
            case CHIP_GHOST:
                KiwigramFeaturesConfig.setGhostMode(!KiwigramFeaturesConfig.isGhostMode());
                updateColors();
                break;
            case CHIP_SNOW:
                KiwigramThemeConfig.setSnowfallEnabled(!KiwigramThemeConfig.isSnowfallEnabled());
                updateColors();
                break;
            case CHIP_WIZARD:
                parentFragment.presentFragment(new KiwigramPixelWelcomeActivity(false));
                break;
        }
    }

    private void toggleDarkLightTheme(View anchor) {
        boolean toDark = !Theme.isCurrentThemeDark();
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

    public void updateColors() {
        final boolean isDark = Theme.isCurrentThemeDark();
        final int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        final int onAccent = KiwigramThemeConfig.getOnAccentColor(accent);
        final int primaryContainer = KiwigramThemeConfig.getPrimaryContainer(isDark, accent);
        final int surfaceHigh = KiwigramThemeConfig.getMonetSurface(isDark, 3, accent);
        final int textPrimary = isDark ? 0xFFEAEFF8 : 0xFF1A1C1E;
        final int textSecondary = isDark ? 0xFFA2A9B8 : 0xFF5A616E;
        final int onPrimaryContainer = ColorUtils.calculateLuminance(primaryContainer) > 0.45 ? 0xFF141820 : 0xFFF2F6FF;

        for (TileHolder t : tiles) {
            if (mode == MODE_KIWIGRAM_HUB) {
                boolean active = false;
                String sub = "";
                switch (t.id) {
                    case TILE_DARK_MODE:
                        active = isDark;
                        sub = isDark ? "Включена" : "Светлая";
                        break;
                    case TILE_WALLPAPER:
                        active = KiwigramThemeConfig.isUseWallpaperColors();
                        sub = active ? "Monet активен" : (KiwigramThemeConfig.isWallpaperColorsSupported() ? "Ручной цвет" : "Палитра");
                        break;
                    case TILE_GLASS: {
                        int bm = KiwigramThemeConfig.getBlurMode();
                        active = bm != KiwigramThemeConfig.BLUR_MODE_NONE;
                        sub = bm == KiwigramThemeConfig.BLUR_MODE_LIQUID_GLASS ? "Liquid Glass"
                                : (bm == KiwigramThemeConfig.BLUR_MODE_BLUR ? "Блюр" : "Google");
                        break;
                    }
                    case TILE_BOTTOM_BAR:
                        active = KiwigramThemeConfig.isBottomBarMaterialYou();
                        sub = active ? "Material You" : "Капсула";
                        break;
                }
                if (t.subtitleView != null) {
                    t.subtitleView.setText(sub);
                }

                GradientDrawable cardBg = new GradientDrawable();
                cardBg.setCornerRadius(dp(26));
                cardBg.setColor(active ? accent : surfaceHigh);
                if (!active) {
                    cardBg.setStroke(dp(1), ColorUtils.setAlphaComponent(isDark ? 0xFFFFFFFF : accent, isDark ? 20 : 28));
                }
                t.root.setBackground(cardBg);

                GradientDrawable badgeBg = new GradientDrawable();
                badgeBg.setShape(GradientDrawable.OVAL);
                badgeBg.setColor(active
                        ? ColorUtils.setAlphaComponent(onAccent, 32)
                        : ColorUtils.setAlphaComponent(accent, isDark ? 44 : 28));
                t.iconBadge.setBackground(badgeBg);

                int iconTint = active ? onAccent : (isDark ? ColorUtils.blendARGB(accent, 0xFFFFFFFF, 0.2f) : accent);
                t.iconView.setColorFilter(new PorterDuffColorFilter(iconTint, PorterDuff.Mode.SRC_IN));
                t.titleView.setTextColor(active ? onAccent : textPrimary);
                if (t.subtitleView != null) {
                    t.subtitleView.setTextColor(active ? ColorUtils.setAlphaComponent(onAccent, 200) : textSecondary);
                }
            } else {
                // Settings compact Material You Expressive squircle tiles
                boolean highlighted = (t.id == QUICK_KIWIGRAM);
                GradientDrawable cardBg = new GradientDrawable();
                cardBg.setCornerRadius(dp(22));
                cardBg.setColor(highlighted ? accent : primaryContainer);
                if (!highlighted) {
                    cardBg.setStroke(dp(1), ColorUtils.setAlphaComponent(accent, isDark ? 36 : 26));
                }
                t.root.setBackground(cardBg);

                int fg = highlighted ? onAccent : onPrimaryContainer;
                int iconColor = highlighted ? onAccent : (isDark ? ColorUtils.blendARGB(accent, 0xFFFFFFFF, 0.25f) : accent);
                t.iconView.setColorFilter(new PorterDuffColorFilter(iconColor, PorterDuff.Mode.SRC_IN));
                t.titleView.setTextColor(fg);
                if (t.id == QUICK_THEME) {
                    t.titleView.setText(isDark ? "Тёмная" : "Светлая");
                }
            }
        }

        for (ChipHolder c : chips) {
            boolean active = (c.id == CHIP_GHOST && KiwigramFeaturesConfig.isGhostMode())
                    || (c.id == CHIP_SNOW && KiwigramThemeConfig.isSnowfallEnabled());
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(19));
            bg.setColor(active ? accent : primaryContainer);
            if (!active) {
                bg.setStroke(dp(1), ColorUtils.setAlphaComponent(accent, isDark ? 42 : 30));
            }
            c.root.setBackground(bg);
            c.labelView.setTextColor(active ? onAccent : onPrimaryContainer);
        }
    }
}
