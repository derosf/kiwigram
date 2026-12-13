package org.telegram.ui;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Kiwigram Settings hub: opens Appearance (colors/wallpaper/bubbles),
 * Channel Feed, and displays the permanent Kiwigram badge info.
 */
public class KiwigramSettingsActivity extends BaseFragment {

    private static final int ID_APPEARANCE = 1;
    private static final int ID_CHANNEL_FEED = 2;
    private static final int ID_BADGES_INFO = 3;
    private static final int ID_PLUGINS = 4;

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
        items.add(UItem.asButton(ID_APPEARANCE, "Внешний вид", "AMOLED чёрная тема, цвета, обои, пузырьки"));
        items.add(UItem.asButton(ID_CHANNEL_FEED, "Лента каналов", "Все посты каналов в одной вкладке"));
        items.add(UItem.asButton(ID_PLUGINS, "Плагины (.kiwi)", "Простой язык плагинов KiwiScript"));
        items.add(UItem.asShadow("Управляйте оформлением Kiwigram и читайте все каналы в одной ленте."));

        items.add(UItem.asHeader("Значки Kiwigram"));
        items.add(UItem.asButton(ID_BADGES_INFO, "Создатель Kiwigram", "@derosf"));
        items.add(UItem.asButton(ID_BADGES_INFO, "Официальные каналы", "@kiwigramoffical, @kiwigramtest"));
        items.add(UItem.asShadow("Значок в виде логотипа киви без фона автоматически подстраивается под ваш акцентный цвет и отображается везде."));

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
            case ID_PLUGINS:
                presentFragment(new KiwigramPluginsActivity());
                break;
        }
    }
}
