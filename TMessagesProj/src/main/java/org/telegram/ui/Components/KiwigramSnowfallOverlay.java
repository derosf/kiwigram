package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;

import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;

import java.util.Random;

/**
 * Lightweight, non-interactive global snowfall overlay for Kiwigram.
 * Controlled live by {@link KiwigramThemeConfig#isSnowfallEnabled()}.
 */
public class KiwigramSnowfallOverlay extends View implements NotificationCenter.NotificationCenterDelegate {

    private static final int FLAKE_COUNT = 72;

    private static final class Flake {
        float x;       // normalized 0..1
        float y;       // normalized 0..1
        float radius;  // px
        float speedY;  // normalized screen heights per second
        float driftAmp; // px
        float driftFreq; // rad/s
        float phase;
        int alpha;
    }

    private final Flake[] flakes = new Flake[FLAKE_COUNT];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private long lastFrameMs;
    private float elapsedSec;
    private boolean active;

    public KiwigramSnowfallOverlay(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        initFlakes();
        syncVisibility();
    }

    private void initFlakes() {
        for (int i = 0; i < FLAKE_COUNT; i++) {
            Flake f = new Flake();
            resetFlake(f, true);
            flakes[i] = f;
        }
    }

    private void resetFlake(Flake f, boolean randomY) {
        f.x = random.nextFloat();
        f.y = randomY ? random.nextFloat() : -0.02f - random.nextFloat() * 0.08f;
        float depth = random.nextFloat(); // 0 = far, 1 = close
        f.radius = dp(1.4f + depth * 2.8f);
        f.speedY = 0.045f + depth * 0.095f;
        f.driftAmp = dp(6f + depth * 16f);
        f.driftFreq = 0.7f + random.nextFloat() * 1.1f;
        f.phase = random.nextFloat() * 6.283185f;
        f.alpha = (int) (75 + depth * 155);
    }

    public void syncVisibility() {
        boolean shouldRun = KiwigramThemeConfig.isSnowfallEnabled();
        active = shouldRun;
        setVisibility(shouldRun ? VISIBLE : GONE);
        if (shouldRun) {
            lastFrameMs = SystemClock.uptimeMillis();
            postInvalidateOnAnimation();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.didSetNewTheme);
        syncVisibility();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.didSetNewTheme);
        active = false;
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.didSetNewTheme) {
            syncVisibility();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return false;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        if (!active) return;
        final int w = getMeasuredWidth();
        final int h = getMeasuredHeight();
        if (w <= 0 || h <= 0) return;

        long now = SystemClock.uptimeMillis();
        float dt = lastFrameMs == 0 ? 0.016f : Math.min(0.05f, Math.max(0.001f, (now - lastFrameMs) / 1000f));
        lastFrameMs = now;
        elapsedSec += dt;

        final boolean isDark = Theme.isCurrentThemeDark();
        final int baseColor = isDark ? 0x00FFFFFF : 0x00DCEBFF;
        final float alphaMult = isDark ? 1.0f : 0.85f;

        for (int i = 0; i < FLAKE_COUNT; i++) {
            Flake f = flakes[i];
            f.y += f.speedY * dt;
            if (f.y > 1.04f) {
                resetFlake(f, false);
            }
            float cx = f.x * w + (float) Math.sin(elapsedSec * f.driftFreq + f.phase) * f.driftAmp;
            float cy = f.y * h;
            if (cx < -f.radius) cx += w + f.radius * 2;
            else if (cx > w + f.radius) cx -= w + f.radius * 2;

            int a = Math.max(20, Math.min(255, (int) (f.alpha * alphaMult)));
            paint.setColor((a << 24) | baseColor);
            canvas.drawCircle(cx, cy, f.radius, paint);
        }

        if (active) {
            postInvalidateOnAnimation();
        }
    }
}
