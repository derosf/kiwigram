package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ImageLoader;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramColorExtractor;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Dedicated "Material You дизайн" hub inside Appearance settings.
 * Contains a master switch + granular per-area toggles so the user controls
 * exactly where Material You / Material 3 Expressive is active.
 */
public class KiwigramMaterialYouActivity extends BaseFragment {

    private static final int ID_MASTER = 1;
    private static final int ID_WALLPAPER_COLORS = 2;
    private static final int ID_PHOTO_PALETTE = 3;
    private static final int ID_MY_MESSAGES = 4;
    private static final int ID_MY_BOTTOM_BAR = 5;
    private static final int ID_MY_PLAYER = 6;
    private static final int ID_MY_SQUIGGLY = 7;
    private static final int ID_MY_MORPH = 8;
    private static final int ID_MY_SPRINGS = 9;
    private static final int ID_MY_TRANSITIONS = 10;
    private static final int ID_AMOLED_BLACK = 11;

    private static final int REQ_PICK_PHOTO_PALETTE = 7620;

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Material You дизайн");
        actionBar.setAllowOverlayTitle(true);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout root = new FrameLayout(context);
        org.telegram.ui.ActionBar.ThemeBind.backgroundColor(root, Theme.key_windowBackgroundGray);

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        androidx.recyclerview.widget.DefaultItemAnimator anim = new androidx.recyclerview.widget.DefaultItemAnimator();
        anim.setSupportsChangeAnimations(false);
        listView.setItemAnimator(anim);
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        boolean master = KiwigramThemeConfig.isMaterialYouEnabled();

        items.add(UItem.asHeader("Основное"));
        items.add(UItem.asCheck(ID_MASTER, "Material You дизайн").setChecked(master));
        items.add(UItem.asCheck(ID_AMOLED_BLACK, "AMOLED чёрный (Pure Black)").setChecked(KiwigramThemeConfig.isAmoledDark()));
        items.add(UItem.asShadow("Включите, чтобы настроить, в каких частях приложения работают Material You и анимации Material 3 Expressive."));

