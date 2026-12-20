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
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramAvatarShape;
import org.telegram.ui.ActionBar.KiwigramMotionBlur;
import org.telegram.ui.ActionBar.KiwigramProfileBanner;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Kiwigram Appearance hub (Material You / Material 3 Expressive):
 * - Material You dynamic wallpaper & accent colors
 * - "Настройки прозрачности"
 * - "Цвет сообщений и текста сообщений"
 * - "Другое"
 */
public class KiwigramAppearanceActivity extends BaseFragment {

    private static final int ID_WALLPAPER_COLORS = 1;
    private static final int ID_AUTO_ACCENT = 2;
    private static final int ID_ACCENT = 3;
    private static final int ID_TAB_TRANSPARENCY = 4;
    private static final int ID_TAB_MESSAGE_COLORS = 5;
    private static final int ID_TAB_OTHER = 6;
    private static final int ID_AVATAR_SHAPE = 7;
    private static final int ID_MOTION_BLUR = 8;
    private static final int ID_MOTION_BLUR_STRENGTH = 9;
    private static final int ID_PROFILE_BANNER = 10;
    private static final int ID_NEW_YEAR = 11;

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

    private UniversalRecyclerView listView;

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

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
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
        items.add(UItem.asHeader("Material You и акцент"));
        items.add(UItem.asCheck(ID_WALLPAPER_COLORS, "Цвета под обои (Material You)").setChecked(KiwigramThemeConfig.isUseWallpaperColors()));
        items.add(UItem.asCheck(ID_AUTO_ACCENT, "Кнопки под цвет темы").setChecked(KiwigramThemeConfig.isAutoThemeAccent()));
        String accentSummary;
        if (KiwigramThemeConfig.hasCustomAccent()) {
            accentSummary = KiwigramThemeConfig.toHex(KiwigramThemeConfig.getAccentColor());
        } else if (KiwigramThemeConfig.isUseWallpaperColors()) {
            accentSummary = "Под обои (" + KiwigramThemeConfig.toHex(KiwigramThemeConfig.getSystemWallpaperAccent()) + ")";
        } else if (KiwigramThemeConfig.isAutoThemeAccent()) {
            accentSummary = "Авто (по теме)";
        } else {
            accentSummary = "Kiwi (" + KiwigramThemeConfig.toHex(KiwigramThemeConfig.DEFAULT_ACCENT) + ")";
        }
        items.add(UItem.asButton(ID_ACCENT, "Свой акцентный цвет", accentSummary));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Аватарки"));
        items.add(UItem.asButton(ID_AVATAR_SHAPE, "Форма аватарки", KiwigramAvatarShape.getName(KiwigramThemeConfig.getAvatarShape())));
        items.add(UItem.asShadow("Круг, квадрат со скруглёнными углами, печенье или звёздочка в стиле Material 3."));

        items.add(UItem.asHeader("Motion Blur"));
        items.add(UItem.asCheck(ID_MOTION_BLUR, "Motion Blur").setChecked(KiwigramThemeConfig.isMotionBlurEnabled()));
        if (KiwigramThemeConfig.isMotionBlurEnabled()) {
            items.add(UItem.asButton(ID_MOTION_BLUR_STRENGTH, "Сила размытия", KiwigramThemeConfig.getMotionBlurStrength() + "%"));
        }
        items.add(UItem.asShadow("При движении (прокрутка, переходы между экранами) края плавно размываются вдоль направления движения. Работает на Android 12 и выше."));

