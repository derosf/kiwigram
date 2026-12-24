package org.telegram.ui;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.telegram.messenger.KiwigramAutoReply;
import org.telegram.messenger.KiwigramDeletedMessages;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Kiwigram "Функции" screen: all non-appearance features in one clean place
 * (Deleted messages saving, Auto-responder, etc.).
 */
public class KiwigramFeaturesActivity extends BaseFragment {

    private static final int ID_SAVE_DELETED = 1;
    private static final int ID_CLEAR_DELETED = 2;
    private static final int ID_AUTO_REPLY = 3;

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
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        androidx.recyclerview.widget.DefaultItemAnimator anim = new androidx.recyclerview.widget.DefaultItemAnimator();
        anim.setSupportsChangeAnimations(false);
        anim.setAddDuration(240);
        anim.setRemoveDuration(200);
        anim.setMoveDuration(240);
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
        items.add(UItem.asHeader("Удалённые сообщения"));
        items.add(UItem.asCheck(ID_SAVE_DELETED, "Сохранять удалённые сообщения").setChecked(KiwigramDeletedMessages.isSaveDeletedMessages()));
        items.add(UItem.asButton(ID_CLEAR_DELETED, "Очистить сохранённые пометки", String.valueOf(KiwigramDeletedMessages.getSavedCount())));
        items.add(UItem.asShadow("Удалённые собеседником сообщения останутся в чате с пометкой об удалении."));

        items.add(UItem.asHeader("Автоответчик"));
        items.add(UItem.asButton(ID_AUTO_REPLY, "Настройка автоответчика", KiwigramAutoReply.isEnabled() ? "Включён" : "Выключен"));
        items.add(UItem.asShadow("Автоматически отправляет ваш ответ на входящие сообщения, когда вы заняты."));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        Context ctx = getParentActivity();
        switch (item.id) {
            case ID_SAVE_DELETED:
                boolean next = !KiwigramDeletedMessages.isSaveDeletedMessages();
                KiwigramDeletedMessages.setSaveDeletedMessages(next);
                refresh();
                if (ctx != null) {
                    Toast.makeText(ctx, next ? "Сохранение удалённых включено" : "Сохранение удалённых выключено", Toast.LENGTH_SHORT).show();
                }
                break;
            case ID_CLEAR_DELETED:
                KiwigramDeletedMessages.clearHistory();
                refresh();
                if (ctx != null) {
                    Toast.makeText(ctx, "Список пометок очищен", Toast.LENGTH_SHORT).show();
                }
                break;
            case ID_AUTO_REPLY:
                presentFragment(new KiwigramAutoReplyActivity());
                break;
        }
    }

    private void refresh() {
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
            listView.invalidateItemDecorations();
        }
    }
}
