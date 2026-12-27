package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

/**
 * Local private notes attached to any Telegram user, group, or channel ID.
 * Stored strictly on-device in SharedPreferences — never uploaded anywhere.
 */
public final class KiwigramUserNotes {

    private static final String PREFS = "kiwigram_user_notes";

    private KiwigramUserNotes() {}

    private static SharedPreferences prefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx != null ? ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE) : null;
    }

    public static String getNote(long entityId) {
        if (entityId == 0) return "";
        SharedPreferences p = prefs();
        String val = p != null ? p.getString("n_" + entityId, "") : "";
        return val == null ? "" : val;
    }

    public static boolean hasNote(long entityId) {
        return !TextUtils.isEmpty(getNote(entityId).trim());
    }

    public static void setNote(long entityId, String note) {
        if (entityId == 0) return;
        SharedPreferences p = prefs();
        if (p == null) return;
        String clean = note == null ? "" : note.trim();
        if (clean.isEmpty()) {
            p.edit().remove("n_" + entityId).apply();
        } else {
            p.edit().putString("n_" + entityId, clean).apply();
        }
    }
}
