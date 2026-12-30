package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.text.TextUtils;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Kiwigram unique practical tools:
 * 1) Anti-Tracking Link Cleaner (strips utm_*, si, igshid, fbclid, yclid, gclid, etc.)
 * 2) Bi-directional EN <-> RU keyboard layout fixer (.fix ghbdtn -> привет)
 * 3) Channel Ad & Spoiler stop-word veil filter (1-tap reveal)
 * 4) Private local per-chat notes (stored strictly on-device)
 */
public final class KiwigramSmartTools {

    private static final String PREFS_NAME = "kiwigram_smart_tools";
    private static final String NOTES_PREFS = "kiwigram_chat_notes";

    private static final String KEY_LINK_CLEANER = "link_cleaner";
    private static final String KEY_CHANNEL_FILTER = "channel_filter";
    private static final String KEY_FILTER_WORDS = "channel_filter_words";

    private static final String DEFAULT_FILTER_WORDS = "erid, реклама, промокод, #реклама";

    private static final Pattern URL_PATTERN = Pattern.compile("https?://[^\\s<>\"'()]+");

    private static final Set<String> TRACKING_PARAMS = new HashSet<>();
    static {
        String[] params = new String[]{
                "si", "igshid", "igsh", "fbclid", "gclid", "yclid", "ymclid",
                "mc_cid", "mc_eid", "ref_src", "ref_url", "spm", "share_id",
                "s", "pp", "is_from_webapp", "sender_device", "web_id",
                "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "utm_id"
        };
        for (String p : params) TRACKING_PARAMS.add(p);
    }

    private static final HashSet<Long> REVEALED_MESSAGES = new HashSet<>();
    private static String[] cachedWords;
    private static String cachedWordsRaw;

    private static final String EN_LAYOUT = "`qwertyuiop[]asdfghjkl;'zxcvbnm,./~QWERTYUIOP{}ASDFGHJKL:\"ZXCVBNM<>?";
    private static final String RU_LAYOUT = "ёйцукенгшщзхъфывапролджэячсмитьбю.ЁЙЦУКЕНГШЩЗХЪФЫВАПРОЛДЖЭЯЧСМИТЬБЮ,";

