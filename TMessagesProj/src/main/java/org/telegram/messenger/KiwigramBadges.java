package org.telegram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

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
 * Supports:
 *  - CREATOR_DEROSF: rounded-corner colorful Kiwigram app icon for @derosf
 *  - TRUSTED: animated shimmering accent-gradient kiwi badge for trusted accounts & chats
 *  - REGULAR: Cherrygram-style translucent scalloped background + opaque kiwi logo tinted to accent
 * Fetched live from GitHub (badges.json) on app start and every 60s.
 */
public class KiwigramBadges {

    public enum BadgeType {
        NONE,
        REGULAR,
        TRUSTED,
        CREATOR_DEROSF
    }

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

    private static volatile Bitmap cachedKiwiBadgeBitmap;
    private static volatile Bitmap cachedCreatorIconBitmap;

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

    public static boolean isCreatorDerosf(TLRPC.User user) {
        return user != null && matchesExact(user.username, user.usernames, "derosf");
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
        return getBadgeType(user) != BadgeType.NONE;
    }

    public static boolean hasBadge(TLRPC.Chat chat) {
        return getBadgeType(chat) != BadgeType.NONE;
    }

    public static synchronized BadgeType getBadgeType(TLRPC.User user) {
        if (user == null) return BadgeType.NONE;
        ensureLoaded();
        if (isCreatorDerosf(user)) {
            return BadgeType.CREATOR_DEROSF;
        }
        if (matchesSet(user.username, user.usernames, TRUSTED)) {
            return BadgeType.TRUSTED;
        }
        if (matchesSet(user.username, user.usernames, CREATORS)
                || matchesSet(user.username, user.usernames, OFFICIAL)
                || matchesSet(user.username, user.usernames, DEVELOPERS)
                || matchesSet(user.username, user.usernames, TESTERS)) {
            return BadgeType.REGULAR;
        }
        return BadgeType.NONE;
    }

    public static synchronized BadgeType getBadgeType(TLRPC.Chat chat) {
        if (chat == null) return BadgeType.NONE;
        ensureLoaded();
        if (matchesSet(chat.username, chat.usernames, TRUSTED)) {
            return BadgeType.TRUSTED;
        }
        if (matchesSet(chat.username, chat.usernames, CREATORS)
                || matchesSet(chat.username, chat.usernames, OFFICIAL)
                || matchesSet(chat.username, chat.usernames, DEVELOPERS)
                || matchesSet(chat.username, chat.usernames, TESTERS)) {
            return BadgeType.REGULAR;
        }
        return BadgeType.NONE;
    }

    public static String getBadgeLabel(TLRPC.User user) {
        if (isCreatorDerosf(user)) return "Создатель Kiwigram";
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

    private static Bitmap getKiwiBadgeBitmap(Context ctx) {
        if (cachedKiwiBadgeBitmap != null && !cachedKiwiBadgeBitmap.isRecycled()) {
            return cachedKiwiBadgeBitmap;
        }
        Context appCtx = ctx != null ? ctx.getApplicationContext() : ApplicationLoader.applicationContext;
        if (appCtx == null) return null;
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inScaled = false;
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            cachedKiwiBadgeBitmap = BitmapFactory.decodeResource(appCtx.getResources(), R.drawable.kiwigram_badge, opts);
        } catch (Throwable ignored) {
        }
        return cachedKiwiBadgeBitmap;
    }

