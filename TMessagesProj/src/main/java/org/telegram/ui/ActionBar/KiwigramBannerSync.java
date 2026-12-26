package org.telegram.ui.ActionBar;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.text.TextUtils;
import android.util.LruCache;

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
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashSet;
import java.util.Set;

/**
 * Cross-user profile banner sync for Kiwigram (serverless, zero-width bio tag):
 * - Encodes gradient preset index OR uploaded catbox photo ID into an invisible zero-width marker in bio
 *   (using a distinct start/end delimiter so it never collides with {@link KiwigramAvatarFrames}).
 * - Any other Kiwigram user viewing your profile decodes the marker and renders YOUR real banner
 *   (downloading & disk-caching custom photo banners automatically).
 */
public final class KiwigramBannerSync {

    private static final String PREFS = "kiwigram_banner_sync";
    private static final String KEY_PUBLISH = "publish_banner";
    private static final String KEY_SHOW_OTHERS = "show_other_banners";
    private static final String KEY_UPLOADED_ID = "uploaded_catbox_id";

    // Distinct invisible delimiters (never collide with KiwigramAvatarFrames's \u200D\u200C\u200D)
    private static final String START_TAG = "\u2060\u200B\u2060";
    private static final String END_TAG = "\u2060\u200C\u2060";
    // 4-symbol base-4 alphabet using zero-width chars
    private static final char[] ALPHABET = new char[]{'\u200B', '\u200C', '\u200D', '\u2063'};

    private static final LruCache<String, Bitmap> remoteCache = new LruCache<>(8);
    private static final Set<String> loadingIds = new HashSet<>();

    public static final class DecodedBanner {
        public final boolean isCustomPhoto;
        public final int presetIndex;
        public final String catboxId;

        private DecodedBanner(boolean isCustomPhoto, int presetIndex, String catboxId) {
            this.isCustomPhoto = isCustomPhoto;
            this.presetIndex = presetIndex;
            this.catboxId = catboxId;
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

    public static boolean isPublish() {
        SharedPreferences p = getPrefs();
        return p != null && p.getBoolean(KEY_PUBLISH, false);
    }

    public static void setPublish(boolean v) {
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_PUBLISH, v).apply();
    }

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
        if (p != null) p.edit().remove(KEY_UPLOADED_ID).apply();
    }

    private static String encodePayload(String payload) {
        if (TextUtils.isEmpty(payload)) return "";
        StringBuilder sb = new StringBuilder(START_TAG);
        byte[] bytes = payload.getBytes();
        for (byte b : bytes) {
            int v = b & 0xFF;
            sb.append(ALPHABET[(v >> 6) & 3]);
            sb.append(ALPHABET[(v >> 4) & 3]);
            sb.append(ALPHABET[(v >> 2) & 3]);
            sb.append(ALPHABET[v & 3]);
        }
        sb.append(END_TAG);
        return sb.toString();
    }

    private static String decodePayload(String encoded) {
        if (encoded == null || encoded.length() % 4 != 0) return null;
        byte[] out = new byte[encoded.length() / 4];
        for (int i = 0; i < out.length; i++) {
            int b = 0;
            for (int j = 0; j < 4; j++) {
                char c = encoded.charAt(i * 4 + j);
                int idx = -1;
                for (int k = 0; k < 4; k++) {
                    if (ALPHABET[k] == c) { idx = k; break; }
                }
                if (idx < 0) return null;
                b = (b << 2) | idx;
            }
            out[i] = (byte) b;
        }
        return new String(out);
    }

    public static String strip(String about) {
        if (about == null) return null;
        int s = about.indexOf(START_TAG);
        while (s >= 0) {
            int e = about.indexOf(END_TAG, s + START_TAG.length());
            if (e < 0) break;
            about = about.substring(0, s) + about.substring(e + END_TAG.length());
            s = about.indexOf(START_TAG);
        }
        return about;
    }

    public static String extractRawMarker(String about) {
        if (about == null) return "";
        int s = about.indexOf(START_TAG);
        if (s < 0) return "";
        int e = about.indexOf(END_TAG, s + START_TAG.length());
        if (e < 0) return "";
        return about.substring(s, e + END_TAG.length());
    }

    public static DecodedBanner decode(String about) {
        if (about == null) return null;
        int s = about.indexOf(START_TAG);
        if (s < 0) return null;
        int e = about.indexOf(END_TAG, s + START_TAG.length());
        if (e < 0) return null;
        String payload = decodePayload(about.substring(s + START_TAG.length(), e));
        if (TextUtils.isEmpty(payload)) return null;
        if (payload.startsWith("p") && payload.length() >= 2) {
            try {
                int idx = Integer.parseInt(payload.substring(1));
                return new DecodedBanner(false, idx, null);
            } catch (Throwable ignored) {}
        } else if (payload.startsWith("c") && payload.length() >= 4) {
            String id = payload.substring(1);
            if (id.matches("[A-Za-z0-9._-]{3,24}")) {
                return new DecodedBanner(true, 0, id);
            }
        }
        return null;
    }

    public static String withMarker(String about, String payload) {
        String clean = strip(about == null ? "" : about);
        return TextUtils.isEmpty(payload) ? clean : clean + encodePayload(payload);
    }

