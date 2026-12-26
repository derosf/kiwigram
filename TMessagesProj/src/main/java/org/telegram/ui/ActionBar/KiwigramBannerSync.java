package org.telegram.ui.ActionBar;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.text.TextUtils;
import android.util.Base64;
import android.util.LruCache;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.HashSet;
import java.util.Set;

/**
 * Global cross-user profile banner sync for Kiwigram (per-account, zero-server, ultra-compact):
 * - Gradient presets take ONLY 3 invisible chars in bio (\u2061 + 1 base-6 char + \u2062).
 * - Custom photo banners upload to freeimage.host (iili.io, fast globally & in Russia) with catbox.moe fallback,
 *   and pack the short alphanumeric ID via base-62 -> base-6 into ~18-20 invisible chars so it fits
 *   comfortably inside Telegram's 70-char bio limit alongside normal bio text & avatar frames.
 * - Enabled by default so all Kiwigram users see each other's banners automatically.
 */
public final class KiwigramBannerSync {

    private static final String PREFS = "kiwigram_banner_sync";
    private static final String KEY_PUBLISH = "publish_banner";
    private static final String KEY_SHOW_OTHERS = "show_other_banners";
    private static final String KEY_UPLOADED_TAG = "uploaded_banner_tag";

    // Public anonymous guest upload key documented on freeimage.host/page/api
    private static final String FREEIMAGE_PUBLIC_KEY = "6d207e02198a847aa98d0a2a901485a5";

    // Ultra-compact invisible delimiters (never collide with KiwigramAvatarFrames's \u200D\u200C\u200D)
    private static final char START_CHAR = '\u2061';
    private static final char END_CHAR = '\u2062';
    private static final String START_STR = "\u2061";
    private static final String END_STR = "\u2062";
    // Legacy v1 delimiters (still stripped cleanly)
    private static final String LEGACY_START = "\u2060\u200B\u2060";
    private static final String LEGACY_END = "\u2060\u200C\u2060";

    // 6 invisible format chars for base-6 packing
    private static final char[] BASE6 = new char[]{'\u200B', '\u200C', '\u200D', '\u2060', '\u2063', '\u2064'};
    private static final String BASE62 = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final BigInteger BI_6 = BigInteger.valueOf(6);
    private static final BigInteger BI_62 = BigInteger.valueOf(62);

    private static final int HOST_IILI_JPG = 0;
    private static final int HOST_CATBOX_JPG = 1;
    private static final int HOST_IILI_PNG = 2;
    private static final int HOST_IILI_WEBP = 3;

    private static final LruCache<String, Bitmap> remoteCache = new LruCache<>(12);
    private static final Set<String> loadingKeys = new HashSet<>();

    public static final class DecodedBanner {
        public final boolean isCustomPhoto;
        public final int presetIndex;
        public final String imageUrl;
        public final String cacheKey;

        private DecodedBanner(boolean isCustomPhoto, int presetIndex, String imageUrl, String cacheKey) {
            this.isCustomPhoto = isCustomPhoto;
            this.presetIndex = presetIndex;
            this.imageUrl = imageUrl;
            this.cacheKey = cacheKey;
        }
    }

    public interface SyncCallback {
        void onDone(String errorOrNull);
    }

