package org.telegram.ui;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Kiwigram Settings hub: opens Appearance (colors/wallpaper/bubbles),
 * Channel Feed, and toggles Kiwigram badges.
 */
public class KiwigramSettingsActivity extends BaseFragment {

    private static final int ID_APPEARANCE = 1;
    private static final int ID_CHANNEL_FEED = 2;
    private static final int ID_SHOW_BADGES = 3;

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Настройки Kiwigram");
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
        items.add(UItem.asHeader("Разделы Kiwigram"));
        items.add(UItem.asButton(ID_APPEARANCE, "Внешний вид", "Цвета, обои, пузырьки и текст"));
        items.add(UItem.asButton(ID_CHANNEL_FEED, "Лента каналов", "Все посты каналов в одной вкладке"));
        items.add(UItem.asShadow("Управляйте оформлением Kiwigram и читайте все каналы в одной ленте."));

        items.add(UItem.asHeader("Бейджики Kiwigram"));
        items.add(UItem.asCheck(ID_SHOW_BADGES, "Показывать бейджики Kiwigram").setChecked(KiwigramThemeConfig.isShowBadges()));
        items.add(UItem.asShadow("Создатель Kiwigram: @derosf — отмечается бейджиком в профиле и списке чатов."));

        items.add(UItem.asShadow("Kiwigram • Material You"));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_APPEARANCE:
                presentFragment(new KiwigramAppearanceActivity());
                break;
            case ID_CHANNEL_FEED:
                presentFragment(new KiwigramChannelFeedActivity());
                break;
            case ID_SHOW_BADGES:
                KiwigramThemeConfig.setShowBadges(!KiwigramThemeConfig.isShowBadges());
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                break;
        }
    }
}
