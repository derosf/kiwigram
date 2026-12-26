package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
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
import java.util.Locale;

/**
 * Kiwigram flexible Auto-Responder configuration screen (clear Russian labels, no jargon).
 */
public class KiwigramAutoReplyActivity extends BaseFragment {

    private static final int ID_ENABLED = 1;
    private static final int ID_TEXT = 2;
    private static final int ID_TEMPLATES = 3;
    private static final int ID_TARGET = 4;
    private static final int ID_COOLDOWN = 5;
    private static final int ID_DELAY = 6;
    private static final int ID_SCHEDULE_TOGGLE = 7;
    private static final int ID_SCHEDULE_HOURS = 8;
    private static final int ID_KEYWORDS = 9;
    private static final int ID_EXCLUDED = 10;
    private static final int ID_IGNORE_BOTS = 11;
    private static final int ID_REPLY_TO_MSG = 12;
    private static final int ID_MARK_READ = 13;
    private static final int ID_RESET_COOLDOWN = 14;

    private static final String[] QUICK_TEMPLATES = new String[]{
            "Привет! Сейчас занят, отвечу позже 🥝",
            "На учёбе / на работе, напишу как освобожусь",
            "Сейчас за рулём, отвечу чуть позже",
            "Сплю, отвечу утром 🌙"
    };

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
        org.telegram.ui.ActionBar.ThemeBind.backgroundColor(root, Theme.key_windowBackgroundGray);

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
        items.add(UItem.asShadow("Отправлено автоответов: " + KiwigramAutoReply.getSentCount()));

        items.add(UItem.asHeader("Сообщение"));
        items.add(UItem.asButton(ID_TEXT, "Текст ответа", KiwigramAutoReply.getReplyText()));
        items.add(UItem.asButton(ID_TEMPLATES, "Быстрые шаблоны"));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Кому и когда отвечать"));
        items.add(UItem.asButton(ID_TARGET, "Кому отвечать", KiwigramAutoReply.getTargetModeName()));
        items.add(UItem.asButton(ID_COOLDOWN, "Повторный ответ не чаще", KiwigramAutoReply.getCooldownName()));
        items.add(UItem.asButton(ID_DELAY, "Задержка перед отправкой", KiwigramAutoReply.getDelayName()));
        items.add(UItem.asCheck(ID_SCHEDULE_TOGGLE, "Работать по расписанию").setChecked(KiwigramAutoReply.isScheduleEnabled()));
        if (KiwigramAutoReply.isScheduleEnabled()) {
            items.add(UItem.asButton(ID_SCHEDULE_HOURS, "Часы работы", KiwigramAutoReply.getScheduleSummary()));
        }
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Фильтры и поведение"));
        items.add(UItem.asButton(ID_KEYWORDS, "Только по словам", KiwigramAutoReply.getKeywordsSummary()));
        items.add(UItem.asButton(ID_EXCLUDED, "Исключения (@логин)", KiwigramAutoReply.getExcludedSummary()));
        items.add(UItem.asCheck(ID_IGNORE_BOTS, "Не отвечать ботам").setChecked(KiwigramAutoReply.isIgnoreBots()));
        items.add(UItem.asCheck(ID_REPLY_TO_MSG, "Отвечать с цитатой сообщения").setChecked(KiwigramAutoReply.isReplyToMessage()));
        items.add(UItem.asCheck(ID_MARK_READ, "Помечать прочитанным").setChecked(KiwigramAutoReply.isMarkAsRead()));
        items.add(UItem.asShadow("Если указать слова через запятую, автоответчик сработает только когда в сообщении встретится одно из них."));

