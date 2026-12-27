package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Custom AI command engine + Whisper voice/round-video transcriber for Kiwigram.
 * Users configure their own trigger command (e.g. ".ai", "/gpt", "!ии"), provider/base URL,
 * API key, model, and system prompt locally on-device.
 */
public final class KiwigramAiCommand {

    private static final String PREFS = "kiwigram_ai_command_prefs";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_TRIGGER = "trigger";
    private static final String KEY_PROVIDER = "provider";
    private static final String KEY_BASE_URL = "base_url";
    private static final String KEY_API_KEY = "api_key";
    private static final String KEY_MODEL = "model";
    private static final String KEY_SYSTEM_PROMPT = "system_prompt";
    private static final String KEY_AUTO_SEND = "auto_send";

    public static final int PROVIDER_OPENAI = 0;
    public static final int PROVIDER_GROQ = 1;
    public static final int PROVIDER_OPENROUTER = 2;
    public static final int PROVIDER_DEEPSEEK = 3;
    public static final int PROVIDER_GEMINI = 4;
    public static final int PROVIDER_CUSTOM = 5;

    public static final String[] PROVIDER_NAMES = {
            "OpenAI",
            "Groq (быстрый + Whisper)",
            "OpenRouter",
            "DeepSeek",
            "Google Gemini",
            "Свой OpenAI-совместимый URL"
    };

    public static final String[] PROVIDER_URLS = {
            "https://api.openai.com/v1",
            "https://api.groq.com/openai/v1",
            "https://openrouter.ai/api/v1",
            "https://api.deepseek.com/v1",
            "https://generativelanguage.googleapis.com/v1beta/openai",
            "https://api.openai.com/v1"
    };

    public static final String[] PROVIDER_DEFAULT_MODELS = {
            "gpt-4o-mini",
            "llama-3.3-70b-versatile",
            "google/gemini-2.0-flash-exp:free",
            "deepseek-chat",
            "gemini-2.5-flash",
            "gpt-4o-mini"
    };

    public interface Callback {
        void onResult(String answer, String error);
    }

    private KiwigramAiCommand() {}

