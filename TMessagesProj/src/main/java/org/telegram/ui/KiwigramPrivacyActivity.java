package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.telegram.messenger.KiwigramChatLock;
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
 * Kiwigram "Приватность и защита" hub:
 * - Призрачный режим (Ghost Mode: не читать сообщения, истории, скрыть набор и онлайн)
 * - Блокировка отдельных чатов по PIN
 * - Скрытие номера телефона, подтверждение стикеров/звонков, защита медиа с таймером
 * - Режим «Фокус» и анти-спам фильтр уведомлений по словам
 */
public class KiwigramPrivacyActivity extends BaseFragment {

    private static final int ID_GHOST_MASTER = 1;
    private static final int ID_GHOST_READ_MSG = 2;
    private static final int ID_GHOST_READ_STORIES = 3;
    private static final int ID_GHOST_TYPING = 4;
    private static final int ID_GHOST_OFFLINE = 5;
    private static final int ID_CHAT_LOCK_PIN = 6;
    private static final int ID_CHAT_LOCK_CLEAR = 7;
    private static final int ID_HIDE_PHONE = 8;
    private static final int ID_CONFIRM_STICKER = 9;
    private static final int ID_CONFIRM_CALL = 10;
    private static final int ID_STEALTH_SECRET = 11;
    private static final int ID_FOCUS_MODE = 12;
    private static final int ID_MUTED_WORDS = 13;

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Приватность и защита");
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

        items.add(UItem.asHeader("Призрачный режим"));
        items.add(UItem.asCheck(ID_GHOST_MASTER, "Включить призрачный режим").setChecked(KiwigramFeaturesConfig.isGhostMode()));
        if (KiwigramFeaturesConfig.isGhostMode()) {
            items.add(UItem.asCheck(ID_GHOST_READ_MSG, "Не помечать сообщения прочитанными").setChecked(KiwigramFeaturesConfig.isGhostDontReadMessagesRaw()));
            items.add(UItem.asCheck(ID_GHOST_READ_STORIES, "Не отмечать просмотр историй").setChecked(KiwigramFeaturesConfig.isGhostDontReadStoriesRaw()));
            items.add(UItem.asCheck(ID_GHOST_TYPING, "Скрывать «печатает...»").setChecked(KiwigramFeaturesConfig.isGhostHideTypingRaw()));
            items.add(UItem.asCheck(ID_GHOST_OFFLINE, "Не показывать статус «в сети»").setChecked(KiwigramFeaturesConfig.isGhostOfflineStatusRaw()));
        }
        items.add(UItem.asShadow("Позволяет читать сообщения и смотреть истории незаметно для собеседников."));

        items.add(UItem.asHeader("Блокировка отдельных чатов"));
        items.add(UItem.asButton(ID_CHAT_LOCK_PIN, KiwigramChatLock.hasPin() ? "Изменить PIN-код чатов" : "Установить PIN-код чатов",
                KiwigramChatLock.hasPin() ? "Задано" : "Выкл"));
        if (KiwigramChatLock.hasPin()) {
            items.add(UItem.asButton(ID_CHAT_LOCK_CLEAR, "Снять блокировку со всех чатов",
                    String.valueOf(KiwigramChatLock.getLockedCount())));
        }
        items.add(UItem.asShadow("Чтобы запаролить чат, зажмите его в списке чатов и нажмите «Заблокировать чат»."));

