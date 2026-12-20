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
 * Kiwigram Appearance -> "Цвет сообщений и текста сообщений" tab.
 */
public class KiwigramMessageColorsActivity extends BaseFragment {

    private static final int ID_OUT_BUBBLE = 1;
    private static final int ID_IN_BUBBLE = 2;
    private static final int ID_OUT_TEXT = 3;
    private static final int ID_IN_TEXT = 4;
    private static final int ID_EXPORT_CONFIG = 5;
    private static final int ID_IMPORT_CONFIG = 6;
    private static final int ID_HIDE_TAIL = 7;
    private static final int ID_PREVIEW = 8;

    private static final int[] PRESET_COLORS = new int[]{
            0xFF4F8A24, // Kiwi Green
            0xFF1B5E20, // Forest
            0xFF00897B, // Teal
            0xFF1976D2, // Google Blue
            0xFF7B1FA2, // Lavender
            0xFFD81B60, // Berry Pink
            0xFFE65100, // Tangerine
            0xFF1E2A22, // Dark Pine
            0xFFE6F4D7, // Soft Kiwi
            0xFFFFFFFF, // Clean White
            0xFF1A1D21, // Charcoal
            0xFF0D2612  // Deep Green
    };

    private UniversalRecyclerView listView;
    private KiwigramMessagesPreviewView previewView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Сообщения");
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
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        previewView = new KiwigramMessagesPreviewView(context);

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (previewView != null) {
            items.add(UItem.asCustomShadow(previewView, 186));
        }

        items.add(UItem.asHeader("Цвет пузырьков и текста"));
        items.add(UItem.asButton(
                ID_OUT_BUBBLE,
                "Фон исходящих сообщений",
                KiwigramThemeConfig.hasCustomOutBubble()
                        ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getOutBubbleColor())
                        : "Material You"
        ));
        items.add(UItem.asButton(
                ID_IN_BUBBLE,
                "Фон входящих сообщений",
                KiwigramThemeConfig.hasCustomInBubble()
                        ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getInBubbleColor())
                        : "Material You"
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
        items.add(UItem.asCheck(ID_HIDE_TAIL, "Убрать хвостик у сообщений").setChecked(KiwigramThemeConfig.isHideMessageTail()));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Конфиг цветов (.kiwi)"));
        items.add(UItem.asButton(ID_EXPORT_CONFIG, "Поделиться конфигом"));
        items.add(UItem.asButton(ID_IMPORT_CONFIG, "Загрузить конфиг"));
        items.add(UItem.asShadow(null));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_OUT_BUBBLE:
                showColorPickerDialog("Фон исходящих сообщений", KiwigramThemeConfig.getOutBubbleColor(), color -> {
                    KiwigramThemeConfig.setOutBubbleColor(color);
                    refresh();
                });
                break;
            case ID_IN_BUBBLE:
                showColorPickerDialog("Фон входящих сообщений", KiwigramThemeConfig.getInBubbleColor(), color -> {
                    KiwigramThemeConfig.setInBubbleColor(color);
                    refresh();
                });
                break;
            case ID_OUT_TEXT:
                showColorPickerDialog("Текст исходящих сообщений", KiwigramThemeConfig.getOutTextColor(), color -> {
                    KiwigramThemeConfig.setOutTextColor(color);
                    refresh();
                });
                break;
            case ID_IN_TEXT:
                showColorPickerDialog("Текст входящих сообщений", KiwigramThemeConfig.getInTextColor(), color -> {
                    KiwigramThemeConfig.setInTextColor(color);
                    refresh();
                });
                break;
            case ID_HIDE_TAIL:
                KiwigramThemeConfig.setHideMessageTail(!KiwigramThemeConfig.isHideMessageTail());
                refresh();
                break;
            case ID_EXPORT_CONFIG:
                exportConfig();
                break;
            case ID_IMPORT_CONFIG:
                showImportConfigDialog();
                break;
        }
    }

    private void refresh() {
        if (previewView != null) {
            previewView.refresh();
        }
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
            listView.invalidateItemDecorations();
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
            refresh();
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
}
