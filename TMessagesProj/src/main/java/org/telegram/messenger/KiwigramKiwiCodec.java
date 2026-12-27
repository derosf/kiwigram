package org.telegram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Environment;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONObject;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.zip.CRC32;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Proprietary binary .kiwi configuration file encoder & decoder for Kiwigram.
 *
 * File binary layout:
 * - [0..7]   8 bytes magic signature: 'K','I','W','I', 0x01, 'K','G','W'
 * - [8..11]  4 bytes random salt
 * - [12..15] 4 bytes CRC32 of plaintext JSON payload
 * - [16..N]  Encrypted GZIP-compressed UTF-8 JSON payload (salted SHA-256 CTR keystream + byte rotate)
 */
public final class KiwigramKiwiCodec {

    private static final byte[] MAGIC = new byte[]{'K', 'I', 'W', 'I', 0x01, 'K', 'G', 'W'};
    private static final byte[] MASTER_PEPPER = "KiwigramPixelM3Codec#2026!v1".getBytes(StandardCharsets.UTF_8);

    public static final class DecodedKiwi {
        public final String name;
        public final String author;
        public final String version;
        public final String accentHex;
        public final long createdAt;
        public final String script;
        public final boolean encryptedBinary;
        public final String error;

        public DecodedKiwi(String name, String author, String version, String accentHex, long createdAt,
                           String script, boolean encryptedBinary, String error) {
            this.name = name;
            this.author = author;
            this.version = version;
            this.accentHex = accentHex;
            this.createdAt = createdAt;
            this.script = script;
            this.encryptedBinary = encryptedBinary;
            this.error = error;
        }

        public boolean isOk() {
            return TextUtils.isEmpty(error) && !TextUtils.isEmpty(script);
        }
    }

    private KiwigramKiwiCodec() {}

    public static byte[] encodeCurrentConfig(String presetName, String author) throws Exception {
        String cleanName = TextUtils.isEmpty(presetName) ? "Мой стиль Kiwigram" : presetName.trim();
        String cleanAuthor = TextUtils.isEmpty(author) ? "@kiwigram" : author.trim();
        String script = KiwigramThemeConfig.exportAsKiwiScript();
        String accentHex = KiwigramThemeConfig.toHex(KiwigramThemeConfig.getAccentColor());

        JSONObject payload = new JSONObject();
        payload.put("fmt", "kiwigram_kiwi_v1");
        payload.put("name", cleanName);
        payload.put("author", cleanAuthor);
        payload.put("version", "2.1");
        payload.put("accent", accentHex);
        payload.put("createdAt", System.currentTimeMillis());
        payload.put("script", script);

        byte[] plainBytes = payload.toString().getBytes(StandardCharsets.UTF_8);

        CRC32 crc = new CRC32();
        crc.update(plainBytes);
        int crcVal = (int) crc.getValue();

        ByteArrayOutputStream gzOut = new ByteArrayOutputStream();
        try (GZIPOutputStream gzos = new GZIPOutputStream(gzOut)) {
            gzos.write(plainBytes);
        }
        byte[] compressed = gzOut.toByteArray();

        byte[] salt = new byte[4];
        new SecureRandom().nextBytes(salt);

        byte[] encrypted = cipherTransform(compressed, salt, true);

        ByteBuffer buf = ByteBuffer.allocate(MAGIC.length + 4 + 4 + encrypted.length);
        buf.put(MAGIC);
        buf.put(salt);
        buf.putInt(crcVal);
        buf.put(encrypted);
        return buf.array();
    }

    public static DecodedKiwi decodeBytes(byte[] raw) {
        if (raw == null || raw.length < 10) {
            return new DecodedKiwi(null, null, null, null, 0, null, false, "Файл пустой или повреждён");
        }
        if (hasMagic(raw)) {
            try {
                if (raw.length < MAGIC.length + 12) {
                    return new DecodedKiwi(null, null, null, null, 0, null, true, "Неполный заголовок .kiwi файла");
                }
                ByteBuffer buf = ByteBuffer.wrap(raw);
                byte[] magic = new byte[MAGIC.length];
                buf.get(magic);
                byte[] salt = new byte[4];
                buf.get(salt);
                int expectedCrc = buf.getInt();
                byte[] encrypted = new byte[buf.remaining()];
                buf.get(encrypted);

                byte[] compressed = cipherTransform(encrypted, salt, false);

                ByteArrayOutputStream plainOut = new ByteArrayOutputStream();
                try (GZIPInputStream gzis = new GZIPInputStream(new ByteArrayInputStream(compressed))) {
                    byte[] tmp = new byte[4096];
                    int n;
                    while ((n = gzis.read(tmp)) != -1) {
                        plainOut.write(tmp, 0, n);
                    }
                }
                byte[] plainBytes = plainOut.toByteArray();

                CRC32 crc = new CRC32();
                crc.update(plainBytes);
                if ((int) crc.getValue() != expectedCrc) {
                    return new DecodedKiwi(null, null, null, null, 0, null, true, "Контрольная сумма .kiwi не совпала (файл повреждён)");
                }

                JSONObject o = new JSONObject(new String(plainBytes, StandardCharsets.UTF_8));
                String name = o.optString("name", "Стиль Kiwigram");
                String author = o.optString("author", "@kiwigram");
                String version = o.optString("version", "2.1");
                String accent = o.optString("accent", "#4F8A24");
                long createdAt = o.optLong("createdAt", 0L);
                String script = o.optString("script", "");
                if (TextUtils.isEmpty(script)) {
                    return new DecodedKiwi(null, null, null, null, 0, null, true, "В .kiwi файле нет настроек стиля");
                }
                return new DecodedKiwi(name, author, version, accent, createdAt, script, true, null);
            } catch (Throwable e) {
                return new DecodedKiwi(null, null, null, null, 0, null, true, "Не удалось расшифровать .kiwi файл");
            }
        }

        // Backward compatibility for legacy plain-text KiwiScript files
        try {
            String text = new String(raw, StandardCharsets.UTF_8).trim();
            if (text.contains("<plugin") || text.contains("<accent") || text.contains("<bubble")) {
                KiwigramPluginEngine.KiwiPlugin p = KiwigramPluginEngine.parseMetadata(text);
                return new DecodedKiwi(p.name, p.author, p.version, null, 0L, text, false, null);
            }
        } catch (Throwable ignore) {}

        return new DecodedKiwi(null, null, null, null, 0, null, false, "Это не конфиг-файл Kiwigram (.kiwi)");
    }

