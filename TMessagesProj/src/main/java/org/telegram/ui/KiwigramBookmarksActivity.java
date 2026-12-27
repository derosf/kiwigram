package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.KiwigramBookmarks;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * Displays all locally bookmarked messages across chats with 1-tap jump to message.
 */
public class KiwigramBookmarksActivity extends BaseFragment {

    private static final int MENU_CLEAR_ALL = 1;

    private UniversalRecyclerView listView;
    private List<KiwigramBookmarks.Bookmark> currentItems = new ArrayList<>();

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Закладки сообщений");
        actionBar.setAllowOverlayTitle(true);
        ActionBarMenu menu = actionBar.createMenu();
        menu.addItem(MENU_CLEAR_ALL, R.drawable.msg_delete);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == MENU_CLEAR_ALL) {
                    if (currentItems.isEmpty() || getParentActivity() == null) return;
                    new AlertDialog.Builder(getParentActivity())
                            .setTitle("Очистить закладки?")
                            .setMessage("Удалить все сохранённые закладки (" + currentItems.size() + ")?")
                            .setPositiveButton("Очистить", (d, w) -> {
                                KiwigramBookmarks.clearAll();
                                refresh();
                            })
                            .setNegativeButton("Отмена", null)
                            .show();
                }
            }
        });

        FrameLayout root = new FrameLayout(context);
        ThemeBind.backgroundColor(root, Theme.key_windowBackgroundGray);

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, this::onLongClick);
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

    private void refresh() {
        currentItems = KiwigramBookmarks.getAll();
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        currentItems = KiwigramBookmarks.getAll();
        if (currentItems.isEmpty()) {
            items.add(UItem.asHeader("Закладок пока нет"));
            items.add(UItem.asShadow("Нажмите на любое сообщение в чате и выберите «В закладки», чтобы быстро возвращаться к нему отсюда."));
            return;
        }
        items.add(UItem.asHeader("Сохранённые сообщения (" + currentItems.size() + ")"));
        for (int i = 0; i < currentItems.size(); i++) {
            KiwigramBookmarks.Bookmark b = currentItems.get(i);
            String title = b.chatTitle.isEmpty() ? ("Чат " + b.dialogId) : b.chatTitle;
            String sub = (b.senderName.isEmpty() ? "" : b.senderName + ": ") + b.snippet;
            items.add(UItem.asButton(1000 + i, title, sub));
        }
        items.add(UItem.asShadow("Нажмите — перейти к сообщению. Зажмите — удалить закладку."));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null || item.id < 1000) return;
        int idx = item.id - 1000;
        if (idx < 0 || idx >= currentItems.size()) return;
        KiwigramBookmarks.Bookmark b = currentItems.get(idx);
        Bundle args = new Bundle();
        if (DialogObject.isUserDialog(b.dialogId)) {
            args.putLong("user_id", b.dialogId);
        } else {
            args.putLong("chat_id", -b.dialogId);
        }
        args.putInt("message_id", b.messageId);
        presentFragment(new ChatActivity(args));
    }

    private boolean onLongClick(UItem item, View view, int position, float x, float y) {
        if (item == null || item.id < 1000 || getParentActivity() == null) return false;
        int idx = item.id - 1000;
        if (idx < 0 || idx >= currentItems.size()) return false;
        KiwigramBookmarks.Bookmark b = currentItems.get(idx);
        new AlertDialog.Builder(getParentActivity())
                .setTitle("Удалить закладку?")
                .setMessage(b.snippet)
                .setPositiveButton("Удалить", (d, w) -> {
                    KiwigramBookmarks.remove(b.dialogId, b.messageId);
                    refresh();
                    Toast.makeText(getParentActivity(), "Закладка удалена", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Отмена", null)
                .show();
        return true;
    }
}
