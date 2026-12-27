package org.telegram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONObject;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Built-in OTA updater & creator broadcast notifier for Kiwigram.
 * Reads live manifest from https://raw.githubusercontent.com/derosf/kiwigram/main/ota.json
 * so users on older builds automatically get notified of new releases and announcements.
 */
public final class KiwigramOtaUpdater {

    public static final int CURRENT_VERSION_CODE = 100;
    public static final String CURRENT_VERSION_NAME = "1.0.0";

    private static final String MANIFEST_URL = "https://raw.githubusercontent.com/derosf/kiwigram/main/ota.json";
    private static final String PREFS = "kiwigram_ota_prefs";
    private static final String KEY_LAST_CHECK_TS = "last_check_ts";
    private static final String KEY_DISMISSED_VER = "dismissed_ver";
    private static final String KEY_DISMISSED_TS = "dismissed_ts";
    private static final String KEY_SEEN_ANNOUNCEMENT_ID = "seen_announcement_id";
    private static final long AUTO_CHECK_INTERVAL_MS = 30L * 60L * 1000L; // 30 minutes
    private static final long DISMISS_COOLDOWN_MS = 12L * 60L * 60L * 1000L; // 12 hours

    private static volatile boolean checking = false;

    public static final class OtaManifest {
        public final int versionCode;
        public final String versionName;
        public final String title;
        public final String changelog;
        public final String downloadUrl;
        public final boolean mandatory;
        public final int announcementId;
        public final int announcementMaxVersionCode;
        public final String announcementTitle;
        public final String announcementText;
        public final String announcementButtonText;
        public final String announcementButtonUrl;

        public OtaManifest(int versionCode, String versionName, String title, String changelog,
                           String downloadUrl, boolean mandatory, int announcementId,
                           int announcementMaxVersionCode, String announcementTitle,
                           String announcementText, String announcementButtonText,
                           String announcementButtonUrl) {
            this.versionCode = versionCode;
            this.versionName = versionName;
            this.title = title;
            this.changelog = changelog;
            this.downloadUrl = downloadUrl;
            this.mandatory = mandatory;
            this.announcementId = announcementId;
            this.announcementMaxVersionCode = announcementMaxVersionCode;
            this.announcementTitle = announcementTitle;
            this.announcementText = announcementText;
            this.announcementButtonText = announcementButtonText;
            this.announcementButtonUrl = announcementButtonUrl;
        }
    }

    private KiwigramOtaUpdater() {}

