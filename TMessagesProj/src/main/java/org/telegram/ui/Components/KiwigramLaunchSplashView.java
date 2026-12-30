package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;

import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;

/**
 * Clean, hardware-accelerated Material You launch splash overlay shown once on cold app start.
 * Renders a large crisp rotating 10-petal Material You flower clipped around the upright Kiwigram
 * logo with a soft Monet ambient halo, then smoothly fades out and detaches itself.
 */
public class KiwigramLaunchSplashView extends View {

    private static boolean shownThisProcess = false;

    public static boolean hasShownThisProcess() {
        return shownThisProcess;
    }

    private static final int STEPS = 180;
    private static final long HOLD_DURATION_MS = 850L;
    private static final long FADE_OUT_MS = 280L;

    private final Path unitFlowerPath = new Path();
    private final Path drawFlowerPath = new Path();
    private final Matrix matrix = new Matrix();
    private final RectF logoRect = new RectF();

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private long startMs = 0L;
    private long dismissStartMs = 0L;
    private boolean dismissing = false;
    private boolean finished = false;
    private int lastHaloW = -1;
    private int lastHaloH = -1;

    public KiwigramLaunchSplashView(Context context) {
        super(context);
        shownThisProcess = true;

        // Build crisp 10-petal Material You flower unit path (radius = 1.0)
        for (int i = 0; i < STEPS; i++) {
            double t = Math.PI * 2.0 * i / STEPS;
            float r = 1.0f - 0.092f + 0.092f * (float) Math.cos(10.0 * t);
            float x = (float) Math.cos(t) * r;
            float y = (float) Math.sin(t) * r;
            if (i == 0) unitFlowerPath.moveTo(x, y);
            else unitFlowerPath.lineTo(x, y);
        }
        unitFlowerPath.close();

        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(dpf2(1.5f));

        setClickable(true);
        setFocusable(true);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startMs = SystemClock.uptimeMillis();
        dismissing = false;
        finished = false;
        postInvalidateOnAnimation();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event != null && event.getAction() == MotionEvent.ACTION_UP && !dismissing) {
            beginDismiss(SystemClock.uptimeMillis());
        }
        return true;
    }

    private void beginDismiss(long now) {
        if (dismissing) return;
        dismissing = true;
        dismissStartMs = now;
        postInvalidateOnAnimation();
    }

    private void finishAndDetach() {
        if (finished) return;
        finished = true;
        setVisibility(GONE);
        post(() -> {
            ViewParent p = getParent();
            if (p instanceof ViewGroup) {
                ((ViewGroup) p).removeView(this);
            }
        });
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        if (finished) return;
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            postInvalidateOnAnimation();
            return;
        }

        long now = SystemClock.uptimeMillis();
        if (startMs == 0L) startMs = now;
        long elapsed = now - startMs;

        if (!dismissing && elapsed >= HOLD_DURATION_MS) {
            beginDismiss(now);
        }

        float overallAlpha = 1f;
        float exitScale = 1f;
        if (dismissing) {
            float t = Math.min(1f, Math.max(0f, (now - dismissStartMs) / (float) FADE_OUT_MS));
            float ease = 1f - (float) Math.pow(1f - t, 3.0);
            overallAlpha = 1f - ease;
            exitScale = 1f + 0.14f * ease;
            if (t >= 1f) {
                finishAndDetach();
                return;
            }
        }

        // Smooth pop-in scale during first 280ms
        float introT = Math.min(1f, elapsed / 280f);
        float introEase = 1f - (float) Math.pow(1f - introT, 4.0);
        float scale = (0.78f + 0.22f * introEase) * exitScale;

        boolean dark = Theme.getActiveTheme() != null && Theme.isCurrentThemeDark();
        int accent = KiwigramThemeConfig.getAccentColor();
        int bgColor = dark
                ? ColorUtils.blendARGB(0xFF0A0E0C, accent, 0.12f)
                : ColorUtils.blendARGB(0xFFF6F9F5, accent, 0.08f);

        int alphaByte = Math.round(255 * overallAlpha);
        bgPaint.setColor(ColorUtils.setAlphaComponent(bgColor, alphaByte));
        canvas.drawRect(0, 0, w, h, bgPaint);

        float cx = w * 0.5f;
        float cy = h * 0.50f;
        float flowerRadius = dp(78) * scale; // 156dp full diameter — bold, crisp, centered!

        // Soft Monet ambient halo behind the flower
        if (lastHaloW != w || lastHaloH != h) {
            lastHaloW = w;
            lastHaloH = h;
            haloPaint.setShader(new RadialGradient(
                    cx, cy, dp(124),
                    new int[]{
                            ColorUtils.setAlphaComponent(accent, dark ? 72 : 44),
                            ColorUtils.setAlphaComponent(accent, dark ? 22 : 12),
                            0x00000000
                    },
                    new float[]{0f, 0.55f, 1f},
                    Shader.TileMode.CLAMP));
        }
        haloPaint.setAlpha(alphaByte);
        canvas.drawCircle(cx, cy, dp(124) * scale, haloPaint);

        // Smooth continuous rotation of the 10-petal Material You flower while Kiwigram logo stays upright
        float angle = (elapsed * 0.085f) % 360f;
        matrix.reset();
        matrix.postScale(flowerRadius, flowerRadius);
        matrix.postRotate(angle);
        matrix.postTranslate(cx, cy);
        unitFlowerPath.transform(matrix, drawFlowerPath);

        Bitmap logo = RadialProgressView.getKiwigramLogoBitmap(getContext());
        if (logo != null && !logo.isRecycled()) {
            bitmapPaint.setAlpha(alphaByte);
            float drawHalf = flowerRadius * 1.05f;
            logoRect.set(cx - drawHalf, cy - drawHalf, cx + drawHalf, cy + drawHalf);
            canvas.save();
            canvas.clipPath(drawFlowerPath);
            canvas.drawBitmap(logo, null, logoRect, bitmapPaint);
            canvas.restore();
        } else {
            bgPaint.setColor(ColorUtils.setAlphaComponent(accent, alphaByte));
            canvas.drawPath(drawFlowerPath, bgPaint);
        }

        rimPaint.setColor(ColorUtils.setAlphaComponent(dark ? 0xFFFFFFFF : accent, Math.round((dark ? 48 : 64) * overallAlpha)));
        canvas.drawPath(drawFlowerPath, rimPaint);

        postInvalidateOnAnimation();
    }
}