        if (master) {
            items.add(UItem.asHeader("Палитра Monet"));
            items.add(UItem.asCheck(ID_WALLPAPER_COLORS, "Цвета под обои системы").setChecked(KiwigramThemeConfig.isUseWallpaperColors()));
            items.add(UItem.asButton(ID_PHOTO_PALETTE, "Палитра Material You из фото", "4 стиля из картинки"));
            items.add(UItem.asShadow(null));

            items.add(UItem.asHeader("Где применять Material You"));
            items.add(UItem.asCheck(ID_MY_MESSAGES, "Сообщения и обои чата").setChecked(KiwigramThemeConfig.isMaterialYouMessages()));
            items.add(UItem.asCheck(ID_MY_BOTTOM_BAR, "Нижняя панель").setChecked(KiwigramThemeConfig.isBottomBarMaterialYou()));
            items.add(UItem.asCheck(ID_MY_PLAYER, "Аудиоплеер (цвет от обложки)").setChecked(KiwigramThemeConfig.isMaterialYouPlayerRaw()));
            items.add(UItem.asCheck(ID_MY_SQUIGGLY, "Волнистый прогресс медиа (везде)").setChecked(KiwigramThemeConfig.isSquigglyProgressBarRaw()));
            items.add(UItem.asCheck(ID_MY_MORPH, "Морфинг форм (загрузчик и FAB)").setChecked(KiwigramThemeConfig.isM3ExpressiveMorphRaw()));
            items.add(UItem.asCheck(ID_MY_SPRINGS, "Пружинные анимации (Material 3)").setChecked(KiwigramThemeConfig.isM3SpringAnimationsRaw()));
            items.add(UItem.asCheck(ID_MY_TRANSITIONS, "Плавные переходы экранов").setChecked(KiwigramThemeConfig.isSmoothTransitionsRaw()));
            items.add(UItem.asShadow("Вы можете включать и выключать каждый элемент независимо — все настройки сохраняются."));
        }
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_MASTER:
                KiwigramThemeConfig.setMaterialYouEnabled(!KiwigramThemeConfig.isMaterialYouEnabled());
                refresh();
                break;
            case ID_AMOLED_BLACK:
                KiwigramThemeConfig.setAmoledDark(!KiwigramThemeConfig.isAmoledDark());
                refresh();
                break;
            case ID_WALLPAPER_COLORS:
                if (!KiwigramThemeConfig.isWallpaperColorsSupported()) {
                    if (getParentActivity() != null) {
                        Toast.makeText(getParentActivity(), "Цвета под обои доступны на Android 12 и выше", Toast.LENGTH_SHORT).show();
                    }
                    return;
                }
                KiwigramThemeConfig.setUseWallpaperColors(!KiwigramThemeConfig.isUseWallpaperColors());
                refresh();
                break;
            case ID_PHOTO_PALETTE:
                Intent pickPhoto = new Intent(Intent.ACTION_GET_CONTENT);
                pickPhoto.setType("image/*");
                try {
                    startActivityForResult(pickPhoto, REQ_PICK_PHOTO_PALETTE);
                } catch (Exception e) {
                    org.telegram.messenger.FileLog.e(e);
                }
                break;
            case ID_MY_MESSAGES:
                KiwigramThemeConfig.setMaterialYouMessages(!KiwigramThemeConfig.isMaterialYouMessages());
                refresh();
                break;
            case ID_MY_BOTTOM_BAR:
                KiwigramThemeConfig.setBottomBarMaterialYou(!KiwigramThemeConfig.isBottomBarMaterialYou());
                refresh();
                break;
            case ID_MY_PLAYER:
                KiwigramThemeConfig.setMaterialYouPlayer(!KiwigramThemeConfig.isMaterialYouPlayerRaw());
                refresh();
                break;
            case ID_MY_SQUIGGLY:
                KiwigramThemeConfig.setSquigglyProgressBar(!KiwigramThemeConfig.isSquigglyProgressBarRaw());
                refresh();
                break;
            case ID_MY_MORPH:
                KiwigramThemeConfig.setM3ExpressiveMorph(!KiwigramThemeConfig.isM3ExpressiveMorphRaw());
                refresh();
                break;
            case ID_MY_SPRINGS:
                KiwigramThemeConfig.setM3SpringAnimations(!KiwigramThemeConfig.isM3SpringAnimationsRaw());
                refresh();
                break;
            case ID_MY_TRANSITIONS:
                KiwigramThemeConfig.setSmoothTransitions(!KiwigramThemeConfig.isSmoothTransitionsRaw());
                refresh();
                break;
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        super.onActivityResultFragment(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_PHOTO_PALETTE && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            Context ctx = getParentActivity();
            if (ctx == null) return;
            Bitmap bmp = ImageLoader.loadBitmap(null, data.getData(), 384, 384, false);
            if (bmp != null && !bmp.isRecycled()) {
                showPhotoPaletteDialog(bmp);
            } else {
                Toast.makeText(ctx, "Не удалось прочитать изображение", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showPhotoPaletteDialog(Bitmap bmp) {
        Context ctx = getParentActivity();
        if (ctx == null || bmp == null || bmp.isRecycled()) return;

        KiwigramColorExtractor.ExtractedPalette[] palettes = KiwigramColorExtractor.extractFourPalettes(bmp);

        android.widget.ScrollView scroll = new android.widget.ScrollView(ctx);
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(12), dp(18), dp(8));
        scroll.addView(root);

        ImageView previewImg = new ImageView(ctx);
        previewImg.setImageBitmap(bmp);
        previewImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        previewImg.setOutlineProvider(org.telegram.messenger.utils.ViewOutlineProviderImpl.boundsWithPaddingRoundRect(0, dp(18)));
        previewImg.setClipToOutline(true);
        root.addView(previewImg, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 118, 0, 0, 0, 12));

        boolean isDark = Theme.isCurrentThemeDark();
        int textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int textSecondary = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);

        AlertDialog.Builder builder = new AlertDialog.Builder(ctx);
        builder.setTitle("Палитра Material You из фото");
        builder.setView(scroll);
        builder.setNegativeButton("Закрыть", null);
        AlertDialog dialog = builder.create();

        for (KiwigramColorExtractor.ExtractedPalette p : palettes) {
            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(14), dp(11), dp(14), dp(11));

            GradientDrawable cardBg = new GradientDrawable();
            cardBg.setCornerRadius(dp(18));
            cardBg.setColor(ColorUtils.blendARGB(
                    isDark ? 0xFF1A1F28 : 0xFFF3F6FC,
                    p.accentColor,
                    isDark ? 0.22f : 0.14f));
            card.setBackground(cardBg);

            LinearLayout textCol = new LinearLayout(ctx);
            textCol.setOrientation(LinearLayout.VERTICAL);
            TextView titleTv = new TextView(ctx);
            titleTv.setText(p.title);
            titleTv.setTypeface(AndroidUtilities.bold());
            titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
            titleTv.setTextColor(textPrimary);
            textCol.addView(titleTv);

            TextView subTv = new TextView(ctx);
            subTv.setText(p.subtitle + " • " + KiwigramThemeConfig.toHex(p.accentColor));
            subTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
            subTv.setTextColor(textSecondary);
            textCol.addView(subTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

            card.addView(textCol, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 0, 0, 10, 0));

            LinearLayout dots = new LinearLayout(ctx);
            dots.setOrientation(LinearLayout.HORIZONTAL);
            dots.setGravity(Gravity.CENTER_VERTICAL);
            for (int c : p.swatches) {
                View dot = new View(ctx);
                GradientDrawable dBg = new GradientDrawable();
                dBg.setShape(GradientDrawable.OVAL);
                dBg.setColor(c);
                dBg.setStroke(dp(1), isDark ? 0x38FFFFFF : 0x24000000);
                dot.setBackground(dBg);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(20), dp(20));
                dlp.leftMargin = dp(4);
                dots.addView(dot, dlp);
            }
            card.addView(dots, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

            card.setOnClickListener(v -> {
                KiwigramThemeConfig.setMonetPaletteStyle(p.paletteStyle);
                KiwigramThemeConfig.setAccentColor(p.accentColor);
                refresh();
                dialog.dismiss();
                Toast.makeText(ctx, "Применена палитра: " + p.title, Toast.LENGTH_SHORT).show();
            });

            root.addView(card, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));
        }

        showDialog(dialog);
    }

    @Override
    public void onThemeColorsChanged() {
        super.onThemeColorsChanged();
        refresh();
    }

    private void refresh() {
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        if (actionBar != null) {
            actionBar.updateColors();
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
            listView.invalidateItemDecorations();
        }
    }
}
