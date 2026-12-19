package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Kiwigram Anti-Delete ("Сохранение удалённых сообщений").
 * Keeps messages deleted remotely by other users/channels and marks them with "удалено".
 */
public class KiwigramDeletedMessages {

    private static final String PREFS_NAME = "kiwigram_deleted_msgs_prefs";
    private static final String KEY_ENABLED = "save_deleted_messages";
    private static final String KEY_IDS = "deleted_msg_keys";
    private static final int MAX_SAVED_KEYS = 4000;

    private static volatile boolean loaded = false;
    private static volatile boolean enabled = false;
    private static final Set<String> deletedKeys = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx != null ? ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) : null;
    }

    private static void ensureLoaded() {
        if (loaded) return;
        SharedPreferences p = getPrefs();
        if (p == null) return;
        synchronized (KiwigramDeletedMessages.class) {
            if (loaded) return;
            enabled = p.getBoolean(KEY_ENABLED, false);
            Set<String> saved = p.getStringSet(KEY_IDS, null);
            if (saved != null) {
                deletedKeys.addAll(saved);
            }
            loaded = true;
        }
    }

    public static boolean isSaveDeletedMessages() {
        ensureLoaded();
        return enabled;
    }

    public static void setSaveDeletedMessages(boolean value) {
        ensureLoaded();
        enabled = value;
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().putBoolean(KEY_ENABLED, value).apply();
        }
    }

    private static String makeKey(int account, long dialogId, int msgId) {
        return account + ":" + dialogId + ":" + msgId;
    }

    public static void markDeleted(int account, long dialogId, ArrayList<Integer> ids) {
        if (ids == null || ids.isEmpty()) return;
        ensureLoaded();
        boolean changed = false;
        for (int i = 0; i < ids.size(); i++) {
            Integer id = ids.get(i);
            if (id != null && id > 0) {
                if (deletedKeys.add(makeKey(account, dialogId, id))) {
                    changed = true;
                }
            }
        }
        if (changed) {
            persistAsync();
        }
    }

    public static boolean isMessageDeleted(int account, long dialogId, int msgId) {
        if (msgId <= 0) return false;
        ensureLoaded();
        if (deletedKeys.isEmpty()) return false;
        if (deletedKeys.contains(makeKey(account, dialogId, msgId))) {
            return true;
        }
        // Private chats & basic groups use dialogId=0 in TL_updateDeleteMessages
        return dialogId > 0 && deletedKeys.contains(makeKey(account, 0L, msgId));
    }

    public static void clearHistory() {
        ensureLoaded();
        deletedKeys.clear();
        SharedPreferences p = getPrefs();
        if (p != null) {
            p.edit().remove(KEY_IDS).apply();
        }
    }

    public static int getSavedCount() {
        ensureLoaded();
        return deletedKeys.size();
    }

    private static void persistAsync() {
        SharedPreferences p = getPrefs();
        if (p == null) return;
        HashSet<String> copy = new HashSet<>(deletedKeys);
        if (copy.size() > MAX_SAVED_KEYS) {
            int toDrop = copy.size() - MAX_SAVED_KEYS;
            java.util.Iterator<String> it = copy.iterator();
            while (it.hasNext() && toDrop > 0) {
                it.next();
                it.remove();
                toDrop--;
            }
            deletedKeys.clear();
            deletedKeys.addAll(copy);
        }
        p.edit().putStringSet(KEY_IDS, copy).apply();
    }
}
