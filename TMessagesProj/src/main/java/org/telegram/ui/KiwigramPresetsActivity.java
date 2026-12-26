package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.messenger.KiwigramPluginEngine;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Built-in curated Style Presets gallery + Full .kiwi v2 Export / Share / Import.
 */
public class KiwigramPresetsActivity extends BaseFragment {

    private static final int ID_EXPORT_SHARE = 100;
    private static final int ID_EXPORT_COPY = 101;
    private static final int ID_IMPORT = 102;

    private static class StylePreset {
        final String name;
        final String subtitle;
        final int c1, c2, c3;
        final Runnable apply;

        StylePreset(String name, String subtitle, int c1, int c2, int c3, Runnable apply) {
            this.name = name;
            this.subtitle = subtitle;
            this.c1 = c1;
            this.c2 = c2;
            this.c3 = c3;
            this.apply = apply;
        }
    }

    private UniversalRecyclerView listView;
    private LinearLayout presetsGrid;
    private final ArrayList<StylePreset> presets = new ArrayList<>();

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Пресеты и обмен стилем");
        actionBar.setAllowOverlayTitle(true);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });

        initPresets();

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        presetsGrid = buildPresetsGrid(context);

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    private void initPresets() {
        presets.clear();
        presets.add(new StylePreset("Pixel 16 Monet", "Обои • 24dp • Google",
                0xFF1A73E8, 0xFF8AB4F8, 0xFFE8F0FE, () -> {
            if (KiwigramThemeConfig.isWallpaperColorsSupported()) {
                KiwigramThemeConfig.setUseWallpaperColors(true);
            } else {
                KiwigramThemeConfig.setAccentColor(0xFF1A73E8);
            }
            KiwigramThemeConfig.setMonetPaletteStyle(KiwigramThemeConfig.PALETTE_TONAL);
            KiwigramThemeConfig.setMonetTintStrength(100);
            KiwigramThemeConfig.setMonetContrastLevel(KiwigramThemeConfig.CONTRAST_STANDARD);
            KiwigramFeaturesConfig.setGlobalCornerRadiusDp(24);
            KiwigramThemeConfig.setBlurMode(KiwigramThemeConfig.BLUR_MODE_NONE);
            KiwigramThemeConfig.setBottomBarMaterialYou(true);
            KiwigramThemeConfig.setBottomBarTransparency(0);
            KiwigramThemeConfig.setChatListStyle(KiwigramThemeConfig.CHAT_LIST_PIXEL_TILES);
            KiwigramThemeConfig.setOutBubbleColor(null);
            KiwigramThemeConfig.setOutBubbleGradientColor(null);
            KiwigramFeaturesConfig.setWeatherEffect(KiwigramFeaturesConfig.WEATHER_OFF);
        }));

        presets.add(new StylePreset("Liquid Glass Pro", "Стекло • 28dp • Синий",
                0xFF0B57D0, 0xFF5FA8FF, 0xFF1E2A3A, () -> {
            KiwigramThemeConfig.setAccentColor(0xFF1A73E8);
            KiwigramThemeConfig.setMonetPaletteStyle(KiwigramThemeConfig.PALETTE_VIBRANT);
            KiwigramThemeConfig.setMonetTintStrength(115);
            KiwigramFeaturesConfig.setGlobalCornerRadiusDp(28);
            KiwigramThemeConfig.setBlurMode(KiwigramThemeConfig.BLUR_MODE_LIQUID_GLASS);
            KiwigramThemeConfig.setBottomBarMaterialYou(false);
            KiwigramThemeConfig.setBottomBarRadiusDp(28);
            KiwigramThemeConfig.setBottomBarTransparency(22);
            KiwigramThemeConfig.setChatListStyle(KiwigramThemeConfig.CHAT_LIST_PIXEL_TILES);
            KiwigramThemeConfig.setOutBubbleColor(null);
            KiwigramThemeConfig.setOutBubbleGradientColor(null);
        }));

        presets.add(new StylePreset("Kiwi Classic", "Киви • Vibrant • Блюр",
                0xFF4F8A24, 0xFF9CCC65, 0xFFE6F4D7, () -> {
            KiwigramThemeConfig.setAccentColor(0xFF4F8A24);
            KiwigramThemeConfig.setMonetPaletteStyle(KiwigramThemeConfig.PALETTE_VIBRANT);
            KiwigramThemeConfig.setMonetTintStrength(120);
            KiwigramFeaturesConfig.setGlobalCornerRadiusDp(24);
            KiwigramThemeConfig.setBlurMode(KiwigramThemeConfig.BLUR_MODE_BLUR);
            KiwigramThemeConfig.setBottomBarMaterialYou(true);
            KiwigramThemeConfig.setBottomBarTransparency(15);
            KiwigramThemeConfig.setOutBubbleColor(null);
            KiwigramThemeConfig.setOutBubbleGradientColor(null);
        }));

        presets.add(new StylePreset("Minimal Monochrome", "Графит • 14dp • Чёткий",
                0xFF22252A, 0xFF7B808A, 0xFFE6E8EE, () -> {
            KiwigramThemeConfig.setMonetPaletteStyle(KiwigramThemeConfig.PALETTE_MONOCHROME);
            KiwigramThemeConfig.setMonetTintStrength(0);
            KiwigramThemeConfig.setMonetContrastLevel(KiwigramThemeConfig.CONTRAST_HIGH);
            KiwigramFeaturesConfig.setGlobalCornerRadiusDp(14);
            KiwigramThemeConfig.setBlurMode(KiwigramThemeConfig.BLUR_MODE_NONE);
            KiwigramThemeConfig.setBottomBarMaterialYou(true);
            KiwigramThemeConfig.setBottomBarTransparency(0);
            KiwigramThemeConfig.setOutBubbleColor(null);
            KiwigramThemeConfig.setOutBubbleGradientColor(null);
        }));

        presets.add(new StylePreset("Pastel Sakura", "Розовый • Сакура • 26dp",
                0xFFD81B60, 0xFFF48FB1, 0xFFFCE4EC, () -> {
            KiwigramThemeConfig.setAccentColor(0xFFD81B60);
            KiwigramThemeConfig.setMonetPaletteStyle(KiwigramThemeConfig.PALETTE_TONAL);
            KiwigramThemeConfig.setMonetTintStrength(130);
            KiwigramFeaturesConfig.setGlobalCornerRadiusDp(26);
            KiwigramThemeConfig.setBlurMode(KiwigramThemeConfig.BLUR_MODE_BLUR);
            KiwigramThemeConfig.setBottomBarMaterialYou(true);
            KiwigramFeaturesConfig.setWeatherEffect(KiwigramFeaturesConfig.WEATHER_SAKURA);
            KiwigramThemeConfig.setWeatherIntensity(85);
            KiwigramThemeConfig.setOutBubbleColor(null);
            KiwigramThemeConfig.setOutBubbleGradientColor(null);
        }));

        presets.add(new StylePreset("Neon Violet", "Градиент • Expressive",
                0xFF7C4DFF, 0xFFE040FB, 0xFF1F1633, () -> {
            KiwigramThemeConfig.setAccentColor(0xFF7C4DFF);
            KiwigramThemeConfig.setMonetPaletteStyle(KiwigramThemeConfig.PALETTE_EXPRESSIVE);
            KiwigramThemeConfig.setMonetTintStrength(140);
            KiwigramFeaturesConfig.setGlobalCornerRadiusDp(24);
            KiwigramThemeConfig.setBlurMode(KiwigramThemeConfig.BLUR_MODE_LIQUID_GLASS);
            KiwigramThemeConfig.setOutBubbleColor(0xFF5E35B1);
            KiwigramThemeConfig.setOutBubbleGradientColor(0xFFD81B60);
        }));
    }

    private LinearLayout buildPresetsGrid(Context context) {
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(12), dp(6), dp(12), dp(6));

        for (int i = 0; i < presets.size(); i += 2) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.addView(createPresetTile(context, presets.get(i)), LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 0, 0, 5, 0));
            if (i + 1 < presets.size()) {
                row.addView(createPresetTile(context, presets.get(i + 1)), LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 5, 0, 0, 0));
            }
            container.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));
        }
        updatePresetsGrid(container);
        return container;
    }

    private View createPresetTile(Context context, StylePreset preset) {
        LinearLayout card = new LinearLayout(context);
        card.setTag("preset_card");
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setClickable(true);
        ScaleStateListAnimator.apply(card, 0.035f, 1.2f);

        LinearLayout dots = new LinearLayout(context);
        dots.setOrientation(LinearLayout.HORIZONTAL);
        int[] cols = new int[]{preset.c1, preset.c2, preset.c3};
        for (int c : cols) {
            View dot = new View(context);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(c);
            gd.setStroke(dp(1), 0x33000000);
            dot.setBackground(gd);
            dots.addView(dot, LayoutHelper.createLinear(18, 18, 0, 0, 6, 0));
        }
        card.addView(dots, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        TextView title = new TextView(context);
        title.setTag("title");
        title.setText(preset.name);
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        title.setTypeface(AndroidUtilities.bold());
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextView sub = new TextView(context);
        sub.setTag("sub");
        sub.setText(preset.subtitle);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        sub.setSingleLine(true);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(sub, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

        card.setOnClickListener(v -> {
            preset.apply.run();
            refresh();
            if (getParentActivity() != null) {
                Toast.makeText(getParentActivity(), "Применён пресет: " + preset.name, Toast.LENGTH_SHORT).show();
            }
        });
        return card;
    }

    private void updatePresetsGrid(LinearLayout container) {
        if (container == null) return;
        boolean dark = Theme.isCurrentThemeDark();
        int surface = Theme.getColor(Theme.key_windowBackgroundWhite);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        int textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int textSecondary = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);

        for (int r = 0; r < container.getChildCount(); r++) {
            View row = container.getChildAt(r);
            if (!(row instanceof LinearLayout)) continue;
            LinearLayout ll = (LinearLayout) row;
            for (int c = 0; c < ll.getChildCount(); c++) {
                View card = ll.getChildAt(c);
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(22));
                bg.setColor(surface);
                bg.setStroke(dp(1), ColorUtils.setAlphaComponent(accent, dark ? 34 : 22));
                card.setBackground(bg);
                TextView t = card.findViewWithTag("title");
                if (t != null) t.setTextColor(textPrimary);
                TextView s = card.findViewWithTag("sub");
                if (s != null) s.setTextColor(textSecondary);
            }
        }
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader("Готовые пресеты в 1 тап"));
        if (presetsGrid != null) {
            items.add(UItem.asCustomShadow(presetsGrid, LayoutHelper.WRAP_CONTENT));
        }

        items.add(UItem.asHeader("Обмен полным стилем (.kiwi)"));
        items.add(UItem.asButton(ID_EXPORT_SHARE, "Поделиться своим стилем", "Отправить другу"));
        items.add(UItem.asButton(ID_EXPORT_COPY, "Скопировать код стиля", "В буфер обмена"));
        items.add(UItem.asButton(ID_IMPORT, "Загрузить чужой стиль", "Вставить .kiwi код"));
        items.add(UItem.asShadow("Сохраняет цвета Monet, скругление, стиль чатов, нижнюю панель, блюр, пузыри и эффекты в один компактный код."));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null || getParentActivity() == null) return;
        Context ctx = getParentActivity();
        switch (item.id) {
            case ID_EXPORT_SHARE: {
                String script = KiwigramThemeConfig.exportAsKiwiScript();
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("text/plain");
                share.putExtra(Intent.EXTRA_TEXT, script);
                try {
                    ctx.startActivity(Intent.createChooser(share, "Поделиться стилем Kiwigram"));
                } catch (Throwable ignored) {}
                break;
            }
            case ID_EXPORT_COPY: {
                String script = KiwigramThemeConfig.exportAsKiwiScript();
                ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("Kiwigram Style", script));
                }
                Toast.makeText(ctx, "Код стиля скопирован в буфер обмена", Toast.LENGTH_SHORT).show();
                break;
            }
            case ID_IMPORT:
                showImportDialog();
                break;
        }
    }

    private void showImportDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(8));

        EditText et = new EditText(ctx);
        et.setHint("Вставьте сюда .kiwi код стиля...");
        et.setMinLines(4);
        et.setMaxLines(10);
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        box.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Загрузить стиль Kiwigram");
        b.setView(box);
        b.setPositiveButton("Применить", (d, w) -> {
            String src = et.getText().toString().trim();
            if (src.isEmpty()) return;
            KiwigramPluginEngine.KiwiPlugin p = KiwigramPluginEngine.parseMetadata(src);
            KiwigramPluginEngine.applyPlugin(ctx, p);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void refresh() {
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        updatePresetsGrid(presetsGrid);
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }
}
