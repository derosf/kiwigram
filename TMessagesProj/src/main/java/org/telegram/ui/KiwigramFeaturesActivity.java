package org.telegram.ui;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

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
 * Kiwigram "Функции" hub — clean 2-section overview:
 *  - Основное (Ускорение загрузки/выгрузки, Локальный Premium)
 *  - Разделы (Чаты и автоматизация, Умные фильтры и комфорт, Голосовые и видео)
 */
public class KiwigramFeaturesActivity extends BaseFragment {

    private static final int ID_SPEED_BOOST = 1;
    private static final int ID_LOCAL_PREMIUM = 2;
    private static final int ID_TAB_CHAT_TOOLS = 3;
    private static final int ID_TAB_SMART_TOOLS = 4;
    private static final int ID_TAB_MEDIA_TOOLS = 5;
    private static final int ID_TAB_PERFORMANCE = 6;

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Функции");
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

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader("Основное"));
        items.add(UItem.asButton(ID_SPEED_BOOST, "Ускорение загрузки и выгрузки", KiwigramFeaturesConfig.getSpeedBoostName()));
        items.add(UItem.asCheck(ID_LOCAL_PREMIUM, "Локальный Premium").setChecked(KiwigramThemeConfig.isLocalPremium()));
        items.add(UItem.asShadow("Ускорение увеличивает потоки загрузки медиа. Локальный Premium открывает клиентское оформление на этом устройстве."));

        items.add(UItem.asHeader("Разделы"));
        items.add(UItem.asButton(ID_TAB_CHAT_TOOLS, "Чаты и автоматизация", KiwigramChatToolsActivity.getSummary()));
        items.add(UItem.asButton(ID_TAB_SMART_TOOLS, "Умные фильтры и комфорт", KiwigramSmartToolsActivity.getSummary()));
        items.add(UItem.asButton(ID_TAB_MEDIA_TOOLS, "Голосовые и видео", KiwigramMediaToolsActivity.getSummary()));
        items.add(UItem.asButton(ID_TAB_PERFORMANCE, "Производительность и кэш", org.telegram.messenger.KiwigramPerformanceManager.getSummary()));
        items.add(UItem.asShadow(null));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        Context ctx = getParentActivity();
        switch (item.id) {
            case ID_SPEED_BOOST:
                showSpeedBoostPicker();
                break;
            case ID_LOCAL_PREMIUM:
                boolean lp = !KiwigramThemeConfig.isLocalPremium();
                KiwigramThemeConfig.setLocalPremium(lp);
                refresh();
                if (ctx != null) Toast.makeText(ctx, lp ? "Локальный Premium включён" : "Локальный Premium выключен", Toast.LENGTH_SHORT).show();
                break;
            case ID_TAB_CHAT_TOOLS:
                presentFragment(new KiwigramChatToolsActivity());
                break;
            case ID_TAB_SMART_TOOLS:
                presentFragment(new KiwigramSmartToolsActivity());
                break;
            case ID_TAB_MEDIA_TOOLS:
                presentFragment(new KiwigramMediaToolsActivity());
                break;
            case ID_TAB_PERFORMANCE:
                presentFragment(new KiwigramPerformanceActivity());
                break;
        }
    }

    private void showSpeedBoostPicker() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        String[] labels = new String[]{
                "Стандарт (как в Telegram)",
                "Быстрая (x2 — 512 КБ, 8 потоков)",
                "Максимальная (Турбо — 512 КБ, до 16 потоков)"
        };
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Ускорение загрузки и выгрузки");
        b.setItems(labels, (d, which) -> {
            KiwigramFeaturesConfig.setSpeedBoostMode(which);
            refresh();
            Toast.makeText(ctx, "Режим скорости: " + KiwigramFeaturesConfig.getSpeedBoostName(), Toast.LENGTH_SHORT).show();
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