        items.add(UItem.asHeader("Разделы оформления"));
        items.add(UItem.asButton(ID_TAB_TRANSPARENCY, "Настройки прозрачности"));
        items.add(UItem.asButton(ID_TAB_MESSAGE_COLORS, "Сообщения"));
        items.add(UItem.asButton(ID_PROFILE_BANNER, "Баннер профиля", profileBannerSummary()));
        items.add(UItem.asCheck(ID_NEW_YEAR, "Новогодний режим в профиле").setChecked(KiwigramProfileBanner.isNewYearMode()));
        items.add(UItem.asButton(ID_TAB_OTHER, "Другое"));
        items.add(UItem.asShadow(null));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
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
                if (getParentActivity() != null) {
                    Toast.makeText(getParentActivity(), next ? "Цвета под обои включены" : "Цвета под обои выключены", Toast.LENGTH_SHORT).show();
                }
                break;
            case ID_AUTO_ACCENT:
                KiwigramThemeConfig.setAutoThemeAccent(!KiwigramThemeConfig.isAutoThemeAccent());
                refreshUi();
                break;
            case ID_ACCENT:
                showColorPickerDialog(
                        "Акцентный цвет Material You",
                        KiwigramThemeConfig.getAccentColor(),
                        color -> {
                            KiwigramThemeConfig.setAccentColor(color);
                            refreshUi();
                        }
                );
                break;
            case ID_AVATAR_SHAPE:
                showAvatarShapeDialog();
                break;
            case ID_MOTION_BLUR:
                if (!KiwigramMotionBlur.isSupported()) {
                    if (getParentActivity() != null) {
                        Toast.makeText(getParentActivity(), "Motion Blur доступен на Android 12 и выше", Toast.LENGTH_SHORT).show();
                    }
                    return;
                }
                KiwigramThemeConfig.setMotionBlurEnabled(!KiwigramThemeConfig.isMotionBlurEnabled());
                refreshUi();
                break;
            case ID_MOTION_BLUR_STRENGTH:
                showMotionBlurStrengthDialog();
                break;
            case ID_TAB_TRANSPARENCY:
                presentFragment(new KiwigramTransparencyActivity());
                break;
            case ID_TAB_MESSAGE_COLORS:
                presentFragment(new KiwigramMessageColorsActivity());
                break;
            case ID_PROFILE_BANNER:
                presentFragment(new KiwigramProfileBannerActivity());
                break;
            case ID_NEW_YEAR:
                KiwigramProfileBanner.setNewYearMode(!KiwigramProfileBanner.isNewYearMode());
                refreshUi();
                break;
            case ID_TAB_OTHER:
                presentFragment(new KiwigramAppearanceOtherActivity());
                break;
        }
    }

    private String profileBannerSummary() {
        switch (KiwigramProfileBanner.getMode()) {
            case KiwigramProfileBanner.MODE_CUSTOM:
                return "Своё изображение";
            case KiwigramProfileBanner.MODE_PRESET:
                return KiwigramProfileBanner.getPresetName(KiwigramProfileBanner.getPreset());
            default:
                return "Авто";
        }
    }

    private void showAvatarShapeDialog() {
        Context context = getParentActivity();
        if (context == null) return;

        final int[] selected = new int[]{KiwigramThemeConfig.getAvatarShape()};
        final ShapeTile[] tiles = new ShapeTile[KiwigramAvatarShape.COUNT];

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(8), dp(16), dp(8), dp(8));

        for (int i = 0; i < KiwigramAvatarShape.COUNT; i++) {
            final int shape = i;
            LinearLayout cell = new LinearLayout(context);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);

            ShapeTile tile = new ShapeTile(context, shape);
            tile.setChecked(shape == selected[0]);
            tiles[i] = tile;
            cell.addView(tile, LayoutHelper.createLinear(64, 64));

            TextView name = new TextView(context);
            String[] shortNames = {"Круг", "Квадрат", "Печенье", "Звезда"};
            name.setText(shortNames[i]);
            name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            name.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            name.setGravity(Gravity.CENTER);
            cell.addView(name, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 6, 0, 0));

            cell.setOnClickListener(v -> {
                selected[0] = shape;
                for (ShapeTile t : tiles) {
                    t.setChecked(t.shape == shape);
                }
            });
            root.addView(cell, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Форма аватарки");
        builder.setView(root);
        builder.setPositiveButton("Применить", (dialog, which) -> {
            KiwigramThemeConfig.setAvatarShape(selected[0]);
            refreshUi();
        });
        builder.setNegativeButton("Отмена", null);
        showDialog(builder.create());
    }

    /** Preview tile that draws a shape with the accent color and a selection ring. */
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
            ring.setStrokeWidth(dp(2.5f));
        }

        void setChecked(boolean value) {
            checked = value;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
            fill.setColor(checked ? accent : (accent & 0x00FFFFFF) | 0x66000000);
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
        hint.setText("Чем выше значение, тем сильнее размываются края при движении");
        hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        hint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        hint.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(hint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle("Сила Motion Blur");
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
