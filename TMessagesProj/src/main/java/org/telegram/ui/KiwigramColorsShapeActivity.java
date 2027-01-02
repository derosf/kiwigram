package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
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

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Appearance -> "Цвета, шрифт и скругление".
 * Focused screen for accent/surface colors, AMOLED Pure Black, global corner radius and UI font.
 */
public class KiwigramColorsShapeActivity extends BaseFragment {

    private static final int ID_AMOLED_BLACK = 1;
    private static final int ID_ACCENT = 2;
    private static final int ID_CUSTOM_BG_COLOR = 3;
    private static final int ID_CUSTOM_HEADER_COLOR = 4;
    private static final int ID_GLOBAL_RADIUS = 5;
    private static final int ID_GLOBAL_FONT = 6;

    private static final int REQ_IMPORT_GLOBAL_FONT = 7501;

    private static final int[] PRESET_COLORS = new int[]{
            0xFF4F8A24, 0xFF1B5E20, 0xFF00897B, 0xFF1976D2, 0xFF7B1FA2, 0xFFD81B60,
            0xFFE65100, 0xFF0B57D0, 0xFF386A20, 0xFF6750A4, 0xFF006A6A, 0xFF984061
    };

    private UniversalRecyclerView listView;

    public static String getSummary() {
        String accent;
        if (KiwigramThemeConfig.hasCustomAccent()) {
            accent = KiwigramThemeConfig.toHex(KiwigramThemeConfig.getAccentColor());
        } else if (KiwigramThemeConfig.isUseWallpaperColors()) {
            accent = "Обои";
        } else {
            accent = "Авто";
        }
        return accent + " • " + KiwigramFeaturesConfig.getGlobalCornerRadiusDp() + " dp";
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Цвета, шрифт и скругление");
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
        items.add(UItem.asHeader("Цвета"));
        items.add(UItem.asCheck(ID_AMOLED_BLACK, "AMOLED чёрный (Pure Black)").setChecked(KiwigramThemeConfig.isAmoledDark()));

        String accentSummary;
        if (KiwigramThemeConfig.hasCustomAccent()) accentSummary = KiwigramThemeConfig.toHex(KiwigramThemeConfig.getAccentColor());
        else if (KiwigramThemeConfig.isUseWallpaperColors()) accentSummary = "Под обои";
        else accentSummary = "Авто (по теме)";
        items.add(UItem.asButton(ID_ACCENT, "Свой цвет акцента", accentSummary));
        items.add(UItem.asButton(ID_CUSTOM_BG_COLOR, "Цвет фона",
                KiwigramThemeConfig.hasCustomBgColor() ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getCustomBgColor()) : "По умолчанию"));
        items.add(UItem.asButton(ID_CUSTOM_HEADER_COLOR, "Цвет верхней панели",
                KiwigramThemeConfig.hasCustomHeaderColor() ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getCustomHeaderColor()) : "По умолчанию"));
        items.add(UItem.asShadow("Цвета применяются мгновенно ко всему приложению. В любой палитре можно вернуться к стандартному значению."));

        items.add(UItem.asHeader("Форма и шрифт"));
        items.add(UItem.asButton(ID_GLOBAL_RADIUS, "Скругление всего интерфейса", KiwigramFeaturesConfig.getGlobalCornerRadiusDp() + " dp"));
        items.add(UItem.asButton(ID_GLOBAL_FONT, "Шрифт всего интерфейса", KiwigramFeaturesConfig.getGlobalUiFontName()));
        items.add(UItem.asShadow("Можно выбрать встроенный стиль шрифта или подключить собственный файл .ttf / .otf."));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_AMOLED_BLACK:
                KiwigramThemeConfig.setAmoledDark(!KiwigramThemeConfig.isAmoledDark());
                refreshUi();
                break;
            case ID_ACCENT:
                showColorPickerDialog("Свой цвет акцента", KiwigramThemeConfig.getAccentColor(), color -> {
                    KiwigramThemeConfig.setAccentColor(color);
                    refreshUi();
                });
                break;
            case ID_CUSTOM_BG_COLOR:
                showSurfaceColorPickerDialog(
                        "Цвет фона",
                        KiwigramThemeConfig.getCustomBgColor(),
                        KiwigramThemeConfig.hasCustomBgColor(),
                        color -> {
                            KiwigramThemeConfig.setCustomBgColor(color);
                            refreshUi();
                        }
                );
                break;
            case ID_CUSTOM_HEADER_COLOR:
                showSurfaceColorPickerDialog(
                        "Цвет верхней панели",
                        KiwigramThemeConfig.getCustomHeaderColor(),
                        KiwigramThemeConfig.hasCustomHeaderColor(),
                        color -> {
                            KiwigramThemeConfig.setCustomHeaderColor(color);
                            refreshUi();
                        }
                );
                break;
            case ID_GLOBAL_RADIUS:
                showGlobalRadiusDialog();
                break;
            case ID_GLOBAL_FONT:
                showGlobalFontDialog();
                break;
        }
    }

    private void showGlobalRadiusDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(8));

        final int[] val = new int[]{KiwigramFeaturesConfig.getGlobalCornerRadiusDp()};
        TextView label = new TextView(ctx);
        label.setText("Скругление: " + val[0] + " dp");
        label.setTypeface(AndroidUtilities.bold());
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        SeekBar sb = new SeekBar(ctx);
        sb.setMax(28);
        sb.setProgress(Math.max(0, val[0] - 4));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int p, boolean fromUser) {
                val[0] = p + 4;
                label.setText("Скругление: " + val[0] + " dp");
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        root.addView(sb, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        TextView hint = new TextView(ctx);
        hint.setText("10 dp — строгий  •  24 dp — Pixel OS  •  30 dp — максимально мягкий");
        hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        hint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        hint.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(hint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Скругление всего интерфейса");
        b.setView(root);
        b.setPositiveButton("Применить", (d, w) -> {
            KiwigramFeaturesConfig.setGlobalCornerRadiusDp(val[0]);
            refreshUi();
        });
        b.setNeutralButton("Pixel (24 dp)", (d, w) -> {
            KiwigramFeaturesConfig.setGlobalCornerRadiusDp(24);
            refreshUi();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showGlobalFontDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        String[] opts = new String[]{
                "Системный",
                "Моноширинный",
                "С засечками (Serif)",
                "Жирный",
                "Загрузить свой файл (.ttf / .otf)..."
        };
        int[] fontValues = new int[]{
                KiwigramFeaturesConfig.UI_FONT_SYSTEM,
                KiwigramFeaturesConfig.UI_FONT_MONOSPACE,
                KiwigramFeaturesConfig.UI_FONT_SERIF,
                KiwigramFeaturesConfig.UI_FONT_BOLD
        };
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Шрифт всего интерфейса");
        b.setItems(opts, (d, which) -> {
            if (which == 4) {
                try {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("*/*");
                    startActivityForResult(intent, REQ_IMPORT_GLOBAL_FONT);
                } catch (Throwable ignored) {}
            } else {
                KiwigramFeaturesConfig.setGlobalUiFont(fontValues[which]);
                refreshUi();
                if (getParentLayout() != null) {
                    getParentLayout().rebuildAllFragmentViews(true, true);
                }
                Toast.makeText(ctx, "Шрифт применён: " + opts[which], Toast.LENGTH_SHORT).show();
            }
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        super.onActivityResultFragment(requestCode, resultCode, data);
        if (requestCode == REQ_IMPORT_GLOBAL_FONT && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            Context ctx = getParentActivity();
            if (ctx == null) return;
            String name = KiwigramFeaturesConfig.importGlobalUiFont(ctx, data.getData());
            if (name != null) {
                refreshUi();
                if (getParentLayout() != null) {
                    getParentLayout().rebuildAllFragmentViews(true, true);
                }
                Toast.makeText(ctx, "Шрифт загружен: " + name, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(ctx, "Выберите корректный .ttf или .otf файл", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private interface ColorCallback {
        void onSelected(Integer color);
    }

    private void showSurfaceColorPickerDialog(String title, int initialColor, boolean hadInitialCustom, ColorCallback callback) {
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
        hexInput.setHint("#141820");
        hexInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
        hexInput.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        hexInput.setText(KiwigramThemeConfig.toHex(currentColor[0]));
        root.addView(hexInput, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        SeekBar rBar = makeSeekRow(context, root, "R", Color.red(currentColor[0]));
        SeekBar gBar = makeSeekRow(context, root, "G", Color.green(currentColor[0]));
        SeekBar bBar = makeSeekRow(context, root, "B", Color.blue(currentColor[0]));

        final int origColor = initialColor | 0xFF000000;
        final boolean[] committed = new boolean[]{false};
        final long[] lastLiveApplyMs = new long[]{0L};

        Runnable applyLiveColor = () -> {
            long now = android.os.SystemClock.uptimeMillis();
            if (now - lastLiveApplyMs[0] < 45L) return;
            lastLiveApplyMs[0] = now;
            callback.onSelected(currentColor[0]);
        };

        Runnable syncPreviewAndHex = () -> {
            currentColor[0] = Color.rgb(rBar.getProgress(), gBar.getProgress(), bBar.getProgress());
            previewBg.setColor(currentColor[0]);
            if (!updating[0]) {
                updating[0] = true;
                hexInput.setText(KiwigramThemeConfig.toHex(currentColor[0]));
                hexInput.setSelection(hexInput.getText().length());
                updating[0] = false;
            }
            applyLiveColor.run();
        };

        SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) syncPreviewAndHex.run();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                callback.onSelected(currentColor[0]);
            }
        };
        rBar.setOnSeekBarChangeListener(listener);
        gBar.setOnSeekBarChangeListener(listener);
        bBar.setOnSeekBarChangeListener(listener);

        hexInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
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
                        callback.onSelected(currentColor[0]);
                    } catch (Exception ignored) {}
                }
            }
        });

        final int[] surfacePresets = new int[]{
                0xFF0E1117, 0xFF121C16, 0xFF141826, 0xFF1C1424, 0xFF221418, 0xFF1D1A12,
                0xFFF2F5FA, 0xFFEBF5EE, 0xFFEAF0FA, 0xFFF4ECFA, 0xFFFAECEE, 0xFFFAF4E6
        };
        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            for (int col = 0; col < 6; col++) {
                final int preset = surfacePresets[rowIdx * 6 + col];
                View dot = new View(context);
                GradientDrawable dotBg = new GradientDrawable();
                dotBg.setShape(GradientDrawable.OVAL);
                dotBg.setColor(preset);
                dotBg.setStroke(dp(1), 0x44808080);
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
                    callback.onSelected(preset);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
                lp.setMargins(dp(4), dp(6), dp(4), dp(2));
                row.addView(dot, lp);
            }
            root.addView(row, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        }

        Runnable revertOriginal = () -> {
            if (committed[0]) return;
            callback.onSelected(hadInitialCustom ? origColor : null);
        };

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(title);
        builder.setView(root);
        builder.setPositiveButton("Применить", (d, w) -> {
            committed[0] = true;
            callback.onSelected(currentColor[0]);
        });
        builder.setNeutralButton("Сбросить", (d, w) -> {
            committed[0] = true;
            callback.onSelected(null);
        });
        builder.setNegativeButton("Отмена", (d, w) -> revertOriginal.run());
        AlertDialog dialog = builder.create();
        dialog.setOnCancelListener(d -> revertOriginal.run());
        showDialog(dialog);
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

        final boolean hadInitialCustom = KiwigramThemeConfig.hasCustomAccent();
        final boolean hadInitialWallpaper = KiwigramThemeConfig.isUseWallpaperColors();
        final int origColor = initialColor | 0xFF000000;
        final boolean[] committed = new boolean[]{false};
        final long[] lastLiveApplyMs = new long[]{0L};

        Runnable applyLiveColor = () -> {
            long now = android.os.SystemClock.uptimeMillis();
            if (now - lastLiveApplyMs[0] < 45L) return;
            lastLiveApplyMs[0] = now;
            callback.onSelected(currentColor[0]);
        };

        Runnable syncPreviewAndHex = () -> {
            currentColor[0] = Color.rgb(rBar.getProgress(), gBar.getProgress(), bBar.getProgress());
            previewBg.setColor(currentColor[0]);
            if (!updating[0]) {
                updating[0] = true;
                hexInput.setText(KiwigramThemeConfig.toHex(currentColor[0]));
                hexInput.setSelection(hexInput.getText().length());
                updating[0] = false;
            }
            applyLiveColor.run();
        };

        SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) syncPreviewAndHex.run();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                callback.onSelected(currentColor[0]);
            }
        };
        rBar.setOnSeekBarChangeListener(listener);
        gBar.setOnSeekBarChangeListener(listener);
        bBar.setOnSeekBarChangeListener(listener);

        hexInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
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
                        callback.onSelected(currentColor[0]);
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
                    callback.onSelected(preset);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
                lp.setMargins(dp(4), dp(6), dp(4), dp(2));
                row.addView(dot, lp);
            }
            root.addView(row, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        }

        Runnable revertOriginal = () -> {
            if (committed[0]) return;
            if (hadInitialCustom) {
                KiwigramThemeConfig.setAccentColor(origColor);
            } else if (hadInitialWallpaper) {
                KiwigramThemeConfig.setUseWallpaperColors(true);
            } else {
                KiwigramThemeConfig.setAccentColor(null);
            }
            refreshUi();
        };

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(title);
        builder.setView(root);
        builder.setPositiveButton("Применить", (dialog, which) -> {
            committed[0] = true;
            callback.onSelected(currentColor[0]);
        });
        builder.setNeutralButton("Сбросить", (dialog, which) -> {
            committed[0] = true;
            callback.onSelected(null);
        });
        builder.setNegativeButton("Отмена", (dialog, which) -> revertOriginal.run());
        builder.setOnDismissListener(dialog -> revertOriginal.run());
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

    @Override
    public void onThemeColorsChanged() {
        super.onThemeColorsChanged();
        refreshUi();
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
}