        items.add(UItem.asHeader("Защита и подтверждения"));
        items.add(UItem.asCheck(ID_HIDE_PHONE, "Скрывать номер телефона").setChecked(KiwigramFeaturesConfig.isHidePhoneNumber()));
        items.add(UItem.asCheck(ID_CONFIRM_STICKER, "Спрашивать перед отправкой стикера").setChecked(KiwigramFeaturesConfig.isConfirmSendSticker()));
        items.add(UItem.asCheck(ID_CONFIRM_CALL, "Спрашивать перед звонком").setChecked(KiwigramFeaturesConfig.isConfirmVoiceCall()));
        items.add(UItem.asCheck(ID_STEALTH_SECRET, "Не закрывать фото с таймером по тапу").setChecked(KiwigramFeaturesConfig.isStealthSecretMedia()));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Фокус и анти-спам уведомлений"));
        items.add(UItem.asCheck(ID_FOCUS_MODE, "Режим «Фокус» (скрыть счётчики каналов)").setChecked(KiwigramFeaturesConfig.isFocusMode()));
        String muted = KiwigramFeaturesConfig.getNotifMutedWords();
        items.add(UItem.asButton(ID_MUTED_WORDS, "Стоп-слова для уведомлений", muted.isEmpty() ? "Нет" : muted));
        items.add(UItem.asShadow("Уведомления с указанными словами (через запятую) не будут вас беспокоить."));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        Context ctx = getParentActivity();
        switch (item.id) {
            case ID_GHOST_MASTER:
                KiwigramFeaturesConfig.setGhostMode(!KiwigramFeaturesConfig.isGhostMode());
                refresh();
                break;
            case ID_GHOST_READ_MSG:
                KiwigramFeaturesConfig.setGhostDontReadMessages(!KiwigramFeaturesConfig.isGhostDontReadMessagesRaw());
                refresh();
                break;
            case ID_GHOST_READ_STORIES:
                KiwigramFeaturesConfig.setGhostDontReadStories(!KiwigramFeaturesConfig.isGhostDontReadStoriesRaw());
                refresh();
                break;
            case ID_GHOST_TYPING:
                KiwigramFeaturesConfig.setGhostHideTyping(!KiwigramFeaturesConfig.isGhostHideTypingRaw());
                refresh();
                break;
            case ID_GHOST_OFFLINE:
                KiwigramFeaturesConfig.setGhostOfflineStatus(!KiwigramFeaturesConfig.isGhostOfflineStatusRaw());
                refresh();
                break;
            case ID_CHAT_LOCK_PIN:
                KiwigramChatLock.promptSetPin(this, this::refresh);
                break;
            case ID_CHAT_LOCK_CLEAR:
                KiwigramChatLock.clearPinAndAllLocks();
                refresh();
                if (ctx != null) {
                    Toast.makeText(ctx, "Блокировка чатов снята", Toast.LENGTH_SHORT).show();
                }
                break;
            case ID_HIDE_PHONE:
                KiwigramFeaturesConfig.setHidePhoneNumber(!KiwigramFeaturesConfig.isHidePhoneNumber());
                refresh();
                break;
            case ID_CONFIRM_STICKER:
                KiwigramFeaturesConfig.setConfirmSendSticker(!KiwigramFeaturesConfig.isConfirmSendSticker());
                refresh();
                break;
            case ID_CONFIRM_CALL:
                KiwigramFeaturesConfig.setConfirmVoiceCall(!KiwigramFeaturesConfig.isConfirmVoiceCall());
                refresh();
                break;
            case ID_STEALTH_SECRET:
                KiwigramFeaturesConfig.setStealthSecretMedia(!KiwigramFeaturesConfig.isStealthSecretMedia());
                refresh();
                break;
            case ID_FOCUS_MODE:
                KiwigramFeaturesConfig.setFocusMode(!KiwigramFeaturesConfig.isFocusMode());
                refresh();
                break;
            case ID_MUTED_WORDS:
                showMutedWordsDialog();
                break;
        }
    }

    private void showMutedWordsDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(8));

        EditText et = new EditText(ctx);
        et.setText(KiwigramFeaturesConfig.getNotifMutedWords());
        et.setSelection(et.getText().length());
        et.setHint("Например: реклама, розыгрыш, казино");
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        box.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx);
        b.setTitle("Стоп-слова для уведомлений");
        b.setView(box);
        b.setPositiveButton("Сохранить", (d, w) -> {
            KiwigramFeaturesConfig.setNotifMutedWords(et.getText().toString());
            refresh();
        });
        b.setNeutralButton("Очистить", (d, w) -> {
            KiwigramFeaturesConfig.setNotifMutedWords("");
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
