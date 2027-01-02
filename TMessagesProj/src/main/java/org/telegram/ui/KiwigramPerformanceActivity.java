package org.telegram.ui;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.telegram.messenger.KiwigramPerformanceManager;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Features -> "Производительность и кэш".
 * High refresh rate lock (90/120/144 Hz), automatic battery-aware pause for heavy effects,
 * and one-tap Kiwigram cache cleanup + quick link to Telegram's Storage Usage.
 */
public class KiwigramPerformanceActivity extends BaseFragment {

    private static final int ID_HIGH_HZ = 1;
    private static final int ID_AUTO_POWER_SAVE = 2;
    private static final int ID_CLEAR_KIWI_CACHE = 3;
    private static final int ID_TELEGRAM_STORAGE = 4;

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Производительность и кэш");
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
        int maxHz = KiwigramPerformanceManager.getMaxSupportedRefreshRate(getParentActivity());

        items.add(UItem.asHeader("Экран и батарея"));
        items.add(UItem.asCheck(ID_HIGH_HZ, "Максимум герц экрана (" + maxHz + " Гц)")
                .setChecked(KiwigramPerformanceManager.isForceHighRefreshRate()));
        items.add(UItem.asCheck(ID_AUTO_POWER_SAVE, "Авто-экономия энергии")
                .setChecked(KiwigramPerformanceManager.isAutoPowerSaveEnabled()));
        items.add(UItem.asShadow("Авто-экономия автоматически ставит на паузу погоду, бегающих киви и motion blur при включённом энергосбережении или заряде ниже 15%."));

        items.add(UItem.asHeader("Память и кэш"));
        long kiwiCacheBytes = KiwigramPerformanceManager.getKiwigramCacheSizeBytes();
        items.add(UItem.asButton(ID_CLEAR_KIWI_CACHE, "Очистить кэш Kiwigram",
                KiwigramPerformanceManager.formatBytes(kiwiCacheBytes)));
        items.add(UItem.asButton(ID_TELEGRAM_STORAGE, "Использование памяти Telegram"));
        items.add(UItem.asShadow("Очищает кэш текстов песен, временные файлы обновлений и освобождает RAM без сброса ваших настроек."));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        Context ctx = getParentActivity();
        switch (item.id) {
            case ID_HIGH_HZ: {
                boolean next = !KiwigramPerformanceManager.isForceHighRefreshRate();
                KiwigramPerformanceManager.setForceHighRefreshRate(next, getParentActivity());
                refresh();
                if (ctx != null) {
                    int maxHz = KiwigramPerformanceManager.getMaxSupportedRefreshRate(getParentActivity());
                    Toast.makeText(ctx, next ? ("Установлено " + maxHz + " Гц") : "Частота экрана: системная", Toast.LENGTH_SHORT).show();
                }
                break;
            }
            case ID_AUTO_POWER_SAVE: {
                boolean next = !KiwigramPerformanceManager.isAutoPowerSaveEnabled();
                KiwigramPerformanceManager.setAutoPowerSaveEnabled(next);
                refresh();
                break;
            }
            case ID_CLEAR_KIWI_CACHE: {
                long freed = KiwigramPerformanceManager.clearKiwigramCache();
                refresh();
                if (ctx != null) {
                    Toast.makeText(ctx, "Кэш очищен (" + KiwigramPerformanceManager.formatBytes(freed) + ")", Toast.LENGTH_SHORT).show();
                }
                break;
            }
            case ID_TELEGRAM_STORAGE:
                presentFragment(new CacheControlActivity());
                break;
        }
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
