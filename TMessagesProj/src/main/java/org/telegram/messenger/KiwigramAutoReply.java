package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;

import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Kiwigram Auto-Responder ("Автоответчик") with flexible rules:
 * - Target audience (all private, contacts, non-contacts, private + group mentions)
 * - Schedule (always or custom active hours, supports overnight windows like 23:00-08:00)
 * - Keyword trigger filter (optional comma-separated words)
 * - Exclusions list (comma-separated @usernames)
 * - Natural reply delay (0..30 sec)
 * - Optional mark-as-read after auto-reply & bot guard
 * - Per-chat cooldown + sent statistics
 */
public class KiwigramAutoReply {

    private static final String PREFS_NAME = "kiwigram_autoreply_prefs";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_TEXT = "reply_text";
    private static final String KEY_TARGET = "target_mode";
    private static final String KEY_COOLDOWN_MIN = "cooldown_min";
    private static final String KEY_DELAY_SEC = "delay_sec";
    private static final String KEY_SCHEDULE_ENABLED = "schedule_enabled";
    private static final String KEY_SCHEDULE_START = "schedule_start_hour";
    private static final String KEY_SCHEDULE_END = "schedule_end_hour";
    private static final String KEY_KEYWORDS = "keywords";
    private static final String KEY_EXCLUDED = "excluded_users";
    private static final String KEY_MARK_READ = "mark_as_read";
    private static final String KEY_IGNORE_BOTS = "ignore_bots";
    private static final String KEY_REPLY_TO_MSG = "reply_to_message";
    private static final String KEY_SENT_COUNT = "sent_count";

    public static final int TARGET_ALL_PRIVATE = 0;
    public static final int TARGET_CONTACTS_ONLY = 1;
    public static final int TARGET_NON_CONTACTS_ONLY = 2;
    public static final int TARGET_PRIVATE_AND_MENTIONS = 3;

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
                return "Только незнакомым";
            case TARGET_PRIVATE_AND_MENTIONS:
                return "Личные и упоминания в группах";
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

