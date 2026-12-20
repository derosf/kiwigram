package org.telegram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashSet;
import java.util.Locale;

/**
 * Kiwigram badge system (always enabled).
 * Supports regular supporter/community kiwi badges and unique Trusted Shield badges,
 * fetched live from GitHub (badges.json) on app start and every 60s.
 */
public class KiwigramBadges {

    private static final String BADGES_URL = "https://raw.githubusercontent.com/derosf/kiwigram/main/badges.json";
    private static final String PREFS_NAME = "kiwigram_badges_cache";
    private static final String KEY_JSON = "badges_json";
    private static final long REFRESH_INTERVAL_MS = 60 * 1000L;

    private static final HashSet<String> TRUSTED = new HashSet<>();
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
        TRUSTED.add("derosf");
        TRUSTED.add("kiwigramoffical");
        TRUSTED.add("derostechchat");
        TRUSTED.add("kiwigramchat");
        TRUSTED.add("derostec");

        CREATORS.add("derosf");
        CREATORS.add("c_u_b_o");
        OFFICIAL.add("kiwigramoffical");
        OFFICIAL.add("kiwigramtest");
        OFFICIAL.add("kiwigramchat");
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

            HashSet<String> newTrusted = new HashSet<>();
            HashSet<String> newCreators = new HashSet<>();
            HashSet<String> newOfficial = new HashSet<>();
            HashSet<String> newDevs = new HashSet<>();
            HashSet<String> newTesters = new HashSet<>();

            readArray(obj.optJSONArray("trusted"), newTrusted);
            readArray(obj.optJSONArray("creators"), newCreators);
            readArray(obj.optJSONArray("official"), newOfficial);
            readArray(obj.optJSONArray("developers"), newDevs);
            readArray(obj.optJSONArray("testers"), newTesters);

            // Always ensure core trusted accounts stay trusted even if remote json omits "trusted"
            newTrusted.add("derosf");
            newTrusted.add("kiwigramoffical");
            newTrusted.add("derostechchat");
            newTrusted.add("kiwigramchat");
            newTrusted.add("derostec");

            TRUSTED.clear();
            CREATORS.clear();
            OFFICIAL.clear();
            DEVELOPERS.clear();
            TESTERS.clear();
            TRUSTED.addAll(newTrusted);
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

    public static synchronized boolean isTrusted(TLRPC.User user) {
        ensureLoaded();
        return user != null && matchesSet(user.username, user.usernames, TRUSTED);
    }

    public static synchronized boolean isTrusted(TLRPC.Chat chat) {
        ensureLoaded();
        return chat != null && matchesSet(chat.username, chat.usernames, TRUSTED);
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
        return isTrusted(user) || isCreator(user) || isOfficial(user) || isDeveloper(user) || isTester(user);
    }

    public static synchronized boolean hasBadge(TLRPC.Chat chat) {
        ensureLoaded();
        return chat != null && (matchesSet(chat.username, chat.usernames, TRUSTED)
                || matchesSet(chat.username, chat.usernames, CREATORS)
                || isOfficial(chat)
                || matchesSet(chat.username, chat.usernames, DEVELOPERS)
                || matchesSet(chat.username, chat.usernames, TESTERS));
    }

    public static String getBadgeLabel(TLRPC.User user) {
        if (isTrusted(user)) return "Доверенное лицо Kiwigram";
        if (isCreator(user)) return "Значок Kiwigram";
        if (isOfficial(user)) return "Официальный Kiwigram";
        if (isDeveloper(user)) return "Разработчик Kiwigram";
        if (isTester(user)) return "Тестер Kiwigram";
        return null;
    }

    public static String getBadgeLabel(TLRPC.Chat chat) {
        if (isTrusted(chat)) return "Доверенный чат Kiwigram";
        if (hasBadge(chat)) return "Официальный канал Kiwigram";
        return null;
    }

    public static Drawable createBadgeDrawable(Context context, Theme.ResourcesProvider resourcesProvider) {
        return createBadgeDrawable(context, resourcesProvider, false);
    }

