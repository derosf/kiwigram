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
 * Kiwigram Bottom Bar customization screen:
 * corner radius, hiding tab labels, blur/glass style, custom colors, and toggling individual tabs.
 */
public class KiwigramBottomBarActivity extends BaseFragment {

    private static final int ID_STYLE_MATERIAL_YOU = 11;
    private static final int ID_TRANSPARENCY = 12;
    private static final int ID_RADIUS = 1;
    private static final int ID_HIDE_LABELS = 2;
    private static final int ID_BLUR_STYLE = 3;
    private static final int ID_TAB_CONTACTS = 4;
    private static final int ID_TAB_CALLS_SETTINGS = 5;
    private static final int ID_TAB_PROFILE = 6;
    private static final int ID_BG_COLOR = 7;
    private static final int ID_ACTIVE_COLOR = 8;
    private static final int ID_INACTIVE_COLOR = 9;
    private static final int ID_PREVIEW = 10;

    private static final int[] PRESET_COLORS = new int[]{
            0xFF141414, // Deep AMOLED
            0xFF1E2228, // Dark Slate
            0xFFEFF3FA, // Google Light Surface
            0xFFFFFFFF, // Pure White
            0xFF4F8A24, // Kiwi Green
            0xFF1976D2, // Google Blue
            0xFF7B1FA2, // Purple
            0xFFD81B60, // Pink
            0xFFE65100, // Orange
            0xFF00897B, // Teal
            0xFF8E959E, // Soft Gray
            0xFF000000  // Pure Black
    };

    private UniversalRecyclerView listView;
    private KiwigramBottomBarPreviewView previewView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Нижняя панель");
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

        previewView = new KiwigramBottomBarPreviewView(context);

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        androidx.recyclerview.widget.DefaultItemAnimator anim = new androidx.recyclerview.widget.DefaultItemAnimator();
        anim.setSupportsChangeAnimations(false);
        anim.setAddDuration(240);
        anim.setRemoveDuration(200);
        anim.setMoveDuration(240);
        listView.setItemAnimator(anim);
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (previewView != null) {
            items.add(UItem.asCustomShadow(previewView, 150));
        }

