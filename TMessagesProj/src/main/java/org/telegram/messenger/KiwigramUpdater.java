package org.telegram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;
import androidx.core.graphics.ColorUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.KiwigramAboutActivity;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Lightweight, zero-bloat GitHub OTA Updater for Kiwigram (starting from v1.7).
 * Checks https://raw.githubusercontent.com/derosf/kiwigram/main/ota.json (with GitHub Releases
 * fallback), downloads the signed release APK into files/cache/ (exposed by FileProvider),
 * and presents an "Установить" button to install cleanly via Android's package installer.
 */
public final class KiwigramUpdater {

    public static final String CURRENT_VERSION = KiwigramAboutActivity.KIWIGRAM_VERSION; // "1.8"
    public static final int CURRENT_VERSION_CODE = 108;

    private static final String OTA_MANIFEST_URL = "https://raw.githubusercontent.com/derosf/kiwigram/main/ota.json";
    private static final String GITHUB_LATEST_RELEASE_API = "https://api.github.com/repos/derosf/kiwigram/releases/latest";
    private static final String PREFS_NAME = "kiwigram_ota_prefs";
    private static final String KEY_VERSION = "ota_version";
    private static final String KEY_VERSION_CODE = "ota_version_code";
    private static final String KEY_APK_URL = "ota_apk_url";
    private static final String KEY_CHANGELOG = "ota_changelog";
    private static final long CHECK_INTERVAL_MS = 2 * 60 * 1000L; // 2 min throttle

    private static volatile boolean cacheLoaded = false;
    private static volatile boolean checkInFlight = false;
    private static volatile long lastCheckMs = 0L;

    private static volatile String latestVersion = CURRENT_VERSION;
    private static volatile int latestVersionCode = CURRENT_VERSION_CODE;
    private static volatile String latestApkUrl = "";
    private static volatile String latestChangelog = "";

    private static final AtomicBoolean downloading = new AtomicBoolean(false);
    private static final AtomicBoolean downloadCancelled = new AtomicBoolean(false);
    private static volatile int downloadPercent = 0;
    private static volatile long downloadedBytes = 0L;
    private static volatile long totalBytes = -1L;

    public interface DownloadListener {
        void onStateChanged();
    }

    private static final CopyOnWriteArrayList<DownloadListener> listeners = new CopyOnWriteArrayList<>();

    private KiwigramUpdater() {}

