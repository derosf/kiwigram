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
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;
import java.util.Locale;

/**
 * Kiwigram "Функции" screen: all non-appearance features cleanly grouped:
 * - Ускорение загрузки и выгрузки
 * - Удалённые сообщения
 * - Автоответчик и быстрые ответы
 * - Голосовые и видео (скорость, автовоспроизведение, перемотка)
 * - Локальный Telegram Premium
 */
public class KiwigramFeaturesActivity extends BaseFragment {

    private static final int ID_SPEED_BOOST = 1;
    private static final int ID_SAVE_DELETED = 2;
    private static final int ID_CLEAR_DELETED = 3;
    private static final int ID_AUTO_REPLY = 4;
    private static final int ID_QUICK_REPLIES = 5;
    private static final int ID_VOICE_SPEED = 6;
    private static final int ID_DISABLE_VOICE_AUTOPLAY = 7;
    private static final int ID_VIDEO_SEEK = 8;
    private static final int ID_LOCAL_PREMIUM = 9;
    private static final int ID_LINK_CLEANER = 10;
    private static final int ID_CHANNEL_FILTER = 11;
    private static final int ID_CHANNEL_FILTER_WORDS = 12;
    private static final int ID_MOTION_CUES = 13;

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

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (KiwigramFeaturesConfig.isOneHandedMode()) {
            items.add(UItem.asSpace(dp(72)));
        }

        items.add(UItem.asHeader("Умные инструменты Kiwigram"));
        items.add(UItem.asCheck(ID_MOTION_CUES, "Антиукачивание в транспорте").setChecked(KiwigramThemeConfig.isMotionCuesEnabled()));
        items.add(UItem.asCheck(ID_LINK_CLEANER, "Очистка ссылок от трекинга").setChecked(org.telegram.messenger.KiwigramSmartTools.isLinkCleanerEnabled()));
        items.add(UItem.asCheck(ID_CHANNEL_FILTER, "Фильтр рекламы и спойлеров в каналах").setChecked(org.telegram.messenger.KiwigramSmartTools.isChannelFilterEnabled()));
        if (org.telegram.messenger.KiwigramSmartTools.isChannelFilterEnabled()) {
            String rawW = org.telegram.messenger.KiwigramSmartTools.getFilterKeywordsRaw();
            items.add(UItem.asButton(ID_CHANNEL_FILTER_WORDS, "Стоп-слова фильтра", rawW.length() > 26 ? rawW.substring(0, 26) + "…" : rawW));
        }
        items.add(UItem.asShadow("Антиукачивание показывает мягкие точки по краям экрана, реагирующие на движение транспорта. Команды в чатах: .fix текст, .coin, .roll, .8ball. Личная заметка — в меню ⋮ чата."));

        items.add(UItem.asHeader("Сеть и файлы"));
        items.add(UItem.asButton(ID_SPEED_BOOST, "Ускорение загрузки и выгрузки", KiwigramFeaturesConfig.getSpeedBoostName()));
        items.add(UItem.asShadow("Увеличивает размер чанков и число одновременных потоков при скачивании и отправке медиафайлов."));

        items.add(UItem.asHeader("Удалённые сообщения"));
        items.add(UItem.asCheck(ID_SAVE_DELETED, "Сохранять удалённые сообщения").setChecked(KiwigramDeletedMessages.isSaveDeletedMessages()));
        items.add(UItem.asButton(ID_CLEAR_DELETED, "Очистить сохранённые пометки", String.valueOf(KiwigramDeletedMessages.getSavedCount())));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Автоответчик и шаблоны"));
        items.add(UItem.asButton(ID_AUTO_REPLY, "Настройка автоответчика", KiwigramAutoReply.isEnabled() ? "Включён" : "Выключен"));
        items.add(UItem.asButton(ID_QUICK_REPLIES, "Быстрые ответы для чатов", KiwigramFeaturesConfig.getQuickReplies().size() + " шт."));
        items.add(UItem.asShadow("Быстрые ответы доступны прямо в меню любого чата — вставка и отправка в одно нажатие."));

