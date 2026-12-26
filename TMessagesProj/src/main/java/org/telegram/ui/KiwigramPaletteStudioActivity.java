package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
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
 * Full Material You / Monet Palette Studio:
 * Live 5-tier tonal surface preview, Palette Style (Tonal / Vibrant / Expressive / Monochrome),
 * Monet Tint Strength (0..200%), and Android 16 Contrast Level (Standard / Medium / High).
 */
public class KiwigramPaletteStudioActivity extends BaseFragment {

    private static final int ID_STYLE_TONAL = 1;
    private static final int ID_STYLE_VIBRANT = 2;
    private static final int ID_STYLE_EXPRESSIVE = 3;
    private static final int ID_STYLE_MONOCHROME = 4;

    private static final int ID_TINT_STRENGTH = 10;

    private static final int ID_CONTRAST_STD = 20;
    private static final int ID_CONTRAST_MED = 21;
    private static final int ID_CONTRAST_HIGH = 22;

    private static final int ID_RESET_MONET = 30;

    private UniversalRecyclerView listView;
    private FrameLayout previewCard;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Палитра Material You");
        actionBar.setAllowOverlayTitle(true);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        previewCard = buildPreviewCard(context);

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    private FrameLayout buildPreviewCard(Context context) {
        FrameLayout outer = new FrameLayout(context);
        outer.setPadding(dp(16), dp(8), dp(16), dp(8));

        LinearLayout box = new LinearLayout(context);
        box.setTag("box");
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(14), dp(16), dp(14));

