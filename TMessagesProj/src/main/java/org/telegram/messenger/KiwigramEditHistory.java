package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Records original and intermediate text versions of edited messages so users can
 * inspect what a message said before it was edited.
 */
public final class KiwigramEditHistory {

    private static final String PREFS_NAME = "kiwigram_edit_history_prefs";
    private static final String SEP_ENTRY = "\u001E";
    private static final String SEP_FIELD = "\u001F";
    private static final int MAX_ENTRIES_PER_MSG = 10;

    private static final ConcurrentHashMap<String, String> lastKnownText = new ConcurrentHashMap<>();

    private KiwigramEditHistory() {}

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx != null ? ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) : null;
    }

    private static String makeKey(long dialogId, int msgId) {
        return dialogId + "_" + msgId;
    }

    /** Called when messages are seen/loaded so we know the text before an edit arrives. */
    public static void observeMessageText(long dialogId, int msgId, CharSequence text) {
        if (!KiwigramFeaturesConfig.isSaveEditHistory() || dialogId == 0 || msgId <= 0 || TextUtils.isEmpty(text)) {
            return;
        }
        String key = makeKey(dialogId, msgId);
        String str = text.toString();
        String prev = lastKnownText.put(key, str);
        if (prev != null && !prev.equals(str)) {
            appendRevision(key, prev);
        }
    }

    /** Called explicitly when an edit update arrives with old and new text. */
    public static void recordEdit(long dialogId, int msgId, String oldText, String newText) {
        if (!KiwigramFeaturesConfig.isSaveEditHistory() || dialogId == 0 || msgId <= 0) {
            return;
        }
        String key = makeKey(dialogId, msgId);
        if (!TextUtils.isEmpty(oldText) && !oldText.equals(newText)) {
            appendRevision(key, oldText);
        }
        if (!TextUtils.isEmpty(newText)) {
            lastKnownText.put(key, newText);
        }
    }

    private static void appendRevision(String key, String text) {
        if (TextUtils.isEmpty(text)) return;
        SharedPreferences p = getPrefs();
        if (p == null) return;
        String clean = text.replace(SEP_ENTRY, " ").replace(SEP_FIELD, " ");
        String existing = p.getString(key, "");
        ArrayList<String> list = new ArrayList<>();
        if (!TextUtils.isEmpty(existing)) {
            for (String item : existing.split(SEP_ENTRY)) {
                if (!TextUtils.isEmpty(item)) list.add(item);
            }
        }
        // Avoid duplicate consecutive entries
        if (!list.isEmpty()) {
            String last = list.get(list.size() - 1);
            int idx = last.indexOf(SEP_FIELD);
            String lastTxt = idx >= 0 ? last.substring(idx + 1) : last;
            if (clean.equals(lastTxt)) return;
        }
        list.add(System.currentTimeMillis() + SEP_FIELD + clean);
        while (list.size() > MAX_ENTRIES_PER_MSG) {
            list.remove(0);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(SEP_ENTRY);
            sb.append(list.get(i));
        }
        p.edit().putString(key, sb.toString()).apply();
    }

    public static boolean hasHistory(long dialogId, int msgId) {
        SharedPreferences p = getPrefs();
        return p != null && !TextUtils.isEmpty(p.getString(makeKey(dialogId, msgId), ""));
    }

    public static List<String> getFormattedHistory(long dialogId, int msgId) {
        ArrayList<String> out = new ArrayList<>();
        SharedPreferences p = getPrefs();
        if (p == null) return out;
        String raw = p.getString(makeKey(dialogId, msgId), "");
        if (TextUtils.isEmpty(raw)) return out;
        SimpleDateFormat fmt = new SimpleDateFormat("dd.MM HH:mm", Locale.getDefault());
        int n = 1;
        for (String item : raw.split(SEP_ENTRY)) {
            if (TextUtils.isEmpty(item)) continue;
            int idx = item.indexOf(SEP_FIELD);
            if (idx > 0) {
                long ts = 0;
                try { ts = Long.parseLong(item.substring(0, idx)); } catch (Throwable ignored) {}
                String body = item.substring(idx + 1);
                String timeStr = ts > 0 ? fmt.format(new Date(ts)) : "";
                out.add("#" + n + (timeStr.isEmpty() ? "" : " (" + timeStr + ")") + ":\n" + body);
            } else {
                out.add("#" + n + ":\n" + item);
            }
            n++;
        }
        return out;
    }

    public static int getTotalSavedCount() {
        SharedPreferences p = getPrefs();
        return p != null ? p.getAll().size() : 0;
    }

    public static void clearAll() {
        lastKnownText.clear();
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().clear().apply();
    }
}
