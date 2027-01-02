package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.telegram.messenger.KiwigramSmartTools;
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
 * Features -> "Умные фильтры и комфорт".
 * Link tracking cleaner, channel ad/spoiler filter and vehicle motion cues.
 */
public class KiwigramSmartToolsActivity extends BaseFragment {

    private static final int ID_LINK_CLEANER = 1;
    private static final int ID_CHANNEL_FILTER = 2;
    private static final int ID_CHANNEL_FILTER_WORDS = 3;
    private static final int ID_MOTION_CUES = 4;

    private UniversalRecyclerView listView;

    public static String getSummary() {
        ArrayList<String> active = new ArrayList<>();
        if (KiwigramSmartTools.isLinkCleanerEnabled()) active.add("Ссылки");
        if (KiwigramSmartTools.isChannelFilterEnabled()) active.add("Фильтр");
        if (KiwigramThemeConfig.isMotionCuesEnabled()) active.add("Антиукачивание");
        if (active.isEmpty()) return "Выкл";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < active.size(); i++) {
            if (i > 0) sb.append(" • ");
            sb.append(active.get(i));
        }
        return sb.toString();
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Умные фильтры и комфорт");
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
        items.add(UItem.asHeader("Ссылки и каналы"));
        items.add(UItem.asCheck(ID_LINK_CLEANER, "Очистка ссылок от трекинга").setChecked(KiwigramSmartTools.isLinkCleanerEnabled()));
        items.add(UItem.asCheck(ID_CHANNEL_FILTER, "Фильтр рекламы и спойлеров в каналах").setChecked(KiwigramSmartTools.isChannelFilterEnabled()));
        if (KiwigramSmartTools.isChannelFilterEnabled()) {
            String rawW = KiwigramSmartTools.getFilterKeywordsRaw();
            items.add(UItem.asButton(ID_CHANNEL_FILTER_WORDS, "Стоп-слова фильтра", rawW.length() > 26 ? rawW.substring(0, 26) + "…" : rawW));
        }
        items.add(UItem.asShadow("Убирает UTM-метки из ссылок и скрывает посты со стоп-словами под спойлером в каналах."));

        items.add(UItem.asHeader("Комфорт в дороге"));
        items.add(UItem.asCheck(ID_MOTION_CUES, "Антиукачивание в транспорте").setChecked(KiwigramThemeConfig.isMotionCuesEnabled()));
        items.add(UItem.asShadow("Показывает мягкие точки по краям экрана, реагирующие на движение транспорта и снижающие укачивание."));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        Context ctx = getParentActivity();
        switch (item.id) {
            case ID_LINK_CLEANER:
                KiwigramSmartTools.setLinkCleanerEnabled(!KiwigramSmartTools.isLinkCleanerEnabled());
                refresh();
                break;
            case ID_CHANNEL_FILTER:
                KiwigramSmartTools.setChannelFilterEnabled(!KiwigramSmartTools.isChannelFilterEnabled());
                refresh();
                break;
            case ID_CHANNEL_FILTER_WORDS:
                showChannelFilterWordsDialog();
                break;
            case ID_MOTION_CUES:
                boolean mc = !KiwigramThemeConfig.isMotionCuesEnabled();
                KiwigramThemeConfig.setMotionCuesEnabled(mc);
                refresh();
                if (ctx != null) Toast.makeText(ctx, mc ? "Антиукачивание включено" : "Антиукачивание выключено", Toast.LENGTH_SHORT).show();
                break;
        }
    }

    private void showChannelFilterWordsDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(8));

        EditText et = new EditText(ctx);
        et.setText(KiwigramSmartTools.getFilterKeywordsRaw());
        et.setHint("Слова через запятую: erid, реклама, промокод");
        et.setMinLines(2);
        et.setMaxLines(5);
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        box.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Стоп-слова фильтра каналов");
        b.setView(box);
        b.setPositiveButton("Сохранить", (d, w) -> {
            KiwigramSmartTools.setFilterKeywordsRaw(et.getText().toString());
            refresh();
            Toast.makeText(ctx, "Список стоп-слов обновлён", Toast.LENGTH_SHORT).show();
        });
        b.setNeutralButton("Стандарт", (d, w) -> {
            KiwigramSmartTools.setFilterKeywordsRaw("erid, реклама, промокод, #реклама");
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