    private static void ensureLoaded() {
        if (cacheLoaded) return;
        cacheLoaded = true;
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) return;
        try {
            SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            latestVersion = prefs.getString(KEY_VERSION, CURRENT_VERSION);
            latestVersionCode = prefs.getInt(KEY_VERSION_CODE, CURRENT_VERSION_CODE);
            latestApkUrl = prefs.getString(KEY_APK_URL, "");
            latestChangelog = prefs.getString(KEY_CHANGELOG, "");
            cleanupObsoleteApks(ctx);
        } catch (Throwable ignored) {}
    }

    public static boolean isUpdateAvailable() {
        ensureLoaded();
        if (TextUtils.isEmpty(latestApkUrl)) return false;
        return latestVersionCode > CURRENT_VERSION_CODE || compareVersions(latestVersion, CURRENT_VERSION) > 0;
    }

    public static String getLatestVersion() {
        ensureLoaded();
        return latestVersion;
    }

    public static String getLatestChangelog() {
        ensureLoaded();
        return latestChangelog;
    }

    public static boolean isDownloading() {
        return downloading.get();
    }

    public static File getApkFileForVersion(Context context, String version) {
        Context ctx = context != null ? context.getApplicationContext() : ApplicationLoader.applicationContext;
        if (ctx == null) return null;
        File dir = new File(ctx.getFilesDir(), "cache");
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        String safe = (version == null ? "latest" : version).replaceAll("[^0-9A-Za-z._-]", "_");
        return new File(dir, "kiwigram_update_" + safe + ".apk");
    }

    public static boolean isDownloadedForLatest() {
        if (!isUpdateAvailable() || downloading.get()) return false;
        File f = getApkFileForVersion(ApplicationLoader.applicationContext, latestVersion);
        return f != null && f.exists() && f.length() > 512 * 1024L;
    }

    private static void cleanupObsoleteApks(Context ctx) {
        try {
            File dir = new File(ctx.getFilesDir(), "cache");
            File[] files = dir.listFiles();
            if (files == null) return;
            String keepName = isUpdateAvailable()
                    ? ("kiwigram_update_" + latestVersion.replaceAll("[^0-9A-Za-z._-]", "_") + ".apk")
                    : null;
            for (File f : files) {
                if (f == null || !f.isFile()) continue;
                String name = f.getName();
                if (name.startsWith("kiwigram_update_") && (keepName == null || !name.equals(keepName))) {
                    //noinspection ResultOfMethodCallIgnored
                    f.delete();
                }
            }
        } catch (Throwable ignored) {}
    }

    public static void checkForUpdatesAsync(boolean force, Runnable onCompleteUi) {
        ensureLoaded();
        long now = System.currentTimeMillis();
        if (!force && (checkInFlight || (now - lastCheckMs) < CHECK_INTERVAL_MS)) {
            if (onCompleteUi != null) {
                AndroidUtilities.runOnUIThread(onCompleteUi);
            }
            return;
        }
        checkInFlight = true;
        new Thread(() -> {
            try {
                String jsonStr = fetchTextWithRedirects(OTA_MANIFEST_URL + "?t=" + System.currentTimeMillis());
                if (!TextUtils.isEmpty(jsonStr)) {
                    JSONObject obj = new JSONObject(jsonStr);
                    String ver = obj.optString("version", CURRENT_VERSION).trim();
                    int code = obj.optInt("versionCode", parseVersionCode(ver));
                    String apkUrl = obj.optString("apkUrl", "").trim();
                    String changelog = obj.optString("changelog", "").trim();
                    boolean useLatestRelease = obj.optBoolean("useLatestRelease", false);

                    if ((TextUtils.isEmpty(apkUrl) || useLatestRelease)
                            && (code > CURRENT_VERSION_CODE || compareVersions(ver, CURRENT_VERSION) > 0)) {
                        String fallbackUrl = fetchLatestReleaseApkUrl();
                        if (!TextUtils.isEmpty(fallbackUrl)) {
                            apkUrl = fallbackUrl;
                        }
                    }

                    latestVersion = ver;
                    latestVersionCode = code;
                    latestApkUrl = apkUrl;
                    latestChangelog = changelog;
                    lastCheckMs = System.currentTimeMillis();

                    Context ctx = ApplicationLoader.applicationContext;
                    if (ctx != null) {
                        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                                .edit()
                                .putString(KEY_VERSION, ver)
                                .putInt(KEY_VERSION_CODE, code)
                                .putString(KEY_APK_URL, apkUrl)
                                .putString(KEY_CHANGELOG, changelog)
                                .apply();
                        cleanupObsoleteApks(ctx);
                    }
                }
            } catch (Throwable e) {
                FileLog.e(e);
            } finally {
                checkInFlight = false;
                notifyListeners();
                if (onCompleteUi != null) {
                    AndroidUtilities.runOnUIThread(onCompleteUi);
                }
            }
        }, "KiwigramOtaCheck").start();
    }

    private static String fetchLatestReleaseApkUrl() {
        try {
            String relJson = fetchTextWithRedirects(GITHUB_LATEST_RELEASE_API);
            if (TextUtils.isEmpty(relJson)) return null;
            JSONObject rel = new JSONObject(relJson);
            JSONArray assets = rel.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject a = assets.optJSONObject(i);
                    if (a == null) continue;
                    String name = a.optString("name", "").toLowerCase(Locale.US);
                    String dl = a.optString("browser_download_url", "");
                    if (name.endsWith(".apk") && !TextUtils.isEmpty(dl)) {
                        return dl;
                    }
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static String fetchTextWithRedirects(String urlStr) throws Exception {
        HttpURLConnection conn = openWithRedirects(urlStr, 10000, 10000);
        try {
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) return null;
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line).append('\n');
                }
                return sb.toString();
            }
        } finally {
            conn.disconnect();
        }
    }

    private static HttpURLConnection openWithRedirects(String urlStr, int connectTimeout, int readTimeout) throws Exception {
        String current = urlStr;
        for (int hop = 0; hop < 8; hop++) {
            HttpURLConnection conn = (HttpURLConnection) new URL(current).openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(connectTimeout);
            conn.setReadTimeout(readTimeout);
            conn.setRequestProperty("User-Agent", "Kiwigram/" + CURRENT_VERSION);
            conn.setRequestProperty("Accept", "*/*");
            int status = conn.getResponseCode();
            if (status == HttpURLConnection.HTTP_MOVED_TEMP
                    || status == HttpURLConnection.HTTP_MOVED_PERM
                    || status == HttpURLConnection.HTTP_SEE_OTHER
                    || status == 307 || status == 308) {
                String loc = conn.getHeaderField("Location");
                conn.disconnect();
                if (TextUtils.isEmpty(loc)) {
                    throw new java.io.IOException("Empty redirect Location");
                }
                current = new URL(new URL(current), loc).toString();
                continue;
            }
            return conn;
        }
        throw new java.io.IOException("Too many redirects");
    }

    public static void startDownload(Context context, Runnable onErrorUi) {
        ensureLoaded();
        if (!isUpdateAvailable() || TextUtils.isEmpty(latestApkUrl)) return;
        if (!downloading.compareAndSet(false, true)) return;
        downloadCancelled.set(false);
        downloadPercent = 0;
        downloadedBytes = 0L;
        totalBytes = -1L;
        notifyListeners();

        final Context appCtx = context != null ? context.getApplicationContext() : ApplicationLoader.applicationContext;
        final String targetVer = latestVersion;
        final String url = latestApkUrl;

        new Thread(() -> {
            File targetFile = getApkFileForVersion(appCtx, targetVer);
            if (targetFile == null) {
                downloading.set(false);
                notifyListeners();
                return;
            }
            File partFile = new File(targetFile.getParentFile(), targetFile.getName() + ".part");
            HttpURLConnection conn = null;
            boolean success = false;
            try {
                if (partFile.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    partFile.delete();
                }
                conn = openWithRedirects(url, 15000, 30000);
                int code = conn.getResponseCode();
                if (code < 200 || code >= 300) {
                    throw new java.io.IOException("HTTP " + code);
                }
                long contentLen = conn.getContentLengthLong();
                totalBytes = contentLen;
                try (InputStream in = new BufferedInputStream(conn.getInputStream(), 32768);
                     FileOutputStream out = new FileOutputStream(partFile)) {
                    byte[] buf = new byte[32768];
                    long readTotal = 0L;
                    long lastUiPost = 0L;
                    int read;
                    while ((read = in.read(buf)) != -1) {
                        if (downloadCancelled.get()) {
                            break;
                        }
                        out.write(buf, 0, read);
                        readTotal += read;
                        downloadedBytes = readTotal;
                        if (contentLen > 0) {
                            downloadPercent = (int) Math.min(100, (readTotal * 100L) / contentLen);
                        }
                        long now = android.os.SystemClock.uptimeMillis();
                        if (now - lastUiPost > 120L) {
                            lastUiPost = now;
                            notifyListeners();
                        }
                    }
                    out.flush();
                }
                if (!downloadCancelled.get() && partFile.exists() && partFile.length() > 512 * 1024L) {
                    if (targetFile.exists()) {
                        //noinspection ResultOfMethodCallIgnored
                        targetFile.delete();
                    }
                    success = partFile.renameTo(targetFile);
                    if (success) {
                        downloadPercent = 100;
                        cleanupObsoleteApks(appCtx);
                    }
                }
            } catch (Throwable e) {
                FileLog.e(e);
            } finally {
                if (conn != null) conn.disconnect();
                if (!success && partFile.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    partFile.delete();
                }
                downloading.set(false);
                notifyListeners();
                if (!success && !downloadCancelled.get() && onErrorUi != null) {
                    AndroidUtilities.runOnUIThread(onErrorUi);
                }
            }
        }, "KiwigramOtaDownload").start();
    }

    public static void cancelDownload() {
        downloadCancelled.set(true);
    }

    public static void installDownloadedApk(Context context) {
        if (context == null) return;
        File apkFile = getApkFileForVersion(context, latestVersion);
        if (apkFile == null || !apkFile.exists()) {
            Toast.makeText(context, "Файл обновления не найден", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    && !context.getPackageManager().canRequestPackageInstalls()) {
                Toast.makeText(context, "Разрешите установку из этого источника и нажмите «Установить» снова", Toast.LENGTH_LONG).show();
                Intent permIntent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + context.getPackageName()));
                permIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(permIntent);
                return;
            }
            Uri uri = FileProvider.getUriForFile(context, ApplicationLoader.getApplicationId() + ".provider", apkFile);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Throwable e) {
            FileLog.e(e);
            Toast.makeText(context, "Не удалось запустить установщик", Toast.LENGTH_SHORT).show();
        }
    }

    public static void showUpdateDialog(BaseFragment fragment) {
        if (fragment == null || fragment.getParentActivity() == null) return;
        final Context ctx = fragment.getParentActivity();
        final Theme.ResourcesProvider rp = fragment.getResourceProvider();

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(20), dp(22), dp(14));

        boolean dark = Theme.isCurrentThemeDark();
        int accent = KiwigramThemeConfig.getAccentColor();
        int onAccent = KiwigramThemeConfig.getOnAccentColor(accent);

        TextView titleTv = new TextView(ctx);
        titleTv.setText("Обновление Kiwigram " + getLatestVersion());
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 19);
        titleTv.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, rp));
        root.addView(titleTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

        TextView changelogTv = new TextView(ctx);
        String log = getLatestChangelog();
        changelogTv.setText(!TextUtils.isEmpty(log) ? log : "Доступна новая версия Kiwigram на GitHub.");
        changelogTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        changelogTv.setLineSpacing(dp(2.5f), 1f);
        changelogTv.setTextColor(Theme.getColor(Theme.key_dialogTextGray3, rp));
        root.addView(changelogTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 14));

        ProgressBar progressBar = new ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setVisibility(View.GONE);
        root.addView(progressBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 8, 0, 0, 0, 8));

        TextView statusTv = new TextView(ctx);
        statusTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        statusTv.setTextColor(Theme.getColor(Theme.key_dialogTextGray2, rp));
        statusTv.setVisibility(View.GONE);
        root.addView(statusTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 14));

        TextView actionBtn = new TextView(ctx);
        actionBtn.setTypeface(AndroidUtilities.bold());
        actionBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        actionBtn.setGravity(Gravity.CENTER);
        actionBtn.setTextColor(onAccent);
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setCornerRadius(dp(22));
        btnBg.setColor(accent);
        actionBtn.setBackground(btnBg);
        ScaleStateListAnimator.apply(actionBtn, 0.04f, 1.3f);
        root.addView(actionBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 46, 0, 4, 0, 0));

        AlertDialog.Builder builder = new AlertDialog.Builder(ctx, rp);
        builder.setView(root);
        builder.setNegativeButton("Закрыть", null);
        final AlertDialog dialog = builder.create();

        final Runnable syncUi = () -> {
            if (isDownloading()) {
                progressBar.setVisibility(View.VISIBLE);
                progressBar.setIndeterminate(totalBytes <= 0);
                if (totalBytes > 0) {
                    progressBar.setProgress(downloadPercent);
                }
                statusTv.setVisibility(View.VISIBLE);
                if (totalBytes > 0) {
                    statusTv.setText(String.format(Locale.US, "Загрузка с GitHub… %d%% (%.1f / %.1f МБ)",
                            downloadPercent, downloadedBytes / (1024f * 1024f), totalBytes / (1024f * 1024f)));
                } else {
                    statusTv.setText(String.format(Locale.US, "Загрузка с GitHub… %.1f МБ",
                            downloadedBytes / (1024f * 1024f)));
                }
                actionBtn.setText("Отмена загрузки");
                btnBg.setColor(ColorUtils.blendARGB(dark ? 0xFF2B3036 : 0xFFE2E7EF, accent, 0.15f));
                actionBtn.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, rp));
            } else if (isDownloadedForLatest()) {
                progressBar.setVisibility(View.VISIBLE);
                progressBar.setIndeterminate(false);
                progressBar.setProgress(100);
                statusTv.setVisibility(View.VISIBLE);
                statusTv.setText("Обновление загружено и готово к установке ✅");
                actionBtn.setText("Установить");
                btnBg.setColor(accent);
                actionBtn.setTextColor(onAccent);
            } else {
                progressBar.setVisibility(View.GONE);
                statusTv.setVisibility(View.GONE);
                actionBtn.setText("Скачать обновление");
                btnBg.setColor(accent);
                actionBtn.setTextColor(onAccent);
            }
        };

        actionBtn.setOnClickListener(v -> {
            if (isDownloading()) {
                cancelDownload();
                syncUi.run();
            } else if (isDownloadedForLatest()) {
                installDownloadedApk(ctx);
            } else {
                startDownload(ctx, () -> Toast.makeText(ctx, "Ошибка загрузки с GitHub. Проверьте интернет.", Toast.LENGTH_SHORT).show());
                syncUi.run();
            }
        });

        final DownloadListener listener = () -> AndroidUtilities.runOnUIThread(syncUi);
        listeners.add(listener);
        dialog.setOnDismissListener(d -> listeners.remove(listener));
        syncUi.run();
        fragment.showDialog(dialog);
    }

    public static void addListener(DownloadListener listener) {
        if (listener != null) listeners.addIfAbsent(listener);
    }

    public static void removeListener(DownloadListener listener) {
        if (listener != null) listeners.remove(listener);
    }

    private static void notifyListeners() {
        for (DownloadListener l : listeners) {
            try {
                l.onStateChanged();
            } catch (Throwable ignored) {}
        }
    }

    public static int compareVersions(String a, String b) {
        if (a == null) a = "0";
        if (b == null) b = "0";
        String[] pa = a.replaceFirst("^[vV]", "").split("\\.");
        String[] pb = b.replaceFirst("^[vV]", "").split("\\.");
        int len = Math.max(pa.length, pb.length);
        for (int i = 0; i < len; i++) {
            int va = i < pa.length ? parseIntSafe(pa[i]) : 0;
            int vb = i < pb.length ? parseIntSafe(pb[i]) : 0;
            if (va != vb) return Integer.compare(va, vb);
        }
        return 0;
    }

    private static int parseIntSafe(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static int parseVersionCode(String ver) {
        try {
            String[] p = ver.replaceFirst("^[vV]", "").split("\\.");
            int maj = p.length > 0 ? parseIntSafe(p[0]) : 1;
            int min = p.length > 1 ? parseIntSafe(p[1]) : 0;
            return maj * 100 + min;
        } catch (Throwable ignored) {
            return CURRENT_VERSION_CODE;
        }
    }
}
