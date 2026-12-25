package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;

import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.ActionBar.Theme;

import java.util.Random;

/**
 * Lightweight, non-interactive global seasonal particle overlay (#9):
 * Supports Snow (❄️), Sakura petals (🌸), Rain (🌧️), and Stardust (✨) at silky 60 FPS.
 */
public class KiwigramSnowfallOverlay extends View implements NotificationCenter.NotificationCenterDelegate {

    private static final int PARTICLE_COUNT = 72;

    private static final class Particle {
        float x;
        float y;
        float size;
        float speedY;
        float driftAmp;
        float driftFreq;
        float phase;
        float rot;
        float rotSpeed;
        int alpha;
        int tintVariant;
    }

    private final Particle[] particles = new Particle[PARTICLE_COUNT];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private long lastFrameMs;
    private float elapsedSec;
    private int currentMode = KiwigramFeaturesConfig.WEATHER_OFF;

    public KiwigramSnowfallOverlay(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        initParticles();
        syncVisibility();
    }

    private void initParticles() {
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            Particle p = new Particle();
            resetParticle(p, true);
            particles[i] = p;
        }
    }

    private void resetParticle(Particle p, boolean randomY) {
        p.x = random.nextFloat();
        if (currentMode == KiwigramFeaturesConfig.WEATHER_STARDUST) {
            p.y = randomY ? random.nextFloat() : 1.03f + random.nextFloat() * 0.08f;
        } else {
            p.y = randomY ? random.nextFloat() : -0.03f - random.nextFloat() * 0.10f;
        }
        float depth = random.nextFloat();
        p.size = dp(1.5f + depth * 3.0f);
        p.speedY = 0.045f + depth * 0.095f;
        p.driftAmp = dp(6f + depth * 18f);
        p.driftFreq = 0.7f + random.nextFloat() * 1.2f;
        p.phase = random.nextFloat() * 6.283185f;
        p.rot = random.nextFloat() * 360f;
        p.rotSpeed = (random.nextBoolean() ? 1f : -1f) * (25f + random.nextFloat() * 65f);
        p.alpha = (int) (80 + depth * 155);
        p.tintVariant = random.nextInt(3);
    }

    public void syncVisibility() {
        int nextMode = KiwigramFeaturesConfig.getWeatherEffect();
        boolean changed = nextMode != currentMode;
        currentMode = nextMode;
        boolean shouldRun = currentMode != KiwigramFeaturesConfig.WEATHER_OFF;
        if (changed && shouldRun) {
            initParticles();
        }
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
        currentMode = KiwigramFeaturesConfig.WEATHER_OFF;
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
        if (currentMode == KiwigramFeaturesConfig.WEATHER_OFF) return;
        final int w = getMeasuredWidth();
        final int h = getMeasuredHeight();
        if (w <= 0 || h <= 0) return;

        long now = SystemClock.uptimeMillis();
        float dt = lastFrameMs == 0 ? 0.016f : Math.min(0.05f, Math.max(0.001f, (now - lastFrameMs) / 1000f));
        lastFrameMs = now;
        elapsedSec += dt;

        final boolean isDark = Theme.isCurrentThemeDark();
        final int accent = Theme.getColor(Theme.key_featuredStickers_addButton);

        if (currentMode == KiwigramFeaturesConfig.WEATHER_RAIN) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            int rgb = isDark ? 0x00A8D4FF : 0x005B8EC9;
            for (int i = 0; i < PARTICLE_COUNT; i++) {
                Particle p = particles[i];
                p.y += p.speedY * 5.2f * dt;
                p.x -= 0.06f * dt;
                if (p.y > 1.06f || p.x < -0.05f) {
                    resetParticle(p, false);
                    p.x = random.nextFloat() * 1.15f;
                }
                float cx = p.x * w;
                float cy = p.y * h;
                float len = p.size * 4.5f;
                paint.setStrokeWidth(Math.max(dp(0.9f), p.size * 0.34f));
                int a = Math.max(25, Math.min(200, (int) (p.alpha * (isDark ? 0.72f : 0.65f))));
                paint.setColor((a << 24) | rgb);
                canvas.drawLine(cx, cy, cx - len * 0.22f, cy + len, paint);
            }
            paint.setStyle(Paint.Style.FILL);
        } else if (currentMode == KiwigramFeaturesConfig.WEATHER_SAKURA) {
            paint.setStyle(Paint.Style.FILL);
            int[] pinks = new int[]{ 0x00FFB7CE, 0x00FF9EBB, 0x00FFD6E4 };
            for (int i = 0; i < PARTICLE_COUNT; i++) {
                Particle p = particles[i];
                p.y += p.speedY * 0.85f * dt;
                p.x += 0.015f * dt;
                p.rot += p.rotSpeed * dt;
                if (p.y > 1.05f || p.x > 1.08f) {
                    resetParticle(p, false);
                }
                float cx = p.x * w + (float) Math.sin(elapsedSec * p.driftFreq + p.phase) * p.driftAmp;
                float cy = p.y * h;
                int a = Math.max(40, Math.min(235, p.alpha));
                paint.setColor((a << 24) | pinks[p.tintVariant % pinks.length]);
                canvas.save();
                canvas.translate(cx, cy);
                canvas.rotate(p.rot);
                float rx = p.size * 1.45f;
                float ry = p.size * 0.78f;
                canvas.drawOval(-rx, -ry, rx, ry, paint);
                canvas.restore();
            }
        } else if (currentMode == KiwigramFeaturesConfig.WEATHER_STARDUST) {
            paint.setStyle(Paint.Style.FILL);
            int[] tints = new int[]{ 0x00FFE89E, accent & 0x00FFFFFF, 0x00FFFFFF };
            for (int i = 0; i < PARTICLE_COUNT; i++) {
                Particle p = particles[i];
                p.y -= p.speedY * 0.55f * dt;
                if (p.y < -0.05f) {
                    resetParticle(p, false);
                }
                float cx = p.x * w + (float) Math.sin(elapsedSec * p.driftFreq + p.phase) * (p.driftAmp * 0.65f);
                float cy = p.y * h;
                float twinkle = 0.4f + 0.6f * (float) Math.abs(Math.sin(elapsedSec * 2.4f + p.phase));
                int a = Math.max(20, Math.min(245, (int) (p.alpha * twinkle)));
                paint.setColor((a << 24) | tints[p.tintVariant % tints.length]);
                float r = p.size * (0.7f + 0.45f * twinkle);
                canvas.drawCircle(cx, cy, r, paint);
            }
        } else {
            // Classic Snow
            paint.setStyle(Paint.Style.FILL);
            int baseColor = isDark ? 0x00FFFFFF : 0x00CFE4FF;
            float alphaMult = isDark ? 1.0f : 0.85f;
            for (int i = 0; i < PARTICLE_COUNT; i++) {
                Particle p = particles[i];
                p.y += p.speedY * dt;
                if (p.y > 1.04f) {
                    resetParticle(p, false);
                }
                float cx = p.x * w + (float) Math.sin(elapsedSec * p.driftFreq + p.phase) * p.driftAmp;
                float cy = p.y * h;
                if (cx < -p.size) cx += w + p.size * 2;
                else if (cx > w + p.size) cx -= w + p.size * 2;

                int a = Math.max(20, Math.min(255, (int) (p.alpha * alphaMult)));
                paint.setColor((a << 24) | baseColor);
                canvas.drawCircle(cx, cy, p.size, paint);
            }
        }

        if (currentMode != KiwigramFeaturesConfig.WEATHER_OFF) {
            postInvalidateOnAnimation();
        }
    }
}
