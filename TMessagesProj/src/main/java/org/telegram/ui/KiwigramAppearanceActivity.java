package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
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
 * Kiwigram Appearance tab: dynamic wallpaper colors, auto theme accent,
 * custom accent color, message bubble & text colors, bubble tail toggle.
 */
public class KiwigramAppearanceActivity extends BaseFragment {

    private static final int ID_WALLPAPER_COLORS = 1;
    private static final int ID_AUTO_ACCENT = 2;
    private static final int ID_ACCENT = 3;
    private static final int ID_OUT_BUBBLE = 4;
    private static final int ID_IN_BUBBLE = 5;
    private static final int ID_OUT_TEXT = 6;
    private static final int ID_IN_TEXT = 7;
    private static final int ID_HIDE_TAIL = 8;
    private static final int ID_RESET_ALL = 9;
    private static final int ID_AMOLED_DARK = 10;
    private static final int ID_EXPORT_CONFIG = 11;
    private static final int ID_IMPORT_CONFIG = 12;
    private static final int ID_CLASSIC_SETTINGS = 13;
    private static final int ID_BLUR_MODE = 14;
    private static final int ID_TRANSPARENCY = 15;
    private static final int ID_MSG_BLUR_MODE = 16;
    private static final int ID_PROFILE_BLUR_MODE = 17;
    private static final int ID_MSG_TRANSPARENCY = 18;
    private static final int ID_CENTER_TITLE = 19;
    private static final int ID_HIDE_DIVIDERS = 20;

    private static final int[] PRESET_COLORS = new int[]{
            0xFF4F8A24, // Kiwi Green
            0xFF1B5E20, // Forest
            0xFF00897B, // Teal
            0xFF1976D2, // Ocean Blue
            0xFF7B1FA2, // Lavender Purple
            0xFFD81B60, // Berry Pink
            0xFFE65100, // Tangerine
            0xFF1E2A22, // Dark Pine
            0xFFE6F4D7, // Soft Kiwi Bubble
            0xFFFFFFFF, // Clean White
            0xFF1A1D21, // Charcoal Text
            0xFF0D2612  // Deep Green Text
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

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader("1. Тема и акцент"));
        items.add(UItem.asCheck(ID_AMOLED_DARK, "AMOLED чёрная тема").setChecked(KiwigramThemeConfig.isAmoledDark()));
        items.add(UItem.asCheck(ID_WALLPAPER_COLORS, "Цвета под обои").setChecked(KiwigramThemeConfig.isUseWallpaperColors()));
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
        items.add(UItem.asShadow("«Цвета под обои» берёт палитру с обоев телефона (Android 12+). Свой цвет всегда в приоритете."));

        items.add(UItem.asHeader("2. Блюр, Liquid Glass и прозрачность"));
        items.add(UItem.asButton(ID_BLUR_MODE, "Панели и меню", KiwigramThemeConfig.getBlurModeName()));
        items.add(UItem.asButton(ID_MSG_BLUR_MODE, "Сообщения (пузырьки)", KiwigramThemeConfig.getMessagesBlurModeName()));
        items.add(UItem.asButton(ID_PROFILE_BLUR_MODE, "Верхняя панель профиля", KiwigramThemeConfig.getProfileBlurModeName()));
        items.add(UItem.asButton(ID_TRANSPARENCY, "Прозрачность панелей и плиток", KiwigramThemeConfig.getSurfaceTransparency() + "%"));
        items.add(UItem.asButton(ID_MSG_TRANSPARENCY, "Прозрачность сообщений", KiwigramThemeConfig.getMessageTransparency() + "%"));
        items.add(UItem.asShadow("Отдельная настройка Без блюра (Google), Блюр или Liquid Glass для панелей, пузырьков сообщений и шапки профиля."));