    public static DecodedKiwi decodeFile(File file) {
        if (file == null || !file.exists() || !file.isFile()) {
            return new DecodedKiwi(null, null, null, null, 0, null, false, "Файл .kiwi не найден");
        }
        try (FileInputStream fis = new FileInputStream(file)) {
            return decodeBytes(readAllBytes(fis, 2 * 1024 * 1024));
        } catch (Throwable e) {
            return new DecodedKiwi(null, null, null, null, 0, null, false, "Ошибка чтения файла .kiwi");
        }
    }

    public static DecodedKiwi decodeUri(Context ctx, Uri uri) {
        if (ctx == null || uri == null) {
            return new DecodedKiwi(null, null, null, null, 0, null, false, "Некорректная ссылка на файл");
        }
        try (InputStream is = ctx.getContentResolver().openInputStream(uri)) {
            if (is == null) {
                return new DecodedKiwi(null, null, null, null, 0, null, false, "Не удалось открыть файл .kiwi");
            }
            return decodeBytes(readAllBytes(is, 2 * 1024 * 1024));
        } catch (Throwable e) {
            return new DecodedKiwi(null, null, null, null, 0, null, false, "Ошибка чтения файла .kiwi");
        }
    }

    public static File saveToKiwiFile(Context ctx, String presetName, String author) throws Exception {
        byte[] encoded = encodeCurrentConfig(presetName, author);
        String safeFile = sanitizeFileName(presetName);
        if (safeFile.isEmpty()) {
            safeFile = "kiwigram_style_" + new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
        }
        if (!safeFile.toLowerCase(Locale.US).endsWith(".kiwi")) {
            safeFile += ".kiwi";
        }

        File outDir = null;
        try {
            File dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            if (dl != null) {
                File kiwiDl = new File(dl, "Kiwigram");
                if (kiwiDl.exists() || kiwiDl.mkdirs()) {
                    if (kiwiDl.canWrite()) {
                        outDir = kiwiDl;
                    }
                }
            }
        } catch (Throwable ignore) {}

        if (outDir == null && ctx != null) {
            File ext = ctx.getExternalFilesDir("KiwigramPresets");
            if (ext != null && (ext.exists() || ext.mkdirs())) {
                outDir = ext;
            }
        }
        if (outDir == null && ctx != null) {
            outDir = new File(ctx.getCacheDir(), "kiwi_presets");
            outDir.mkdirs();
        }
        if (outDir == null) {
            throw new IllegalStateException("No writable storage");
        }

        File target = new File(outDir, safeFile);
        try (FileOutputStream fos = new FileOutputStream(target)) {
            fos.write(encoded);
            fos.flush();
        }
        return target;
    }

    public static void shareKiwiFile(Context ctx, File kiwiFile) {
        if (ctx == null || kiwiFile == null || !kiwiFile.exists()) return;
        try {
            File shareable = kiwiFile;
            // Copy into cache dir so FileProvider always has permission regardless of external storage path
            File cacheDir = new File(ctx.getCacheDir(), "kiwi_share");
            cacheDir.mkdirs();
            File cached = new File(cacheDir, kiwiFile.getName());
            try (FileInputStream fis = new FileInputStream(kiwiFile); FileOutputStream fos = new FileOutputStream(cached)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = fis.read(buf)) != -1) fos.write(buf, 0, n);
            }
            shareable = cached;

