package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Kiwigram Auto-Responder ("Автоответчик").
 * Replies automatically to incoming private messages based on user rules,
 * with per-chat cooldown and strict guards against bots, groups, channels, and loops.
 */
public class KiwigramAutoReply {

    private static final String PREFS_NAME = "kiwigram_autoreply_prefs";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_TEXT = "reply_text";
    private static final String KEY_TARGET = "target_mode";
    private static final String KEY_COOLDOWN_MIN = "cooldown_min";

    public static final int TARGET_ALL_PRIVATE = 0;
    public static final int TARGET_CONTACTS_ONLY = 1;
    public static final int TARGET_NON_CONTACTS_ONLY = 2;

    public static final String DEFAULT_TEXT = "Привет! Сейчас занят, отвечу позже 🥝";

    private static final ConcurrentHashMap<Long, Long> lastReplyTimes = new ConcurrentHashMap<>();

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx != null ? ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) : null;
    }

    public static boolean isEnabled() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_ENABLED, false);
    }

    public static void setEnabled(boolean enabled) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_ENABLED, enabled).apply();
        }
    }

    public static String getReplyText() {
        SharedPreferences p = getPrefs();
        if (p == null) return DEFAULT_TEXT;
        String text = p.getString(KEY_TEXT, DEFAULT_TEXT);
        return TextUtils.isEmpty(text) ? DEFAULT_TEXT : text;
    }

    public static void setReplyText(String text) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putString(KEY_TEXT, TextUtils.isEmpty(text) ? DEFAULT_TEXT : text.trim()).apply();
        }
    }

    public static int getTargetMode() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getInt(KEY_TARGET, TARGET_ALL_PRIVATE) : TARGET_ALL_PRIVATE;
    }

    public static void setTargetMode(int mode) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putInt(KEY_TARGET, mode).apply();
        }
    }

    public static String getTargetModeName() {
        switch (getTargetMode()) {
            case TARGET_CONTACTS_ONLY:
                return "Только контактам";
            case TARGET_NON_CONTACTS_ONLY:
                return "Только новым чатам (не контактам)";
            case TARGET_ALL_PRIVATE:
            default:
                return "Всем личным чатам";
        }
    }

    public static int getCooldownMinutes() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getInt(KEY_COOLDOWN_MIN, 10) : 10;
    }

    public static void setCooldownMinutes(int minutes) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putInt(KEY_COOLDOWN_MIN, Math.max(1, minutes)).apply();
        }
    }

    public static String getCooldownName() {
        int m = getCooldownMinutes();
        if (m >= 1440) return "24 часа";
        if (m >= 60) return (m / 60) + " ч";
        return m + " мин";
    }

    public static void resetCooldowns() {
        lastReplyTimes.clear();
    }

    public static void onIncomingMessage(int currentAccount, MessageObject messageObject) {
        try {
            if (!isEnabled() || messageObject == null || messageObject.messageOwner == null) {
                return;
            }
            if (messageObject.isOutOwner()) {
                return;
            }
            // Ignore service actions (joined, pinned, calls, etc.)
            if (messageObject.messageOwner instanceof TLRPC.TL_messageService
                    || messageObject.messageOwner.action != null) {
                return;
            }
            long dialogId = messageObject.getDialogId();
            // Private user chats only (groups/channels have negative dialogId)
            if (dialogId <= 0) {
                return;
            }
            // Ignore Telegram official service account (777000) and Saved Messages (self)
            long selfId = UserConfig.getInstance(currentAccount).getClientUserId();
            if (dialogId == selfId || dialogId == 777000L || dialogId == 42777L) {
                return;
            }
            // Only reply to fresh messages (< 90 seconds old) so offline sync doesn't spam old chats
            int nowSec = ConnectionsManager.getInstance(currentAccount).getCurrentTime();
            if (Math.abs(nowSec - messageObject.messageOwner.date) > 90) {
                return;
            }
            TLRPC.User user = MessagesController.getInstance(currentAccount).getUser(dialogId);
            if (user == null || user.bot || user.support || user.self || UserObject.isDeleted(user)) {
                return;
            }

            int mode = getTargetMode();
            boolean isContact = ContactsController.getInstance(currentAccount).isContact(dialogId) || user.contact;
            if (mode == TARGET_CONTACTS_ONLY && !isContact) {
                return;
            }
            if (mode == TARGET_NON_CONTACTS_ONLY && isContact) {
                return;
            }

            String reply = getReplyText();
            if (TextUtils.isEmpty(reply)) {
                return;
            }

            long nowMs = System.currentTimeMillis();
            long cooldownMs = getCooldownMinutes() * 60_000L;
            Long prev = lastReplyTimes.get(dialogId);
            if (prev != null && (nowMs - prev) < cooldownMs) {
                return;
            }
            lastReplyTimes.put(dialogId, nowMs);

            AndroidUtilities.runOnUIThread(() -> {
                try {
                    SendMessagesHelper.SendMessageParams params = SendMessagesHelper.SendMessageParams.of(
                            reply,
                            dialogId,
                            null,
                            null,
                            null,
                            true,
                            null,
                            null,
                            null,
                            true,
                            0,
                            0,
                            null,
                            false
                    );
                    SendMessagesHelper.getInstance(currentAccount).sendMessage(params);
                } catch (Throwable ignored) {}
            }, 600);
        } catch (Throwable ignored) {}
    }
}
