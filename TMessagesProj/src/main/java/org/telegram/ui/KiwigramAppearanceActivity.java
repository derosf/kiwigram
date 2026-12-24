package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.ColorUtils;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramAvatarShape;
import org.telegram.ui.ActionBar.KiwigramMotionBlur;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Kiwigram "Внешний вид" hub — all appearance settings organized clearly without jargon:
 * - Цвета и стиль (включая Дизайн Nothing (Бета))
 * - Инлайн-плашка выбора Иконки приложения (с горизонтальной прокруткой и подписями)
 * - Инлайн-плашка выбора Формы аватарок (с горизонтальной прокруткой и подписями)
 * - Экраны и элементы (Сообщения, Нижняя панель, Размытие и прозрачность)
 * - Интерфейс и анимации (Падающий снег, Заголовок по центру, Разделители, Размытие при прокрутке, Сброс)
 */
public class KiwigramAppearanceActivity extends BaseFragment {

    private static final int ID_NOTHING_DESIGN = 1;
    private static final int ID_WALLPAPER_COLORS = 2;
    private static final int ID_AUTO_ACCENT = 3;
    private static final int ID_ACCENT = 4;
    private static final int ID_TAB_MESSAGES = 5;
    private static final int ID_TAB_BOTTOM_BAR = 6;
    private static final int ID_TAB_TRANSPARENCY = 7;
    private static final int ID_SNOWFALL = 8;
    private static final int ID_CENTER_TITLE = 9;
    private static final int ID_HIDE_DIVIDERS = 10;
    private static final int ID_MOTION_BLUR = 11;
    private static final int ID_MOTION_BLUR_STRENGTH = 12;
    private static final int ID_RESET_ALL = 13;

    private static final int[] PRESET_COLORS = new int[]{
            0xFF4F8A24, // Kiwi Green
            0xFF1B5E20, // Forest
            0xFF00897B, // Teal
            0xFF1976D2, // Google Blue
            0xFF7B1FA2, // Lavender Purple
            0xFFD81B60, // Berry Pink
            0xFFE65100, // Tangerine
            0xFF0B57D0, // Material 3 Primary
            0xFF386A20, // Pixel Sage
            0xFF6750A4, // Material 3 Violet
            0xFF006A6A, // Deep Cyan
            0xFF984061  // Rose
    };

    private static final String[] ICON_LABELS = new String[]{
            "Зелёная",
            "Синяя",
            "Тёмная",
            "Птичка киви"
    };
    private static final int[] ICON_DRAWABLES = new int[]{
            org.telegram.messenger.R.mipmap.ic_launcher_round,
            org.telegram.messenger.R.mipmap.icon_4_launcher_round,
            org.telegram.messenger.R.mipmap.icon_2_launcher_round,
            org.telegram.messenger.R.mipmap.icon_6_launcher_round
    };
    private static final LauncherIconController.LauncherIcon[] LAUNCHER_ICONS = new LauncherIconController.LauncherIcon[]{
            LauncherIconController.LauncherIcon.DEFAULT,
            LauncherIconController.LauncherIcon.AQUA,
            LauncherIconController.LauncherIcon.NOX,
            LauncherIconController.LauncherIcon.VINTAGE
    };
    private static final String[] SHAPE_LABELS = new String[]{"Круг", "Квадрат", "Печенье", "Звезда"};

