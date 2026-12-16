package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;

import androidx.core.content.ContextCompat;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashSet;
import java.util.Locale;

/**
 * Kiwigram badge system (always enabled).
 * Loads live badge lists from GitHub (badges.json) with local defaults & cache.
 */
public class KiwigramBadges {

    private static final String BADGES_URL = "https://raw.githubusercontent.com/derosf/kiwigram/main/badges.json";
    private static final String PREFS_NAME = "kiwigram_badges_cache";
    private static final String KEY_JSON = "badges_json";
    private static final String KEY_LAST_FETCH = "last_fetch_ms";
    private static final long REFRESH_INTERVAL_MS = 30 * 60 * 1000L;

    private static final HashSet<String> CREATORS = new HashSet<>();
    private static final HashSet<String> OFFICIAL = new HashSet<>();
    private static final HashSet<String> DEVELOPERS = new HashSet<>();
    private static final HashSet<String> TESTERS = new HashSet<>();

    private static volatile boolean initialized = false;
    private static volatile boolean fetching = false;

    static {
        addDefaults();
    }

    private static void addDefaults() {
        CREATORS.add("derosf");
        OFFICIAL.add("kiwigramoffical");
        OFFICIAL.add("kiwigramtest");
    }

    public static void ensureLoaded() {
        if (initialized) {
            maybeRefreshAsync();
            return;
        }
        initialized = true;
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx != null) {
            SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String cached = prefs.getString(KEY_JSON, null);
            if (!TextUtils.isEmpty(cached)) {
                applyJson(cached);
            }
        }
        maybeRefreshAsync();
    }

    private static void maybeRefreshAsync() {
        if (fetching) return;
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) return;
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        long last = prefs.getLong(KEY_LAST_FETCH, 0L);
        if (System.currentTimeMillis() - last < REFRESH_INTERVAL_MS) {
            return;
        }
        fetching = true;
        Utilities.globalQueue.postRunnable(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(BADGES_URL).openConnection();
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                conn.setRequestMethod("GET");
                if (conn.getResponseCode() == 200) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line);
                    }
                    br.close();
                    String body = sb.toString();
                    if (!TextUtils.isEmpty(body)) {
                        applyJson(body);
                        prefs.edit()
                                .putString(KEY_JSON, body)
                                .putLong(KEY_LAST_FETCH, System.currentTimeMillis())
                                .apply();
                        AndroidUtilities.runOnUIThread(() ->
                                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.didSetNewTheme, false, false)
                        );
                    }
                }
                conn.disconnect();
            } catch (Throwable ignored) {
            } finally {
                fetching = false;
            }
        });
    }

    private static synchronized void applyJson(String raw) {
        try {
            JSONObject obj = new JSONObject(raw);
            HashSet<String> newCreators = new HashSet<>();
            HashSet<String> newOfficial = new HashSet<>();
            HashSet<String> newDevs = new HashSet<>();
            HashSet<String> newTesters = new HashSet<>();

            readArray(obj.optJSONArray("creators"), newCreators);
            readArray(obj.optJSONArray("official"), newOfficial);
            readArray(obj.optJSONArray("developers"), newDevs);
            readArray(obj.optJSONArray("testers"), newTesters);

            CREATORS.clear();
            OFFICIAL.clear();
            DEVELOPERS.clear();
            TESTERS.clear();
            addDefaults();
            CREATORS.addAll(newCreators);
            OFFICIAL.addAll(newOfficial);
            DEVELOPERS.addAll(newDevs);
            TESTERS.addAll(newTesters);
        } catch (Throwable ignored) {}
    }

    private static void readArray(JSONArray arr, HashSet<String> target) {
        if (arr == null) return;
        for (int i = 0; i < arr.length(); i++) {
            String u = arr.optString(i, "").trim().toLowerCase(Locale.US);
            if (u.startsWith("@")) u = u.substring(1);
            if (!TextUtils.isEmpty(u)) {
                target.add(u);
            }
        }
    }

    public static boolean isCreator(TLRPC.User user) {
        ensureLoaded();
        return user != null && matchesSet(user.username, user.usernames, CREATORS);
    }

    public static boolean isOfficial(TLRPC.User user) {
        ensureLoaded();
        return user != null && matchesSet(user.username, user.usernames, OFFICIAL);
    }

    public static boolean isOfficial(TLRPC.Chat chat) {
        ensureLoaded();
        return chat != null && matchesSet(chat.username, chat.usernames, OFFICIAL);
    }

    public static boolean isDeveloper(TLRPC.User user) {
        ensureLoaded();
        return user != null && matchesSet(user.username, user.usernames, DEVELOPERS);
    }

    public static boolean isTester(TLRPC.User user) {
        ensureLoaded();
        return user != null && matchesSet(user.username, user.usernames, TESTERS);
    }

    public static boolean hasBadge(TLRPC.User user) {
        return isCreator(user) || isOfficial(user) || isDeveloper(user) || isTester(user);
    }

    public static boolean hasBadge(TLRPC.Chat chat) {
        ensureLoaded();
        return chat != null && (matchesSet(chat.username, chat.usernames, CREATORS)
                || isOfficial(chat)
                || matchesSet(chat.username, chat.usernames, DEVELOPERS)
                || matchesSet(chat.username, chat.usernames, TESTERS));
    }

    public static String getBadgeLabel(TLRPC.User user) {
        if (isCreator(user)) return "Создатель Kiwigram";
        if (isOfficial(user)) return "Официальный Kiwigram";
        if (isDeveloper(user)) return "Разработчик Kiwigram";
        if (isTester(user)) return "Тестер Kiwigram";
        return null;
    }

    public static String getBadgeLabel(TLRPC.Chat chat) {
        if (hasBadge(chat)) return "Официальный канал Kiwigram";
        return null;
    }

    public static Drawable createBadgeDrawable(Context context, Theme.ResourcesProvider resourcesProvider) {
        Context ctx = context != null ? context : ApplicationLoader.applicationContext;
        if (ctx == null) return null;
        Drawable d = ContextCompat.getDrawable(ctx, R.drawable.kiwigram_badge);
        if (d == null) return null;
        Drawable mutated = d.mutate();
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider);
        mutated.setColorFilter(new PorterDuffColorFilter(accent, PorterDuff.Mode.SRC_IN));
        return mutated;
    }

    public static void tintBadgeDrawable(Drawable d, Theme.ResourcesProvider resourcesProvider) {
        if (d == null) return;
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider);
        d.setColorFilter(new PorterDuffColorFilter(accent, PorterDuff.Mode.SRC_IN));
    }

    private static boolean matchesSet(String username, java.util.ArrayList<TLRPC.TL_username> usernames, HashSet<String> set) {
        if (set.isEmpty()) return false;
        if (!TextUtils.isEmpty(username) && set.contains(username.toLowerCase(Locale.US))) {
            return true;
        }
        if (usernames != null) {
            for (int i = 0; i < usernames.size(); i++) {
                TLRPC.TL_username u = usernames.get(i);
                if (u != null && u.active && !TextUtils.isEmpty(u.username)
                        && set.contains(u.username.toLowerCase(Locale.US))) {
                    return true;
                }
            }
        }
        return false;
    }
}