        TextView title = new TextView(context);
        title.setTag("title");
        title.setText("Живая палитра Monet");
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f);
        title.setTypeface(AndroidUtilities.bold());
        box.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        LinearLayout swatches = new LinearLayout(context);
        swatches.setOrientation(LinearLayout.HORIZONTAL);
        String[] names = new String[]{"Фон", "Карта", "Панель", "Конт.", "Акцент"};
        for (int i = 0; i < 5; i++) {
            LinearLayout col = new LinearLayout(context);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);

            View circle = new View(context);
            circle.setTag("sw_" + i);
            col.addView(circle, LayoutHelper.createLinear(42, 42, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 5));

            TextView lbl = new TextView(context);
            lbl.setTag("lbl_" + i);
            lbl.setText(names[i]);
            lbl.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
            lbl.setGravity(Gravity.CENTER);
            col.addView(lbl, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            swatches.addView(col, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        }
        box.addView(swatches, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        LinearLayout demoRow = new LinearLayout(context);
        demoRow.setOrientation(LinearLayout.HORIZONTAL);
        demoRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView pillPrimary = new TextView(context);
        pillPrimary.setTag("pill_primary");
        pillPrimary.setText("Кнопка M3");
        pillPrimary.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        pillPrimary.setTypeface(AndroidUtilities.bold());
        pillPrimary.setGravity(Gravity.CENTER);
        pillPrimary.setPadding(dp(16), dp(8), dp(16), dp(8));
        demoRow.addView(pillPrimary, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 0, 8, 0));

        TextView pillTonal = new TextView(context);
        pillTonal.setTag("pill_tonal");
        pillTonal.setText("Тональная");
        pillTonal.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        pillTonal.setTypeface(AndroidUtilities.bold());
        pillTonal.setGravity(Gravity.CENTER);
        pillTonal.setPadding(dp(16), dp(8), dp(16), dp(8));
        demoRow.addView(pillTonal, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        box.addView(demoRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        outer.addView(box, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        updatePreviewCard(outer);
        return outer;
    }

    private void updatePreviewCard(FrameLayout outer) {
        if (outer == null) return;
        boolean dark = Theme.isCurrentThemeDark();
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        int onAccent = KiwigramThemeConfig.getOnAccentColor(accent);
        int s0 = KiwigramThemeConfig.getMonetSurface(dark, 0, accent);
        int s1 = KiwigramThemeConfig.getMonetSurface(dark, 1, accent);
        int s3 = KiwigramThemeConfig.getMonetSurface(dark, 3, accent);
        int pc = KiwigramThemeConfig.getPrimaryContainer(dark, accent);
        int onPc = ColorUtils.calculateLuminance(pc) > 0.45 ? 0xFF141820 : 0xFFF2F6FF;
        int textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int textSecondary = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);

        View box = outer.findViewWithTag("box");
        if (box != null) {
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(24));
            bg.setColor(s1);
            bg.setStroke(dp(1), ColorUtils.setAlphaComponent(accent, dark ? 34 : 24));
            box.setBackground(bg);
        }
        TextView title = outer.findViewWithTag("title");
        if (title != null) title.setTextColor(textPrimary);

        int[] cols = new int[]{s0, s1, s3, pc, accent};
        for (int i = 0; i < 5; i++) {
            View sw = outer.findViewWithTag("sw_" + i);
            if (sw != null) {
                GradientDrawable c = new GradientDrawable();
                c.setShape(GradientDrawable.OVAL);
                c.setColor(cols[i]);
                c.setStroke(dp(1), ColorUtils.setAlphaComponent(textPrimary, 40));
                sw.setBackground(c);
            }
            TextView lbl = outer.findViewWithTag("lbl_" + i);
            if (lbl != null) lbl.setTextColor(textSecondary);
        }

        TextView p1 = outer.findViewWithTag("pill_primary");
        if (p1 != null) {
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(dp(18));
            gd.setColor(accent);
            p1.setBackground(gd);
            p1.setTextColor(onAccent);
        }
        TextView p2 = outer.findViewWithTag("pill_tonal");
        if (p2 != null) {
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(dp(18));
            gd.setColor(pc);
            p2.setBackground(gd);
            p2.setTextColor(onPc);
        }
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (previewCard != null) {
            items.add(UItem.asCustomShadow(previewCard, 174));
        }

        int style = KiwigramThemeConfig.getMonetPaletteStyle();
        items.add(UItem.asHeader("Стиль палитры Material You"));
        items.add(UItem.asRadio(ID_STYLE_TONAL, "Стандарт (Pixel Tonal)").setChecked(style == KiwigramThemeConfig.PALETTE_TONAL));
        items.add(UItem.asRadio(ID_STYLE_VIBRANT, "Сочный (Vibrant)").setChecked(style == KiwigramThemeConfig.PALETTE_VIBRANT));
        items.add(UItem.asRadio(ID_STYLE_EXPRESSIVE, "Экспрессивный (Expressive)").setChecked(style == KiwigramThemeConfig.PALETTE_EXPRESSIVE));
        items.add(UItem.asRadio(ID_STYLE_MONOCHROME, "Монохром (Pixel Minimal)").setChecked(style == KiwigramThemeConfig.PALETTE_MONOCHROME));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Насыщенность тонов"));
        items.add(UItem.asButton(ID_TINT_STRENGTH, "Сила оттенка поверхностей", KiwigramThemeConfig.getMonetTintStrength() + "%"));
        items.add(UItem.asShadow("0% — строгий нейтральный фон, 100% — стандарт Pixel OS, до 200% — максимально цветной Material You."));

        int contrast = KiwigramThemeConfig.getMonetContrastLevel();
        items.add(UItem.asHeader("Контрастность (Android 16)"));
        items.add(UItem.asRadio(ID_CONTRAST_STD, "Стандарт").setChecked(contrast == KiwigramThemeConfig.CONTRAST_STANDARD));
        items.add(UItem.asRadio(ID_CONTRAST_MED, "Средний").setChecked(contrast == KiwigramThemeConfig.CONTRAST_MEDIUM));
        items.add(UItem.asRadio(ID_CONTRAST_HIGH, "Высокий").setChecked(contrast == KiwigramThemeConfig.CONTRAST_HIGH));
        items.add(UItem.asShadow(null));

        items.add(UItem.asButton(ID_RESET_MONET, "Сбросить параметры палитры"));
        items.add(UItem.asShadow(null));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_STYLE_TONAL:
                KiwigramThemeConfig.setMonetPaletteStyle(KiwigramThemeConfig.PALETTE_TONAL);
                refresh();
                break;
            case ID_STYLE_VIBRANT:
                KiwigramThemeConfig.setMonetPaletteStyle(KiwigramThemeConfig.PALETTE_VIBRANT);
                refresh();
                break;
            case ID_STYLE_EXPRESSIVE:
                KiwigramThemeConfig.setMonetPaletteStyle(KiwigramThemeConfig.PALETTE_EXPRESSIVE);
                refresh();
                break;
            case ID_STYLE_MONOCHROME:
                KiwigramThemeConfig.setMonetPaletteStyle(KiwigramThemeConfig.PALETTE_MONOCHROME);
                refresh();
                break;
            case ID_TINT_STRENGTH:
                showTintDialog();
                break;
            case ID_CONTRAST_STD:
                KiwigramThemeConfig.setMonetContrastLevel(KiwigramThemeConfig.CONTRAST_STANDARD);
                refresh();
                break;
            case ID_CONTRAST_MED:
                KiwigramThemeConfig.setMonetContrastLevel(KiwigramThemeConfig.CONTRAST_MEDIUM);
                refresh();
                break;
            case ID_CONTRAST_HIGH:
                KiwigramThemeConfig.setMonetContrastLevel(KiwigramThemeConfig.CONTRAST_HIGH);
                refresh();
                break;
            case ID_RESET_MONET:
                KiwigramThemeConfig.setMonetPaletteStyle(KiwigramThemeConfig.PALETTE_TONAL);
                KiwigramThemeConfig.setMonetTintStrength(100);
                KiwigramThemeConfig.setMonetContrastLevel(KiwigramThemeConfig.CONTRAST_STANDARD);
                refresh();
                break;
        }
    }

    private void showTintDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(8));

        final int[] val = new int[]{KiwigramThemeConfig.getMonetTintStrength()};
        TextView label = new TextView(ctx);
        label.setText("Оттенок поверхностей: " + val[0] + "%");
        label.setTypeface(AndroidUtilities.bold());
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        SeekBar sb = new SeekBar(ctx);
        sb.setMax(200);
        sb.setProgress(val[0]);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int p, boolean fromUser) {
                val[0] = p;
                label.setText("Оттенок поверхностей: " + val[0] + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        root.addView(sb, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Сила оттенка Monet");
        b.setView(root);
        b.setPositiveButton("Применить", (d, w) -> {
            KiwigramThemeConfig.setMonetTintStrength(val[0]);
            refresh();
        });
        b.setNeutralButton("100%", (d, w) -> {
            KiwigramThemeConfig.setMonetTintStrength(100);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void refresh() {
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        updatePreviewCard(previewCard);
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }
}