        items.add(UItem.asButton(ID_RESET_COOLDOWN, "Сбросить паузы и счётчик"));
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
                showEditTextDialog("Текст ответа", KiwigramAutoReply.getReplyText(), "Введите текст автоответа...", val -> {
                    KiwigramAutoReply.setReplyText(val);
                    refresh();
                });
                break;
            case ID_TEMPLATES:
                showTemplatesPicker();
                break;
            case ID_TARGET:
                showTargetPicker();
                break;
            case ID_COOLDOWN:
                showCooldownPicker();
                break;
            case ID_DELAY:
                showDelayPicker();
                break;
            case ID_SCHEDULE_TOGGLE:
                KiwigramAutoReply.setScheduleEnabled(!KiwigramAutoReply.isScheduleEnabled());
                refresh();
                break;
            case ID_SCHEDULE_HOURS:
                showSchedulePicker();
                break;
            case ID_KEYWORDS:
                showEditTextDialog(
                        "Фильтр по словам",
                        KiwigramAutoReply.getKeywords(),
                        "Например: привет, срочно, цена (пусто — отвечать на всё)",
                        val -> {
                            KiwigramAutoReply.setKeywords(val);
                            refresh();
                        }
                );
                break;
            case ID_EXCLUDED:
                showEditTextDialog(
                        "Исключения",
                        KiwigramAutoReply.getExcludedUsers(),
                        "Например: @friend1, @mom (им автоответчик не напишет)",
                        val -> {
                            KiwigramAutoReply.setExcludedUsers(val);
                            refresh();
                        }
                );
                break;
            case ID_IGNORE_BOTS:
                KiwigramAutoReply.setIgnoreBots(!KiwigramAutoReply.isIgnoreBots());
                refresh();
                break;
            case ID_REPLY_TO_MSG:
                KiwigramAutoReply.setReplyToMessage(!KiwigramAutoReply.isReplyToMessage());
                refresh();
                break;
            case ID_MARK_READ:
                KiwigramAutoReply.setMarkAsRead(!KiwigramAutoReply.isMarkAsRead());
                refresh();
                break;
            case ID_RESET_COOLDOWN:
                KiwigramAutoReply.resetStats();
                refresh();
                if (ctx != null) {
                    Toast.makeText(ctx, "Паузы и счётчик сброшены", Toast.LENGTH_SHORT).show();
                }
                break;
        }
    }

    private interface TextCallback {
        void onSave(String value);
    }

    private void showEditTextDialog(String title, String initial, String hint, TextCallback callback) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(8));

        EditText et = new EditText(ctx);
        et.setText(initial == null ? "" : initial);
        et.setSelection(et.getText().length());
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        et.setHint(hint);
        et.setMinLines(2);
        et.setMaxLines(6);
        box.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle(title);
        b.setView(box);
        b.setPositiveButton("Сохранить", (d, w) -> callback.onSave(et.getText().toString()));
        b.setNeutralButton("Очистить", (d, w) -> callback.onSave(""));
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showTemplatesPicker() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Быстрые шаблоны");
        b.setItems(QUICK_TEMPLATES, (d, which) -> {
            KiwigramAutoReply.setReplyText(QUICK_TEMPLATES[which]);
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
                "Только незнакомым (не из контактов)",
                "Личным и в группах при упоминании"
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
        String[] labels = new String[]{"1 минута", "5 минут", "10 минут", "30 минут", "1 час", "6 часов", "24 часа"};
        int[] mins = new int[]{1, 5, 10, 30, 60, 360, 1440};
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Повторный ответ не чаще");
        b.setItems(labels, (d, which) -> {
            KiwigramAutoReply.setCooldownMinutes(mins[which]);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showDelayPicker() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        String[] labels = new String[]{"Сразу (0 сек)", "2 секунды", "5 секунд", "10 секунд", "30 секунд"};
        int[] secs = new int[]{0, 2, 5, 10, 30};
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Задержка перед отправкой");
        b.setItems(labels, (d, which) -> {
            KiwigramAutoReply.setDelaySeconds(secs[which]);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showSchedulePicker() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        String[] presets = new String[]{
                "Ночь: 23:00 — 08:00",
                "Учёба / работа: 09:00 — 18:00",
                "Вечер: 19:00 — 23:00",
                "Утро: 08:00 — 13:00",
                "Задать свои часы..."
        };
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Часы работы автоответчика");
        b.setItems(presets, (d, which) -> {
            switch (which) {
                case 0:
                    KiwigramAutoReply.setScheduleHours(23, 8);
                    refresh();
                    break;
                case 1:
                    KiwigramAutoReply.setScheduleHours(9, 18);
                    refresh();
                    break;
                case 2:
                    KiwigramAutoReply.setScheduleHours(19, 23);
                    refresh();
                    break;
                case 3:
                    KiwigramAutoReply.setScheduleHours(8, 13);
                    refresh();
                    break;
                case 4:
                    showCustomHoursDialog();
                    break;
            }
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showCustomHoursDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(20), dp(14), dp(20), dp(8));

        final int[] hours = new int[]{KiwigramAutoReply.getScheduleStartHour(), KiwigramAutoReply.getScheduleEndHour()};

        android.widget.NumberPicker startPicker = new android.widget.NumberPicker(ctx);
        startPicker.setMinValue(0);
        startPicker.setMaxValue(23);
        startPicker.setValue(hours[0]);
        startPicker.setFormatter(v -> String.format(Locale.US, "%02d:00", v));
        startPicker.setOnValueChangedListener((p, o, n) -> hours[0] = n);

        TextView dash = new TextView(ctx);
        dash.setText(" — ");
        dash.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        dash.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));

        android.widget.NumberPicker endPicker = new android.widget.NumberPicker(ctx);
        endPicker.setMinValue(0);
        endPicker.setMaxValue(23);
        endPicker.setValue(hours[1]);
        endPicker.setFormatter(v -> String.format(Locale.US, "%02d:00", v));
        endPicker.setOnValueChangedListener((p, o, n) -> hours[1] = n);

        root.addView(startPicker, LayoutHelper.createLinear(100, 150));
        root.addView(dash, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 8, 0, 8, 0));
        root.addView(endPicker, LayoutHelper.createLinear(100, 150));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Свои часы работы");
        b.setView(root);
        b.setPositiveButton("Сохранить", (d, w) -> {
            KiwigramAutoReply.setScheduleHours(hours[0], hours[1]);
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
