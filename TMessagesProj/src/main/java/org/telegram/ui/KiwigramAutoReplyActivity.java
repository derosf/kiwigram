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
 * Kiwigram Auto-Responder configuration screen.
 */
public class KiwigramAutoReplyActivity extends BaseFragment {

    private static final int ID_ENABLED = 1;
    private static final int ID_TEXT = 2;
    private static final int ID_TARGET = 3;
    private static final int ID_COOLDOWN = 4;
    private static final int ID_RESET_COOLDOWN = 5;

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Автоответчик");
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

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader("Работа автоответчика"));
        items.add(UItem.asCheck(ID_ENABLED, "Включить автоответчик").setChecked(KiwigramAutoReply.isEnabled()));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Параметры ответа"));
        items.add(UItem.asButton(ID_TEXT, "Текст ответа", KiwigramAutoReply.getReplyText()));
        items.add(UItem.asButton(ID_TARGET, "Кому отвечать", KiwigramAutoReply.getTargetModeName()));
        items.add(UItem.asButton(ID_COOLDOWN, "Повторный ответ не чаще", KiwigramAutoReply.getCooldownName()));
        items.add(UItem.asShadow(null));

        items.add(UItem.asButton(ID_RESET_COOLDOWN, "Сбросить паузы для всех чатов"));
        items.add(UItem.asShadow(null));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        Context ctx = getParentActivity();
        switch (item.id) {
            case ID_ENABLED:
                KiwigramAutoReply.setEnabled(!KiwigramAutoReply.isEnabled());
                refresh();
                break;
            case ID_TEXT:
                showEditTextDialog();
                break;
            case ID_TARGET:
                showTargetPicker();
                break;
            case ID_COOLDOWN:
                showCooldownPicker();
                break;
            case ID_RESET_COOLDOWN:
                KiwigramAutoReply.resetCooldowns();
                if (ctx != null) {
                    Toast.makeText(ctx, "Таймеры паузы сброшены", Toast.LENGTH_SHORT).show();
                }
                break;
        }
    }

    private void showEditTextDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(8));

        EditText et = new EditText(ctx);
        et.setText(KiwigramAutoReply.getReplyText());
        et.setSelection(et.getText().length());
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHint("Введите текст автоответа...");
        et.setMinLines(2);
        et.setMaxLines(6);
        box.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Текст автоответа");
        b.setView(box);
        b.setPositiveButton("Сохранить", (d, w) -> {
            KiwigramAutoReply.setReplyText(et.getText().toString());
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showTargetPicker() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        String[] options = new String[]{
                "Всем личным чатам",
                "Только контактам",
                "Только новым чатам (не контактам)"
        };
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Кому отвечать");
        b.setItems(options, (d, which) -> {
            KiwigramAutoReply.setTargetMode(which);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showCooldownPicker() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        String[] labels = new String[]{"1 минута", "5 минут", "10 минут", "30 минут", "1 час", "24 часа"};
        int[] mins = new int[]{1, 5, 10, 30, 60, 1440};
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Пауза одному собеседнику");
        b.setItems(labels, (d, which) -> {
            KiwigramAutoReply.setCooldownMinutes(mins[which]);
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