    private KiwigramBannerSync() {}

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx != null ? ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE) : null;
    }

    private static String accKey(String base) {
        return base + "_" + KiwigramThemeConfig.getCurrentAccountTag();
    }

    /** Per-account: default TRUE so global banners work automatically out of the box! */
    public static boolean isPublish() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(accKey(KEY_PUBLISH), true);
    }

    public static void setPublish(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(accKey(KEY_PUBLISH), v).apply();
    }

    /** Global preference: see other Kiwigram users' banners (default TRUE). */
    public static boolean isShowOthers() {
        SharedPreferences p = getPrefs();
        return p == null || p.getBoolean(KEY_SHOW_OTHERS, true);
    }

    public static void setShowOthers(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_SHOW_OTHERS, v).apply();
    }

    public static void clearUploadedId() {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().remove(accKey(KEY_UPLOADED_TAG)).apply();
    }

    // ==================== COMPACT INVISIBLE ENCODING ====================

    private static String encodePreset(int presetIdx) {
        int clamped = Math.max(0, Math.min(BASE6.length - 1, presetIdx));
        return START_STR + BASE6[clamped] + END_STR;
    }

    private static String encodeRemoteTag(int hostType, String id) {
        if (TextUtils.isEmpty(id) || hostType < 0 || hostType >= BASE6.length) return "";
        // Pack alphanumeric ID in base-62 -> BigInteger -> base-6 invisible chars
        BigInteger num = BigInteger.ONE; // leading sentinel 1 preserves leading zeros!
        for (int i = 0; i < id.length(); i++) {
            int d = BASE62.indexOf(id.charAt(i));
            if (d < 0) return "";
            num = num.multiply(BI_62).add(BigInteger.valueOf(d));
        }
        StringBuilder digits = new StringBuilder();
        while (num.compareTo(BigInteger.ZERO) > 0) {
            BigInteger[] qr = num.divideAndRemainder(BI_6);
            digits.append(BASE6[qr[1].intValue()]);
            num = qr[0];
        }
        digits.reverse();
        return START_STR + BASE6[hostType] + digits + END_STR;
    }

    private static int base6Index(char c) {
        for (int i = 0; i < BASE6.length; i++) {
            if (BASE6[i] == c) return i;
        }
        return -1;
    }

    public static String strip(String about) {
        if (about == null) return null;
        // Strip current compact \u2061...\u2062 tags
        int s = about.indexOf(START_CHAR);
        while (s >= 0) {
            int e = about.indexOf(END_CHAR, s + 1);
            if (e < 0) break;
            about = about.substring(0, s) + about.substring(e + 1);
            s = about.indexOf(START_CHAR);
        }
        // Strip legacy v1 tags
        s = about.indexOf(LEGACY_START);
        while (s >= 0) {
            int e = about.indexOf(LEGACY_END, s + LEGACY_START.length());
            if (e < 0) break;
            about = about.substring(0, s) + about.substring(e + LEGACY_END.length());
            s = about.indexOf(LEGACY_START);
        }
        return about;
    }

    public static String extractRawMarker(String about) {
        if (about == null) return "";
        int s = about.indexOf(START_CHAR);
        if (s >= 0) {
            int e = about.indexOf(END_CHAR, s + 1);
            if (e > s) return about.substring(s, e + 1);
        }
        return "";
    }

    public static DecodedBanner decode(String about) {
        if (about == null) return null;
        int s = about.indexOf(START_CHAR);
        if (s < 0) return null;
        int e = about.indexOf(END_CHAR, s + 1);
        if (e <= s + 1) return null;
        String body = about.substring(s + 1, e);

        // Single char inside delimiters => gradient preset 0..5
        if (body.length() == 1) {
            int p = base6Index(body.charAt(0));
            if (p >= 0) {
                return new DecodedBanner(false, p, null, null);
            }
            return null;
        }

        // Multi-char => host digit + base-6 packed base-62 photo ID
        int hostType = base6Index(body.charAt(0));
        if (hostType < 0) return null;
        BigInteger num = BigInteger.ZERO;
        for (int i = 1; i < body.length(); i++) {
            int d = base6Index(body.charAt(i));
            if (d < 0) return null;
            num = num.multiply(BI_6).add(BigInteger.valueOf(d));
        }
        if (num.compareTo(BigInteger.ONE) <= 0) return null;
        StringBuilder idSb = new StringBuilder();
        while (num.compareTo(BigInteger.ONE) > 0) {
            BigInteger[] qr = num.divideAndRemainder(BI_62);
            idSb.append(BASE62.charAt(qr[1].intValue()));
            num = qr[0];
        }
        String id = idSb.reverse().toString();
        if (id.length() < 3 || id.length() > 24) return null;

        String url;
        switch (hostType) {
            case HOST_IILI_JPG:
                url = "https://iili.io/" + id + ".jpg";
                break;
            case HOST_IILI_PNG:
                url = "https://iili.io/" + id + ".png";
                break;
            case HOST_IILI_WEBP:
                url = "https://iili.io/" + id + ".webp";
                break;
            case HOST_CATBOX_JPG:
                url = "https://files.catbox.moe/" + id + ".jpg";
                break;
            default:
                return null;
        }
        return new DecodedBanner(true, 0, url, hostType + "_" + id);
    }

    public static String withRawMarker(String about, String rawMarker) {
        String clean = strip(about == null ? "" : about);
        return TextUtils.isEmpty(rawMarker) ? clean : clean + rawMarker;
    }

    // ==================== REMOTE DOWNLOAD & DISK CACHE ====================

    public static Bitmap getRemoteBannerBitmap(DecodedBanner banner, Runnable onLoaded) {
        if (banner == null || !banner.isCustomPhoto || TextUtils.isEmpty(banner.imageUrl) || TextUtils.isEmpty(banner.cacheKey)) {
            return null;
        }
        final String key = banner.cacheKey;
        Bitmap cached = remoteCache.get(key);
        if (cached != null && !cached.isRecycled()) return cached;

        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) return null;
        File dir = new File(ctx.getCacheDir(), "kiwigram_banners");
        File file = new File(dir, key + ".img");
        if (file.exists() && file.length() > 100) {
            try {
                Bitmap b = BitmapFactory.decodeFile(file.getAbsolutePath());
                if (b != null) {
                    remoteCache.put(key, b);
                    return b;
                }
            } catch (Throwable ignored) {}
        }

        synchronized (loadingKeys) {
            if (loadingKeys.contains(key)) return null;
            loadingKeys.add(key);
        }
        Utilities.globalQueue.postRunnable(() -> {
            HttpURLConnection conn = null;
            try {
                if (!dir.exists()) dir.mkdirs();
                URL url = new URL(banner.imageUrl);
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(12000);
                conn.setInstanceFollowRedirects(true);
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) Kiwigram/1.0");
                if (conn.getResponseCode() == 200) {
                    try (InputStream in = conn.getInputStream(); FileOutputStream fos = new FileOutputStream(file)) {
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                    }
                    Bitmap b = BitmapFactory.decodeFile(file.getAbsolutePath());
                    if (b != null) {
                        remoteCache.put(key, b);
                        if (onLoaded != null) AndroidUtilities.runOnUIThread(onLoaded);
                    }
                }
            } catch (Throwable ignored) {
            } finally {
                if (conn != null) conn.disconnect();
                synchronized (loadingKeys) {
                    loadingKeys.remove(key);
                }
            }
        });
        return null;
    }

    // ==================== UPLOAD & SYNC TO TELEGRAM BIO ====================

    public static void sync(int account, SyncCallback cb) {
        final boolean pub = isPublish();
        final int mode = KiwigramThemeConfig.getProfileBannerMode();
        if (!pub || mode == KiwigramThemeConfig.PROFILE_BANNER_AUTO) {
            writeMarkerToBio(account, null, cb);
            return;
        }
        if (mode == KiwigramThemeConfig.PROFILE_BANNER_PRESET) {
            writeMarkerToBio(account, encodePreset(KiwigramThemeConfig.getProfileBannerPreset()), cb);
            return;
        }
        // Custom photo banner: reuse already-uploaded compact tag for this account, else upload JPEG
        SharedPreferences p = getPrefs();
        String existingTag = p != null ? p.getString(accKey(KEY_UPLOADED_TAG), null) : null;
        if (!TextUtils.isEmpty(existingTag)) {
            writeMarkerToBio(account, existingTag, cb);
            return;
        }
        Bitmap bmp = KiwigramThemeConfig.getProfileBannerBitmap();
        if (bmp == null) {
            if (cb != null) AndroidUtilities.runOnUIThread(() -> cb.onDone("Сначала выберите баннер"));
            return;
        }
        final String tagPrefKey = accKey(KEY_UPLOADED_TAG);
        Utilities.globalQueue.postRunnable(() -> {
            byte[] jpeg = compressBannerJpeg(bmp);
            if (jpeg == null) {
                if (cb != null) AndroidUtilities.runOnUIThread(() -> cb.onDone("Не удалось подготовить фото баннера"));
                return;
            }
            // 1. Primary: freeimage.host (iili.io — fast globally & in Russia)
            String rawMarker = uploadToFreeimage(jpeg);
            // 2. Fallback: catbox.moe
            if (TextUtils.isEmpty(rawMarker)) {
                rawMarker = uploadToCatbox(jpeg);
            }
            if (TextUtils.isEmpty(rawMarker)) {
                if (cb != null) AndroidUtilities.runOnUIThread(() -> cb.onDone("Не удалось загрузить фото-баннер в сеть (проверьте интернет или выберите градиент)"));
                return;
            }
            if (p != null) p.edit().putString(tagPrefKey, rawMarker).apply();
            final String finalMarker = rawMarker;
            AndroidUtilities.runOnUIThread(() -> writeMarkerToBio(account, finalMarker, cb));
        });
    }

    private static byte[] compressBannerJpeg(Bitmap bmp) {
        try {
            Bitmap scaled = bmp;
            int maxDim = 960;
            if (bmp.getWidth() > maxDim || bmp.getHeight() > maxDim) {
                float s = maxDim / (float) Math.max(bmp.getWidth(), bmp.getHeight());
                scaled = Bitmap.createScaledBitmap(bmp, Math.max(1, Math.round(bmp.getWidth() * s)), Math.max(1, Math.round(bmp.getHeight() * s)), true);
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            scaled.compress(Bitmap.CompressFormat.JPEG, 80, baos);
            if (scaled != bmp) scaled.recycle();
            return baos.toByteArray();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String uploadToFreeimage(byte[] jpeg) {
        HttpURLConnection conn = null;
        try {
            String b64 = Base64.encodeToString(jpeg, Base64.NO_WRAP);
            String body = "key=" + FREEIMAGE_PUBLIC_KEY
                    + "&action=upload&format=json&source=" + URLEncoder.encode(b64, "UTF-8");
            byte[] payload = body.getBytes("UTF-8");

            URL url = new URL("https://freeimage.host/api/1/upload");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(18000);
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) Kiwigram/1.0");
            conn.setFixedLengthStreamingMode(payload.length);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload);
            }
            if (conn.getResponseCode() == 200) {
                ByteArrayOutputStream resp = new ByteArrayOutputStream();
                try (InputStream in = conn.getInputStream()) {
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = in.read(buf)) > 0) resp.write(buf, 0, n);
                }
                JSONObject root = new JSONObject(resp.toString("UTF-8"));
                JSONObject img = root.optJSONObject("image");
                if (img != null) {
                    String imgUrl = img.optString("url", "");
                    // Expected: https://iili.io/<ID>.jpg (or .png/.webp)
                    if (imgUrl.startsWith("https://iili.io/")) {
                        String tail = imgUrl.substring("https://iili.io/".length());
                        int dot = tail.lastIndexOf('.');
                        if (dot > 2) {
                            String id = tail.substring(0, dot);
                            String ext = tail.substring(dot + 1).toLowerCase();
                            int hostType = "png".equals(ext) ? HOST_IILI_PNG : ("webp".equals(ext) ? HOST_IILI_WEBP : HOST_IILI_JPG);
                            return encodeRemoteTag(hostType, id);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }

    private static String uploadToCatbox(byte[] jpeg) {
        HttpURLConnection conn = null;
        try {
            String boundary = "----KiwigramBanner" + System.currentTimeMillis();
            URL url = new URL("https://catbox.moe/user/api.php");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(12000);
            conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
            conn.setRequestProperty("User-Agent", "Kiwigram/1.0");

            try (OutputStream os = conn.getOutputStream()) {
                String head = "--" + boundary + "\r\n"
                        + "Content-Disposition: form-data; name=\"reqtype\"\r\n\r\n"
                        + "fileupload\r\n"
                        + "--" + boundary + "\r\n"
                        + "Content-Disposition: form-data; name=\"fileToUpload\"; filename=\"banner.jpg\"\r\n"
                        + "Content-Type: image/jpeg\r\n\r\n";
                os.write(head.getBytes("UTF-8"));
                os.write(jpeg);
                os.write(("\r\n--" + boundary + "--\r\n").getBytes("UTF-8"));
            }
            if (conn.getResponseCode() == 200) {
                ByteArrayOutputStream resp = new ByteArrayOutputStream();
                try (InputStream in = conn.getInputStream()) {
                    byte[] buf = new byte[1024];
                    int n;
                    while ((n = in.read(buf)) > 0) resp.write(buf, 0, n);
                }
                String urlStr = resp.toString("UTF-8").trim();
                if (urlStr.startsWith("https://files.catbox.moe/")) {
                    String tail = urlStr.substring("https://files.catbox.moe/".length());
                    int dot = tail.lastIndexOf('.');
                    if (dot > 2) {
                        return encodeRemoteTag(HOST_CATBOX_JPG, tail.substring(0, dot));
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }

    private static void writeMarkerToBio(int account, String rawMarker, SyncCallback cb) {
        TLRPC.TL_users_getFullUser req = new TLRPC.TL_users_getFullUser();
        req.id = new TLRPC.TL_inputUserSelf();
        ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            if (!(response instanceof TLRPC.TL_users_userFull)) {
                if (cb != null) cb.onDone("Не удалось получить профиль для синхронизации баннера");
                return;
            }
            TLRPC.UserFull full = ((TLRPC.TL_users_userFull) response).full_user;
            String oldAbout = full.about == null ? "" : full.about;
            String nextAbout = withRawMarker(oldAbout, rawMarker);
            if (nextAbout.equals(oldAbout)) {
                if (cb != null) cb.onDone(null);
                return;
            }
            int limit = MessagesController.getInstance(account).getAboutLimit();
            if (!TextUtils.isEmpty(rawMarker) && nextAbout.length() > limit) {
                int over = nextAbout.length() - limit;
                if (cb != null) cb.onDone("Сократите «О себе» на " + over + " симв., чтобы другие увидели ваш баннер");
                return;
            }
            TL_account.updateProfile up = new TL_account.updateProfile();
            up.about = nextAbout;
            up.flags |= 4;
            ConnectionsManager.getInstance(account).sendRequest(up, (r2, err2) -> AndroidUtilities.runOnUIThread(() -> {
                if (err2 != null) {
                    if (cb != null) cb.onDone("Telegram отклонил обновление: " + err2.text);
                    return;
                }
                long self = UserConfig.getInstance(account).getClientUserId();
                TLRPC.UserFull cached = MessagesController.getInstance(account).getUserFull(self);
                if (cached != null) cached.about = nextAbout;
                if (cb != null) cb.onDone(null);
            }));
        }));
    }
}
