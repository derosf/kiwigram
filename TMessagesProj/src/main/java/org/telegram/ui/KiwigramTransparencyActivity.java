package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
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
import java.util.Locale;

/**
 * Kiwigram Appearance -> "Настройки прозрачности" & fine-tuned Liquid Glass controls.
 */
public class KiwigramTransparencyActivity extends BaseFragment {

    private static final int ID_BLUR_MODE = 1;
    private static final int ID_PROFILE_BLUR_MODE = 2;
    private static final int ID_TRANSPARENCY = 3;
    private static final int ID_LG_REFRACT_INTENSITY = 4;
    private static final int ID_LG_REFRACT_INDEX = 5;
    private static final int ID_LG_EDGE_THICKNESS = 6;
    private static final int ID_LG_RIM_BRIGHTNESS = 7;
    private static final int ID_LG_RESET = 8;
    private static final int ID_HEADER_BLUR_MODE = 9;

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Размытие и прозрачность");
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
        anim.setAddDuration(240);
        anim.setRemoveDuration(200);
        anim.setMoveDuration(240);
        listView.setItemAnimator(anim);
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader("Эффект панелей"));
        items.add(UItem.asButton(ID_BLUR_MODE, "Панели и меню", KiwigramThemeConfig.getBlurModeName()));
        items.add(UItem.asButton(ID_HEADER_BLUR_MODE, "Шапка (список чатов и настройки)", KiwigramThemeConfig.getHeaderBlurModeName()));
        items.add(UItem.asButton(ID_PROFILE_BLUR_MODE, "Верхняя панель профиля", KiwigramThemeConfig.getProfileBlurModeName()));
        items.add(UItem.asShadow(null));

        boolean liquidGlassActive = KiwigramThemeConfig.getBlurMode() == KiwigramThemeConfig.BLUR_MODE_LIQUID_GLASS
                || KiwigramThemeConfig.getHeaderBlurMode() == KiwigramThemeConfig.BLUR_MODE_LIQUID_GLASS
                || KiwigramThemeConfig.getProfileBlurMode() == KiwigramThemeConfig.BLUR_MODE_LIQUID_GLASS;
        if (liquidGlassActive) {
            items.add(UItem.asHeader("Настройка liquid glass"));
            items.add(UItem.asButton(ID_LG_REFRACT_INTENSITY, "Сила преломления у краёв", KiwigramThemeConfig.getLiquidGlassRefractIntensity() + "%"));
            items.add(UItem.asButton(ID_LG_REFRACT_INDEX, "Коэффициент преломления", String.format(Locale.US, "%.2f", KiwigramThemeConfig.getLiquidGlassRefractIndex())));
            items.add(UItem.asButton(ID_LG_EDGE_THICKNESS, "Ширина кромки у краёв", KiwigramThemeConfig.getLiquidGlassEdgeThickness() + "%"));
            items.add(UItem.asButton(ID_LG_RIM_BRIGHTNESS, "Яркость блика по краям", KiwigramThemeConfig.getLiquidGlassRimBrightness() + "%"));
            items.add(UItem.asButton(ID_LG_RESET, "Сбросить настройки стекла"));
            items.add(UItem.asShadow("Управляет преломлением и световым бликом на краях панелей в режиме Liquid Glass (Android 13 и выше)."));
        }

        items.add(UItem.asHeader("Прозрачность"));
        items.add(UItem.asButton(ID_TRANSPARENCY, "Прозрачность панелей", KiwigramThemeConfig.getSurfaceTransparency() + "%"));
        items.add(UItem.asShadow(null));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_BLUR_MODE:
                showBlurModeDialog("Панели и меню", which -> {
                    KiwigramThemeConfig.setBlurMode(which);
                    refresh();
                });
                break;
            case ID_HEADER_BLUR_MODE:
                showBlurModeDialog("Шапка (чаты и настройки)", which -> {
                    KiwigramThemeConfig.setHeaderBlurMode(which);
                    refresh();
                });
                break;
            case ID_PROFILE_BLUR_MODE:
                showBlurModeDialog("Верхняя панель профиля", which -> {
                    KiwigramThemeConfig.setProfileBlurMode(which);
                    refresh();
                });
                break;
            case ID_LG_REFRACT_INTENSITY:
                showRangeSliderDialog(
                        "Преломление у краёв",
                        0, 200, KiwigramThemeConfig.getLiquidGlassRefractIntensity(), 100,
                        v -> "Интенсивность: " + v + "%",
                        "0% — без искажения у краёв\n100% — стандарт\n200% — сильное линзовое преломление",
                        v -> {
                            KiwigramThemeConfig.setLiquidGlassRefractIntensity(v);
                            refresh();
                        }
                );
                break;
            case ID_LG_REFRACT_INDEX:
                showRangeSliderDialog(
                        "Индекс преломления (IOR)",
                        100, 240, KiwigramThemeConfig.getLiquidGlassRefractIndexInt(), 150,
                        v -> String.format(Locale.US, "Показатель стекла: %.2f", v / 100f),
                        "1.00 — воздух (без преломления)\n1.50 — обычное стекло\n2.40 — эффект кристалла / алмаза",
                        v -> {
                            KiwigramThemeConfig.setLiquidGlassRefractIndexInt(v);
                            refresh();
                        }
                );
                break;
            case ID_LG_EDGE_THICKNESS:
                showRangeSliderDialog(
                        "Толщина кромки преломления",
                        20, 250, KiwigramThemeConfig.getLiquidGlassEdgeThickness(), 100,
                        v -> "Ширина кромки: " + v + "%",
                        "Задаёт ширину стеклянной фаски у границ панели, где сильнее всего преломляется фон.",
                        v -> {
                            KiwigramThemeConfig.setLiquidGlassEdgeThickness(v);
                            refresh();
                        }
                );
                break;
            case ID_LG_RIM_BRIGHTNESS:
                showRangeSliderDialog(
                        "Яркость блика краёв",
                        0, 200, KiwigramThemeConfig.getLiquidGlassRimBrightness(), 100,
                        v -> "Блик кромки: " + v + "%",
                        "0% — без светового контура\n100% — стандартный блик\n200% — яркий глянцевый контур",
                        v -> {
                            KiwigramThemeConfig.setLiquidGlassRimBrightness(v);
                            refresh();
                        }
                );
                break;
            case ID_LG_RESET:
                KiwigramThemeConfig.resetLiquidGlassDefaults();
                refresh();
                if (getParentActivity() != null) {
                    Toast.makeText(getParentActivity(), "Параметры Liquid Glass сброшены", Toast.LENGTH_SHORT).show();
                }
                break;
            case ID_TRANSPARENCY:
                showRangeSliderDialog(
                        "Прозрачность панелей и плиток",
                        0, 85, KiwigramThemeConfig.getSurfaceTransparency(), 0,
                        v -> "Прозрачность: " + v + "%",
                        "0% — плотные поверхности Material 3\n85% — максимальная прозрачность",
                        v -> {
                            KiwigramThemeConfig.setSurfaceTransparency(v);
                            refresh();
                        }
                );
                break;
        }
    }

    private interface IntCallback {
        void onSelected(int value);
    }

    private interface ValueFormatter {
        String format(int value);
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

    private void showRangeSliderDialog(String title, int min, int max, int initial, int defaultVal,
                                       ValueFormatter formatter, String hintText, IntCallback callback) {
        Context context = getParentActivity();
        if (context == null) return;

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(8));

        final int[] value = new int[]{Math.max(min, Math.min(max, initial))};

        TextView label = new TextView(context);
        label.setText(formatter.format(value[0]));
        label.setTypeface(org.telegram.messenger.AndroidUtilities.bold());
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        SeekBar seekBar = new SeekBar(context);
        seekBar.setMax(max - min);
        seekBar.setProgress(value[0] - min);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                value[0] = min + progress;
                label.setText(formatter.format(value[0]));
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        root.addView(seekBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        TextView hint = new TextView(context);
        hint.setText(hintText);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        hint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        hint.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(hint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle(title);
        b.setView(root);
        b.setPositiveButton("Применить", (d, w) -> callback.onSelected(value[0]));
        b.setNeutralButton("Сброс", (d, w) -> callback.onSelected(defaultVal));
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void refresh() {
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
}
