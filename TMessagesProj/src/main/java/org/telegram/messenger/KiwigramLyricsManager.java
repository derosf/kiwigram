package org.telegram.messenger;

import android.content.Context;
import android.text.TextUtils;
import android.util.LruCache;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fetches, parses (synced LRC + plain fallback), and caches song lyrics using the open lrclib.net API.
 * Cleans common Telegram audio tag noise so hit rates are high even on channel-forwarded tracks.
 */
public final class KiwigramLyricsManager {

    public static final class LyricLine {
        public final long timeMs;
        public final String text;

        public LyricLine(long timeMs, String text) {
            this.timeMs = timeMs;
            this.text = text;
        }
    }

    public static final class LyricsResult {
        public final boolean synced;
        public final ArrayList<LyricLine> lines;
        public final String plainText;
        public final String trackName;
        public final String artistName;
        public final boolean notFound;

        public LyricsResult(boolean synced, ArrayList<LyricLine> lines, String plainText,
                            String trackName, String artistName, boolean notFound) {
            this.synced = synced;
            this.lines = lines != null ? lines : new ArrayList<>();
            this.plainText = plainText != null ? plainText : "";
            this.trackName = trackName != null ? trackName : "";
            this.artistName = artistName != null ? artistName : "";
            this.notFound = notFound;
        }

        public String getFullCopyableText() {
            if (!TextUtils.isEmpty(plainText)) return plainText;
            StringBuilder sb = new StringBuilder();
            for (LyricLine l : lines) {
                if (!TextUtils.isEmpty(l.text)) {
                    if (sb.length() > 0) sb.append('\n');
                    sb.append(l.text);
                }
            }
            return sb.toString();
        }
    }

    public interface Callback {
        void onResult(LyricsResult result);
    }

    private static final LruCache<String, LyricsResult> memCache = new LruCache<>(48);
    private static final Pattern LRC_TIME_PATTERN = Pattern.compile("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]");

    private KiwigramLyricsManager() {}

    public static void clearMemoryCache() {
        try {
            memCache.evictAll();
        } catch (Throwable ignored) {}
    }

    public static void fetchLyrics(String rawArtist, String rawTitle, int durationSec, boolean forceRefresh, Callback callback) {
        if (callback == null) return;
        String[] pair = normalizeArtistAndTitle(rawArtist, rawTitle);
        final String artist = pair[0];
        final String title = pair[1];
        if (TextUtils.isEmpty(title) && TextUtils.isEmpty(artist)) {
            AndroidUtilities.runOnUIThread(() -> callback.onResult(new LyricsResult(false, null, "", "", "", true)));
            return;
        }
        final String key = buildCacheKey(artist, title);
        if (!forceRefresh) {
            LyricsResult cached = memCache.get(key);
            if (cached != null) {
                AndroidUtilities.runOnUIThread(() -> callback.onResult(cached));
                return;
            }
        }

        Utilities.globalQueue.postRunnable(() -> {
            if (!forceRefresh) {
                LyricsResult disk = readFromDisk(key);
                if (disk != null) {
                    memCache.put(key, disk);
                    AndroidUtilities.runOnUIThread(() -> callback.onResult(disk));
                    return;
                }
            }
            LyricsResult fetched = queryLrclib(artist, title, durationSec);
            if (fetched == null) {
                fetched = new LyricsResult(false, null, "", title, artist, true);
            } else if (!fetched.notFound) {
                memCache.put(key, fetched);
                writeToDisk(key, fetched);
            }
            final LyricsResult out = fetched;
            AndroidUtilities.runOnUIThread(() -> callback.onResult(out));
        });
    }

    public static String[] normalizeArtistAndTitle(String rawArtist, String rawTitle) {
        String artist = cleanTag(rawArtist);
        String title = cleanTag(rawTitle);

        if (isUnknownTag(artist)) {
            artist = "";
        }
        if (TextUtils.isEmpty(artist) && !TextUtils.isEmpty(title)) {
            int dash = title.indexOf(" - ");
            if (dash > 0 && dash < title.length() - 3) {
                artist = cleanTag(title.substring(0, dash));
                title = cleanTag(title.substring(dash + 3));
            } else {
                int emDash = title.indexOf(" — ");
                if (emDash > 0 && emDash < title.length() - 3) {
                    artist = cleanTag(title.substring(0, emDash));
                    title = cleanTag(title.substring(emDash + 3));
                }
            }
        }
        return new String[]{artist, title};
    }