        items.add(UItem.asHeader("3. Сообщения и цвета"));
        items.add(UItem.asButton(
                ID_OUT_BUBBLE,
                "Фон исходящих сообщений",
                KiwigramThemeConfig.hasCustomOutBubble()
                        ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getOutBubbleColor())
                        : "По умолчанию"
        ));
        items.add(UItem.asButton(
                ID_IN_BUBBLE,
                "Фон входящих сообщений",
                KiwigramThemeConfig.hasCustomInBubble()
                        ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getInBubbleColor())
                        : "По умолчанию"
        ));
        items.add(UItem.asButton(
                ID_OUT_TEXT,
                "Текст исходящих сообщений",
                KiwigramThemeConfig.hasCustomOutText()
                        ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getOutTextColor())
                        : "По умолчанию"
        ));
        items.add(UItem.asButton(
                ID_IN_TEXT,
                "Текст входящих сообщений",
                KiwigramThemeConfig.hasCustomInText()
                        ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getInTextColor())
                        : "По умолчанию"
        ));
        items.add(UItem.asShadow("Выберите любой оттенок ползунками RGB, готовым пресетом или HEX-кодом."));

        items.add(UItem.asHeader("4. Интерфейс и оформление"));
        items.add(UItem.asCheck(ID_CENTER_TITLE, "Центрировать заголовки").setChecked(KiwigramThemeConfig.isCenterTitle()));
        items.add(UItem.asCheck(ID_HIDE_DIVIDERS, "Убрать разделители").setChecked(KiwigramThemeConfig.isHideDividers()));
        items.add(UItem.asCheck(ID_HIDE_TAIL, "Убрать хвостик у сообщений").setChecked(KiwigramThemeConfig.isHideMessageTail()));
        items.add(UItem.asCheck(ID_CLASSIC_SETTINGS, "Старый вид настроек (без плиток)").setChecked(KiwigramThemeConfig.isClassicSettingsLayout()));
        items.add(UItem.asShadow("Центрирование выравнивает заголовки (включая Kiwigram) по центру. Разделители можно скрыть или вернуть в любой момент."));

        items.add(UItem.asHeader("5. Конфиг цветов (.kiwi)"));
        items.add(UItem.asButton(ID_EXPORT_CONFIG, "Поделиться конфигом", "Сохранить и отправить файл .kiwi"));
        items.add(UItem.asButton(ID_IMPORT_CONFIG, "Загрузить конфиг", "Вставить текст .kiwi от друзей"));
        items.add(UItem.asShadow("Можно сохранить свои цвета в файл .kiwi и поделиться с друзьями."));

        items.add(UItem.asButton(ID_RESET_ALL, "Сбросить все цвета Kiwigram"));
        items.add(UItem.asShadow("Kiwigram • Material You"));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_AMOLED_DARK:
                KiwigramThemeConfig.setAmoledDark(!KiwigramThemeConfig.isAmoledDark());
                refreshUi();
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
                        "Акцентный цвет",
                        KiwigramThemeConfig.getAccentColor(),
                        color -> {
                            KiwigramThemeConfig.setAccentColor(color);
                            refreshUi();
                        }
                );
                break;
            case ID_OUT_BUBBLE:
                showColorPickerDialog(
                        "Фон исходящих сообщений",
                        KiwigramThemeConfig.getOutBubbleColor(),
                        color -> {
                            KiwigramThemeConfig.setOutBubbleColor(color);
                            refreshUi();
                        }
                );
                break;
            case ID_IN_BUBBLE:
                showColorPickerDialog(
                        "Фон входящих сообщений",
                        KiwigramThemeConfig.getInBubbleColor(),
                        color -> {
                            KiwigramThemeConfig.setInBubbleColor(color);
                            refreshUi();
                        }
                );
                break;
            case ID_OUT_TEXT:
                showColorPickerDialog(
                        "Текст исходящих сообщений",
                        KiwigramThemeConfig.getOutTextColor(),
                        color -> {
                            KiwigramThemeConfig.setOutTextColor(color);
                            refreshUi();
                        }
                );
                break;
            case ID_IN_TEXT:
                showColorPickerDialog(
                        "Текст входящих сообщений",
                        KiwigramThemeConfig.getInTextColor(),
                        color -> {
                            KiwigramThemeConfig.setInTextColor(color);
                            refreshUi();
                        }
                );
                break;
            case ID_BLUR_MODE:
                showBlurModeDialog("Панели и меню", which -> {
                    KiwigramThemeConfig.setBlurMode(which);
                    refreshUi();
                });
                break;
            case ID_MSG_BLUR_MODE:
                showBlurModeDialog("Сообщения (пузырьки)", which -> {
                    KiwigramThemeConfig.setMessagesBlurMode(which);
                    refreshUi();
                });
                break;
            case ID_PROFILE_BLUR_MODE:
                showBlurModeDialog("Верхняя панель профиля", which -> {
                    KiwigramThemeConfig.setProfileBlurMode(which);
                    refreshUi();
                });
                break;
            case ID_TRANSPARENCY:
                showTransparencyDialog("Прозрачность панелей и плиток", KiwigramThemeConfig.getSurfaceTransparency(), val -> {
                    KiwigramThemeConfig.setSurfaceTransparency(val);
                    refreshUi();
                });
                break;
            case ID_MSG_TRANSPARENCY:
                showTransparencyDialog("Прозрачность сообщений", KiwigramThemeConfig.getMessageTransparency(), val -> {
                    KiwigramThemeConfig.setMessageTransparency(val);
                    refreshUi();
                });
                break;
            case ID_CENTER_TITLE:
                KiwigramThemeConfig.setCenterTitle(!KiwigramThemeConfig.isCenterTitle());
                refreshUi();
                break;
            case ID_HIDE_DIVIDERS:
                KiwigramThemeConfig.setHideDividers(!KiwigramThemeConfig.isHideDividers());
                refreshUi();
                break;
            case ID_HIDE_TAIL:
                KiwigramThemeConfig.setHideMessageTail(!KiwigramThemeConfig.isHideMessageTail());
                refreshUi();
                break;
            case ID_CLASSIC_SETTINGS:
                KiwigramThemeConfig.setClassicSettingsLayout(!KiwigramThemeConfig.isClassicSettingsLayout());
                refreshUi();
                break;
            case ID_EXPORT_CONFIG:
                exportConfig();
                break;
            case ID_IMPORT_CONFIG:
                showImportConfigDialog();
                break;
            case ID_RESET_ALL:
                KiwigramThemeConfig.resetAll();
                refreshUi();
                if (getParentActivity() != null) {
                    Toast.makeText(getParentActivity(), "Цвета Kiwigram сброшены", Toast.LENGTH_SHORT).show();
                }
                break;
        }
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

    private void exportConfig() {
        Context context = getParentActivity();
        if (context == null) return;
        String script = KiwigramThemeConfig.exportAsKiwiScript();
        try {
            java.io.File outFile = new java.io.File(context.getCacheDir(), "kiwigram_config.kiwi");
            java.io.FileOutputStream fos = new java.io.FileOutputStream(outFile);
            fos.write(script.getBytes("UTF-8"));
            fos.close();

            android.net.Uri uri = androidx.core.content.FileProvider.getUriForFile(
                    context,
                    context.getPackageName() + ".provider",
                    outFile
            );
            android.content.Intent share = new android.content.Intent(android.content.Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(android.content.Intent.EXTRA_STREAM, uri);
            share.putExtra(android.content.Intent.EXTRA_TEXT, script);
            share.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
            context.startActivity(android.content.Intent.createChooser(share, "Сохранить / отправить конфиг .kiwi"));
        } catch (Exception e) {
            android.content.Intent share = new android.content.Intent(android.content.Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(android.content.Intent.EXTRA_TEXT, script);
            context.startActivity(android.content.Intent.createChooser(share, "Отправить конфиг .kiwi"));
        }
    }

    private void showImportConfigDialog() {
        Context context = getParentActivity();
        if (context == null) return;
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(10), dp(18), dp(6));

        EditText editor = new EditText(context);
        editor.setHint("Вставьте сюда текст конфига .kiwi...");
        editor.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        editor.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        editor.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        editor.setMinLines(6);
        editor.setMaxLines(12);
        root.addView(editor, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle("Загрузить конфиг (.kiwi)");
        b.setView(root);
        b.setPositiveButton("Применить", (d, w) -> {
            String src = editor.getText().toString();
            org.telegram.messenger.KiwigramPluginEngine.KiwiPlugin p =
                    org.telegram.messenger.KiwigramPluginEngine.parseMetadata(src);
            org.telegram.messenger.KiwigramPluginEngine.applyPlugin(context, p);
            refreshUi();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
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

    private interface IntCallback {
        void onSelected(int value);
    }

    private void showBlurModeDialog(String title, IntCallback callback) {
        Context context = getParentActivity();
        if (context == null) return;
        String[] options = new String[]{
                "Без блюра (Google)",
                "Блюр",
                "Liquid Glass"
        };
        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle(title);
        b.setItems(options, (dialog, which) -> {
            callback.onSelected(which);
            Toast.makeText(context, title + ": " + options[which], Toast.LENGTH_SHORT).show();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showTransparencyDialog(String title, int initialValue, IntCallback callback) {
        Context context = getParentActivity();
        if (context == null) return;

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(8));

        final int[] value = new int[]{initialValue};

        TextView label = new TextView(context);
        label.setText("Прозрачность: " + value[0] + "%");
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        SeekBar seekBar = new SeekBar(context);
        seekBar.setMax(85);
        seekBar.setProgress(value[0]);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                value[0] = progress;
                label.setText("Прозрачность: " + progress + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        root.addView(seekBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        TextView hint = new TextView(context);
        hint.setText("0% — полностью непрозрачно\n85% — максимальная прозрачность");
        hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        hint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        hint.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(hint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle(title);
        b.setView(root);
        b.setPositiveButton("Применить", (d, w) -> {
            callback.onSelected(value[0]);
            Toast.makeText(context, "Прозрачность: " + value[0] + "%", Toast.LENGTH_SHORT).show();
        });
        b.setNeutralButton("0%", (d, w) -> callback.onSelected(0));
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }
}