    private UniversalRecyclerView listView;
    private FrameLayout appIconPickerCard;
    private FrameLayout avatarShapePickerCard;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Внешний вид");
        actionBar.setAllowOverlayTitle(true);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout frameLayout = new FrameLayout(context);
        frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        appIconPickerCard = buildAppIconPickerCard(context);
        avatarShapePickerCard = buildAvatarShapePickerCard(context);

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        androidx.recyclerview.widget.DefaultItemAnimator anim = new androidx.recyclerview.widget.DefaultItemAnimator();
        anim.setSupportsChangeAnimations(false);
        anim.setAddDuration(240);
        anim.setRemoveDuration(200);
        anim.setMoveDuration(240);
        listView.setItemAnimator(anim);
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = frameLayout;
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshUi();
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader("Стиль и цвета"));
        items.add(UItem.asCheck(ID_NOTHING_DESIGN, "Дизайн Nothing (Бета)").setChecked(KiwigramThemeConfig.isNothingDesign()));
        items.add(UItem.asCheck(ID_WALLPAPER_COLORS, "Цвета под обои").setChecked(KiwigramThemeConfig.isUseWallpaperColors()));
        items.add(UItem.asCheck(ID_AUTO_ACCENT, "Кнопки в цвет темы").setChecked(KiwigramThemeConfig.isAutoThemeAccent()));
        String accentSummary;
        if (KiwigramThemeConfig.isNothingDesign()) {
            accentSummary = "Nothing Red";
        } else if (KiwigramThemeConfig.hasCustomAccent()) {
            accentSummary = KiwigramThemeConfig.toHex(KiwigramThemeConfig.getAccentColor());
        } else if (KiwigramThemeConfig.isUseWallpaperColors()) {
            accentSummary = "Под обои";
        } else if (KiwigramThemeConfig.isAutoThemeAccent()) {
            accentSummary = "По теме";
        } else {
            accentSummary = "Зелёный Kiwi";
        }
        items.add(UItem.asButton(ID_ACCENT, "Свой цвет акцента", accentSummary));
        items.add(UItem.asShadow("Дизайн Nothing (Бета) включает монохромную тему Nothing OS с красным акцентом, тонкими рамками и моноширинными заголовками."));

        items.add(UItem.asHeader("Иконка приложения"));
        if (appIconPickerCard != null) {
            items.add(UItem.asCustomShadow(appIconPickerCard, 146));
        }

        items.add(UItem.asHeader("Форма аватарок"));
        if (avatarShapePickerCard != null) {
            items.add(UItem.asCustomShadow(avatarShapePickerCard, 146));
        }

        items.add(UItem.asHeader("Экраны и элементы"));
        items.add(UItem.asButton(ID_TAB_MESSAGES, "Сообщения"));
        items.add(UItem.asButton(ID_TAB_BOTTOM_BAR, "Нижняя панель"));
        items.add(UItem.asButton(ID_TAB_TRANSPARENCY, "Размытие и прозрачность"));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Интерфейс и анимации"));
        items.add(UItem.asCheck(ID_SNOWFALL, "Падающий снег в приложении").setChecked(KiwigramThemeConfig.isSnowfallEnabled()));
        items.add(UItem.asCheck(ID_CENTER_TITLE, "Заголовок по центру").setChecked(KiwigramThemeConfig.isCenterTitle()));
        items.add(UItem.asCheck(ID_HIDE_DIVIDERS, "Убрать тонкие разделители").setChecked(KiwigramThemeConfig.isHideDividers()));
        items.add(UItem.asCheck(ID_MOTION_BLUR, "Размытие при прокрутке").setChecked(KiwigramThemeConfig.isMotionBlurEnabled()));
        if (KiwigramThemeConfig.isMotionBlurEnabled()) {
            items.add(UItem.asButton(ID_MOTION_BLUR_STRENGTH, "Сила размытия при прокрутке", KiwigramThemeConfig.getMotionBlurStrength() + "%"));
        }
        items.add(UItem.asButton(ID_RESET_ALL, "Сбросить всё оформление"));
        items.add(UItem.asShadow(null));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_NOTHING_DESIGN:
                boolean enableNothing = !KiwigramThemeConfig.isNothingDesign();
                KiwigramThemeConfig.setNothingDesign(enableNothing);
                refreshUi();
                if (getParentActivity() != null) {
                    Toast.makeText(getParentActivity(), enableNothing ? "Дизайн Nothing (Бета) включён" : "Дизайн Nothing выключен", Toast.LENGTH_SHORT).show();
                }
                break;
            case ID_WALLPAPER_COLORS:
                if (!KiwigramThemeConfig.isWallpaperColorsSupported()) {
                    if (getParentActivity() != null) {
                        Toast.makeText(getParentActivity(), "Цвета под обои доступны на Android 12 и выше", Toast.LENGTH_SHORT).show();
                    }
                    return;
                }
                boolean next = !KiwigramThemeConfig.isUseWallpaperColors();
                KiwigramThemeConfig.setUseWallpaperColors(next);
                refreshUi();
                break;
            case ID_AUTO_ACCENT:
                KiwigramThemeConfig.setAutoThemeAccent(!KiwigramThemeConfig.isAutoThemeAccent());
                refreshUi();
                break;
            case ID_ACCENT:
                showColorPickerDialog(
                        "Свой цвет акцента",
                        KiwigramThemeConfig.getAccentColor(),
                        color -> {
                            KiwigramThemeConfig.setAccentColor(color);
                            refreshUi();
                        }
                );
                break;
            case ID_TAB_MESSAGES:
                presentFragment(new KiwigramMessageColorsActivity());
                break;
            case ID_TAB_BOTTOM_BAR:
                presentFragment(new KiwigramBottomBarActivity());
                break;
            case ID_TAB_TRANSPARENCY:
                presentFragment(new KiwigramTransparencyActivity());
                break;
            case ID_SNOWFALL:
                boolean snow = !KiwigramThemeConfig.isSnowfallEnabled();
                KiwigramThemeConfig.setSnowfallEnabled(snow);
                refreshUi();
                break;
            case ID_CENTER_TITLE:
                KiwigramThemeConfig.setCenterTitle(!KiwigramThemeConfig.isCenterTitle());
                refreshUi();
                break;
            case ID_HIDE_DIVIDERS:
                KiwigramThemeConfig.setHideDividers(!KiwigramThemeConfig.isHideDividers());
                refreshUi();
                break;
            case ID_MOTION_BLUR:
                if (!KiwigramMotionBlur.isSupported()) {
                    if (getParentActivity() != null) {
                        Toast.makeText(getParentActivity(), "Размытие при прокрутке доступно на Android 12 и выше", Toast.LENGTH_SHORT).show();
                    }
                    return;
                }
                KiwigramThemeConfig.setMotionBlurEnabled(!KiwigramThemeConfig.isMotionBlurEnabled());
                refreshUi();
                break;
            case ID_MOTION_BLUR_STRENGTH:
                showMotionBlurStrengthDialog();
                break;
            case ID_RESET_ALL:
                KiwigramThemeConfig.resetAll();
                refreshUi();
                if (getParentActivity() != null) {
                    Toast.makeText(getParentActivity(), "Все настройки оформления сброшены", Toast.LENGTH_SHORT).show();
                }
                break;
        }
    }

    // ==================== INLINE APP ICON PICKER CARD ====================

    private FrameLayout buildAppIconPickerCard(Context context) {
        FrameLayout outer = new FrameLayout(context);
        outer.setPadding(dp(16), dp(4), dp(16), dp(10));

        FrameLayout card = new FrameLayout(context);
        card.setTag("card");
        card.setPadding(dp(4), dp(10), dp(4), dp(10));

        HorizontalScrollView hsv = new HorizontalScrollView(context);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setOverScrollMode(View.OVER_SCROLL_ALWAYS);

        LinearLayout row = new LinearLayout(context);
        row.setTag("row");
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(6), 0, dp(6), 0);

        for (int i = 0; i < LAUNCHER_ICONS.length; i++) {
            final int idx = i;
            LinearLayout item = new LinearLayout(context);
            item.setTag("icon_item_" + i);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setPadding(dp(8), dp(8), dp(8), dp(8));

            FrameLayout ring = new FrameLayout(context);
            ring.setTag("ring");
            ring.setPadding(dp(3), dp(3), dp(3), dp(3));

            ImageView iv = new ImageView(context);
            iv.setImageResource(ICON_DRAWABLES[i]);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setOutlineProvider(org.telegram.messenger.utils.ViewOutlineProviderImpl.BOUNDS_OVAL);
            iv.setClipToOutline(true);
            ring.addView(iv, LayoutHelper.createFrame(52, 52, Gravity.CENTER));

            item.addView(ring, LayoutHelper.createLinear(58, 58, Gravity.CENTER_HORIZONTAL));

            TextView label = new TextView(context);
            label.setTag("label");
            label.setText(ICON_LABELS[i]);
            label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
            label.setSingleLine(true);
            label.setMaxLines(1);
            label.setEllipsize(TextUtils.TruncateAt.END);
            label.setGravity(Gravity.CENTER);
            item.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 7, 0, 0));

            item.setOnClickListener(v -> {
                playSpringPop(v);
                LauncherIconController.setIcon(LAUNCHER_ICONS[idx]);
                updateAppIconPickerCard();
                if (getParentActivity() != null) {
                    Toast.makeText(getParentActivity(), "Иконка изменена: " + ICON_LABELS[idx], Toast.LENGTH_SHORT).show();
                }
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(102), LayoutHelper.WRAP_CONTENT);
            lp.setMargins(dp(3), 0, dp(3), 0);
            row.addView(item, lp);
        }

        hsv.addView(row, new HorizontalScrollView.LayoutParams(HorizontalScrollView.LayoutParams.WRAP_CONTENT, HorizontalScrollView.LayoutParams.WRAP_CONTENT));
        card.addView(hsv, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        outer.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        updateAppIconPickerCard(outer);
        return outer;
    }

    private void updateAppIconPickerCard() {
        updateAppIconPickerCard(appIconPickerCard);
    }

    private void updateAppIconPickerCard(FrameLayout outer) {
        if (outer == null) return;
        boolean isDark = Theme.isCurrentThemeDark();
        boolean nothing = KiwigramThemeConfig.isNothingDesign();
        int surface = Theme.getColor(Theme.key_windowBackgroundWhite);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        int textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int textSecondary = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);

        View card = outer.findViewWithTag("card");
        if (card != null) {
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(24));
            bg.setColor(surface);
            if (nothing) {
                bg.setStroke(dp(1), isDark ? 0x3AFFFFFF : 0x24000000);
            }
            card.setBackground(bg);
        }

        for (int i = 0; i < LAUNCHER_ICONS.length; i++) {
            View item = outer.findViewWithTag("icon_item_" + i);
            if (item == null) continue;
            boolean selected = LauncherIconController.isEnabled(LAUNCHER_ICONS[i]);

            GradientDrawable itemBg = new GradientDrawable();
            itemBg.setCornerRadius(dp(18));
            itemBg.setColor(selected ? ColorUtils.setAlphaComponent(accent, isDark ? 44 : 28) : Color.TRANSPARENT);
            item.setBackground(itemBg);

            View ring = item.findViewWithTag("ring");
            if (ring != null) {
                GradientDrawable ringBg = new GradientDrawable();
                ringBg.setShape(GradientDrawable.OVAL);
                ringBg.setColor(Color.TRANSPARENT);
                ringBg.setStroke(selected ? dp(2.5f) : dp(1), selected ? accent : ColorUtils.setAlphaComponent(textSecondary, 45));
                ring.setBackground(ringBg);
            }

            View label = item.findViewWithTag("label");
            if (label instanceof TextView) {
                TextView tv = (TextView) label;
                tv.setText(selected ? ICON_LABELS[i] + " ✓" : ICON_LABELS[i]);
                tv.setTextColor(selected ? accent : textPrimary);
                tv.setTypeface(selected ? AndroidUtilities.bold() : null);
            }
        }
    }

    // ==================== INLINE AVATAR SHAPE PICKER CARD ====================

    private FrameLayout buildAvatarShapePickerCard(Context context) {
        FrameLayout outer = new FrameLayout(context);
        outer.setPadding(dp(16), dp(4), dp(16), dp(10));

        FrameLayout card = new FrameLayout(context);
        card.setTag("card");
        card.setPadding(dp(4), dp(10), dp(4), dp(10));

        HorizontalScrollView hsv = new HorizontalScrollView(context);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setOverScrollMode(View.OVER_SCROLL_ALWAYS);

        LinearLayout row = new LinearLayout(context);
        row.setTag("row");
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(6), 0, dp(6), 0);

        for (int i = 0; i < KiwigramAvatarShape.COUNT; i++) {
            final int shape = i;
            LinearLayout item = new LinearLayout(context);
            item.setTag("shape_item_" + i);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setPadding(dp(8), dp(8), dp(8), dp(8));

            ShapeTile tile = new ShapeTile(context, shape);
            tile.setTag("tile");
            item.addView(tile, LayoutHelper.createLinear(58, 58, Gravity.CENTER_HORIZONTAL));

            TextView label = new TextView(context);
            label.setTag("label");
            label.setText(SHAPE_LABELS[i]);
            label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
            label.setSingleLine(true);
            label.setMaxLines(1);
            label.setEllipsize(TextUtils.TruncateAt.END);
            label.setGravity(Gravity.CENTER);
            item.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 7, 0, 0));

            item.setOnClickListener(v -> {
                playSpringPop(v);
                KiwigramThemeConfig.setAvatarShape(shape);
                updateAvatarShapePickerCard();
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(92), LayoutHelper.WRAP_CONTENT);
            lp.setMargins(dp(3), 0, dp(3), 0);
            row.addView(item, lp);
        }

        hsv.addView(row, new HorizontalScrollView.LayoutParams(HorizontalScrollView.LayoutParams.WRAP_CONTENT, HorizontalScrollView.LayoutParams.WRAP_CONTENT));
        card.addView(hsv, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        outer.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        updateAvatarShapePickerCard(outer);
        return outer;
    }

    private void updateAvatarShapePickerCard() {
        updateAvatarShapePickerCard(avatarShapePickerCard);
    }

    private void updateAvatarShapePickerCard(FrameLayout outer) {
        if (outer == null) return;
        boolean isDark = Theme.isCurrentThemeDark();
        boolean nothing = KiwigramThemeConfig.isNothingDesign();
        int surface = Theme.getColor(Theme.key_windowBackgroundWhite);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        int textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int currentShape = KiwigramThemeConfig.getAvatarShape();

        View card = outer.findViewWithTag("card");
        if (card != null) {
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(24));
            bg.setColor(surface);
            if (nothing) {
                bg.setStroke(dp(1), isDark ? 0x3AFFFFFF : 0x24000000);
            }
            card.setBackground(bg);
        }

        for (int i = 0; i < KiwigramAvatarShape.COUNT; i++) {
            View item = outer.findViewWithTag("shape_item_" + i);
            if (item == null) continue;
            boolean selected = (i == currentShape);

            GradientDrawable itemBg = new GradientDrawable();
            itemBg.setCornerRadius(dp(18));
            itemBg.setColor(selected ? ColorUtils.setAlphaComponent(accent, isDark ? 44 : 28) : Color.TRANSPARENT);
            item.setBackground(itemBg);

            View tile = item.findViewWithTag("tile");
            if (tile instanceof ShapeTile) {
                ((ShapeTile) tile).setChecked(selected);
            }

            View label = item.findViewWithTag("label");
            if (label instanceof TextView) {
                TextView tv = (TextView) label;
                tv.setText(selected ? SHAPE_LABELS[i] + " ✓" : SHAPE_LABELS[i]);
                tv.setTextColor(selected ? accent : textPrimary);
                tv.setTypeface(selected ? AndroidUtilities.bold() : null);
            }
        }
    }

    private static void playSpringPop(View v) {
        if (v == null) return;
        v.setScaleX(0.88f);
        v.setScaleY(0.88f);
        SpringAnimation sx = new SpringAnimation(v, DynamicAnimation.SCALE_X, 1.0f);
        SpringAnimation sy = new SpringAnimation(v, DynamicAnimation.SCALE_Y, 1.0f);
        SpringForce fx = new SpringForce(1.0f).setStiffness(420f).setDampingRatio(0.55f);
        SpringForce fy = new SpringForce(1.0f).setStiffness(420f).setDampingRatio(0.55f);
        sx.setSpring(fx);
        sy.setSpring(fy);
        sx.start();
        sy.start();
    }

    /** Preview tile that draws an avatar shape with the accent color and selection ring. */
    private static class ShapeTile extends View {
        final int shape;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rect = new RectF();
        private boolean checked;

        ShapeTile(Context context, int shape) {
            super(context);
            this.shape = shape;
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(dp(2.4f));
        }

        void setChecked(boolean value) {
            checked = value;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
            fill.setColor(checked ? accent : ColorUtils.setAlphaComponent(accent, 96));
            ring.setColor(accent);
            float pad = dp(7);
            rect.set(pad, pad, getWidth() - pad, getHeight() - pad);
            KiwigramAvatarShape.buildPath(path, rect, shape);
            canvas.drawPath(path, fill);
            if (checked) {
                rect.set(dp(2), dp(2), getWidth() - dp(2), getHeight() - dp(2));
                KiwigramAvatarShape.buildPath(path, rect, shape);
                canvas.drawPath(path, ring);
            }
        }
    }

    private void showMotionBlurStrengthDialog() {
        Context context = getParentActivity();
        if (context == null) return;

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(8));

        final int[] value = new int[]{KiwigramThemeConfig.getMotionBlurStrength()};

        TextView label = new TextView(context);
        label.setText("Сила: " + value[0] + "%");
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        SeekBar seekBar = new SeekBar(context);
        seekBar.setMax(100);
        seekBar.setProgress(value[0]);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                value[0] = progress;
                label.setText("Сила: " + progress + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        root.addView(seekBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        TextView hint = new TextView(context);
        hint.setText("Чем выше значение, тем заметнее размытие краёв при быстрой прокрутке");
        hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        hint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        hint.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(hint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle("Сила размытия при прокрутке");
        b.setView(root);
        b.setPositiveButton("Применить", (d, w) -> {
            KiwigramThemeConfig.setMotionBlurStrength(value[0]);
            refreshUi();
        });
        b.setNeutralButton("По умолчанию", (d, w) -> {
            KiwigramThemeConfig.setMotionBlurStrength(50);
            refreshUi();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void refreshUi() {
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        updateAppIconPickerCard();
        updateAvatarShapePickerCard();
        if (listView != null && listView.adapter != null) {
            listView.setSections();
            listView.adapter.update(true);
            listView.invalidateItemDecorations();
            listView.invalidate();
        }
        if (actionBar != null) {
            actionBar.updateColors();
        }
    }

    private interface ColorCallback {
        void onSelected(Integer color);
    }

    private void showColorPickerDialog(String title, int initialColor, ColorCallback callback) {
        Context context = getParentActivity();
        if (context == null) return;

        final int[] currentColor = new int[]{initialColor | 0xFF000000};
        final boolean[] updating = new boolean[]{false};

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(12), dp(20), dp(8));

        View preview = new View(context);
        GradientDrawable previewBg = new GradientDrawable();
        previewBg.setCornerRadius(dp(18));
        previewBg.setColor(currentColor[0]);
        previewBg.setStroke(dp(1), 0x33000000);
        preview.setBackground(previewBg);
        root.addView(preview, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 54, 0, 0, 0, 12));

        EditText hexInput = new EditText(context);
        hexInput.setSingleLine(true);
        hexInput.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        hexInput.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        hexInput.setHint("#4F8A24");
        hexInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
        hexInput.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        hexInput.setText(KiwigramThemeConfig.toHex(currentColor[0]));
        root.addView(hexInput, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        SeekBar rBar = makeSeekRow(context, root, "R", Color.red(currentColor[0]));
        SeekBar gBar = makeSeekRow(context, root, "G", Color.green(currentColor[0]));
        SeekBar bBar = makeSeekRow(context, root, "B", Color.blue(currentColor[0]));

        Runnable syncPreviewAndHex = () -> {
            currentColor[0] = Color.rgb(rBar.getProgress(), gBar.getProgress(), bBar.getProgress());
            previewBg.setColor(currentColor[0]);
            if (!updating[0]) {
                updating[0] = true;
                hexInput.setText(KiwigramThemeConfig.toHex(currentColor[0]));
                hexInput.setSelection(hexInput.getText().length());
                updating[0] = false;
            }
        };

        SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) syncPreviewAndHex.run();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        };
        rBar.setOnSeekBarChangeListener(listener);
        gBar.setOnSeekBarChangeListener(listener);
        bBar.setOnSeekBarChangeListener(listener);

        hexInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (updating[0]) return;
                String str = s.toString().trim();
                if (str.length() == 7 && str.startsWith("#")) {
                    try {
                        int parsed = Color.parseColor(str);
                        updating[0] = true;
                        currentColor[0] = parsed | 0xFF000000;
                        previewBg.setColor(currentColor[0]);
                        rBar.setProgress(Color.red(currentColor[0]));
                        gBar.setProgress(Color.green(currentColor[0]));
                        bBar.setProgress(Color.blue(currentColor[0]));
                        updating[0] = false;
                    } catch (Exception ignored) {}
                }
            }
        });

        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            for (int col = 0; col < 6; col++) {
                final int preset = PRESET_COLORS[rowIdx * 6 + col];
                View dot = new View(context);
                GradientDrawable dotBg = new GradientDrawable();
                dotBg.setShape(GradientDrawable.OVAL);
                dotBg.setColor(preset);
                dotBg.setStroke(dp(1), 0x33000000);
                dot.setBackground(dotBg);
                dot.setOnClickListener(v -> {
                    updating[0] = true;
                    currentColor[0] = preset;
                    previewBg.setColor(preset);
                    rBar.setProgress(Color.red(preset));
                    gBar.setProgress(Color.green(preset));
                    bBar.setProgress(Color.blue(preset));
                    hexInput.setText(KiwigramThemeConfig.toHex(preset));
                    hexInput.setSelection(hexInput.getText().length());
                    updating[0] = false;
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
                lp.setMargins(dp(4), dp(6), dp(4), dp(2));
                row.addView(dot, lp);
            }
            root.addView(row, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(title);
        builder.setView(root);
        builder.setPositiveButton("Применить", (dialog, which) -> callback.onSelected(currentColor[0]));
        builder.setNeutralButton("Сбросить", (dialog, which) -> callback.onSelected(null));
        builder.setNegativeButton("Отмена", null);
        showDialog(builder.create());
    }

    private SeekBar makeSeekRow(Context context, LinearLayout parent, String label, int value) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView tv = new TextView(context);
        tv.setText(label);
        tv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        tv.setGravity(Gravity.CENTER);
        row.addView(tv, LayoutHelper.createLinear(24, LayoutHelper.WRAP_CONTENT));

        SeekBar sb = new SeekBar(context);
        sb.setMax(255);
        sb.setProgress(value);
        row.addView(sb, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        parent.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 2));
        return sb;
    }
}
