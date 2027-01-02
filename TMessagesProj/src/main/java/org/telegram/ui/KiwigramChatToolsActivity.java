package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.telegram.messenger.KiwigramAutoReply;
import org.telegram.messenger.KiwigramDeletedMessages;
import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Features -> "Чаты и автоматизация".
 * Deleted messages saver, auto-reply, and quick replies.
 */
public class KiwigramChatToolsActivity extends BaseFragment {

    private static final int ID_SAVE_DELETED = 1;
    private static final int ID_CLEAR_DELETED = 2;
    private static final int ID_AUTO_REPLY = 3;
    private static final int ID_QUICK_REPLIES = 4;

    private UniversalRecyclerView listView;

    public static String getSummary() {
        ArrayList<String> parts = new ArrayList<>();
        if (KiwigramDeletedMessages.isSaveDeletedMessages()) parts.add("Удалённые");
        if (KiwigramAutoReply.isEnabled()) parts.add("Автоответ");
        int qCount = KiwigramFeaturesConfig.getQuickReplies().size();
        if (parts.isEmpty()) {
            return qCount > 0 ? ("Шаблоны: " + qCount) : "Выкл";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) sb.append(" • ");
            sb.append(parts.get(i));
        }
        return sb.toString();
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Чаты и автоматизация");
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
        items.add(UItem.asHeader("Удалённые сообщения"));
        items.add(UItem.asCheck(ID_SAVE_DELETED, "Сохранять удалённые сообщения").setChecked(KiwigramDeletedMessages.isSaveDeletedMessages()));
        items.add(UItem.asButton(ID_CLEAR_DELETED, "Очистить сохранённые пометки", String.valueOf(KiwigramDeletedMessages.getSavedCount())));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Автоответчик и шаблоны"));
        items.add(UItem.asButton(ID_AUTO_REPLY, "Настройка автоответчика", KiwigramAutoReply.isEnabled() ? "Включён" : "Выключен"));
        items.add(UItem.asButton(ID_QUICK_REPLIES, "Быстрые ответы для чатов", KiwigramFeaturesConfig.getQuickReplies().size() + " шт."));
        items.add(UItem.asShadow("Быстрые ответы и личная заметка доступны в меню ⋮ любого чата. Команды в поле ввода: .fix текст, .coin, .roll, .8ball."));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        Context ctx = getParentActivity();
        switch (item.id) {
            case ID_SAVE_DELETED:
                KiwigramDeletedMessages.setSaveDeletedMessages(!KiwigramDeletedMessages.isSaveDeletedMessages());
                refresh();
                break;
            case ID_CLEAR_DELETED:
                KiwigramDeletedMessages.clearHistory();
                refresh();
                if (ctx != null) Toast.makeText(ctx, "Список пометок очищен", Toast.LENGTH_SHORT).show();
                break;
            case ID_AUTO_REPLY:
                presentFragment(new KiwigramAutoReplyActivity());
                break;
            case ID_QUICK_REPLIES:
                showQuickRepliesEditor();
                break;
        }
    }

    private void showQuickRepliesEditor() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(8));

        EditText et = new EditText(ctx);
        et.setText(KiwigramFeaturesConfig.getQuickRepliesRaw());
        et.setHint("Каждая фраза с новой строки...");
        et.setMinLines(4);
        et.setMaxLines(10);
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        box.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Быстрые ответы (по одному в строке)");
        b.setView(box);
        b.setPositiveButton("Сохранить", (d, w) -> {
            KiwigramFeaturesConfig.setQuickRepliesRaw(et.getText().toString());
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
