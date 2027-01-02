package org.telegram.messenger;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.BatteryManager;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.Display;
import android.view.Window;
import android.view.WindowManager;

import org.telegram.ui.ActionBar.KiwigramAvatarShape;
import org.telegram.ui.ActionBar.KiwigramMotionBlur;
import org.telegram.ui.Components.KiwigramMotionCuesOverlay;
import org.telegram.ui.Components.KiwigramRoamingKiwisOverlay;

import java.io.File;
import java.util.Locale;

/**
 * Central Kiwigram performance, battery & cache optimizer:
 * - Cached auto power-save check (pauses heavy overlays/blur when Power Saver is on or battery <= 15% unplugged)
 * - High refresh rate lock (90/120/144 Hz via Window preferredDisplayModeId)
 * - Memory trim & one-tap Kiwigram cache cleanup
 * - Off-main-thread warm-up for precomputed paths
 */
public final class KiwigramPerformanceManager {

    private static final String PREFS = "kiwigram_performance";
    private static final String KEY_AUTO_POWER_SAVE = "auto_power_save";
    private static final String KEY_FORCE_HIGH_HZ = "force_high_hz";

    private static boolean loaded = false;
    private static boolean autoPowerSave = true;
    private static boolean forceHighHz = false;

    private static long lastPowerCheckMs = 0L;
    private static boolean cachedPowerSaveActive = false;
    private static boolean warmedUp = false;

