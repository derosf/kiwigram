package org.telegram.messenger;

import android.text.TextUtils;

import org.json.JSONArray;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Locale;

/**
 * Lightweight free message translator for Kiwigram (#7) — works without Telegram Premium.
 */
public final class KiwigramTranslator {

    public interface Callback {
        void onResult(String translated, String error);
    }

    private KiwigramTranslator() {}

    public static final String[] LANG_CODES = new String[]{"ru", "en", "uk", "de", "es", "fr", "it", "pt", "ja", "zh", "ko", "tr", "pl"};
    public static final String[] LANG_LABELS = new String[]{
            "Русский (ru)", "English (en)", "Українська (uk)", "Deutsch (de)",
            "Español (es)", "Français (fr)", "Italiano (it)", "Português (pt)",
            "日本語 (ja)", "中文 (zh)", "한국어 (ko)", "Türkçe (tr)", "Polski (pl)"
    };

    public static boolean isKnownLangCode(String token) {
        if (TextUtils.isEmpty(token)) return false;
        String lower = token.trim().toLowerCase(Locale.US);
        for (String c : LANG_CODES) {
            if (c.equals(lower)) return true;
        }
        return false;
    }

    public static void translateAsync(String text, Callback callback) {
        String targetLang = Locale.getDefault().getLanguage();
        if (TextUtils.isEmpty(targetLang)) targetLang = "ru";
        translateAsync(text, targetLang, callback);
    }

    public static void translateAsync(String text, String targetLang, Callback callback) {
        if (callback == null) return;
        if (TextUtils.isEmpty(text)) {
            AndroidUtilities.runOnUIThread(() -> callback.onResult(null, "Пустой текст"));
            return;
        }
        if (TextUtils.isEmpty(targetLang)) targetLang = "ru";
        final String tl = targetLang.trim().toLowerCase(Locale.US);
        Utilities.globalQueue.postRunnable(() -> {
            HttpURLConnection conn = null;
            try {
                String q = URLEncoder.encode(text, "UTF-8");
                URL url = new URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=" + tl + "&dt=t&q=" + q);
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);
                conn.setRequestProperty("User-Agent", "Mozilla/5.0");
                int code = conn.getResponseCode();
                if (code != 200) {
                    AndroidUtilities.runOnUIThread(() -> callback.onResult(null, "Ошибка сети (" + code + ")"));
                    return;
                }
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                }
                JSONArray root = new JSONArray(sb.toString());
                JSONArray sentences = root.getJSONArray(0);
                StringBuilder translated = new StringBuilder();
                for (int i = 0; i < sentences.length(); i++) {
                    JSONArray seg = sentences.getJSONArray(i);
                    if (seg.length() > 0 && !seg.isNull(0)) {
                        translated.append(seg.getString(0));
                    }
                }
                final String result = translated.toString().trim();
                AndroidUtilities.runOnUIThread(() -> callback.onResult(result.isEmpty() ? null : result, result.isEmpty() ? "Не удалось перевести" : null));
            } catch (Throwable e) {
                AndroidUtilities.runOnUIThread(() -> callback.onResult(null, "Не удалось перевести сообщение"));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }
}