    private static boolean isUnknownTag(String s) {
        if (TextUtils.isEmpty(s)) return true;
        String low = s.toLowerCase(Locale.ROOT).trim();
        return low.equals("unknown") || low.equals("unknown artist") || low.equals("<unknown>")
                || low.equals("неизвестен") || low.equals("неизвестный исполнитель");
    }

    private static String cleanTag(String s) {
        if (s == null) return "";
        String out = s.trim();
        // Strip file extensions
        out = out.replaceAll("(?i)\\.(mp3|m4a|flac|ogg|opus|wav|aac)$", "");
        // Strip @handles and URLs
        out = out.replaceAll("@[A-Za-z0-9_]+", " ");
        out = out.replaceAll("(?i)https?://\\S+", " ");
        // Strip common YouTube/Telegram bracketed noise
        out = out.replaceAll("(?i)[\\(\\[](official\\s*(music\\s*)?(video|audio|lyric|lyrics|visualizer)|hd|hq|4k|lyrics?|audio|video|explicit|clean|remastered(\\s*\\d{4})?|mp3|flac|slowed.*?|reverb.*?|sped\\s*up.*?|nightcore.*?)[\\)\\]]", " ");
        // Replace underscores with spaces when no spaces exist
        if (!out.contains(" ") && out.contains("_")) {
            out = out.replace('_', ' ');
        }
        out = out.replaceAll("\\s{2,}", " ").trim();
        return out;
    }

