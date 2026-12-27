package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Local per-account message bookmarks for Kiwigram.
 * Lets users bookmark important messages across any chat and jump back to them in 1 tap.
 */
public final class KiwigramBookmarks {

    private static final String PREFS = "kiwigram_bookmarks";
    private static final int MAX_ITEMS = 250;

    public static final class Bookmark {
        public final long dialogId;
        public final int messageId;
        public final String chatTitle;
        public final String senderName;
        public final String snippet;
        public final long savedAt;

        public Bookmark(long dialogId, int messageId, String chatTitle, String senderName, String snippet, long savedAt) {
            this.dialogId = dialogId;
            this.messageId = messageId;
            this.chatTitle = chatTitle == null ? "" : chatTitle;
            this.senderName = senderName == null ? "" : senderName;
            this.snippet = snippet == null ? "" : snippet;
            this.savedAt = savedAt;
        }
    }

    private KiwigramBookmarks() {}

    private static SharedPreferences prefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx != null ? ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE) : null;
    }

    private static String key() {
        return "bm_" + org.telegram.ui.ActionBar.KiwigramThemeConfig.getCurrentAccountTag();
    }

    public static List<Bookmark> getAll() {
        List<Bookmark> list = new ArrayList<>();
        SharedPreferences p = prefs();
        if (p == null) return list;
        String raw = p.getString(key(), null);
        if (TextUtils.isEmpty(raw)) return list;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                list.add(new Bookmark(
                        o.optLong("d"),
                        o.optInt("m"),
                        o.optString("c"),
                        o.optString("s"),
                        o.optString("t"),
                        o.optLong("ts")
                ));
            }
        } catch (Throwable ignored) {}
        return list;
    }

    private static void saveAll(List<Bookmark> list) {
        SharedPreferences p = prefs();
        if (p == null) return;
        JSONArray arr = new JSONArray();
        int limit = Math.min(list.size(), MAX_ITEMS);
        for (int i = 0; i < limit; i++) {
            Bookmark b = list.get(i);
            try {
                JSONObject o = new JSONObject();
                o.put("d", b.dialogId);
                o.put("m", b.messageId);
                o.put("c", b.chatTitle);
                o.put("s", b.senderName);
                o.put("t", b.snippet);
                o.put("ts", b.savedAt);
                arr.put(o);
            } catch (Throwable ignored) {}
        }
        p.edit().putString(key(), arr.toString()).apply();
    }

    public static boolean isBookmarked(long dialogId, int messageId) {
        for (Bookmark b : getAll()) {
            if (b.dialogId == dialogId && b.messageId == messageId) return true;
        }
        return false;
    }

    /** Toggles bookmark status. Returns true if added, false if removed. */
    public static boolean toggle(long dialogId, int messageId, String chatTitle, String senderName, String snippet) {
        List<Bookmark> list = getAll();
        for (int i = 0; i < list.size(); i++) {
            Bookmark b = list.get(i);
            if (b.dialogId == dialogId && b.messageId == messageId) {
                list.remove(i);
                saveAll(list);
                return false;
            }
        }
        String cleanSnippet = snippet == null ? "" : snippet.replace('\n', ' ').trim();
        if (cleanSnippet.length() > 140) cleanSnippet = cleanSnippet.substring(0, 140) + "…";
        if (cleanSnippet.isEmpty()) cleanSnippet = "[Медиа / сообщение #" + messageId + "]";
        list.add(0, new Bookmark(dialogId, messageId, chatTitle, senderName, cleanSnippet, System.currentTimeMillis()));
        saveAll(list);
        return true;
    }

    public static void remove(long dialogId, int messageId) {
        List<Bookmark> list = getAll();
        for (int i = list.size() - 1; i >= 0; i--) {
            Bookmark b = list.get(i);
            if (b.dialogId == dialogId && b.messageId == messageId) {
                list.remove(i);
            }
        }
        saveAll(list);
    }

    public static void clearAll() {
        SharedPreferences p = prefs();
        if (p != null) p.edit().remove(key()).apply();
    }

    public static int getCount() {
        return getAll().size();
    }
}
