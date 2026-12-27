package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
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
import org.telegram.messenger.KiwigramKiwiCodec;
import org.telegram.messenger.KiwigramPluginEngine;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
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

    private static final int ID_EXPORT_FILE = 100;
    private static final int ID_EXPORT_SHARE_FILE = 101;
    private static final int ID_IMPORT_FILE = 102;
    private static final int ID_IMPORT_TEXT = 103;
    private static final int REQ_PICK_KIWI_FILE = 7821;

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
        org.telegram.ui.ActionBar.ThemeBind.backgroundColor(root, Theme.key_windowBackgroundGray);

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
        presets.add(new StylePreset("Pixel 16 Mint", "M3 Expressive • Волны",
                0xFF9DF0B8, 0xFF4F8A24, 0xFF141E17, () -> {
            KiwigramThemeConfig.setAccentColor(0xFF56B870);
            KiwigramFeaturesConfig.setGlobalCornerRadiusDp(22);
            KiwigramThemeConfig.setBlurMode(KiwigramThemeConfig.BLUR_MODE_NONE);
            KiwigramThemeConfig.setBottomBarMaterialYou(true);
            KiwigramThemeConfig.setBottomBarTransparency(0);
            KiwigramThemeConfig.setChatListStyle(KiwigramThemeConfig.CHAT_LIST_PIXEL_TILES);
            KiwigramThemeConfig.setPixelExpressiveUi(true);
            KiwigramThemeConfig.setPixelAtAGlance(true);
            KiwigramThemeConfig.setPixelExtendedFab(true);
            KiwigramThemeConfig.setPixelExpressiveBubbles(true);
            KiwigramThemeConfig.setMaterialYouMessages(true);
            KiwigramThemeConfig.setChatWallpaperStyle(KiwigramThemeConfig.CHAT_WP_STYLE_WAVES);
            KiwigramThemeConfig.setOutBubbleColor(null);
            KiwigramThemeConfig.setOutBubbleGradientColor(null);
            KiwigramFeaturesConfig.setWeatherEffect(KiwigramFeaturesConfig.WEATHER_OFF);
        }));

        presets.add(new StylePreset("Pixel 16 Monet", "Обои • 24dp • Google",
                0xFF1A73E8, 0xFF8AB4F8, 0xFFE8F0FE, () -> {
            if (KiwigramThemeConfig.isWallpaperColorsSupported()) {
                KiwigramThemeConfig.setUseWallpaperColors(true);
            } else {
                KiwigramThemeConfig.setAccentColor(0xFF1A73E8);
            }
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
            KiwigramFeaturesConfig.setGlobalCornerRadiusDp(28);
            KiwigramThemeConfig.setBlurMode(KiwigramThemeConfig.BLUR_MODE_LIQUID_GLASS);
            KiwigramThemeConfig.setBottomBarMaterialYou(false);
            KiwigramThemeConfig.setBottomBarRadiusDp(28);
            KiwigramThemeConfig.setBottomBarTransparency(22);
            KiwigramThemeConfig.setChatListStyle(KiwigramThemeConfig.CHAT_LIST_PIXEL_TILES);
            KiwigramThemeConfig.setOutBubbleColor(null);
            KiwigramThemeConfig.setOutBubbleGradientColor(null);
        }));

        presets.add(new StylePreset("Kiwi Classic", "Киви • Мягкий блюр",
                0xFF4F8A24, 0xFF9CCC65, 0xFFE6F4D7, () -> {
            KiwigramThemeConfig.setAccentColor(0xFF4F8A24);
            KiwigramFeaturesConfig.setGlobalCornerRadiusDp(24);
            KiwigramThemeConfig.setBlurMode(KiwigramThemeConfig.BLUR_MODE_BLUR);
            KiwigramThemeConfig.setBottomBarMaterialYou(true);
            KiwigramThemeConfig.setBottomBarTransparency(15);
            KiwigramThemeConfig.setOutBubbleColor(null);
            KiwigramThemeConfig.setOutBubbleGradientColor(null);
        }));

        presets.add(new StylePreset("Minimal Graphite", "Графит • 14dp • Чёткий",
                0xFF454B54, 0xFF7B808A, 0xFFE6E8EE, () -> {
            KiwigramThemeConfig.setAccentColor(0xFF5F6368);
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
            KiwigramFeaturesConfig.setGlobalCornerRadiusDp(26);
            KiwigramThemeConfig.setBlurMode(KiwigramThemeConfig.BLUR_MODE_BLUR);
            KiwigramThemeConfig.setBottomBarMaterialYou(true);
            KiwigramFeaturesConfig.setWeatherEffect(KiwigramFeaturesConfig.WEATHER_SAKURA);
            KiwigramThemeConfig.setWeatherIntensity(85);
            KiwigramThemeConfig.setOutBubbleColor(null);
            KiwigramThemeConfig.setOutBubbleGradientColor(null);
        }));

        presets.add(new StylePreset("Neon Violet", "Градиент • Liquid Glass",
                0xFF7C4DFF, 0xFFE040FB, 0xFF1F1633, () -> {
            KiwigramThemeConfig.setAccentColor(0xFF7C4DFF);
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

        items.add(UItem.asHeader("Конфиги в файлах .kiwi"));
        items.add(UItem.asButton(ID_EXPORT_FILE, "Сохранить конфиг в файл .kiwi", "В папку Kiwigram"));
        items.add(UItem.asButton(ID_EXPORT_SHARE_FILE, "Отправить файл .kiwi другу", "Файл-конфиг"));
        items.add(UItem.asButton(ID_IMPORT_FILE, "Открыть и расшифровать .kiwi", "Выбрать файл"));
        items.add(UItem.asButton(ID_IMPORT_TEXT, "Вставить текстовый код (старый)", "Буфер обмена"));
        items.add(UItem.asShadow("Конфиги сохраняются в зашифрованный бинарный файл .kiwi (цвета, Pixel M3 стиль, обои, пузыри, панель и шрифты). Файл .kiwi можно просто нажать прямо в чате Telegram — Kiwigram сам его расшифрует и применит!"));
    }

    private String getCurrentAuthorTag() {
        TLRPC.User u = UserConfig.getInstance(currentAccount).getCurrentUser();
        if (u != null && !TextUtils.isEmpty(u.username)) return "@" + u.username;
        if (u != null && !TextUtils.isEmpty(u.first_name)) return u.first_name;
        return "@kiwigram";
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null || getParentActivity() == null) return;
        Context ctx = getParentActivity();
        switch (item.id) {
            case ID_EXPORT_FILE:
                showSaveKiwiFileDialog(false);
                break;
            case ID_EXPORT_SHARE_FILE:
                showSaveKiwiFileDialog(true);
                break;
            case ID_IMPORT_FILE: {
                try {
                    Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    pick.addCategory(Intent.CATEGORY_OPENABLE);
                    pick.setType("*/*");
                    startActivityForResult(pick, REQ_PICK_KIWI_FILE);
                } catch (Throwable e) {
                    Toast.makeText(ctx, "Не удалось открыть выбор файла", Toast.LENGTH_SHORT).show();
                }
                break;
            }
            case ID_IMPORT_TEXT:
                showImportDialog();
                break;
        }
    }

    private void showSaveKiwiFileDialog(boolean shareImmediately) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(8));

        EditText et = new EditText(ctx);
        et.setText("Pixel_Mint_Style");
        et.setHint("Название конфига (например: MyPixelTheme)");
        et.setSingleLine(true);
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        box.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle(shareImmediately ? "Отправить файл .kiwi" : "Сохранить файл .kiwi");
        b.setView(box);
        b.setPositiveButton(shareImmediately ? "Создать и отправить" : "Сохранить", (d, w) -> {
            String name = et.getText().toString().trim();
            if (name.isEmpty()) name = "Kiwigram_Style";
            try {
                java.io.File saved = KiwigramKiwiCodec.saveToKiwiFile(ctx, name, getCurrentAuthorTag());
                if (shareImmediately) {
                    KiwigramKiwiCodec.shareKiwiFile(ctx, saved);
                } else {
                    AlertDialog.Builder ok = new AlertDialog.Builder(ctx);
                    ok.setTitle("Файл .kiwi сохранён");
                    ok.setMessage("Зашифрованный конфиг сохранён:\n" + saved.getAbsolutePath());
                    ok.setPositiveButton("Отправить", (d2, w2) -> KiwigramKiwiCodec.shareKiwiFile(ctx, saved));
                    ok.setNegativeButton("Готово", null);
                    showDialog(ok.create());
                }
            } catch (Throwable e) {
                Toast.makeText(ctx, "Ошибка сохранения .kiwi: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        super.onActivityResultFragment(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_KIWI_FILE && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            Context ctx = getParentActivity();
            if (ctx == null) return;
            Uri uri = data.getData();
            KiwigramKiwiCodec.DecodedKiwi decoded = KiwigramKiwiCodec.decodeUri(ctx, uri);
            KiwigramKiwiCodec.showApplyKiwiDialog(ctx, decoded, getResourceProvider(), this::refresh);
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

    @Override
    public void onThemeColorsChanged() {
        super.onThemeColorsChanged();
        refresh();
    }

    private void refresh() {
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        updatePresetsGrid(presetsGrid);
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(false);
            listView.invalidateItemDecorations();
            listView.invalidate();
        }
    }
}
