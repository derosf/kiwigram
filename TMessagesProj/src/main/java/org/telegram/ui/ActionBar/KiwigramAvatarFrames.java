package org.telegram.ui.ActionBar;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.LruCache;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;

/**
 * Рамки вокруг аватарки (бета), сохраняются отдельно для каждого аккаунта.
 *
 * Картинки заранее подогнаны под каждую форму из {@link KiwigramAvatarShape}.
 * Чтобы рамку видели другие пользователи Kiwigram, в конец «О себе» добавляется
 * короткая метка из невидимых символов (совместима с меткой {@link KiwigramBannerSync}).
 */
public final class KiwigramAvatarFrames {

    public static final int NONE = 0;
    public static final int COUNT = 15;
    public static final String[] NAMES = {
            "Радужный кот", "Листья", "Розы", "Фиалки", "Черепа", "Шипы",
            "Сакура", "Пионы", "Алые шипы", "Ёлка", "Вишня", "Венок",
            "Плющ", "Готика", "Череп и розы"
    };

    /** Половина стороны картинки рамки относительно радиуса аватарки. */
    public static final float SCALE = 1.65f;

    private static final int[][] RES = {
            {R.drawable.kiwi_frame_nyan_0, R.drawable.kiwi_frame_nyan_1, R.drawable.kiwi_frame_nyan_2, R.drawable.kiwi_frame_nyan_3},
            {R.drawable.kiwi_frame_leaf_0, R.drawable.kiwi_frame_leaf_1, R.drawable.kiwi_frame_leaf_2, R.drawable.kiwi_frame_leaf_3},
            {R.drawable.kiwi_frame_rose_0, R.drawable.kiwi_frame_rose_1, R.drawable.kiwi_frame_rose_2, R.drawable.kiwi_frame_rose_3},
            {R.drawable.kiwi_frame_violet_0, R.drawable.kiwi_frame_violet_1, R.drawable.kiwi_frame_violet_2, R.drawable.kiwi_frame_violet_3},
            {R.drawable.kiwi_frame_skull_0, R.drawable.kiwi_frame_skull_1, R.drawable.kiwi_frame_skull_2, R.drawable.kiwi_frame_skull_3},
            {R.drawable.kiwi_frame_thorn_0, R.drawable.kiwi_frame_thorn_1, R.drawable.kiwi_frame_thorn_2, R.drawable.kiwi_frame_thorn_3},
            {R.drawable.kiwi_frame_sakura_0, R.drawable.kiwi_frame_sakura_1, R.drawable.kiwi_frame_sakura_2, R.drawable.kiwi_frame_sakura_3},
            {R.drawable.kiwi_frame_peony_0, R.drawable.kiwi_frame_peony_1, R.drawable.kiwi_frame_peony_2, R.drawable.kiwi_frame_peony_3},
            {R.drawable.kiwi_frame_crimson_0, R.drawable.kiwi_frame_crimson_1, R.drawable.kiwi_frame_crimson_2, R.drawable.kiwi_frame_crimson_3},
            {R.drawable.kiwi_frame_xmas_0, R.drawable.kiwi_frame_xmas_1, R.drawable.kiwi_frame_xmas_2, R.drawable.kiwi_frame_xmas_3},
            {R.drawable.kiwi_frame_cherry_0, R.drawable.kiwi_frame_cherry_1, R.drawable.kiwi_frame_cherry_2, R.drawable.kiwi_frame_cherry_3},
            {R.drawable.kiwi_frame_wreath_0, R.drawable.kiwi_frame_wreath_1, R.drawable.kiwi_frame_wreath_2, R.drawable.kiwi_frame_wreath_3},
            {R.drawable.kiwi_frame_ivy_0, R.drawable.kiwi_frame_ivy_1, R.drawable.kiwi_frame_ivy_2, R.drawable.kiwi_frame_ivy_3},
            {R.drawable.kiwi_frame_gothic_0, R.drawable.kiwi_frame_gothic_1, R.drawable.kiwi_frame_gothic_2, R.drawable.kiwi_frame_gothic_3},
            {R.drawable.kiwi_frame_roskull_0, R.drawable.kiwi_frame_roskull_1, R.drawable.kiwi_frame_roskull_2, R.drawable.kiwi_frame_roskull_3}
    };

    private static final String PREFS = "kiwigram_avatar_frames";
    // метка: префикс + невидимые символы с номером рамки (первые 6 — 3-символьные для обратной совместимости, 7..15 — 4-символьные)
    private static final String PREFIX = "\u200D\u200C\u200D";
    private static final String[] CODES = {
            "\u200C\u200D\u200C", "\u200D\u200C\u200C", "\u200D\u200D\u200C",
            "\u200C\u200C\u200D", "\u200C\u200D\u200D", "\u200D\u200C\u200D",
            "\u200C\u200C\u200C\u200C", "\u200C\u200C\u200C\u200D", "\u200C\u200C\u200D\u200C",
            "\u200C\u200C\u200D\u200D", "\u200C\u200D\u200C\u200C", "\u200C\u200D\u200C\u200D",
            "\u200C\u200D\u200D\u200C", "\u200C\u200D\u200D\u200D", "\u200D\u200C\u200C\u200C"
    };

    private static final LruCache<Integer, Bitmap> cache = new LruCache<>(24);
    private static final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final RectF dst = new RectF();

    private KiwigramAvatarFrames() {}

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String accKey(String base) {
        return base + "_" + KiwigramThemeConfig.getCurrentAccountTag();
    }