            Uri uri = FileProvider.getUriForFile(ctx, ApplicationLoader.getApplicationId() + ".provider", shareable);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/octet-stream");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.putExtra(Intent.EXTRA_SUBJECT, shareable.getName());
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            ctx.startActivity(Intent.createChooser(intent, "Отправить конфиг " + shareable.getName()));
        } catch (Throwable e) {
            Toast.makeText(ctx, "Файл сохранён: " + kiwiFile.getAbsolutePath(), Toast.LENGTH_LONG).show();
        }
    }

    public static boolean isKiwiFileName(String fileName) {
        return !TextUtils.isEmpty(fileName) && fileName.trim().toLowerCase(Locale.US).endsWith(".kiwi");
    }

    public static void showApplyKiwiDialog(Context ctx, DecodedKiwi decoded, Theme.ResourcesProvider rp, Runnable onApplied) {
        if (ctx == null) return;
        if (decoded == null || !decoded.isOk()) {
            AlertDialog.Builder err = new AlertDialog.Builder(ctx, rp);
            err.setTitle("Ошибка .kiwi файла");
            err.setMessage(decoded != null && !TextUtils.isEmpty(decoded.error) ? decoded.error : "Не удалось расшифровать конфиг");
            err.setPositiveButton("Закрыть", null);
            err.show();
            return;
        }

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(14), dp(20), dp(8));

        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        View dot = new View(ctx);
        int dotCol = 0xFF4F8A24;
        if (!TextUtils.isEmpty(decoded.accentHex)) {
            try {
                dotCol = Color.parseColor(decoded.accentHex);
            } catch (Throwable ignore) {}
        }
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(dotCol);
        dot.setBackground(gd);
        header.addView(dot, LayoutHelper.createLinear(34, 34, 0, 0, 12, 0));

        LinearLayout meta = new LinearLayout(ctx);
        meta.setOrientation(LinearLayout.VERTICAL);
        TextView titleTv = new TextView(ctx);
        titleTv.setText(decoded.name);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16.5f);
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, rp));
        meta.addView(titleTv);

        TextView subTv = new TextView(ctx);
        String badge = decoded.encryptedBinary ? "Зашифрованный .kiwi v" + decoded.version + " ✓" : "Текстовый .kiwi";
        subTv.setText("Автор: " + decoded.author + "  •  " + badge);
        subTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        subTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, rp));
        meta.addView(subTv);

        header.addView(meta, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        box.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        TextView hint = new TextView(ctx);
        hint.setText("Конфиг успешно расшифрован Kiwigram. Применить цвета, стиль чатов, пузыри и интерфейс из этого файла?");
        hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        hint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, rp));
        box.addView(hint);

        AlertDialog.Builder b = new AlertDialog.Builder(ctx, rp);
        b.setTitle("Конфиг Kiwigram (.kiwi)");
        b.setView(box);
        b.setPositiveButton("Применить стиль", (d, w) -> {
            KiwigramPluginEngine.KiwiPlugin p = KiwigramPluginEngine.parseMetadata(decoded.script);
            KiwigramPluginEngine.applyPlugin(ctx, p);
            if (onApplied != null) onApplied.run();
        });
        b.setNegativeButton("Отмена", null);
        b.show();
    }

    private static boolean hasMagic(byte[] data) {
        if (data.length < MAGIC.length) return false;
        for (int i = 0; i < MAGIC.length; i++) {
            if (data[i] != MAGIC[i]) return false;
        }
        return true;
    }

    private static byte[] cipherTransform(byte[] input, byte[] salt, boolean encrypt) throws Exception {
        byte[] out = new byte[input.length];
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        byte[] block = null;
        int blockIndex = 0;
        for (int i = 0; i < input.length; i++) {
            int offset = i & 31;
            if (offset == 0) {
                sha.reset();
                sha.update(MASTER_PEPPER);
                sha.update(salt);
                sha.update((byte) (blockIndex >>> 24));
                sha.update((byte) (blockIndex >>> 16));
                sha.update((byte) (blockIndex >>> 8));
                sha.update((byte) blockIndex);
                block = sha.digest();
                blockIndex++;
            }
            int k = block[offset] & 0xFF;
            int rot = (k & 3) + 1;
            int v = input[i] & 0xFF;
            if (encrypt) {
                v = v ^ k;
                v = ((v << rot) | (v >>> (8 - rot))) & 0xFF;
            } else {
                v = ((v >>> rot) | (v << (8 - rot))) & 0xFF;
                v = v ^ k;
            }
            out[i] = (byte) v;
        }
        return out;
    }

    private static byte[] readAllBytes(InputStream is, int maxBytes) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int total = 0;
        int n;
        while ((n = is.read(buf)) != -1) {
            total += n;
            if (total > maxBytes) throw new IllegalStateException("File too large");
            baos.write(buf, 0, n);
        }
        return baos.toByteArray();
    }

    private static String sanitizeFileName(String raw) {
        if (TextUtils.isEmpty(raw)) return "";
        String cleaned = raw.trim().replaceAll("[^a-zA-Z0-9а-яА-ЯёЁ._ -]", "").replace(' ', '_');
        if (cleaned.length() > 42) cleaned = cleaned.substring(0, 42);
        return cleaned;
    }
}
