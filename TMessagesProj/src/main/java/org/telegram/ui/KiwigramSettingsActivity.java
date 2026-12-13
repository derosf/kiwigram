package org.telegram.ui;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.messenger.MessagesController;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Kiwigram Settings hub: Appearance, KiwiScript Plugins,
 * and clickable Creator (@derosf) & Official Channel (@kiwigramoffical).
 */
public class KiwigramSettingsActivity extends BaseFragment {

    private static final int ID_APPEARANCE = 1;
    private static final int ID_PLUGINS = 2;
    private static final int ID_CREATOR = 3;
    private static final int ID_CHANNEL = 4;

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
        items.add(UItem.asButton(ID_APPEARANCE, "Внешний вид", "AMOLED тема, цвета, обои, конфиги .kiwi"));
        items.add(UItem.asButton(ID_PLUGINS, "Плагины (.kiwi)", "Простой язык плагинов KiwiScript"));
        items.add(UItem.asShadow("Лента каналов перенесена в меню (⋮) на главном экране."));

        items.add(UItem.asHeader("О Kiwigram"));
        items.add(UItem.asButton(ID_CREATOR, "Создатель", "@derosf"));
        items.add(UItem.asButton(ID_CHANNEL, "Официальный канал", "@kiwigramoffical"));
        items.add(UItem.asShadow("Kiwigram • Material You"));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_APPEARANCE:
                presentFragment(new KiwigramAppearanceActivity());
                break;
            case ID_PLUGINS:
                presentFragment(new KiwigramPluginsActivity());
                break;
            case ID_CREATOR:
                MessagesController.getInstance(currentAccount).openByUserName("derosf", this, 0);
                break;
            case ID_CHANNEL:
                MessagesController.getInstance(currentAccount).openByUserName("kiwigramoffical", this, 0);
                break;
        }
    }
}
