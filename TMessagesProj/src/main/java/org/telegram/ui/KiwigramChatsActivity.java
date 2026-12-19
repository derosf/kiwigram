package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.KiwigramAutoReply;
import org.telegram.messenger.KiwigramDeletedMessages;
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
 * Kiwigram Chats settings hub:
 * Anti-Delete (save deleted messages), Auto-Responder, bubble glass/blur & tail toggle.
 */
public class KiwigramChatsActivity extends BaseFragment {

    private static final int ID_SAVE_DELETED = 1;
    private static final int ID_CLEAR_DELETED = 2;
    private static final int ID_AUTO_REPLY = 3;
    private static final int ID_MSG_BLUR = 4;
    private static final int ID_MSG_TRANSPARENCY = 5;
    private static final int ID_HIDE_TAIL = 6;

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Чаты");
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

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader("Удалённые сообщения"));
        items.add(UItem.asCheck(ID_SAVE_DELETED, "Сохранять удалённые сообщения").setChecked(KiwigramDeletedMessages.isSaveDeletedMessages()));
        items.add(UItem.asButton(ID_CLEAR_DELETED, "Очистить список пометок", "Сохранено: " + KiwigramDeletedMessages.getSavedCount()));
        items.add(UItem.asShadow("Если собеседник или админ удалит сообщение, оно останется в переписке с пометкой «удалено» возле времени."));

        items.add(UItem.asHeader("Автоматизация"));
        String autoReplyStatus = KiwigramAutoReply.isEnabled()
                ? "Включён • " + KiwigramAutoReply.getTargetModeName()
                : "Выключен";
        items.add(UItem.asButton(ID_AUTO_REPLY, "Автоответчик", autoReplyStatus));
        items.add(UItem.asShadow("Автоматические ответы в личных чатах по вашим правилам. Лента каналов доступна в меню (⋮) на главном экране."));

        items.add(UItem.asHeader("Сообщения и пузырьки"));
        items.add(UItem.asButton(ID_MSG_BLUR, "Блюр / Liquid Glass сообщений", KiwigramThemeConfig.getMessagesBlurModeName()));
        items.add(UItem.asButton(ID_MSG_TRANSPARENCY, "Прозрачность сообщений", KiwigramThemeConfig.getMessageTransparency() + "%"));
        items.add(UItem.asCheck(ID_HIDE_TAIL, "Убрать хвостик у сообщений").setChecked(KiwigramThemeConfig.isHideMessageTail()));
        items.add(UItem.asShadow("Liquid Glass добавляет стеклянный блик, полупрозрачность и световую рамку каждому пузырьку сообщений."));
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
            case ID_MSG_BLUR:
                showMsgBlurDialog();
                break;
            case ID_MSG_TRANSPARENCY:
                showMsgTransparencyDialog();
                break;
            case ID_HIDE_TAIL:
                KiwigramThemeConfig.setHideMessageTail(!KiwigramThemeConfig.isHideMessageTail());
                refresh();
                break;
        }
    }

    private void showMsgBlurDialog() {
        Context context = getParentActivity();
        if (context == null) return;
        String[] options = new String[]{
                "Без блюра (Google)",
                "Блюр",
                "Liquid Glass"
        };
        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle("Блюр / Liquid Glass сообщений");
        b.setItems(options, (d, which) -> {
            KiwigramThemeConfig.setMessagesBlurMode(which);
            refresh();
            Toast.makeText(context, "Сообщения: " + options[which], Toast.LENGTH_SHORT).show();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showMsgTransparencyDialog() {
        Context context = getParentActivity();
        if (context == null) return;

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(8));

        final int[] value = new int[]{KiwigramThemeConfig.getMessageTransparency()};

        TextView label = new TextView(context);
        label.setText("Прозрачность сообщений: " + value[0] + "%");
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        SeekBar seekBar = new SeekBar(context);
        seekBar.setMax(85);
        seekBar.setProgress(value[0]);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                value[0] = progress;
                label.setText("Прозрачность сообщений: " + progress + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        root.addView(seekBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        AlertDialog.Builder b = new AlertDialog.Builder(context);
        b.setTitle("Прозрачность сообщений");
        b.setView(root);
        b.setPositiveButton("Применить", (d, w) -> {
            KiwigramThemeConfig.setMessageTransparency(value[0]);
            refresh();
        });
        b.setNeutralButton("0%", (d, w) -> {
            KiwigramThemeConfig.setMessageTransparency(0);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void refresh() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }
}