    /** Returns cached remote photo banner bitmap or triggers background download + UI callback. */
    public static Bitmap getRemoteBannerBitmap(String catboxId, Runnable onLoaded) {
        if (TextUtils.isEmpty(catboxId)) return null;
        Bitmap cached = remoteCache.get(catboxId);
        if (cached != null && !cached.isRecycled()) return cached;

        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) return null;
        File dir = new File(ctx.getCacheDir(), "kiwigram_banners");
        File file = new File(dir, catboxId);
        if (file.exists() && file.length() > 100) {
            try {
                Bitmap b = BitmapFactory.decodeFile(file.getAbsolutePath());
                if (b != null) {
                    remoteCache.put(catboxId, b);
                    return b;
                }
            } catch (Throwable ignored) {}
        }

        synchronized (loadingIds) {
            if (loadingIds.contains(catboxId)) return null;
            loadingIds.add(catboxId);
        }
        Utilities.globalQueue.postRunnable(() -> {
            HttpURLConnection conn = null;
            try {
                if (!dir.exists()) dir.mkdirs();
                URL url = new URL("https://files.catbox.moe/" + catboxId);
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(7000);
                conn.setReadTimeout(9000);
                conn.setRequestProperty("User-Agent", "Kiwigram/1.0");
                if (conn.getResponseCode() == 200) {
                    try (InputStream in = conn.getInputStream(); FileOutputStream fos = new FileOutputStream(file)) {
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                    }
                    Bitmap b = BitmapFactory.decodeFile(file.getAbsolutePath());
                    if (b != null) {
                        remoteCache.put(catboxId, b);
                        if (onLoaded != null) AndroidUtilities.runOnUIThread(onLoaded);
                    }
                }
            } catch (Throwable ignored) {
            } finally {
                if (conn != null) conn.disconnect();
                synchronized (loadingIds) {
                    loadingIds.remove(catboxId);
                }
            }
        });
        return null;
    }

    /** Uploads current photo banner (if custom) and writes invisible bio marker to Telegram account. */
    public static void sync(int account, SyncCallback cb) {
        final boolean pub = isPublish();
        final int mode = KiwigramThemeConfig.getProfileBannerMode();
        if (!pub || mode == KiwigramThemeConfig.PROFILE_BANNER_AUTO) {
            writePayloadToBio(account, null, cb);
            return;
        }
        if (mode == KiwigramThemeConfig.PROFILE_BANNER_PRESET) {
            writePayloadToBio(account, "p" + KiwigramThemeConfig.getProfileBannerPreset(), cb);
            return;
        }
        // Custom photo banner: reuse uploaded ID if already uploaded, otherwise upload compressed JPEG
        SharedPreferences p = getPrefs();
        String existingId = p != null ? p.getString(KEY_UPLOADED_ID, null) : null;
        if (!TextUtils.isEmpty(existingId)) {
            writePayloadToBio(account, "c" + existingId, cb);
            return;
        }
        Bitmap bmp = KiwigramThemeConfig.getProfileBannerBitmap();
        if (bmp == null) {
            if (cb != null) AndroidUtilities.runOnUIThread(() -> cb.onDone("Сначала выберите баннер"));
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            String uploaded = uploadToCatbox(bmp);
            if (TextUtils.isEmpty(uploaded)) {
                if (cb != null) AndroidUtilities.runOnUIThread(() -> cb.onDone("Не удалось загрузить фото-баннер в сеть (градиенты работают без загрузки)"));
                return;
            }
            if (p != null) p.edit().putString(KEY_UPLOADED_ID, uploaded).apply();
            AndroidUtilities.runOnUIThread(() -> writePayloadToBio(account, "c" + uploaded, cb));
        });
    }

    private static String uploadToCatbox(Bitmap bmp) {
        HttpURLConnection conn = null;
        try {
            Bitmap scaled = bmp;
            int maxDim = 960;
            if (bmp.getWidth() > maxDim || bmp.getHeight() > maxDim) {
                float s = maxDim / (float) Math.max(bmp.getWidth(), bmp.getHeight());
                scaled = Bitmap.createScaledBitmap(bmp, Math.max(1, Math.round(bmp.getWidth() * s)), Math.max(1, Math.round(bmp.getHeight() * s)), true);
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            scaled.compress(Bitmap.CompressFormat.JPEG, 78, baos);
            if (scaled != bmp) scaled.recycle();
            byte[] jpeg = baos.toByteArray();

            String boundary = "----KiwigramBanner" + System.currentTimeMillis();
            URL url = new URL("https://catbox.moe/user/api.php");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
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
                int slash = urlStr.lastIndexOf('/');
                if (urlStr.startsWith("https://files.catbox.moe/") && slash > 0) {
                    return urlStr.substring(slash + 1);
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }

    private static void writePayloadToBio(int account, String payload, SyncCallback cb) {
        TLRPC.TL_users_getFullUser req = new TLRPC.TL_users_getFullUser();
        req.id = new TLRPC.TL_inputUserSelf();
        ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            if (!(response instanceof TLRPC.TL_users_userFull)) {
                if (cb != null) cb.onDone("Не удалось получить профиль");
                return;
            }
            TLRPC.UserFull full = ((TLRPC.TL_users_userFull) response).full_user;
            String oldAbout = full.about == null ? "" : full.about;
            String nextAbout = withMarker(oldAbout, payload);
            if (nextAbout.equals(oldAbout)) {
                if (cb != null) cb.onDone(null);
                return;
            }
            int limit = MessagesController.getInstance(account).getAboutLimit();
            if (!TextUtils.isEmpty(payload) && nextAbout.length() > limit) {
                if (cb != null) cb.onDone("В «О себе» не хватает места для невидимой метки баннера — сократите текст «О себе»");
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