    public static boolean isEnabled() { return prefs().getBoolean(accKey("enabled"), false); }
    public static void setEnabled(boolean v) { prefs().edit().putBoolean(accKey("enabled"), v).apply(); }

    public static int getSelected() { return Math.max(1, Math.min(COUNT, prefs().getInt(accKey("frame"), 1))); }
    public static void setSelected(int id) { prefs().edit().putInt(accKey("frame"), id).apply(); }

    /** Рамка, которая сейчас надета на текущем аккаунте (0 — никакой). */
    public static int getOwnFrame() { return isEnabled() ? getSelected() : NONE; }

    public static boolean isPublish() { return prefs().getBoolean(accKey("publish"), false); }
    public static void setPublish(boolean v) { prefs().edit().putBoolean(accKey("publish"), v).apply(); }

    public static boolean isShowOthers() { return prefs().getBoolean("show_others", true); }
    public static void setShowOthers(boolean v) { prefs().edit().putBoolean("show_others", v).apply(); }

    /** Своя рамка на чужих профилях (только на текущем аккаунте). */
    public static boolean isShowOnOthers() { return prefs().getBoolean(accKey("show_on_others"), false); }
    public static void setShowOnOthers(boolean v) { prefs().edit().putBoolean(accKey("show_on_others"), v).apply(); }

    public static void reset() {
        prefs().edit()
                .remove(accKey("enabled"))
                .remove(accKey("frame"))
                .remove(accKey("publish"))
                .remove(accKey("show_on_others"))
                .apply();
    }

    public static int decode(String about) {
        if (about == null) return NONE;
        // Check longer 4-char codes first so they are never shadowed by 3-char prefixes
        for (int i = CODES.length - 1; i >= 0; i--) {
            if (about.contains(PREFIX + CODES[i])) return i + 1;
        }
        return NONE;
    }

    public static String strip(String about) {
        if (about == null) return null;
        for (int i = CODES.length - 1; i >= 0; i--) {
            about = about.replace(PREFIX + CODES[i], "");
        }
        return KiwigramBannerSync.strip(about);
    }

    public static String withMarker(String about, int frame) {
        String bannerMarker = KiwigramBannerSync.extractRawMarker(about);
        String clean = strip(about == null ? "" : about);
        String res = frame == NONE ? clean : clean + PREFIX + CODES[frame - 1];
        return bannerMarker.isEmpty() ? res : res + bannerMarker;
    }

    /** Рисует рамку вокруг аватарки, занимающей квадрат с центром (cx, cy) и радиусом r. */
    public static void draw(Canvas canvas, float cx, float cy, float r, int frame, float alpha) {
        if (frame <= NONE || frame > COUNT || r <= 0 || alpha <= 0) return;
        int shape = KiwigramAvatarShape.sanitize(KiwigramAvatarShape.current);
        int res = RES[frame - 1][shape];
        Bitmap bmp = cache.get(res);
        if (bmp == null) {
            bmp = BitmapFactory.decodeResource(ApplicationLoader.applicationContext.getResources(), res);
            if (bmp == null) return;
            cache.put(res, bmp);
        }
        float half = r * SCALE;
        dst.set(cx - half, cy - half, cx + half, cy + half);
        paint.setAlpha((int) (255 * Math.min(1f, alpha)));
        canvas.drawBitmap(bmp, null, dst, paint);
    }

    public interface Result {
        void onResult(String errorOrNull);
    }

    /** Записывает (или убирает) метку в «О себе» текущего аккаунта и проверяет, что сервер её сохранил. */
    public static void sync(int account, Result result) {
        final int frame = isPublish() ? getOwnFrame() : NONE;
        loadFull(account, full -> {
            if (full == null) {
                result.onResult("Не удалось получить профиль, проверьте сеть");
                return;
            }
            String old = full.about == null ? "" : full.about;
            String next = withMarker(old, frame);
            if (next.equals(old)) {
                result.onResult(null);
                return;
            }
            if (frame != NONE && next.length() > MessagesController.getInstance(account).getAboutLimit()) {
                result.onResult("Сократите «О себе» на несколько символов: метке рамки не хватает места");
                return;
            }
            TL_account.updateProfile req = new TL_account.updateProfile();
            req.about = next;
            req.flags |= 4;
            ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
                if (error != null) {
                    result.onResult("Telegram отклонил изменение: " + error.text);
                    return;
                }
                loadFull(account, saved -> {
                    if (saved == null) {
                        result.onResult("Не удалось проверить, сохранилась ли метка");
                        return;
                    }
                    MessagesController controller = MessagesController.getInstance(account);
                    long self = UserConfig.getInstance(account).getClientUserId();
                    TLRPC.UserFull cached = controller.getUserFull(self);
                    if (cached != null) cached.about = saved.about;
                    result.onResult(frame != NONE && decode(saved.about) != frame
                            ? "Telegram удалил метку — другие не увидят рамку" : null);
                });
            }));
        });
    }

    private interface FullCallback {
        void onLoaded(TLRPC.UserFull full);
    }

    private static void loadFull(int account, FullCallback callback) {
        TLRPC.TL_users_getFullUser req = new TLRPC.TL_users_getFullUser();
        req.id = new TLRPC.TL_inputUserSelf();
        ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() ->
                callback.onLoaded(response instanceof TLRPC.TL_users_userFull ? ((TLRPC.TL_users_userFull) response).full_user : null)));
    }
}
