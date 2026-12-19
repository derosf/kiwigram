package org.telegram.ui;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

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
 * Kiwigram Appearance -> "Другое" tab.
 */
public class KiwigramAppearanceOtherActivity extends BaseFragment {

    private static final int ID_CENTER_TITLE = 1;
    private static final int ID_HIDE_DIVIDERS = 2;
    private static final int ID_HIDE_TAIL = 3;
    private static final int ID_RESET_ALL = 4;

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Другое");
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
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader("Интерфейс Material 3"));
        items.add(UItem.asCheck(ID_CENTER_TITLE, "Центрировать заголовки").setChecked(KiwigramThemeConfig.isCenterTitle()));
        items.add(UItem.asCheck(ID_HIDE_DIVIDERS, "Убрать разделители и промежутки").setChecked(KiwigramThemeConfig.isHideDividers()));
        items.add(UItem.asCheck(ID_HIDE_TAIL, "Убрать хвостик у сообщений").setChecked(KiwigramThemeConfig.isHideMessageTail()));
        items.add(UItem.asShadow("При отключении разделителей пропадают и линии, и промежутки между пунктами настроек."));

        items.add(UItem.asHeader("Сброс"));
        items.add(UItem.asButton(ID_RESET_ALL, "Сбросить все настройки оформления"));
        items.add(UItem.asShadow("Вернёт палитру Material You и параметры интерфейса к стандартным."));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_CENTER_TITLE:
                KiwigramThemeConfig.setCenterTitle(!KiwigramThemeConfig.isCenterTitle());
                refresh();
                break;
            case ID_HIDE_DIVIDERS:
                KiwigramThemeConfig.setHideDividers(!KiwigramThemeConfig.isHideDividers());
                refresh();
                break;
            case ID_HIDE_TAIL:
                KiwigramThemeConfig.setHideMessageTail(!KiwigramThemeConfig.isHideMessageTail());
                refresh();
                break;
            case ID_RESET_ALL:
                KiwigramThemeConfig.resetAll();
                refresh();
                if (getParentActivity() != null) {
                    Toast.makeText(getParentActivity(), "Настройки оформления сброшены", Toast.LENGTH_SHORT).show();
                }
                break;
        }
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