    private static SharedPreferences prefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx != null ? ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE) : null;
    }

    public static void checkForUpdates(Activity activity, boolean manual) {
        if (activity == null || activity.isFinishing()) return;
        if (checking) {
            if (manual) {
                Toast.makeText(activity, "Проверка обновлений уже выполняется…", Toast.LENGTH_SHORT).show();
            }
            return;
        }
        SharedPreferences p = prefs();
        long now = System.currentTimeMillis();
        if (!manual && p != null) {
            long last = p.getLong(KEY_LAST_CHECK_TS, 0L);
            if (now - last < AUTO_CHECK_INTERVAL_MS) {
                return;
            }
        }
        checking = true;
        if (manual) {
            Toast.makeText(activity, "Проверяем обновления Kiwigram…", Toast.LENGTH_SHORT).show();
        }
        Utilities.globalQueue.postRunnable(() -> {
            HttpURLConnection conn = null;
            try {
                String urlStr = MANIFEST_URL + "?t=" + (System.currentTimeMillis() / 60000L);
                conn = (HttpURLConnection) new URL(urlStr).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("User-Agent", "Kiwigram/" + CURRENT_VERSION_NAME);
                conn.setRequestProperty("Cache-Control", "no-cache");

                int code = conn.getResponseCode();
                if (code != 200) {
                    if (manual) {
                        AndroidUtilities.runOnUIThread(() -> {
                            if (!activity.isFinishing()) {
                                Toast.makeText(activity, "Не удалось проверить обновления (HTTP " + code + ")", Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                    return;
                }

                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                }
                JSONObject o = new JSONObject(sb.toString());
                OtaManifest m = new OtaManifest(
                        o.optInt("versionCode", CURRENT_VERSION_CODE),
                        o.optString("versionName", CURRENT_VERSION_NAME),
                        o.optString("title", "Доступно обновление Kiwigram"),
                        o.optString("changelog", ""),
                        o.optString("downloadUrl", "https://github.com/derosf/kiwigram/releases/latest"),
                        o.optBoolean("mandatory", false),
                        o.optInt("announcementId", 0),
                        o.optInt("announcementMaxVersionCode", 0),
                        o.optString("announcementTitle", ""),
                        o.optString("announcementText", ""),
                        o.optString("announcementButtonText", ""),
                        o.optString("announcementButtonUrl", "")
                );

                if (p != null) {
                    p.edit().putLong(KEY_LAST_CHECK_TS, System.currentTimeMillis()).apply();
                }

                AndroidUtilities.runOnUIThread(() -> handleManifestOnUi(activity, m, manual));
            } catch (Throwable e) {
                if (manual) {
                    AndroidUtilities.runOnUIThread(() -> {
                        if (!activity.isFinishing()) {
                            Toast.makeText(activity, "Ошибка сети при проверке обновлений", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            } finally {
                checking = false;
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static void handleManifestOnUi(Activity activity, OtaManifest m, boolean manual) {
        if (activity == null || activity.isFinishing() || m == null) return;
        SharedPreferences p = prefs();

        // 1. New version available for users on older builds
        if (m.versionCode > CURRENT_VERSION_CODE) {
            if (!manual && !m.mandatory && p != null) {
                int dismissedVer = p.getInt(KEY_DISMISSED_VER, 0);
                long dismissedTs = p.getLong(KEY_DISMISSED_TS, 0L);
                if (dismissedVer == m.versionCode && System.currentTimeMillis() - dismissedTs < DISMISS_COOLDOWN_MS) {
                    return;
                }
            }
            showUpdateDialog(activity, m);
            return;
        }

        // 2. Targeted or global announcement from creator
        if (m.announcementId > 0 && !TextUtils.isEmpty(m.announcementText)) {
            boolean versionMatches = m.announcementMaxVersionCode <= 0 || CURRENT_VERSION_CODE <= m.announcementMaxVersionCode;
            int seenId = p != null ? p.getInt(KEY_SEEN_ANNOUNCEMENT_ID, 0) : 0;
            if (versionMatches && (manual || m.announcementId > seenId)) {
                if (p != null) {
                    p.edit().putInt(KEY_SEEN_ANNOUNCEMENT_ID, m.announcementId).apply();
                }
                showAnnouncementDialog(activity, m);
                return;
            }
        }

        if (manual) {
            Toast.makeText(activity, "У вас установлена последняя версия Kiwigram (" + CURRENT_VERSION_NAME + ")", Toast.LENGTH_SHORT).show();
        }
    }

    private static void showUpdateDialog(Activity activity, OtaManifest m) {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(6));

        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);

        TextView badge = new TextView(activity);
        badge.setText("НОВАЯ ВЕРСИЯ  •  v" + m.versionName);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        badge.setTypeface(AndroidUtilities.bold());
        badge.setTextColor(Color.WHITE);
        badge.setPadding(dp(10), dp(4), dp(10), dp(4));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(accent);
        bg.setCornerRadius(dp(12));
        badge.setBackground(bg);
        root.addView(badge, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        TextView curTv = new TextView(activity);
        curTv.setText("Текущая версия: " + CURRENT_VERSION_NAME + "  →  Новая: " + m.versionName);
        curTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
        curTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        root.addView(curTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        if (!TextUtils.isEmpty(m.changelog)) {
            TextView logTv = new TextView(activity);
            logTv.setText(m.changelog);
            logTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
            logTv.setLineSpacing(dp(2), 1f);
            logTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            root.addView(logTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }

        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(TextUtils.isEmpty(m.title) ? "Обновление Kiwigram" : m.title);
        b.setView(root);
        boolean isDirectApk = !TextUtils.isEmpty(m.downloadUrl) && m.downloadUrl.toLowerCase(java.util.Locale.US).contains(".apk");
        b.setPositiveButton(isDirectApk ? "Скачать и установить" : "Открыть обновление", (d, w) -> {
            if (isDirectApk) {
                downloadAndInstallApk(activity, m.downloadUrl, m.versionName);
            } else if (!TextUtils.isEmpty(m.downloadUrl)) {
                Browser.openUrl(activity, m.downloadUrl);
            }
        });
        if (!m.mandatory) {
            b.setNegativeButton("Позже", (d, w) -> {
                SharedPreferences p = prefs();
                if (p != null) {
                    p.edit()
                            .putInt(KEY_DISMISSED_VER, m.versionCode)
                            .putLong(KEY_DISMISSED_TS, System.currentTimeMillis())
                            .apply();
                }
            });
        }
        AlertDialog dialog = b.create();
        dialog.setCanceledOnTouchOutside(!m.mandatory);
        dialog.setCancelable(!m.mandatory);
        dialog.show();
    }

    private static void showAnnouncementDialog(Activity activity, OtaManifest m) {
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle(TextUtils.isEmpty(m.announcementTitle) ? "Сообщение от Kiwigram" : m.announcementTitle);
        b.setMessage(m.announcementText);
        if (!TextUtils.isEmpty(m.announcementButtonUrl)) {
            String btnText = TextUtils.isEmpty(m.announcementButtonText) ? "Открыть" : m.announcementButtonText;
            b.setPositiveButton(btnText, (d, w) -> {
                if (m.announcementButtonUrl.toLowerCase(java.util.Locale.US).contains(".apk")) {
                    downloadAndInstallApk(activity, m.announcementButtonUrl, m.versionName);
                } else {
                    Browser.openUrl(activity, m.announcementButtonUrl);
                }
            });
            b.setNegativeButton("Закрыть", null);
        } else {
            b.setPositiveButton("Понятно", null);
        }
        b.show();
    }

    private static void downloadAndInstallApk(Activity activity, String apkUrl, String versionName) {
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(14), dp(22), dp(12));

        TextView statusTv = new TextView(activity);
        statusTv.setText("Загрузка Kiwigram " + versionName + "…");
        statusTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        statusTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        box.addView(statusTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        ProgressBar pb = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setIndeterminate(true);
        box.addView(pb, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        final boolean[] cancelled = new boolean[]{false};
        AlertDialog.Builder b = new AlertDialog.Builder(activity);
        b.setTitle("OTA-обновление");
        b.setView(box);
        b.setNegativeButton("Отмена", (d, w) -> cancelled[0] = true);
        AlertDialog dlg = b.create();
        dlg.setCanceledOnTouchOutside(false);
        dlg.show();

        Utilities.globalQueue.postRunnable(() -> {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(apkUrl).openConnection();
                conn.setInstanceFollowRedirects(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);
                conn.setRequestProperty("User-Agent", "Kiwigram/" + CURRENT_VERSION_NAME);

                int total = conn.getContentLength();
                File dir = new File(activity.getCacheDir(), "ota_updates");
                dir.mkdirs();
                File outFile = new File(dir, "kiwigram_" + versionName + ".apk");

                try (InputStream is = conn.getInputStream(); FileOutputStream fos = new FileOutputStream(outFile)) {
                    byte[] buf = new byte[16384];
                    long downloaded = 0;
                    int lastPct = -1;
                    int n;
                    while ((n = is.read(buf)) != -1) {
                        if (cancelled[0]) return;
                        fos.write(buf, 0, n);
                        downloaded += n;
                        if (total > 0) {
                            int pct = (int) ((downloaded * 100L) / total);
                            if (pct != lastPct) {
                                lastPct = pct;
                                final int fp = pct;
                                final long dlMb = downloaded / (1024 * 1024);
                                final long totMb = Math.max(1, total / (1024 * 1024));
                                AndroidUtilities.runOnUIThread(() -> {
                                    pb.setIndeterminate(false);
                                    pb.setProgress(fp);
                                    statusTv.setText("Загрузка: " + fp + "% (" + dlMb + " / " + totMb + " МБ)");
                                });
                            }
                        }
                    }
                    fos.flush();
                }

                AndroidUtilities.runOnUIThread(() -> {
                    try { dlg.dismiss(); } catch (Throwable ignore) {}
                    if (cancelled[0] || activity.isFinishing()) return;
                    installApkFile(activity, outFile);
                });
            } catch (Throwable e) {
                AndroidUtilities.runOnUIThread(() -> {
                    try { dlg.dismiss(); } catch (Throwable ignore) {}
                    if (!cancelled[0] && !activity.isFinishing()) {
                        Toast.makeText(activity, "Ошибка загрузки APK — открываем ссылку в браузере", Toast.LENGTH_LONG).show();
                        Browser.openUrl(activity, apkUrl);
                    }
                });
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static void installApkFile(Activity activity, File apkFile) {
        try {
            Uri uri = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                    ? FileProvider.getUriForFile(activity, ApplicationLoader.getApplicationId() + ".provider", apkFile)
                    : Uri.fromFile(apkFile);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(intent);
        } catch (Throwable e) {
            Toast.makeText(activity, "Не удалось запустить установщик APK", Toast.LENGTH_LONG).show();
        }
    }
}
