package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.KiwigramAboutActivity;

/**
 * Smooth Material 3 Expressive launch animation overlay for Kiwigram:
 * a soft rotating 10-petal Material You flower/cookie shape with the crisp round Kiwi logo inside,
 * breathing gently and fading out smoothly once the app is ready.
 */
public class KiwigramLaunchSplashOverlay extends View {

    private static final long SHOW_DURATION_MS = 1150L;
    private static final long FADE_OUT_MS = 340L;
    private static final int PETAL_COUNT = 10;

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint flowerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint flowerStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint logoRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path flowerPath = new Path();
    private final Path logoClipPath = new Path();

    private Drawable kiwiLogo;
    private float cachedFlowerRadius = -1f;
    private final long startTimeMs;
    private boolean dismissing = false;
    private float fadeOutProgress = 0f;

    public KiwigramLaunchSplashOverlay(Context context) {
        super(context);
        this.startTimeMs = SystemClock.uptimeMillis();
        setClickable(true);
        setFocusable(true);

        try {
            int iconRes = KiwigramAboutActivity.getCurrentAppIconRes();
            kiwiLogo = ContextCompat.getDrawable(context, iconRes);
        } catch (Throwable ignore) {}
        if (kiwiLogo == null) {
            try {
                kiwiLogo = ContextCompat.getDrawable(context, org.telegram.messenger.R.mipmap.ic_launcher_round);
            } catch (Throwable ignore) {}
        }

        flowerStrokePaint.setStyle(Paint.Style.STROKE);
        flowerStrokePaint.setStrokeWidth(dp(1.4f));

        logoRingPaint.setStyle(Paint.Style.STROKE);
        logoRingPaint.setStrokeWidth(dp(1.2f));

        titlePaint.setTypeface(AndroidUtilities.bold());
        titlePaint.setTextAlign(Paint.Align.CENTER);
        titlePaint.setTextSize(dp(20));

        postDelayed(this::startDismiss, SHOW_DURATION_MS);
    }

    private void startDismiss() {
        if (dismissing) return;
        dismissing = true;
        ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(FADE_OUT_MS);
        anim.setInterpolator(new DecelerateInterpolator(1.8f));
        anim.addUpdateListener(a -> {
            fadeOutProgress = (float) a.getAnimatedValue();
            setAlpha(1f - fadeOutProgress);
            invalidate();
        });
        anim.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (getParent() instanceof ViewGroup) {
                    ((ViewGroup) getParent()).removeView(KiwigramLaunchSplashOverlay.this);
                } else {
                    setVisibility(GONE);
                }
            }
        });
        anim.start();
    }

    private void ensureFlowerPath(float baseRadius) {
        if (Math.abs(cachedFlowerRadius - baseRadius) < 0.5f) return;
        cachedFlowerRadius = baseRadius;
        flowerPath.reset();
        final int steps = 180;
        final float amp = 0.095f;
        for (int i = 0; i <= steps; i++) {
            double theta = (2.0 * Math.PI * i) / steps;
            double r = baseRadius * (1.0 + amp * Math.cos(PETAL_COUNT * theta));
            float x = (float) (r * Math.cos(theta));
            float y = (float) (r * Math.sin(theta));
            if (i == 0) {
                flowerPath.moveTo(x, y);
            } else {
                flowerPath.lineTo(x, y);
            }
        }
        flowerPath.close();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        long elapsed = Math.max(0L, SystemClock.uptimeMillis() - startTimeMs);
        float t = elapsed / 1000f;

        boolean dark = Theme.isCurrentThemeDark();
        int accent = KiwigramThemeConfig.getAccentColor();
        if (accent == 0) accent = 0xFF4F8A24;
        int bgColor = Theme.getColor(Theme.key_windowBackgroundGray);
        if (bgColor == 0) bgColor = dark ? 0xFF101318 : 0xFFF3F6FA;

        // Clean themed backdrop
        bgPaint.setColor(bgColor);
        canvas.drawRect(0, 0, w, h, bgPaint);

        float cx = w * 0.5f;
        float cy = h * 0.46f;

        // Spring-like entrance scale + gentle breathing + subtle zoom on exit
        float enterT = Math.min(1f, elapsed / 460f);
        float overshoot = 1f - (float) Math.pow(1f - enterT, 3.0) * (float) Math.cos(enterT * Math.PI * 1.15);
        float breathe = 1f + 0.025f * (float) Math.sin(t * 4.2f);
        float exitScale = 1f + 0.07f * fadeOutProgress;
        float totalScale = Math.max(0.01f, overshoot * breathe * exitScale);

        // Smooth expressive rotation (starts briskly and glides smoothly)
        float flowerAngle = (t * 68f) + (float) (14.0 * Math.sin(t * 2.4));

        float flowerRadius = dp(66);
        ensureFlowerPath(flowerRadius);

        // Soft ambient accent aura behind the flower
        float glowR = dp(132) * totalScale;
        glowPaint.setShader(new RadialGradient(
                cx, cy, Math.max(1f, glowR),
                new int[]{
                        ColorUtils.setAlphaComponent(accent, dark ? 72 : 52),
                        ColorUtils.setAlphaComponent(accent, dark ? 22 : 16),
                        Color.TRANSPARENT
                },
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(cx, cy, glowR, glowPaint);

        // Rotating Material You flower shape
        int flowerFill = dark
                ? ColorUtils.blendARGB(0xFF1C232B, accent, 0.34f)
                : ColorUtils.blendARGB(0xFFFFFFFF, accent, 0.22f);
        int flowerStroke = ColorUtils.setAlphaComponent(
                dark ? ColorUtils.blendARGB(accent, 0xFFFFFFFF, 0.38f) : accent,
                dark ? 110 : 88
        );
        flowerPaint.setColor(flowerFill);
        flowerStrokePaint.setColor(flowerStroke);

        canvas.save();
        canvas.translate(cx, cy);
        canvas.scale(totalScale, totalScale);
        canvas.rotate(flowerAngle);
        canvas.drawPath(flowerPath, flowerPaint);
        canvas.drawPath(flowerPath, flowerStrokePaint);
        canvas.restore();

        // Crisp round Kiwi logo centered inside the flower (gentle subtle counter-sway)
        if (kiwiLogo != null) {
            float logoR = dp(34);
            float logoSway = (float) (4.5 * Math.sin(t * 3.1));
            canvas.save();
            canvas.translate(cx, cy);
            canvas.scale(totalScale, totalScale);
            canvas.rotate(logoSway);

            logoClipPath.reset();
            logoClipPath.addCircle(0, 0, logoR, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(logoClipPath);
            int half = Math.round(logoR);
            kiwiLogo.setBounds(-half, -half, half, half);
            kiwiLogo.draw(canvas);
            canvas.restore();

            logoRingPaint.setColor(ColorUtils.setAlphaComponent(dark ? Color.WHITE : accent, dark ? 64 : 50));
            canvas.drawCircle(0, 0, logoR, logoRingPaint);
            canvas.restore();
        }

        // Clean "Kiwigram" label below the flower
        float textAlpha = Math.min(1f, Math.max(0f, (elapsed - 120L) / 320f));
        int titleCol = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        if (titleCol == 0) titleCol = dark ? 0xFFF0F4F8 : 0xFF14181E;
        titlePaint.setColor(ColorUtils.setAlphaComponent(titleCol, (int) (235 * textAlpha)));
        canvas.drawText("Kiwigram", cx, cy + flowerRadius + dp(38), titlePaint);

        if (!dismissing || fadeOutProgress < 1f) {
            postInvalidateOnAnimation();
        }
    }
}