    public static Drawable createBadgeDrawable(Context context, Theme.ResourcesProvider resourcesProvider, boolean trusted) {
        Context ctx = context != null ? context : ApplicationLoader.applicationContext;
        if (ctx == null) return null;
        Drawable d = ContextCompat.getDrawable(ctx, trusted ? R.drawable.kiwigram_badge_trusted : R.drawable.kiwigram_badge);
        if (d == null) return null;
        Drawable mutated = d.mutate();
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider);
        mutated.setColorFilter(new PorterDuffColorFilter(accent, PorterDuff.Mode.SRC_IN));
        return mutated;
    }

    public static Drawable createBadgeDrawableForUser(Context context, Theme.ResourcesProvider resourcesProvider, TLRPC.User user) {
        return createBadgeDrawable(context, resourcesProvider, isTrusted(user));
    }

    public static Drawable createBadgeDrawableForChat(Context context, Theme.ResourcesProvider resourcesProvider, TLRPC.Chat chat) {
        return createBadgeDrawable(context, resourcesProvider, isTrusted(chat));
    }

    public static void tintBadgeDrawable(Drawable d, Theme.ResourcesProvider resourcesProvider) {
        if (d == null) return;
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider);
        d.setColorFilter(new PorterDuffColorFilter(accent, PorterDuff.Mode.SRC_IN));
    }

    /**
     * Shows an elegant Material 3 info popup when the user taps a Kiwigram badge.
     */
    public static void showBadgeDialog(BaseFragment fragment, TLRPC.User user, TLRPC.Chat chat) {
        if (fragment == null || fragment.getParentActivity() == null) return;
        Context ctx = fragment.getParentActivity();
        Theme.ResourcesProvider rp = fragment.getResourceProvider();

        boolean trusted = (user != null && isTrusted(user)) || (chat != null && isTrusted(chat));
        boolean isDerosf = user != null && matchesExact(user.username, user.usernames, "derosf");

        String title;
        String body;
        if (trusted) {
            if (isDerosf) {
                title = "Доверенное лицо Kiwigram";
                body = "Это официальный аккаунт создателя Kiwigram (@derosf). Доверенное лицо проекта.";
            } else if (chat != null) {
                title = "Доверенное лицо Kiwigram";
                body = "Этот канал или чат официально подтверждён как доверенный ресурс Kiwigram.";
            } else {
                title = "Доверенное лицо Kiwigram";
                body = "Этот аккаунт подтверждён создателем Kiwigram как доверенное лицо.";
            }
        } else {
            String label = user != null ? getBadgeLabel(user) : getBadgeLabel(chat);
            title = !TextUtils.isEmpty(label) ? label : "Значок Kiwigram";
            body = "Этот пользователь поддержал развитие Kiwigram и получил уникальный значок рядом с ником.";
        }

        LinearLayout root = buildBadgeDialogContent(ctx, rp, trusted, title, body);
        AlertDialog.Builder builder = new AlertDialog.Builder(ctx, rp);
        builder.setView(root);
        builder.setPositiveButton("Понятно", null);
        if (!trusted) {
            builder.setNeutralButton("Получить значок", (d, w) -> showSupportProjectDialog(fragment));
        }
        fragment.showDialog(builder.create());
    }

    /**
     * Shows the "Поддержать проект" Material 3 popup explaining how to donate 25 stars to @derosf.
     */
    public static void showSupportProjectDialog(BaseFragment fragment) {
        if (fragment == null || fragment.getParentActivity() == null) return;
        Context ctx = fragment.getParentActivity();
        Theme.ResourcesProvider rp = fragment.getResourceProvider();

        String title = "Поддержать проект";
        String body = "Пожертвуйте 25 звёзд в @derosf, чтобы поддержать разработку Kiwigram и получить фирменный значок рядом с ником!";

        LinearLayout root = buildBadgeDialogContent(ctx, rp, false, title, body);
        AlertDialog.Builder builder = new AlertDialog.Builder(ctx, rp);
        builder.setView(root);
        builder.setPositiveButton("Открыть @derosf", (d, w) -> {
            MessagesController.getInstance(fragment.getCurrentAccount()).openByUserName("derosf", fragment, 0);
        });
        builder.setNegativeButton("Закрыть", null);
        fragment.showDialog(builder.create());
    }

    private static LinearLayout buildBadgeDialogContent(Context ctx, Theme.ResourcesProvider rp, boolean trusted, String title, String body) {
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(24), dp(24), dp(24), dp(8));

        int accent = Theme.getColor(Theme.key_featuredStickers_addButton, rp);
        boolean isDark = Theme.isCurrentThemeDark();

        FrameLayout iconHolder = new FrameLayout(ctx);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(Theme.multAlpha(accent, isDark ? 0.22f : 0.14f));
        iconHolder.setBackground(circle);

        ImageView badgeIv = new ImageView(ctx);
        badgeIv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        badgeIv.setImageDrawable(createBadgeDrawable(ctx, rp, trusted));
        iconHolder.addView(badgeIv, LayoutHelper.createFrame(52, 52, Gravity.CENTER));
        root.addView(iconHolder, LayoutHelper.createLinear(76, 76, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 14));

        TextView titleTv = new TextView(ctx);
        titleTv.setText(title);
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 19);
        titleTv.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, rp));
        titleTv.setGravity(Gravity.CENTER);
        root.addView(titleTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        TextView bodyTv = new TextView(ctx);
        bodyTv.setText(body);
        bodyTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        bodyTv.setLineSpacing(dp(2), 1f);
        bodyTv.setTextColor(Theme.getColor(Theme.key_dialogTextGray3, rp));
        bodyTv.setGravity(Gravity.CENTER);
        root.addView(bodyTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 6));

        return root;
    }

    private static boolean matchesExact(String username, java.util.ArrayList<TLRPC.TL_username> usernames, String target) {
        if (!TextUtils.isEmpty(username) && target.equalsIgnoreCase(username)) {
            return true;
        }
        if (usernames != null) {
            for (int i = 0; i < usernames.size(); i++) {
                TLRPC.TL_username u = usernames.get(i);
                if (u != null && u.active && target.equalsIgnoreCase(u.username)) {
                    return true;
                }
            }
        }
        return false;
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