    private KiwigramSmartTools() {}

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    private static SharedPreferences notesPrefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(NOTES_PREFS, Context.MODE_PRIVATE);
    }

    // ==================== 1. ANTI-TRACKING LINK CLEANER ====================

    public static boolean isLinkCleanerEnabled() {
        return prefs().getBoolean(KEY_LINK_CLEANER, true);
    }

    public static void setLinkCleanerEnabled(boolean enabled) {
        prefs().edit().putBoolean(KEY_LINK_CLEANER, enabled).apply();
    }

    public static CharSequence cleanTrackingUrls(CharSequence input) {
        if (!isLinkCleanerEnabled() || input == null || input.length() < 12) {
            return input;
        }
        String str = input.toString();
        if (!str.contains("http://") && !str.contains("https://")) {
            return input;
        }
        if (!str.contains("?")) {
            return input;
        }
        Matcher m = URL_PATTERN.matcher(str);
        StringBuffer sb = null;
        while (m.find()) {
            String url = m.group();
            String cleaned = cleanSingleUrl(url);
            if (!url.equals(cleaned)) {
                if (sb == null) sb = new StringBuffer();
                m.appendReplacement(sb, Matcher.quoteReplacement(cleaned));
            }
        }
        if (sb == null) {
            return input;
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static String cleanSingleUrl(String url) {
        try {
            Uri uri = Uri.parse(url);
            Set<String> names = uri.getQueryParameterNames();
            if (names == null || names.isEmpty()) {
                return url;
            }
            boolean changed = false;
            Uri.Builder builder = uri.buildUpon().clearQuery();
            for (String key : names) {
                if (key == null) continue;
                String lower = key.toLowerCase(Locale.US);
                if (lower.startsWith("utm_") || TRACKING_PARAMS.contains(lower)) {
                    changed = true;
                    continue;
                }
                for (String val : uri.getQueryParameters(key)) {
                    builder.appendQueryParameter(key, val);
                }
            }
            return changed ? builder.build().toString() : url;
        } catch (Throwable ignored) {
            return url;
        }
    }

    // ==================== 2. KEYBOARD LAYOUT FIXER (.fix / .фикс) ====================

    public static CharSequence tryFixLayoutCommand(CharSequence raw) {
        if (raw == null || raw.length() < 6) return null;
        String s = raw.toString().trim();
        String lower = s.toLowerCase(Locale.ROOT);
        String body = null;
        if (lower.startsWith(".fix ")) {
            body = s.substring(5).trim();
        } else if (lower.startsWith(".фикс ")) {
            body = s.substring(6).trim();
        }
        if (body == null || body.isEmpty()) return null;
        return fixKeyboardLayout(body);
    }

    public static String fixKeyboardLayout(String text) {
        if (TextUtils.isEmpty(text)) return text;
        int latinCount = 0;
        int cyrillicCount = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) latinCount++;
            else if ((c >= 'а' && c <= 'я') || (c >= 'А' && c <= 'Я') || c == 'ё' || c == 'Ё') cyrillicCount++;
        }
        boolean enToRu = latinCount >= cyrillicCount;
        String from = enToRu ? EN_LAYOUT : RU_LAYOUT;
        String to = enToRu ? RU_LAYOUT : EN_LAYOUT;
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            int idx = from.indexOf(c);
            out.append(idx >= 0 && idx < to.length() ? to.charAt(idx) : c);
        }
        return out.toString();
    }

    // ==================== 3. CHANNEL AD & SPOILER FILTER ====================

    public static boolean isChannelFilterEnabled() {
        return prefs().getBoolean(KEY_CHANNEL_FILTER, false);
    }

    public static void setChannelFilterEnabled(boolean enabled) {
        prefs().edit().putBoolean(KEY_CHANNEL_FILTER, enabled).apply();
        REVEALED_MESSAGES.clear();
    }

    public static String getFilterKeywordsRaw() {
        return prefs().getString(KEY_FILTER_WORDS, DEFAULT_FILTER_WORDS);
    }

    public static void setFilterKeywordsRaw(String raw) {
        String clean = raw != null ? raw.trim() : "";
        prefs().edit().putString(KEY_FILTER_WORDS, clean).apply();
        cachedWords = null;
        cachedWordsRaw = null;
        REVEALED_MESSAGES.clear();
    }

    private static String[] getFilterWords() {
        String raw = getFilterKeywordsRaw();
        if (cachedWords != null && raw.equals(cachedWordsRaw)) {
            return cachedWords;
        }
        cachedWordsRaw = raw;
        if (raw.isEmpty()) {
            cachedWords = new String[0];
            return cachedWords;
        }
        String[] split = raw.split("[,;\n]+");
        java.util.ArrayList<String> list = new java.util.ArrayList<>();
        for (String w : split) {
            String t = w.trim().toLowerCase(Locale.ROOT);
            if (t.length() >= 2) {
                list.add(t);
            }
        }
        cachedWords = list.toArray(new String[0]);
        return cachedWords;
    }

    private static long messageKey(MessageObject msg) {
        return (msg.getDialogId() * 31L) ^ (long) msg.getId();
    }

    public static boolean shouldMaskMessage(MessageObject msg) {
        if (!isChannelFilterEnabled() || msg == null || msg.messageOwner == null) {
            return false;
        }
        if (!msg.messageOwner.post) {
            return false;
        }
        if (REVEALED_MESSAGES.contains(messageKey(msg))) {
            return false;
        }
        String[] words = getFilterWords();
        if (words.length == 0) return false;
        CharSequence body = msg.messageText;
        if (TextUtils.isEmpty(body)) body = msg.caption;
        if (TextUtils.isEmpty(body)) return false;
        String lower = body.toString().toLowerCase(Locale.ROOT);
        for (String w : words) {
            if (lower.contains(w)) {
                return true;
            }
        }
        return false;
    }

    public static void revealMessage(MessageObject msg) {
        if (msg != null) {
            REVEALED_MESSAGES.add(messageKey(msg));
        }
    }

    // ==================== 4. PRIVATE LOCAL CHAT NOTES ====================

    public static String getChatNote(long dialogId) {
        String note = notesPrefs().getString("note_" + dialogId, "");
        return note != null ? note : "";
    }

    public static boolean hasChatNote(long dialogId) {
        return !getChatNote(dialogId).trim().isEmpty();
    }

    public static void setChatNote(long dialogId, String note) {
        String clean = note != null ? note.trim() : "";
        SharedPreferences.Editor ed = notesPrefs().edit();
        if (clean.isEmpty()) {
            ed.remove("note_" + dialogId);
        } else {
            ed.putString("note_" + dialogId, clean);
        }
        ed.apply();
    }
}