    private KiwigramPerformanceManager() {}

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        return ctx != null ? ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE) : null;
    }

    public static void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        SharedPreferences p = getPrefs();
        if (p == null) return;
        autoPowerSave = p.getBoolean(KEY_AUTO_POWER_SAVE, true);
        forceHighHz = p.getBoolean(KEY_FORCE_HIGH_HZ, false);
    }

    public static boolean isAutoPowerSaveEnabled() {
        ensureLoaded();
        return autoPowerSave;
    }

    public static void setAutoPowerSaveEnabled(boolean enabled) {
        ensureLoaded();
        autoPowerSave = enabled;
        lastPowerCheckMs = 0L;
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_AUTO_POWER_SAVE, enabled).apply();
        syncOverlays();
    }

    public static boolean isForceHighRefreshRate() {
        ensureLoaded();
        return forceHighHz;
    }

    public static void setForceHighRefreshRate(boolean enabled, Activity activity) {
        ensureLoaded();
        forceHighHz = enabled;
        SharedPreferences p = getPrefs();
        if (p != null) p.edit().putBoolean(KEY_FORCE_HIGH_HZ, enabled).apply();
        applyRefreshRate(activity);
    }

    /**
     * Ultra-fast (cached every 15s) check used inside overlay/blur hot paths.
     */
    public static boolean shouldPauseHeavyEffects() {
        ensureLoaded();
        if (!autoPowerSave) return false;
        long now = SystemClock.uptimeMillis();
        if (now - lastPowerCheckMs < 15_000L) {
            return cachedPowerSaveActive;
        }
        lastPowerCheckMs = now;
        cachedPowerSaveActive = querySystemPowerSave();
        return cachedPowerSaveActive;
    }

    public static void refreshPowerStateNow() {
        lastPowerCheckMs = 0L;
        boolean paused = shouldPauseHeavyEffects();
        if (paused) {
            KiwigramMotionBlur.clearAll();
        }
        syncOverlays();
    }

    private static boolean querySystemPowerSave() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) return false;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
                if (pm != null && pm.isPowerSaveMode()) {
                    return true;
                }
            }
            Intent battery = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (battery != null) {
                int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                int status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                        || status == BatteryManager.BATTERY_STATUS_FULL;
                if (!charging && level >= 0 && scale > 0) {
                    int pct = (level * 100) / scale;
                    if (pct <= 15) {
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public static int getMaxSupportedRefreshRate(Activity activity) {
        if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return 60;
        }
        try {
            Display display = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                    ? activity.getDisplay()
                    : activity.getWindowManager().getDefaultDisplay();
            if (display == null) return 60;
            Display.Mode current = display.getMode();
            int curW = current != null ? current.getPhysicalWidth() : 0;
            int curH = current != null ? current.getPhysicalHeight() : 0;
            float maxHz = current != null ? current.getRefreshRate() : 60f;
            Display.Mode[] modes = display.getSupportedModes();
            if (modes != null) {
                for (Display.Mode m : modes) {
                    if (curW > 0 && (m.getPhysicalWidth() != curW || m.getPhysicalHeight() != curH)) {
                        continue;
                    }
                    if (m.getRefreshRate() > maxHz) {
                        maxHz = m.getRefreshRate();
                    }
                }
            }
            return Math.max(60, Math.round(maxHz));
        } catch (Throwable ignored) {
            return 60;
        }
    }

    public static void applyRefreshRate(Activity activity) {
        ensureLoaded();
        if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return;
        Window window = activity.getWindow();
        if (window == null) return;
        try {
            WindowManager.LayoutParams lp = window.getAttributes();
            if (!forceHighHz) {
                if (lp.preferredDisplayModeId != 0) {
                    lp.preferredDisplayModeId = 0;
                    window.setAttributes(lp);
                }
                return;
            }
            Display display = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                    ? activity.getDisplay()
                    : activity.getWindowManager().getDefaultDisplay();
            if (display == null) return;
            Display.Mode current = display.getMode();
            int curW = current != null ? current.getPhysicalWidth() : 0;
            int curH = current != null ? current.getPhysicalHeight() : 0;
            Display.Mode best = current;
            Display.Mode[] modes = display.getSupportedModes();
            if (modes != null) {
                for (Display.Mode m : modes) {
                    if (curW > 0 && (m.getPhysicalWidth() != curW || m.getPhysicalHeight() != curH)) {
                        continue;
                    }
                    if (best == null || m.getRefreshRate() > best.getRefreshRate()) {
                        best = m;
                    }
                }
            }
            if (best != null && lp.preferredDisplayModeId != best.getModeId()) {
                lp.preferredDisplayModeId = best.getModeId();
                window.setAttributes(lp);
            }
        } catch (Throwable ignored) {}
    }

    public static void warmUpInBackground() {
        if (warmedUp) return;
        warmedUp = true;
        Utilities.globalQueue.postRunnable(() -> {
            try {
                ensureLoaded();
                KiwigramAvatarShape.prewarmShapes();
                KiwigramAudioFxEngine.ensureLoaded();
            } catch (Throwable ignored) {}
        });
    }

    public static void onMemoryTrim() {
        try {
            KiwigramLyricsManager.clearMemoryCache();
        } catch (Throwable ignored) {}
    }

    public static long getKiwigramCacheSizeBytes() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) return 0L;
        long total = 0L;
        File cacheDir = ctx.getCacheDir();
        if (cacheDir != null) {
            total += dirSize(new File(cacheDir, "kiwigram_lyrics"));
            total += dirSize(new File(cacheDir, "kiwigram_ota"));
        }
        return total;
    }

    public static String formatBytes(long bytes) {
        if (bytes < 1024L) return bytes + " Б";
        if (bytes < 1024L * 1024L) return String.format(Locale.US, "%.1f КБ", bytes / 1024f);
        return String.format(Locale.US, "%.2f МБ", bytes / (1024f * 1024f));
    }

    public static long clearKiwigramCache() {
        long freed = getKiwigramCacheSizeBytes();
        try {
            KiwigramLyricsManager.clearMemoryCache();
            Context ctx = ApplicationLoader.applicationContext;
            if (ctx != null && ctx.getCacheDir() != null) {
                deleteDirContents(new File(ctx.getCacheDir(), "kiwigram_lyrics"));
                deleteDirContents(new File(ctx.getCacheDir(), "kiwigram_ota"));
            }
        } catch (Throwable ignored) {}
        return freed;
    }

    public static String getSummary() {
        ensureLoaded();
        if (forceHighHz && autoPowerSave) return "Макс. Гц • Экономия";
        if (forceHighHz) return "Макс. Гц";
        if (autoPowerSave) return "Авто-экономия";
        return "Стандарт";
    }

    private static void syncOverlays() {
        try {
            KiwigramRoamingKiwisOverlay.syncActiveInstance();
            KiwigramMotionCuesOverlay.syncActiveInstance();
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.didSetNewTheme);
        } catch (Throwable ignored) {}
    }

    private static long dirSize(File f) {
        if (f == null || !f.exists()) return 0L;
        if (f.isFile()) return f.length();
        long sum = 0L;
        File[] list = f.listFiles();
        if (list != null) {
            for (File c : list) sum += dirSize(c);
        }
        return sum;
    }

    private static void deleteDirContents(File dir) {
        if (dir == null || !dir.exists() || !dir.isDirectory()) return;
        File[] list = dir.listFiles();
        if (list == null) return;
        for (File c : list) {
            if (c.isDirectory()) deleteDirContents(c);
            try {
                c.delete();
            } catch (Throwable ignored) {}
        }
    }
}
