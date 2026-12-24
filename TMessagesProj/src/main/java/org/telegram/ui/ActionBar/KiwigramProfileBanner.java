package org.telegram.ui.ActionBar;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;

import androidx.core.graphics.ColorUtils;
import androidx.exifinterface.media.ExifInterface;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Banner of the Kiwigram profile screen: an automatic gradient built from the accent color, one of the ready
 * presets, or a picture picked from the gallery (kept in the app's own files directory).
 */
public final class KiwigramProfileBanner {

    public static final int MODE_AUTO = 0;
    public static final int MODE_PRESET = 1;
    public static final int MODE_CUSTOM = 2;

    private static final String PREFS_NAME = "kiwigram_profile_banner";
    private static final String KEY_MODE = "mode";
    private static final String KEY_PRESET = "preset";
    private static final String KEY_NEW_YEAR = "new_year";
    private static final String CUSTOM_FILE = "kiwigram_profile_banner.jpg";
    private static final int MAX_SIDE = 1600;

    private static final String[] PRESET_NAMES = {
            "Ночь", "Закат", "Лес", "Сакура", "Лаванда", "Океан", "Рассвет", "Графит"
    };

    // top, middle, bottom
    private static final int[][] PRESET_COLORS = {
            {0xFF0A2A66, 0xFF0B6BCB, 0xFF0B1220},
            {0xFF3A1C71, 0xFFD76D77, 0xFFFFAF7B},
            {0xFF0B3D2E, 0xFF2E8B57, 0xFF0A1A14},
            {0xFF5B2A4B, 0xFFE57AA7, 0xFFFFC1D6},
            {0xFF2B1B5E, 0xFF7B5BD6, 0xFFC9B6FF},
            {0xFF03254C, 0xFF1687A7, 0xFF7FD6D1},
            {0xFF1F2A5A, 0xFFF08A5D, 0xFFFFD27D},
            {0xFF15171C, 0xFF2D323D, 0xFF4A5160},
    };

    private static final CopyOnWriteArrayList<Runnable> listeners = new CopyOnWriteArrayList<>();
    private static int version;

    private KiwigramProfileBanner() {
    }

    private static SharedPreferences prefs() {
        final Context ctx = ApplicationLoader.applicationContext;
        return ctx == null ? null : ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static int getPresetCount() {
        return PRESET_NAMES.length;
    }

    public static String getPresetName(int index) {
        return PRESET_NAMES[Math.max(0, Math.min(PRESET_NAMES.length - 1, index))];
    }

    /** Colors of a preset (top, middle, bottom), for the swatches of the picker. */
    public static int[] getPresetColors(int index) {
        return PRESET_COLORS[Math.max(0, Math.min(PRESET_COLORS.length - 1, index))];
    }

    public static int getVersion() {
        return version;
    }

    public static int getMode() {
        final SharedPreferences p = prefs();
        int mode = p == null ? MODE_AUTO : p.getInt(KEY_MODE, MODE_AUTO);
        if (mode == MODE_CUSTOM && !getCustomFile().exists()) {
            mode = MODE_AUTO;
        }
        return mode;
    }

    public static int getPreset() {
        final SharedPreferences p = prefs();
        return p == null ? 0 : Math.max(0, Math.min(PRESET_NAMES.length - 1, p.getInt(KEY_PRESET, 0)));
    }

    public static File getCustomFile() {
        return new File(ApplicationLoader.getFilesDirFixed(), CUSTOM_FILE);
    }

    public static void setAuto() {
        save(MODE_AUTO, getPreset());
    }

    public static void setPreset(int index) {
        save(MODE_PRESET, index);
    }

    /** Resets the choice to the automatic banner and drops the stored picture. */
    public static void reset() {
        try {
            final File file = getCustomFile();
            if (file.exists()) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        final SharedPreferences p = prefs();
        if (p != null) {
            p.edit().remove(KEY_MODE).remove(KEY_PRESET).apply();
        }
        changed();
    }

    /** Drops only the picture from the gallery; the banner goes back to the automatic one. */
    public static void removeCustom() {
        try {
            final File file = getCustomFile();
            if (file.exists()) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        save(MODE_AUTO, getPreset());
    }

    /** New Year mode of the profile: a Santa hat on the avatar, a garland and falling snow. */
    public static boolean isNewYearMode() {
        final SharedPreferences p = prefs();
        return p != null && p.getBoolean(KEY_NEW_YEAR, false);
    }

    public static void setNewYearMode(boolean enabled) {
        final SharedPreferences p = prefs();
        if (p != null) {
            p.edit().putBoolean(KEY_NEW_YEAR, enabled).apply();
        }
        changed();
    }

    /**
     * Reads a picture picked from the gallery, scales it down, fixes the orientation and keeps it as the banner.
     * Blocking: call from a background thread.
     */
    public static boolean setCustomFromUri(Context context, Uri uri) {
        try {
            int rotation = 0;
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                if (in != null) {
                    final ExifInterface exif = new ExifInterface(in);
                    final int o = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                    if (o == ExifInterface.ORIENTATION_ROTATE_90) {
                        rotation = 90;
                    } else if (o == ExifInterface.ORIENTATION_ROTATE_180) {
                        rotation = 180;
                    } else if (o == ExifInterface.ORIENTATION_ROTATE_270) {
                        rotation = 270;
                    }
                }
            } catch (Throwable ignore) {
            }

            final BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                if (in == null) {
                    return false;
                }
                BitmapFactory.decodeStream(in, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return false;
            }
            int sample = 1;
            while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) {
                sample *= 2;
            }
            final BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            Bitmap bitmap;
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                if (in == null) {
                    return false;
                }
                bitmap = BitmapFactory.decodeStream(in, null, opts);
            }
            if (bitmap == null) {
                return false;
            }
            final float scale = Math.min(1f, (float) MAX_SIDE / Math.max(bitmap.getWidth(), bitmap.getHeight()));
            if (scale < 1f || rotation != 0) {
                final Matrix m = new Matrix();
                m.postScale(scale, scale);
                m.postRotate(rotation);
                final Bitmap scaled = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), m, true);
                if (scaled != bitmap) {
                    bitmap.recycle();
                    bitmap = scaled;
                }
            }
            final File target = getCustomFile();
            try (FileOutputStream out = new FileOutputStream(target)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
            }
            bitmap.recycle();
            save(MODE_CUSTOM, getPreset());
            return true;
        } catch (Throwable e) {
            FileLog.e(e);
            return false;
        }
    }

    private static void save(int mode, int preset) {
        final SharedPreferences p = prefs();
        if (p != null) {
            p.edit().putInt(KEY_MODE, mode).putInt(KEY_PRESET, preset).apply();
        }
        changed();
    }

    private static void changed() {
        version++;
        for (Runnable r : listeners) {
            r.run();
        }
    }

    public static void addListener(Runnable listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public static void removeListener(Runnable listener) {
        listeners.remove(listener);
    }

    /** The auto banner: a gradient of the accent color, readable on any theme. */
    public static int[] getAutoColors(int accent) {
        final int top = ColorUtils.blendARGB(accent, 0xFF000000, 0.55f);
        final int bottom = ColorUtils.blendARGB(accent, 0xFF000000, 0.78f);
        return new int[]{top | 0xFF000000, accent | 0xFF000000, bottom | 0xFF000000};
    }

    /** A drawable of the own banner that fills whatever bounds it gets. */
    public static Drawable createDrawable(int accent) {
        return createDrawable(accent, getMode(), getPreset(), getCustomFile());
    }

    /** The banner of other people's profiles: the automatic gradient of the accent color. */
    public static Drawable createAutoDrawable(int accent) {
        return createGradient(getAutoColors(accent));
    }

    private static Drawable createDrawable(int accent, int mode, int preset, File custom) {
        if (mode == MODE_CUSTOM && custom != null && custom.exists()) {
            try {
                final BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
                final Bitmap bitmap = BitmapFactory.decodeFile(custom.getAbsolutePath(), opts);
                if (bitmap != null) {
                    return new CenterCropDrawable(bitmap);
                }
            } catch (Throwable e) {
                FileLog.e(e);
            }
        }
        final int[] colors = mode == MODE_PRESET ? PRESET_COLORS[preset] : getAutoColors(accent);
        return createGradient(colors);
    }

    public static Drawable createGradient(int[] colors) {
        final GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors);
        d.setGradientType(GradientDrawable.LINEAR_GRADIENT);
        return d;
    }

    private static final class CenterCropDrawable extends Drawable {
        private final Bitmap bitmap;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        CenterCropDrawable(Bitmap bitmap) {
            this.bitmap = bitmap;
        }

        @Override
        public void draw(Canvas canvas) {
            final Rect b = getBounds();
            if (b.isEmpty()) {
                return;
            }
            final float scale = Math.max((float) b.width() / bitmap.getWidth(), (float) b.height() / bitmap.getHeight());
            final float dx = b.left + (b.width() - bitmap.getWidth() * scale) / 2f;
            final float dy = b.top + (b.height() - bitmap.getHeight() * scale) / 2f;
            canvas.save();
            canvas.clipRect(b);
            canvas.translate(dx, dy);
            canvas.scale(scale, scale);
            canvas.drawBitmap(bitmap, 0, 0, paint);
            canvas.restore();
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }
}