    private static Bitmap getCreatorIconBitmap(Context ctx) {
        if (cachedCreatorIconBitmap != null && !cachedCreatorIconBitmap.isRecycled()) {
            return cachedCreatorIconBitmap;
        }
        Context appCtx = ctx != null ? ctx.getApplicationContext() : ApplicationLoader.applicationContext;
        if (appCtx == null) return null;
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inScaled = false;
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            cachedCreatorIconBitmap = BitmapFactory.decodeResource(appCtx.getResources(), R.drawable.kiwigram_creator_badge, opts);
        } catch (Throwable ignored) {
        }
        return cachedCreatorIconBitmap;
    }

    public static Drawable createBadgeDrawable(Context context, Theme.ResourcesProvider resourcesProvider) {
        return createBadgeDrawable(context, resourcesProvider, BadgeType.REGULAR, 20);
    }

    public static Drawable createBadgeDrawable(Context context, Theme.ResourcesProvider resourcesProvider, boolean trusted) {
        return createBadgeDrawable(context, resourcesProvider, trusted ? BadgeType.TRUSTED : BadgeType.REGULAR, 20);
    }

    public static KiwigramBadgeDrawable createBadgeDrawable(Context context, Theme.ResourcesProvider resourcesProvider, BadgeType type, int sizeDp) {
        if (type == null || type == BadgeType.NONE) return null;
        Context ctx = context != null ? context : ApplicationLoader.applicationContext;
        if (ctx == null) return null;
        return new KiwigramBadgeDrawable(ctx, resourcesProvider, type, sizeDp);
    }

    public static KiwigramBadgeDrawable createBadgeDrawableForUser(Context context, Theme.ResourcesProvider resourcesProvider, TLRPC.User user) {
        return createBadgeDrawableForUser(context, resourcesProvider, user, 20);
    }

    public static KiwigramBadgeDrawable createBadgeDrawableForUser(Context context, Theme.ResourcesProvider resourcesProvider, TLRPC.User user, int sizeDp) {
        return createBadgeDrawable(context, resourcesProvider, getBadgeType(user), sizeDp);
    }

    public static KiwigramBadgeDrawable createBadgeDrawableForChat(Context context, Theme.ResourcesProvider resourcesProvider, TLRPC.Chat chat) {
        return createBadgeDrawableForChat(context, resourcesProvider, chat, 20);
    }

    public static KiwigramBadgeDrawable createBadgeDrawableForChat(Context context, Theme.ResourcesProvider resourcesProvider, TLRPC.Chat chat, int sizeDp) {
        return createBadgeDrawable(context, resourcesProvider, getBadgeType(chat), sizeDp);
    }

    public static void tintBadgeDrawable(Drawable d, Theme.ResourcesProvider resourcesProvider) {
        if (d instanceof KiwigramBadgeDrawable) {
            ((KiwigramBadgeDrawable) d).setResourcesProvider(resourcesProvider);
            return;
        }
        if (d == null) return;
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider);
        d.setColorFilter(new PorterDuffColorFilter(accent, PorterDuff.Mode.SRC_IN));
    }

    /**
     * Custom crisp badge drawable with explicit dp intrinsic sizing:
     *  - CREATOR_DEROSF: rounded-square colorful Kiwigram app icon
     *  - TRUSTED: live shimmering accent-derived gradient over the kiwi badge
     *  - REGULAR: accent-tinted Cherrygram-style translucent-bg + opaque kiwi badge
     */
    public static class KiwigramBadgeDrawable extends Drawable {

        private static final long SHIMMER_PERIOD_MS = 2200L;

        private final Context context;
        private Theme.ResourcesProvider resourcesProvider;
        private final BadgeType badgeType;
        private final int sizePx;

        private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint gradientPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Rect srcRect = new Rect();
        private final RectF boundsF = new RectF();
        private final Path clipPath = new Path();
        private final Matrix shaderMatrix = new Matrix();

        private int cachedAccent = 0;
        private boolean hasCachedAccent = false;
        private float cachedSpan = 0f;
        private LinearGradient cachedGradient;
        private PorterDuffColorFilter cachedRegularFilter;
        private int alpha = 255;

        public KiwigramBadgeDrawable(Context context, Theme.ResourcesProvider resourcesProvider, BadgeType badgeType, int sizeDp) {
            this.context = context != null ? context.getApplicationContext() : ApplicationLoader.applicationContext;
            this.resourcesProvider = resourcesProvider;
            this.badgeType = badgeType != null ? badgeType : BadgeType.REGULAR;
            this.sizePx = Math.max(1, dp(sizeDp));
            this.gradientPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        }

        public BadgeType getBadgeType() {
            return badgeType;
        }

        public boolean isAnimated() {
            return badgeType == BadgeType.TRUSTED;
        }

        public void setResourcesProvider(Theme.ResourcesProvider resourcesProvider) {
            this.resourcesProvider = resourcesProvider;
        }

        @Override
        public int getIntrinsicWidth() {
            return sizePx;
        }

        @Override
        public int getIntrinsicHeight() {
            return sizePx;
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect bounds = getBounds();
            if (bounds.isEmpty() || alpha <= 0) return;

            int w = bounds.width();
            int h = bounds.height();
            if (w <= 0 || h <= 0) return;

            if (badgeType == BadgeType.CREATOR_DEROSF) {
                Bitmap bmp = getCreatorIconBitmap(context);
                if (bmp == null || bmp.isRecycled()) return;
                int bw = bmp.getWidth();
                int bh = bmp.getHeight();
                // Crop 8% margin so the kiwi fills the rounded square cleanly with zero edge artifact
                int insetX = (int) (bw * 0.08f);
                int insetY = (int) (bh * 0.08f);
                srcRect.set(insetX, insetY, bw - insetX, bh - insetY);
                boundsF.set(bounds);
                float radius = Math.min(w, h) * 0.28f;
                clipPath.reset();
                clipPath.addRoundRect(boundsF, radius, radius, Path.Direction.CW);
                bitmapPaint.setColorFilter(null);
                bitmapPaint.setAlpha(alpha);
                canvas.save();
                canvas.clipPath(clipPath);
                canvas.drawBitmap(bmp, srcRect, boundsF, bitmapPaint);
                canvas.restore();
                return;
            }

            Bitmap badgeBmp = getKiwiBadgeBitmap(context);
            if (badgeBmp == null || badgeBmp.isRecycled()) return;
            // Trim empty transparent outer margin of kiwigram_badge.png (~6.5%) so the badge fills its full bounds
            int bbw = badgeBmp.getWidth();
            int bbh = badgeBmp.getHeight();
            int padX = (int) (bbw * 0.065f);
            int padY = (int) (bbh * 0.065f);
            srcRect.set(padX, padY, bbw - padX, bbh - padY);
            boundsF.set(bounds);

            int accent = Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider);

            if (badgeType == BadgeType.TRUSTED) {
                float span = Math.max(w, h) * 1.85f;
                if (cachedGradient == null || !hasCachedAccent || cachedAccent != accent || Math.abs(cachedSpan - span) > 0.5f) {
                    cachedAccent = accent;
                    hasCachedAccent = true;
                    cachedSpan = span;

                    float[] hsv = new float[3];
                    Color.colorToHSV(accent, hsv);

                    // Deep dark tone of accent (e.g., dark navy blue for blue accent)
                    float[] hsvDark = new float[] {
                            (hsv[0] + 12f) % 360f,
                            Math.min(1f, hsv[1] * 1.25f + 0.08f),
                            Math.max(0.28f, hsv[2] * 0.46f)
                    };
                    // Base vibrant accent
                    float[] hsvMid = new float[] {
                            hsv[0],
                            Math.min(1f, hsv[1] * 1.06f),
                            Math.max(0.54f, hsv[2])
                    };
                    // Luminous bright highlight of accent
                    float[] hsvBright = new float[] {
                            (hsv[0] - 10f + 360f) % 360f,
                            Math.max(0.18f, hsv[1] * 0.56f),
                            Math.min(1f, hsv[2] + (1f - hsv[2]) * 0.62f + 0.14f)
                    };

                    int darkColor = Color.HSVToColor(255, hsvDark);
                    int midColor = Color.HSVToColor(255, hsvMid);
                    int brightColor = Color.HSVToColor(255, hsvBright);

                    cachedGradient = new LinearGradient(
                            0f, 0f, span, span,
                            new int[] { darkColor, midColor, brightColor, midColor, darkColor },
                            new float[] { 0f, 0.25f, 0.5f, 0.75f, 1f },
                            Shader.TileMode.REPEAT
                    );
                }

                float phase = (SystemClock.uptimeMillis() % SHIMMER_PERIOD_MS) / (float) SHIMMER_PERIOD_MS;
                shaderMatrix.reset();
                shaderMatrix.setTranslate(bounds.left + phase * span, bounds.top + phase * span);
                cachedGradient.setLocalMatrix(shaderMatrix);
                gradientPaint.setShader(cachedGradient);

                bitmapPaint.setColorFilter(null);
                bitmapPaint.setAlpha(alpha);

                int saveCount = canvas.saveLayer(boundsF, null);
                canvas.drawBitmap(badgeBmp, srcRect, boundsF, bitmapPaint);
                canvas.drawRect(boundsF, gradientPaint);
                canvas.restoreToCount(saveCount);

                // Keep shimmering smoothly while drawn on screen
                invalidateSelf();
                return;
            }

            // BadgeType.REGULAR: Cherrygram-style translucent bg + opaque kiwi tinted to accent
            if (cachedRegularFilter == null || !hasCachedAccent || cachedAccent != accent) {
                cachedAccent = accent;
                hasCachedAccent = true;
                cachedRegularFilter = new PorterDuffColorFilter(accent, PorterDuff.Mode.SRC_IN);
            }
            bitmapPaint.setColorFilter(cachedRegularFilter);
            bitmapPaint.setAlpha(alpha);
            canvas.drawBitmap(badgeBmp, srcRect, boundsF, bitmapPaint);
        }

        @Override
        public void setAlpha(int alpha) {
            if (this.alpha != alpha) {
                this.alpha = alpha;
                invalidateSelf();
            }
        }

        @Override
        public int getAlpha() {
            return alpha;
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            // Intentionally managed internally so creator icon & trusted gradient are never overwritten by external tints
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /**
     * Shows an elegant Material 3 info popup when the user taps a Kiwigram badge.
     */
    public static void showBadgeDialog(BaseFragment fragment, TLRPC.User user, TLRPC.Chat chat) {
        if (fragment == null || fragment.getParentActivity() == null) return;
        Context ctx = fragment.getParentActivity();
        Theme.ResourcesProvider rp = fragment.getResourceProvider();

        BadgeType type = user != null ? getBadgeType(user) : getBadgeType(chat);
        boolean isCreatorDerosf = type == BadgeType.CREATOR_DEROSF;
        boolean isTrusted = isCreatorDerosf || type == BadgeType.TRUSTED;

        String title;
        String body;
        if (isCreatorDerosf) {
            title = "Создатель Kiwigram";
            body = "Это официальный аккаунт создателя Kiwigram (@derosf). Доверенное лицо проекта.";
        } else if (type == BadgeType.TRUSTED) {
            if (chat != null) {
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

        LinearLayout root = buildBadgeDialogContent(ctx, rp, type != BadgeType.NONE ? type : BadgeType.REGULAR, title, body);
        AlertDialog.Builder builder = new AlertDialog.Builder(ctx, rp);
        builder.setView(root);
        builder.setPositiveButton("Понятно", null);
        if (!isTrusted) {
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

        TLRPC.User me = UserConfig.getInstance(fragment.getCurrentAccount()).getCurrentUser();
        BadgeType myType = getBadgeType(me);
        if (myType != BadgeType.NONE) {
            String title = "Поддержка проекта";
            String body = "Спасибо за поддержку проекта для дальнейшего развития";
            LinearLayout root = buildBadgeDialogContent(ctx, rp, myType, title, body);
            AlertDialog.Builder builder = new AlertDialog.Builder(ctx, rp);
            builder.setView(root);
            builder.setPositiveButton("Закрыть", null);
            fragment.showDialog(builder.create());
            return;
        }

        String title = "Поддержать проект";
        String body = "Пожертвовать 25 звёзд на аккаунт @derosf, чтобы поддержать разработку Kiwigram и получить фирменный значок рядом с ником.";

        LinearLayout root = buildBadgeDialogContent(ctx, rp, BadgeType.REGULAR, title, body);
        AlertDialog.Builder builder = new AlertDialog.Builder(ctx, rp);
        builder.setView(root);
        builder.setPositiveButton("Открыть @derosf", (d, w) -> {
            MessagesController.getInstance(fragment.getCurrentAccount()).openByUserName("derosf", fragment, 0);
        });
        builder.setNegativeButton("Закрыть", null);
        fragment.showDialog(builder.create());
    }

    private static LinearLayout buildBadgeDialogContent(Context ctx, Theme.ResourcesProvider rp, BadgeType type, String title, String body) {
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
        badgeIv.setImageDrawable(createBadgeDrawable(ctx, rp, type, 52));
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