    public static int getDelaySeconds() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getInt(KEY_DELAY_SEC, 2) : 2;
    }

    public static void setDelaySeconds(int sec) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putInt(KEY_DELAY_SEC, Math.max(0, Math.min(60, sec))).apply();
        }
    }

    public static String getDelayName() {
        int s = getDelaySeconds();
        return s <= 0 ? "Сразу" : s + " сек";
    }

    public static boolean isScheduleEnabled() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_SCHEDULE_ENABLED, false);
    }

    public static void setScheduleEnabled(boolean enabled) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_SCHEDULE_ENABLED, enabled).apply();
        }
    }

    public static int getScheduleStartHour() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getInt(KEY_SCHEDULE_START, 23) : 23;
    }

    public static int getScheduleEndHour() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getInt(KEY_SCHEDULE_END, 8) : 8;
    }

    public static void setScheduleHours(int startHour, int endHour) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit()
                    .putInt(KEY_SCHEDULE_START, Math.max(0, Math.min(23, startHour)))
                    .putInt(KEY_SCHEDULE_END, Math.max(0, Math.min(23, endHour)))
                    .apply();
        }
    }

    public static String getScheduleSummary() {
        return String.format(Locale.US, "%02d:00 — %02d:00", getScheduleStartHour(), getScheduleEndHour());
    }

    private static boolean isWithinSchedule() {
        if (!isScheduleEnabled()) return true;
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        int start = getScheduleStartHour();
        int end = getScheduleEndHour();
        if (start == end) return true;
        if (start < end) {
            return hour >= start && hour < end;
        }
        // Overnight schedule (e.g., 23:00 to 08:00)
        return hour >= start || hour < end;
    }

    public static String getKeywords() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getString(KEY_KEYWORDS, "") : "";
    }

    public static void setKeywords(String keywords) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putString(KEY_KEYWORDS, keywords == null ? "" : keywords.trim()).apply();
        }
    }

    public static String getKeywordsSummary() {
        String kw = getKeywords();
        return TextUtils.isEmpty(kw) ? "На любое сообщение" : kw;
    }

    public static String getExcludedUsers() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getString(KEY_EXCLUDED, "") : "";
    }

    public static void setExcludedUsers(String excluded) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putString(KEY_EXCLUDED, excluded == null ? "" : excluded.trim()).apply();
        }
    }

    public static String getExcludedSummary() {
        String ex = getExcludedUsers();
        return TextUtils.isEmpty(ex) ? "Нет" : ex;
    }

    public static boolean isMarkAsRead() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_MARK_READ, false);
    }

    public static void setMarkAsRead(boolean enabled) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_MARK_READ, enabled).apply();
        }
    }

    public static boolean isIgnoreBots() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_IGNORE_BOTS, true);
    }

    public static void setIgnoreBots(boolean enabled) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_IGNORE_BOTS, enabled).apply();
        }
    }

    public static boolean isReplyToMessage() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_REPLY_TO_MSG, false);
    }

    public static void setReplyToMessage(boolean enabled) {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_REPLY_TO_MSG, enabled).apply();
        }
    }

    public static int getSentCount() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getInt(KEY_SENT_COUNT, 0) : 0;
    }

    private static void incrementSentCount() {
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putInt(KEY_SENT_COUNT, p.getInt(KEY_SENT_COUNT, 0) + 1).apply();
        }
    }

    public static void resetCooldowns() {
        lastReplyTimes.clear();
    }

    public static void resetStats() {
        lastReplyTimes.clear();
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putInt(KEY_SENT_COUNT, 0).apply();
        }
    }

    private static boolean matchesKeywords(MessageObject messageObject) {
        String kwRaw = getKeywords();
        if (TextUtils.isEmpty(kwRaw)) {
            return true;
        }
        String text = messageObject.messageOwner != null && messageObject.messageOwner.message != null
                ? messageObject.messageOwner.message.toLowerCase(Locale.ROOT)
                : "";
        if (TextUtils.isEmpty(text)) {
            return false;
        }
        String[] parts = kwRaw.split(",");
        for (String part : parts) {
            String trimmed = part.trim().toLowerCase(Locale.ROOT);
            if (!trimmed.isEmpty() && text.contains(trimmed)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isExcludedUser(TLRPC.User user, long dialogId) {
        String raw = getExcludedUsers();
        if (TextUtils.isEmpty(raw)) {
            return false;
        }
        String uname = user != null ? UserObject.getPublicUsername(user) : null;
        String unameLow = uname != null ? uname.toLowerCase(Locale.ROOT) : "";
        String idStr = String.valueOf(dialogId);
        String[] parts = raw.split("[,\\s]+");
        for (String part : parts) {
            String clean = part.trim().toLowerCase(Locale.ROOT);
            if (clean.startsWith("@")) clean = clean.substring(1);
            if (clean.isEmpty()) continue;
            if (clean.equals(idStr) || (!unameLow.isEmpty() && clean.equals(unameLow))) {
                return true;
            }
        }
        return false;
    }

    public static void onIncomingMessage(int currentAccount, MessageObject messageObject) {
        try {
            if (!isEnabled() || messageObject == null || messageObject.messageOwner == null) {
                return;
            }
            if (messageObject.isOutOwner()) {
                return;
            }
            if (!isWithinSchedule()) {
                return;
            }
            if (messageObject.messageOwner instanceof TLRPC.TL_messageService
                    || messageObject.messageOwner.action != null) {
                return;
            }

            long dialogId = messageObject.getDialogId();
            long selfId = UserConfig.getInstance(currentAccount).getClientUserId();
            if (dialogId == selfId || dialogId == 777000L || dialogId == 42777L) {
                return;
            }

            // Fresh messages only (< 90s) so offline sync doesn't spam old chats
            int nowSec = ConnectionsManager.getInstance(currentAccount).getCurrentTime();
            if (Math.abs(nowSec - messageObject.messageOwner.date) > 90) {
                return;
            }

            int mode = getTargetMode();
            boolean isGroup = dialogId < 0;
            TLRPC.User sender = null;
            if (isGroup) {
                if (mode != TARGET_PRIVATE_AND_MENTIONS) {
                    return;
                }
                // Only reply in groups when directly mentioned
                if (!messageObject.messageOwner.mentioned) {
                    return;
                }
                long fromId = messageObject.getFromChatId();
                if (fromId > 0) {
                    sender = MessagesController.getInstance(currentAccount).getUser(fromId);
                }
                if (sender != null && (sender.self || (isIgnoreBots() && sender.bot))) {
                    return;
                }
                if (isExcludedUser(sender, dialogId)) {
                    return;
                }
            } else {
                sender = MessagesController.getInstance(currentAccount).getUser(dialogId);
                if (sender == null || sender.support || sender.self || UserObject.isDeleted(sender)) {
                    return;
                }
                if (isIgnoreBots() && sender.bot) {
                    return;
                }
                if (isExcludedUser(sender, dialogId)) {
                    return;
                }
                boolean isContact = ContactsController.getInstance(currentAccount).isContact(dialogId) || sender.contact;
                if (mode == TARGET_CONTACTS_ONLY && !isContact) {
                    return;
                }
                if (mode == TARGET_NON_CONTACTS_ONLY && isContact) {
                    return;
                }
            }

            if (!matchesKeywords(messageObject)) {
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

            long delayMs = Math.max(400L, getDelaySeconds() * 1000L);
            final MessageObject replyTarget = (isGroup || isReplyToMessage()) ? messageObject : null;
            final boolean markRead = isMarkAsRead();
            final int msgId = messageObject.getId();

            AndroidUtilities.runOnUIThread(() -> {
                try {
                    if (!isEnabled()) return;
                    SendMessagesHelper.SendMessageParams params = SendMessagesHelper.SendMessageParams.of(
                            reply,
                            dialogId,
                            replyTarget,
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
                    incrementSentCount();
                    if (markRead && msgId > 0) {
                        MessagesController.getInstance(currentAccount).markDialogAsRead(dialogId, msgId, msgId, 0, false, 0, 0, true, 0);
                    }
                } catch (Throwable ignored) {}
            }, delayMs);
        } catch (Throwable ignored) {}
    }
}