        items.add(UItem.asHeader("Цвета"));
        items.add(UItem.asButton(
                ID_BG_COLOR,
                "Фон панели",
                KiwigramThemeConfig.hasCustomBottomBarBgColor()
                        ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getBottomBarBgColor())
                        : "По умолчанию"
        ));
        items.add(UItem.asButton(
                ID_ACTIVE_COLOR,
                "Активная вкладка",
                KiwigramThemeConfig.hasCustomBottomBarActiveColor()
                        ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getBottomBarActiveColor())
                        : "По акценту"
        ));
        items.add(UItem.asButton(
                ID_INACTIVE_COLOR,
                "Неактивные иконки",
                KiwigramThemeConfig.hasCustomBottomBarInactiveColor()
                        ? KiwigramThemeConfig.toHex(KiwigramThemeConfig.getBottomBarInactiveColor())
                        : "По умолчанию"
        ));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Форма и вид"));
        items.add(UItem.asCheck(ID_STYLE_MATERIAL_YOU, "Панель Material You").setChecked(KiwigramThemeConfig.isBottomBarMaterialYou()));
        int tr = KiwigramThemeConfig.getBottomBarTransparency();
        items.add(UItem.asButton(ID_TRANSPARENCY, "Прозрачность панели", tr == 0 ? "Непрозрачная (0%)" : tr + "%"));
        if (!KiwigramThemeConfig.isBottomBarMaterialYou()) {
            items.add(UItem.asButton(ID_RADIUS, "Закругление углов", KiwigramThemeConfig.getBottomBarRadiusDp() + " dp"));
        }
        items.add(UItem.asCheck(ID_HIDE_LABELS, "Скрыть подписи вкладок").setChecked(KiwigramThemeConfig.isBottomBarHideLabels()));
        items.add(UItem.asButton(ID_BLUR_STYLE, "Эффект фона", KiwigramThemeConfig.getBlurModeName()));
        items.add(UItem.asShadow("Material You закрепляет панель внизу во всю ширину экрана. Выключите, чтобы вернуть плавающую панель."));

        items.add(UItem.asHeader("Какие вкладки показывать"));
        items.add(UItem.asCheck(ID_TAB_CONTACTS, "Контакты и новости").setChecked(KiwigramThemeConfig.isBottomBarShowContacts()));
        items.add(UItem.asCheck(ID_TAB_CALLS_SETTINGS, "Звонки и настройки").setChecked(KiwigramThemeConfig.isBottomBarShowCallsSettings()));
        items.add(UItem.asCheck(ID_TAB_PROFILE, "Профиль").setChecked(KiwigramThemeConfig.isBottomBarShowProfile()));
        items.add(UItem.asShadow(null));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_BG_COLOR:
                showColorPickerDialog("Цвет фона панели", KiwigramThemeConfig.getBottomBarBgColor(), color -> {
                    KiwigramThemeConfig.setBottomBarBgColor(color);
                    refresh();
                });
                break;
            case ID_ACTIVE_COLOR:
                showColorPickerDialog("Цвет активной вкладки", KiwigramThemeConfig.getBottomBarActiveColor(), color -> {
                    KiwigramThemeConfig.setBottomBarActiveColor(color);
                    refresh();
                });
                break;
            case ID_INACTIVE_COLOR:
                showColorPickerDialog("Цвет неактивных иконок", KiwigramThemeConfig.getBottomBarInactiveColor(), color -> {
                    KiwigramThemeConfig.setBottomBarInactiveColor(color);
                    refresh();
                });
                break;
            case ID_STYLE_MATERIAL_YOU:
                KiwigramThemeConfig.setBottomBarMaterialYou(!KiwigramThemeConfig.isBottomBarMaterialYou());
                refresh();
                break;
            case ID_TRANSPARENCY:
                showTransparencyDialog();
                break;
            case ID_RADIUS:
                showRadiusDialog();
                break;
            case ID_HIDE_LABELS:
                KiwigramThemeConfig.setBottomBarHideLabels(!KiwigramThemeConfig.isBottomBarHideLabels());
                refresh();
                break;
            case ID_BLUR_STYLE:
                showBlurDialog();
                break;
            case ID_TAB_CONTACTS:
                KiwigramThemeConfig.setBottomBarShowContacts(!KiwigramThemeConfig.isBottomBarShowContacts());
                refresh();
                break;
            case ID_TAB_CALLS_SETTINGS:
                KiwigramThemeConfig.setBottomBarShowCallsSettings(!KiwigramThemeConfig.isBottomBarShowCallsSettings());
                refresh();
                break;
            case ID_TAB_PROFILE:
                KiwigramThemeConfig.setBottomBarShowProfile(!KiwigramThemeConfig.isBottomBarShowProfile());
                refresh();
                break;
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
        hexInput.setHint("#1A1C1E");
        hexInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
        hexInput.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        hexInput.setText(KiwigramThemeConfig.toHex(currentColor[0]));
        root.addView(hexInput, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        SeekBar rBar = makeSeekRow(context, root, "R", Color.red(currentColor[0]));
        SeekBar gBar = makeSeekRow(context, root, "G", Color.green(currentColor[0]));
        SeekBar bBar = makeSeekRow(context, root, "B", Color.blue(currentColor[0]));

        final int origColor = initialColor | 0xFF000000;
        final boolean[] committed = new boolean[]{false};
        final boolean[] touched = new boolean[]{false};
        final long[] lastLiveApplyMs = new long[]{0L};

        Runnable syncPreviewAndHex = () -> {
            currentColor[0] = Color.rgb(rBar.getProgress(), gBar.getProgress(), bBar.getProgress());
            previewBg.setColor(currentColor[0]);
            if (!updating[0]) {
                updating[0] = true;
                hexInput.setText(KiwigramThemeConfig.toHex(currentColor[0]));
                hexInput.setSelection(hexInput.getText().length());
                updating[0] = false;
            }
            long now = android.os.SystemClock.uptimeMillis();
            if (now - lastLiveApplyMs[0] >= 45L) {
                lastLiveApplyMs[0] = now;
                touched[0] = true;
                callback.onSelected(currentColor[0]);
            }
        };

        SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) syncPreviewAndHex.run();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                touched[0] = true;
                callback.onSelected(currentColor[0]);
            }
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
                        touched[0] = true;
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
                    touched[0] = true;
                    callback.onSelected(preset);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
                lp.setMargins(dp(4), dp(6), dp(4), dp(2));
                row.addView(dot, lp);
            }
            root.addView(row, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        }

        Runnable revertOriginal = () -> {
            if (!committed[0] && touched[0]) {
                callback.onSelected(origColor);
            }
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

    private void showTransparencyDialog() {
        Context context = getParentActivity();
        if (context == null) return;

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(8));

        final int[] value = new int[]{KiwigramThemeConfig.getBottomBarTransparency()};

        TextView label = new TextView(context);
        label.setText(value[0] == 0 ? "Прозрачность: 0% (плотная)" : "Прозрачность: " + value[0] + "%");
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        SeekBar seekBar = new SeekBar(context);
        seekBar.setMax(80);
        seekBar.setProgress(value[0]);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                value[0] = progress;
                label.setText(progress == 0 ? "Прозрачность: 0% (плотная)" : "Прозрачность: " + progress + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        root.addView(seekBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        TextView hint = new TextView(context);
        hint.setText("0% — плотная (или стандартный блюр)  •  25% — лёгкая дымка  •  60% — полупрозрачная");
        hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        hint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        hint.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(hint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle("Прозрачность нижней панели");
        b.setView(root);
        b.setPositiveButton("Применить", (d, w) -> {
            KiwigramThemeConfig.setBottomBarTransparency(value[0]);
            refresh();
        });
        b.setNeutralButton("Непрозрачная (0%)", (d, w) -> {
            KiwigramThemeConfig.setBottomBarTransparency(0);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showRadiusDialog() {
        Context context = getParentActivity();
        if (context == null) return;

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(8));

        final int[] value = new int[]{KiwigramThemeConfig.getBottomBarRadiusDp()};

        TextView label = new TextView(context);
        label.setText("Закругление: " + value[0] + " dp");
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        SeekBar seekBar = new SeekBar(context);
        seekBar.setMax(32);
        seekBar.setProgress(value[0]);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                value[0] = progress;
                label.setText("Закругление: " + progress + " dp");
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        root.addView(seekBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        TextView hint = new TextView(context);
        hint.setText("0 dp — острые углы  •  16 dp — мягкая плитка  •  28 dp — пилюля");
        hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        hint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        hint.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(hint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle("Закругление нижней панели");
        b.setView(root);
        b.setPositiveButton("Применить", (d, w) -> {
            KiwigramThemeConfig.setBottomBarRadiusDp(value[0]);
            refresh();
            Toast.makeText(context, "Закругление: " + value[0] + " dp", Toast.LENGTH_SHORT).show();
        });
        b.setNeutralButton("По умолчанию (28 dp)", (d, w) -> {
            KiwigramThemeConfig.setBottomBarRadiusDp(28);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showBlurDialog() {
        Context context = getParentActivity();
        if (context == null) return;
        String[] options = new String[]{
                "Без блюра (Google)",
                "Блюр",
                "Liquid Glass"
        };
        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle("Эффект блюра и стекла");
        b.setItems(options, (d, which) -> {
            KiwigramThemeConfig.setBlurMode(which);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    @Override
    public void onThemeColorsChanged() {
        super.onThemeColorsChanged();
        refresh();
    }

    private void refresh() {
        if (previewView != null) {
            previewView.refresh();
        }
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(false);
            listView.invalidateItemDecorations();
            listView.invalidate();
        }
    }
}