        items.add(UItem.asHeader("Голосовые и видео"));
        items.add(UItem.asButton(ID_VOICE_SPEED, "Скорость голосовых и кружков", String.format(Locale.US, "%.1fx", KiwigramFeaturesConfig.getVoiceSpeed())));
        items.add(UItem.asCheck(ID_DISABLE_VOICE_AUTOPLAY, "Не включать следующее голосовое само").setChecked(KiwigramFeaturesConfig.isDisableNextVoiceAutoplay()));
        items.add(UItem.asButton(ID_VIDEO_SEEK, "Перемотка видео двойным тапом", KiwigramFeaturesConfig.getVideoSeekSeconds() + " сек"));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Telegram Premium"));
        items.add(UItem.asCheck(ID_LOCAL_PREMIUM, "Локальный Premium").setChecked(KiwigramThemeConfig.isLocalPremium()));
        items.add(UItem.asShadow("Открывает клиентские возможности оформления на этом устройстве (иконки, интерфейс и др.). Официальная реклама и серверные ограничения Telegram не затрагиваются."));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        Context ctx = getParentActivity();
        switch (item.id) {
            case ID_MOTION_CUES:
                boolean mc = !KiwigramThemeConfig.isMotionCuesEnabled();
                KiwigramThemeConfig.setMotionCuesEnabled(mc);
                refresh();
                if (ctx != null) Toast.makeText(ctx, mc ? "Антиукачивание включено" : "Антиукачивание выключено", Toast.LENGTH_SHORT).show();
                break;
            case ID_LINK_CLEANER:
                org.telegram.messenger.KiwigramSmartTools.setLinkCleanerEnabled(!org.telegram.messenger.KiwigramSmartTools.isLinkCleanerEnabled());
                refresh();
                break;
            case ID_CHANNEL_FILTER:
                org.telegram.messenger.KiwigramSmartTools.setChannelFilterEnabled(!org.telegram.messenger.KiwigramSmartTools.isChannelFilterEnabled());
                refresh();
                break;
            case ID_CHANNEL_FILTER_WORDS:
                showChannelFilterWordsDialog();
                break;
            case ID_SPEED_BOOST:
                showSpeedBoostPicker();
                break;
            case ID_SAVE_DELETED:
                boolean next = !KiwigramDeletedMessages.isSaveDeletedMessages();
                KiwigramDeletedMessages.setSaveDeletedMessages(next);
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
            case ID_VOICE_SPEED:
                showVoiceSpeedPicker();
                break;
            case ID_DISABLE_VOICE_AUTOPLAY:
                KiwigramFeaturesConfig.setDisableNextVoiceAutoplay(!KiwigramFeaturesConfig.isDisableNextVoiceAutoplay());
                refresh();
                break;
            case ID_VIDEO_SEEK:
                showVideoSeekPicker();
                break;
            case ID_LOCAL_PREMIUM:
                boolean lp = !KiwigramThemeConfig.isLocalPremium();
                KiwigramThemeConfig.setLocalPremium(lp);
                refresh();
                if (ctx != null) Toast.makeText(ctx, lp ? "Локальный Premium включён" : "Локальный Premium выключен", Toast.LENGTH_SHORT).show();
                break;
        }
    }

    private void showSpeedBoostPicker() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        String[] labels = new String[]{
                "Стандарт (как в Telegram)",
                "Быстрая (x2 — 512 КБ, 8 потоков)",
                "Максимальная (Турбо — 512 КБ, до 16 потоков)"
        };
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Ускорение загрузки и выгрузки");
        b.setItems(labels, (d, which) -> {
            KiwigramFeaturesConfig.setSpeedBoostMode(which);
            refresh();
            Toast.makeText(ctx, "Режим скорости: " + KiwigramFeaturesConfig.getSpeedBoostName(), Toast.LENGTH_SHORT).show();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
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

    private void showVoiceSpeedPicker() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        String[] labels = new String[]{"0.5x", "0.8x", "1.0x (обычная)", "1.5x", "2.0x", "2.5x", "3.0x"};
        float[] speeds = new float[]{0.5f, 0.8f, 1.0f, 1.5f, 2.0f, 2.5f, 3.0f};
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Скорость голосовых и кружков");
        b.setItems(labels, (d, which) -> {
            KiwigramFeaturesConfig.setVoiceSpeed(speeds[which]);
            org.telegram.messenger.MediaController.getInstance().setPlaybackSpeed(false, speeds[which]);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showVideoSeekPicker() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        String[] labels = new String[]{"5 секунд", "10 секунд", "15 секунд", "30 секунд"};
        int[] secs = new int[]{5, 10, 15, 30};
        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Перемотка двойным тапом");
        b.setItems(labels, (d, which) -> {
            KiwigramFeaturesConfig.setVideoSeekSeconds(secs[which]);
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
    }

    private void showChannelFilterWordsDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(8));

        EditText et = new EditText(ctx);
        et.setText(org.telegram.messenger.KiwigramSmartTools.getFilterKeywordsRaw());
        et.setHint("Слова через запятую: erid, реклама, промокод");
        et.setMinLines(2);
        et.setMaxLines(5);
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        box.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Стоп-слова фильтра каналов");
        b.setView(box);
        b.setPositiveButton("Сохранить", (d, w) -> {
            org.telegram.messenger.KiwigramSmartTools.setFilterKeywordsRaw(et.getText().toString());
            refresh();
            Toast.makeText(ctx, "Список стоп-слов обновлён", Toast.LENGTH_SHORT).show();
        });
        b.setNeutralButton("Стандарт", (d, w) -> {
            org.telegram.messenger.KiwigramSmartTools.setFilterKeywordsRaw("erid, реклама, промокод, #реклама");
            refresh();
        });
        b.setNegativeButton("Отмена", null);
        showDialog(b.create());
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