    private static LyricsResult queryLrclib(String artist, String title, int durationSec) {
        try {
            // 1. Try exact /api/get when both artist & title exist
            if (!TextUtils.isEmpty(artist) && !TextUtils.isEmpty(title)) {
                StringBuilder url = new StringBuilder("https://lrclib.net/api/get?artist_name=");
                url.append(URLEncoder.encode(artist, "UTF-8"));
                url.append("&track_name=").append(URLEncoder.encode(title, "UTF-8"));
                if (durationSec > 10 && durationSec < 3600) {
                    url.append("&duration=").append(durationSec);
                }
                String body = httpGet(url.toString());
                if (!TextUtils.isEmpty(body)) {
                    LyricsResult res = parseSingleJson(new JSONObject(body), title, artist);
                    if (res != null && !res.notFound) {
                        return res;
                    }
                }
            }

            // 2. Fallback to /api/search?q=...
            String q = TextUtils.isEmpty(artist) ? title : (artist + " " + title);
            if (!TextUtils.isEmpty(q)) {
                String searchUrl = "https://lrclib.net/api/search?q=" + URLEncoder.encode(q, "UTF-8");
                String body = httpGet(searchUrl);
                if (!TextUtils.isEmpty(body)) {
                    JSONArray arr = new JSONArray(body);
                    LyricsResult best = null;
                    for (int i = 0; i < Math.min(arr.length(), 8); i++) {
                        JSONObject item = arr.optJSONObject(i);
                        if (item == null) continue;
                        LyricsResult cand = parseSingleJson(item, title, artist);
                        if (cand == null || cand.notFound) continue;
                        if (cand.synced) {
                            return cand;
                        }
                        if (best == null) {
                            best = cand;
                        }
                    }
                    if (best != null) return best;
                }
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return null;
    }

    private static LyricsResult parseSingleJson(JSONObject obj, String fallbackTitle, String fallbackArtist) {
        if (obj == null) return null;
        String syncedRaw = obj.optString("syncedLyrics", "");
        String plainRaw = obj.optString("plainLyrics", "");
        if ("null".equalsIgnoreCase(syncedRaw)) syncedRaw = "";
        if ("null".equalsIgnoreCase(plainRaw)) plainRaw = "";
        String tName = obj.optString("trackName", fallbackTitle);
        String aName = obj.optString("artistName", fallbackArtist);

        if (!TextUtils.isEmpty(syncedRaw)) {
            ArrayList<LyricLine> lines = parseLrc(syncedRaw);
            if (!lines.isEmpty()) {
                return new LyricsResult(true, lines, plainRaw, tName, aName, false);
            }
        }
        if (!TextUtils.isEmpty(plainRaw)) {
            ArrayList<LyricLine> lines = new ArrayList<>();
            String[] split = plainRaw.split("\\r?\\n");
            for (String s : split) {
                lines.add(new LyricLine(-1L, s.trim()));
            }
            if (!lines.isEmpty()) {
                return new LyricsResult(false, lines, plainRaw, tName, aName, false);
            }
        }
        return null;
    }

    public static ArrayList<LyricLine> parseLrc(String lrc) {
        ArrayList<LyricLine> result = new ArrayList<>();
        if (TextUtils.isEmpty(lrc)) return result;
        String[] rows = lrc.split("\\r?\\n");
        for (String row : rows) {
            if (TextUtils.isEmpty(row)) continue;
            Matcher m = LRC_TIME_PATTERN.matcher(row);
            ArrayList<Long> timestamps = new ArrayList<>();
            int lastEnd = 0;
            while (m.find()) {
                try {
                    long min = Long.parseLong(m.group(1));
                    long sec = Long.parseLong(m.group(2));
                    String frac = m.group(3);
                    long ms = 0;
                    if (frac != null) {
                        if (frac.length() == 1) ms = Long.parseLong(frac) * 100L;
                        else if (frac.length() == 2) ms = Long.parseLong(frac) * 10L;
                        else ms = Long.parseLong(frac.substring(0, 3));
                    }
                    timestamps.add(min * 60_000L + sec * 1_000L + ms);
                    lastEnd = m.end();
                } catch (Throwable ignored) {}
            }
            if (timestamps.isEmpty()) continue;
            String text = row.substring(lastEnd).trim();
            if (TextUtils.isEmpty(text)) {
                text = "♪";
            }
            for (long ts : timestamps) {
                result.add(new LyricLine(ts, text));
            }
        }
        Collections.sort(result, (a, b) -> Long.compare(a.timeMs, b.timeMs));
        return result;
    }

    private static String httpGet(String urlStr) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(6500);
            conn.setReadTimeout(7000);
            conn.setRequestProperty("User-Agent", "Kiwigram/1.8 (Android Telegram Client)");
            conn.setRequestProperty("Accept", "application/json");
            int code = conn.getResponseCode();
            if (code != 200) {
                return null;
            }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line).append('\n');
                }
            }
            return sb.toString();
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String buildCacheKey(String artist, String title) {
        String norm = (artist + "||" + title).toLowerCase(Locale.ROOT).trim();
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(norm.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 12 && i < digest.length; i++) {
                sb.append(String.format(Locale.US, "%02x", digest[i]));
            }
            return sb.toString();
        } catch (Throwable e) {
            return Integer.toHexString(norm.hashCode());
        }
    }

    private static File getCacheFile(String key) {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) return null;
        File dir = new File(ctx.getCacheDir(), "kiwigram_lyrics");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, key + ".json");
    }

    private static void writeToDisk(String key, LyricsResult res) {
        try {
            File f = getCacheFile(key);
            if (f == null) return;
            JSONObject obj = new JSONObject();
            obj.put("synced", res.synced);
            obj.put("plain", res.plainText);
            obj.put("track", res.trackName);
            obj.put("artist", res.artistName);
            JSONArray arr = new JSONArray();
            for (LyricLine l : res.lines) {
                JSONObject lo = new JSONObject();
                lo.put("t", l.timeMs);
                lo.put("s", l.text);
                arr.put(lo);
            }
            obj.put("lines", arr);
            try (FileOutputStream fos = new FileOutputStream(f)) {
                fos.write(obj.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (Throwable ignored) {}
    }

    private static LyricsResult readFromDisk(String key) {
        try {
            File f = getCacheFile(key);
            if (f == null || !f.exists()) return null;
            byte[] buf = new byte[(int) f.length()];
            try (FileInputStream fis = new FileInputStream(f)) {
                int read = fis.read(buf);
                if (read <= 0) return null;
            }
            JSONObject obj = new JSONObject(new String(buf, StandardCharsets.UTF_8));
            boolean synced = obj.optBoolean("synced", false);
            String plain = obj.optString("plain", "");
            String track = obj.optString("track", "");
            String artist = obj.optString("artist", "");
            JSONArray arr = obj.optJSONArray("lines");
            ArrayList<LyricLine> lines = new ArrayList<>();
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject lo = arr.optJSONObject(i);
                    if (lo != null) {
                        lines.add(new LyricLine(lo.optLong("t", -1L), lo.optString("s", "")));
                    }
                }
            }
            if (lines.isEmpty() && TextUtils.isEmpty(plain)) return null;
            return new LyricsResult(synced, lines, plain, track, artist, false);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
