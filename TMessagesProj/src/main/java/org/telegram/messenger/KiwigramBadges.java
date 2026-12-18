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
 * Fetches live badge lists directly from GitHub (badges.json) on app start and every 60s.
 */
public class KiwigramBadges {

    private static final String BADGES_URL = "https://raw.githubusercontent.com/derosf/kiwigram/main/badges.json";
    private static final String PREFS_NAME = "kiwigram_badges_cache";
    private static final String KEY_JSON = "badges_json";
    private static final long REFRESH_INTERVAL_MS = 60 * 1000L;

    private static final HashSet<String> CREATORS = new HashSet<>();
    private static final HashSet<String> OFFICIAL = new HashSet<>();
    private static final HashSet<String> DEVELOPERS = new HashSet<>();
    private static final HashSet<String> TESTERS = new HashSet<>();

    private static volatile boolean initialized = false;
    private static volatile boolean fetching = false;
    private static volatile long lastFetchInSessionMs = 0L;

    static {
        addOfflineDefaults();
    }

    private static void addOfflineDefaults() {
        CREATORS.add("derosf");
        CREATORS.add("c_u_b_o");
        OFFICIAL.add("kiwigramoffical");
        OFFICIAL.add("kiwigramtest");
    }

    public static void ensureLoaded() {
        if (!initialized) {
            initialized = true;
            Context ctx = ApplicationLoader.applicationContext;
            if (ctx != null) {
                SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                String cached = prefs.getString(KEY_JSON, null);
                if (!TextUtils.isEmpty(cached)) {
                    applyJson(cached);
                }
            }
            fetchNowAsync();
            return;
        }
        if (System.currentTimeMillis() - lastFetchInSessionMs >= REFRESH_INTERVAL_MS) {
            fetchNowAsync();
        }
    }

    public static void fetchNowAsync() {
        if (fetching) return;
        fetching = true;
        lastFetchInSessionMs = System.currentTimeMillis();
        Utilities.globalQueue.postRunnable(() -> {
            HttpURLConnection conn = null;
            try {
                String urlWithBust = BADGES_URL + "?t=" + System.currentTimeMillis();
                conn = (HttpURLConnection) new URL(urlWithBust).openConnection();
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);
                conn.setUseCaches(false);
                conn.setRequestProperty("Cache-Control", "no-cache");
                conn.setRequestMethod("GET");
                if (conn.getResponseCode() == 200) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line).append('\n');
                    }
                    br.close();
                    String body = sb.toString().trim();
                    if (!TextUtils.isEmpty(body) && applyJson(body)) {
                        Context ctx = ApplicationLoader.applicationContext;
                        if (ctx != null) {
                            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                                    .edit()
                                    .putString(KEY_JSON, body)
                                    .apply();
                        }
                        AndroidUtilities.runOnUIThread(() -> {
                            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.didSetNewTheme, false, false);
                            for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                                NotificationCenter.getInstance(a).postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_NAME);
                            }
                        });
                    }
                }
            } catch (Throwable ignored) {
            } finally {
                if (conn != null) {
                    try { conn.disconnect(); } catch (Throwable ignored) {}
                }
                fetching = false;
            }
        });
    }

    private static synchronized boolean applyJson(String raw) {
        try {
            // Auto-heal missing commas between quoted array items when edited manually on GitHub
            String sanitized = raw.replaceAll("\"\\s*\\r?\\n\\s*\"", "\",\n\"");
            sanitized = sanitized.replaceAll(",\\s*\\]", "]");
            JSONObject obj = new JSONObject(sanitized);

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
            CREATORS.addAll(newCreators);
            OFFICIAL.addAll(newOfficial);
            DEVELOPERS.addAll(newDevs);
            TESTERS.addAll(newTesters);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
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

    public static synchronized boolean isCreator(TLRPC.User user) {
        ensureLoaded();
        return user != null && matchesSet(user.username, user.usernames, CREATORS);
    }

    public static synchronized boolean isOfficial(TLRPC.User user) {
        ensureLoaded();
        return user != null && matchesSet(user.username, user.usernames, OFFICIAL);
    }

    public static synchronized boolean isOfficial(TLRPC.Chat chat) {
        ensureLoaded();
        return chat != null && matchesSet(chat.username, chat.usernames, OFFICIAL);
    }

    public static synchronized boolean isDeveloper(TLRPC.User user) {
        ensureLoaded();
        return user != null && matchesSet(user.username, user.usernames, DEVELOPERS);
    }

    public static synchronized boolean isTester(TLRPC.User user) {
        ensureLoaded();
        return user != null && matchesSet(user.username, user.usernames, TESTERS);
    }

    public static boolean hasBadge(TLRPC.User user) {
        return isCreator(user) || isOfficial(user) || isDeveloper(user) || isTester(user);
    }

    public static synchronized boolean hasBadge(TLRPC.Chat chat) {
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