    private static SharedPreferences prefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx != null ? ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE) : null;
    }

    public static boolean isEnabled() {
        SharedPreferences p = prefs();
        return p == null || p.getBoolean(KEY_ENABLED, true);
    }

    public static void setEnabled(boolean v) {
        SharedPreferences p = prefs();
        if (p != null) p.edit().putBoolean(KEY_ENABLED, v).apply();
    }

    public static String getTrigger() {
        SharedPreferences p = prefs();
        String t = p != null ? p.getString(KEY_TRIGGER, ".ai") : ".ai";
        return TextUtils.isEmpty(t) ? ".ai" : t.trim();
    }

    public static void setTrigger(String trigger) {
        SharedPreferences p = prefs();
        String clean = trigger == null ? ".ai" : trigger.trim();
        if (clean.isEmpty()) clean = ".ai";
        if (p != null) p.edit().putString(KEY_TRIGGER, clean).apply();
    }

    public static int getProvider() {
        SharedPreferences p = prefs();
        int idx = p != null ? p.getInt(KEY_PROVIDER, PROVIDER_OPENAI) : PROVIDER_OPENAI;
        return Math.max(0, Math.min(PROVIDER_NAMES.length - 1, idx));
    }

    public static void setProvider(int provider) {
        int idx = Math.max(0, Math.min(PROVIDER_NAMES.length - 1, provider));
        SharedPreferences p = prefs();
        if (p != null) {
            SharedPreferences.Editor ed = p.edit().putInt(KEY_PROVIDER, idx);
            if (idx != PROVIDER_CUSTOM) {
                ed.putString(KEY_BASE_URL, PROVIDER_URLS[idx]);
                ed.putString(KEY_MODEL, PROVIDER_DEFAULT_MODELS[idx]);
            }
            ed.apply();
        }
    }

    public static String getBaseUrl() {
        SharedPreferences p = prefs();
        String url = p != null ? p.getString(KEY_BASE_URL, PROVIDER_URLS[getProvider()]) : PROVIDER_URLS[0];
        if (TextUtils.isEmpty(url)) url = PROVIDER_URLS[getProvider()];
        while (url.endsWith("/")) url = url.substring(0, url.length() - 1);
        return url;
    }

    public static void setBaseUrl(String url) {
        SharedPreferences p = prefs();
        if (p != null) {
            p.edit()
                    .putString(KEY_BASE_URL, url == null ? PROVIDER_URLS[0] : url.trim())
                    .putInt(KEY_PROVIDER, PROVIDER_CUSTOM)
                    .apply();
        }
    }

    public static String getApiKey() {
        SharedPreferences p = prefs();
        return p != null ? p.getString(KEY_API_KEY, "") : "";
    }

    public static boolean hasApiKey() {
        return !TextUtils.isEmpty(getApiKey().trim());
    }

    public static String getMaskedApiKey() {
        String k = getApiKey().trim();
        if (k.isEmpty()) return "Не задан";
        if (k.length() <= 8) return "••••••••";
        return k.substring(0, 4) + "••••" + k.substring(k.length() - 4);
    }

    public static void setApiKey(String key) {
        SharedPreferences p = prefs();
        if (p != null) p.edit().putString(KEY_API_KEY, key == null ? "" : key.trim()).apply();
    }

    public static String getModel() {
        SharedPreferences p = prefs();
        String m = p != null ? p.getString(KEY_MODEL, PROVIDER_DEFAULT_MODELS[getProvider()]) : PROVIDER_DEFAULT_MODELS[0];
        return TextUtils.isEmpty(m) ? PROVIDER_DEFAULT_MODELS[getProvider()] : m.trim();
    }

    public static void setModel(String model) {
        SharedPreferences p = prefs();
        if (p != null) p.edit().putString(KEY_MODEL, model == null ? PROVIDER_DEFAULT_MODELS[0] : model.trim()).apply();
    }

    public static String getSystemPrompt() {
        SharedPreferences p = prefs();
        String sp = p != null ? p.getString(KEY_SYSTEM_PROMPT, "Отвечай кратко, понятно и на языке пользователя.") : "";
        return sp == null ? "" : sp;
    }

    public static void setSystemPrompt(String prompt) {
        SharedPreferences p = prefs();
        if (p != null) p.edit().putString(KEY_SYSTEM_PROMPT, prompt == null ? "" : prompt.trim()).apply();
    }

    public static boolean isAutoSend() {
        SharedPreferences p = prefs();
        return p != null && p.getBoolean(KEY_AUTO_SEND, false);
    }

    public static void setAutoSend(boolean v) {
        SharedPreferences p = prefs();
        if (p != null) p.edit().putBoolean(KEY_AUTO_SEND, v).apply();
    }

    public static String getSummary() {
        if (!isEnabled()) return "Выкл";
        return getTrigger() + " • " + (hasApiKey() ? getModel() : "Нужен API-ключ");
    }

    /** If text starts with configured trigger + space, returns the prompt; otherwise null. */
    public static String extractPrompt(String text) {
        if (!isEnabled() || TextUtils.isEmpty(text)) return null;
        String trimmed = text.trim();
        String trig = getTrigger();
        if (trimmed.length() <= trig.length()) return null;
        if (trimmed.regionMatches(true, 0, trig, 0, trig.length())) {
            char next = trimmed.charAt(trig.length());
            if (Character.isWhitespace(next)) {
                String prompt = trimmed.substring(trig.length()).trim();
                return prompt.isEmpty() ? null : prompt;
            }
        }
        return null;
    }

    public static void askAsync(String prompt, Callback callback) {
        if (callback == null) return;
        final String apiKey = getApiKey().trim();
        if (apiKey.isEmpty()) {
            AndroidUtilities.runOnUIThread(() -> callback.onResult(null, "API-ключ не задан. Укажите его в «Настройки Kiwigram → Функции → ИИ-команда»."));
            return;
        }
        final String endpoint = getBaseUrl() + "/chat/completions";
        final String model = getModel();
        final String sysPrompt = getSystemPrompt();

        Utilities.globalQueue.postRunnable(() -> {
            HttpURLConnection conn = null;
            try {
                JSONObject body = new JSONObject();
                body.put("model", model);
                JSONArray msgs = new JSONArray();
                if (!TextUtils.isEmpty(sysPrompt)) {
                    JSONObject sys = new JSONObject();
                    sys.put("role", "system");
                    sys.put("content", sysPrompt);
                    msgs.put(sys);
                }
                JSONObject usr = new JSONObject();
                usr.put("role", "user");
                usr.put("content", prompt);
                msgs.put(usr);
                body.put("messages", msgs);

                URL url = new URL(endpoint);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(45000);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setRequestProperty("Authorization", "Bearer " + apiKey);
                if (endpoint.contains("openrouter.ai")) {
                    conn.setRequestProperty("HTTP-Referer", "https://github.com/derosf/kiwigram");
                    conn.setRequestProperty("X-Title", "Kiwigram");
                }

                byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
                try (DataOutputStream dos = new DataOutputStream(conn.getOutputStream())) {
                    dos.write(payload);
                    dos.flush();
                }

                int code = conn.getResponseCode();
                InputStream stream = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
                String resp = readAll(stream);
                if (code < 200 || code >= 300) {
                    String errMsg = parseApiError(resp, code);
                    AndroidUtilities.runOnUIThread(() -> callback.onResult(null, errMsg));
                    return;
                }

                JSONObject json = new JSONObject(resp);
                JSONArray choices = json.optJSONArray("choices");
                if (choices != null && choices.length() > 0) {
                    JSONObject msg = choices.getJSONObject(0).optJSONObject("message");
                    if (msg != null) {
                        String content = msg.optString("content", "").trim();
                        if (!content.isEmpty()) {
                            AndroidUtilities.runOnUIThread(() -> callback.onResult(content, null));
                            return;
                        }
                    }
                }
                AndroidUtilities.runOnUIThread(() -> callback.onResult(null, "Пустой ответ от ИИ"));
            } catch (Throwable e) {
                final String err = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                AndroidUtilities.runOnUIThread(() -> callback.onResult(null, "Ошибка запроса ИИ: " + err));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    /**
     * Transcribes a downloaded Telegram voice note (.ogg) or video note (.mp4)
     * via Whisper on OpenAI or Groq (uses the API key configured in AI Command settings).
     */
    public static void transcribeAudioAsync(File audioFile, Callback callback) {
        if (callback == null) return;
        if (audioFile == null || !audioFile.exists() || audioFile.length() == 0) {
            AndroidUtilities.runOnUIThread(() -> callback.onResult(null, "Сначала загрузите голосовое/кружок (нажмите воспроизвести)."));
            return;
        }
        final String apiKey = getApiKey().trim();
        if (apiKey.isEmpty()) {
            AndroidUtilities.runOnUIThread(() -> callback.onResult(null,
                    "Для бесплатной расшифровки вставьте ключ Groq (бесплатный) или OpenAI в «Настройки Kiwigram → Функции → ИИ-команда»."));
            return;
        }
        final String base = getBaseUrl();
        final String endpoint = base + "/audio/transcriptions";
        final String whisperModel = base.contains("groq.com") ? "whisper-large-v3-turbo" : "whisper-1";

        Utilities.globalQueue.postRunnable(() -> {
            HttpURLConnection conn = null;
            try {
                String boundary = "----KiwigramWhisper" + System.currentTimeMillis();
                URL url = new URL(endpoint);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(60000);
                conn.setRequestProperty("Authorization", "Bearer " + apiKey);
                conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

                String fileName = audioFile.getName();
                if (!fileName.contains(".")) fileName = "voice.ogg";
                String mime = fileName.toLowerCase(Locale.ROOT).endsWith(".mp4") ? "video/mp4" : "audio/ogg";

                try (DataOutputStream out = new DataOutputStream(conn.getOutputStream())) {
                    // model field
                    out.writeBytes("--" + boundary + "\r\n");
                    out.writeBytes("Content-Disposition: form-data; name=\"model\"\r\n\r\n");
                    out.writeBytes(whisperModel + "\r\n");

                    // file field
                    out.writeBytes("--" + boundary + "\r\n");
                    out.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"" + fileName + "\"\r\n");
                    out.writeBytes("Content-Type: " + mime + "\r\n\r\n");
                    try (FileInputStream fis = new FileInputStream(audioFile)) {
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = fis.read(buf)) > 0) {
                            out.write(buf, 0, n);
                        }
                    }
                    out.writeBytes("\r\n--" + boundary + "--\r\n");
                    out.flush();
                }

                int code = conn.getResponseCode();
                String resp = readAll(code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream());
                if (code < 200 || code >= 300) {
                    String errMsg = parseApiError(resp, code);
                    AndroidUtilities.runOnUIThread(() -> callback.onResult(null, errMsg));
                    return;
                }
                JSONObject json = new JSONObject(resp);
                String text = json.optString("text", "").trim();
                AndroidUtilities.runOnUIThread(() -> callback.onResult(text.isEmpty() ? null : text, text.isEmpty() ? "Речь не распознана" : null));
            } catch (Throwable e) {
                final String err = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                AndroidUtilities.runOnUIThread(() -> callback.onResult(null, "Ошибка расшифровки: " + err));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static String readAll(InputStream is) throws Exception {
        if (is == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
        }
        return sb.toString();
    }

    private static String parseApiError(String resp, int code) {
        try {
            JSONObject obj = new JSONObject(resp);
            JSONObject err = obj.optJSONObject("error");
            if (err != null && !TextUtils.isEmpty(err.optString("message"))) {
                return "Ошибка API (" + code + "): " + err.optString("message");
            }
        } catch (Throwable ignored) {}
        return "Ошибка сервера (" + code + ")";
    }
}
