package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;

import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.ActionBar.Theme;

import java.util.Random;

/**
 * Realistic, non-interactive global atmospheric overlay (#9):
 * - Snow: 3-depth parallax soft-bokeh snowflakes with natural wind gusts
 * - Sakura: true curved cherry-blossom petals with V-notch, 3D flutter & breeze
 * - Rain: translucent tapered streaks with varying depth + subtle bottom micro-splashes
 * - Stars: soft radial glow + 4-point star flares + occasional shooting meteor
 */
public class KiwigramSnowfallOverlay extends View implements NotificationCenter.NotificationCenterDelegate {

    private static final int SNOW_COUNT = 78;
    private static final int SAKURA_COUNT = 42;
    private static final int RAIN_COUNT = 92;
    private static final int STAR_COUNT = 56;
    private static final int SPLASH_COUNT = 18;
    private static final int MAX_PARTICLES = 96;

    private static final class Particle {
        float x;
        float y;
        float depth;      // 0..1 (0 = far/small, 1 = close/large)
        float size;
        float speedY;
        float speedX;
        float driftAmp;
        float driftFreq;
        float phase;
        float rot;
        float rotSpeed;
        float tumble;
        float tumbleSpeed;
        int alpha;
        int variant;
    }

    private static final class Splash {
        float x;
        float y;
        float life;
        float maxLife;
        float radius;
    }

    private final Particle[] particles = new Particle[MAX_PARTICLES];
    private final Splash[] splashes = new Splash[SPLASH_COUNT];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint flarePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path petalPath = new Path();
    private final RectF dstRect = new RectF();
    private final Random random = new Random();

    private Bitmap softSnowDarkBmp;
    private Bitmap softSnowLightBmp;
    private Bitmap softStarWhiteBmp;
    private Bitmap softStarWarmBmp;
    private Bitmap softStarBlueBmp;

    private long lastFrameMs;
    private float elapsedSec;
    private int currentMode = KiwigramFeaturesConfig.WEATHER_OFF;

    // Shooting star (meteor) state for Stars mode
    private boolean meteorActive;
    private float meteorX, meteorY, meteorVx, meteorVy, meteorLife, meteorMaxLife;
    private float nextMeteorTimer = 3.5f;

    public KiwigramSnowfallOverlay(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        buildPetalPath();
        for (int i = 0; i < MAX_PARTICLES; i++) {
            particles[i] = new Particle();
        }
        for (int i = 0; i < SPLASH_COUNT; i++) {
            splashes[i] = new Splash();
        }
        initParticles();
        syncVisibility();
    }

    private void buildPetalPath() {
        // Authentic cherry blossom petal silhouette with a gentle V-notch at the tip
        petalPath.reset();
        petalPath.moveTo(0f, 1.0f);
        petalPath.cubicTo(-0.72f, 0.72f, -0.92f, -0.25f, -0.34f, -0.96f);
        petalPath.lineTo(0f, -0.66f); // delicate V-notch
        petalPath.lineTo(0.34f, -0.96f);
        petalPath.cubicTo(0.92f, -0.25f, 0.72f, 0.72f, 0f, 1.0f);
        petalPath.close();
    }

    private Bitmap makeSoftDisc(int centerColor, int midColor, int edgeColor) {
        final int sz = 48;
        Bitmap bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new RadialGradient(sz / 2f, sz / 2f, sz / 2f,
                new int[]{centerColor, midColor, edgeColor},
                new float[]{0f, 0.45f, 1f},
                Shader.TileMode.CLAMP));
        c.drawCircle(sz / 2f, sz / 2f, sz / 2f, p);
        return bmp;
    }

    private void ensureSprites() {
        if (softSnowDarkBmp == null) {
            softSnowDarkBmp = makeSoftDisc(0xFFFFFFFF, 0xCCEEF6FF, 0x00FFFFFF);
            softSnowLightBmp = makeSoftDisc(0xFFCCE2FF, 0xBB99C4F8, 0x0099C4F8);
            softStarWhiteBmp = makeSoftDisc(0xFFFFFFFF, 0xAAEEF5FF, 0x00FFFFFF);
            softStarWarmBmp = makeSoftDisc(0xFFFFF5D6, 0x99FFE094, 0x00FFE094);
            softStarBlueBmp = makeSoftDisc(0xFFE6F4FF, 0x999AD0FF, 0x009AD0FF);
        }
    }

    private void initParticles() {
        for (int i = 0; i < MAX_PARTICLES; i++) {
            resetParticle(particles[i], true);
        }
        for (int i = 0; i < SPLASH_COUNT; i++) {
            splashes[i].life = 10f;
            splashes[i].maxLife = 1f;
        }
        meteorActive = false;
        nextMeteorTimer = 2.5f + random.nextFloat() * 4.5f;
    }

    private void resetParticle(Particle p, boolean randomY) {
        float depth = random.nextFloat();
        // Skew slightly toward background for natural depth perception
        depth = depth * depth * 0.65f + depth * 0.35f;
        p.depth = depth;
        p.x = random.nextFloat();
        p.phase = random.nextFloat() * 6.283185f;
        p.variant = random.nextInt(4);

        if (currentMode == KiwigramFeaturesConfig.WEATHER_STARDUST) {
            p.y = random.nextFloat();
            p.size = dp(1.8f + depth * 3.8f);
            p.speedY = -(0.004f + depth * 0.012f);
            p.speedX = (random.nextFloat() - 0.5f) * 0.006f;
            p.driftAmp = dp(2f + depth * 5f);
            p.driftFreq = 0.35f + random.nextFloat() * 0.65f;
            p.alpha = (int) (90 + depth * 155);
        } else if (currentMode == KiwigramFeaturesConfig.WEATHER_RAIN) {
            p.y = randomY ? random.nextFloat() : -0.05f - random.nextFloat() * 0.15f;
            p.x = random.nextFloat() * 1.18f;
            p.size = dp(1.1f + depth * 1.6f);
            p.speedY = 0.72f + depth * 0.88f;
            p.speedX = -(0.12f + depth * 0.08f);
            p.alpha = (int) (45 + depth * 135);
        } else if (currentMode == KiwigramFeaturesConfig.WEATHER_SAKURA) {
            p.y = randomY ? random.nextFloat() : -0.05f - random.nextFloat() * 0.12f;
            p.size = dp(3.8f + depth * 5.2f);
            p.speedY = 0.042f + depth * 0.068f;
            p.speedX = 0.018f + depth * 0.028f;
            p.driftAmp = dp(12f + depth * 28f);
            p.driftFreq = 0.6f + random.nextFloat() * 0.9f;
            p.rot = random.nextFloat() * 360f;
            p.rotSpeed = (random.nextBoolean() ? 1f : -1f) * (28f + random.nextFloat() * 62f);
            p.tumble = random.nextFloat() * 6.283185f;
            p.tumbleSpeed = 1.6f + random.nextFloat() * 2.4f;
            p.alpha = (int) (115 + depth * 125);
        } else {
            // Realistic Snow
            p.y = randomY ? random.nextFloat() : -0.04f - random.nextFloat() * 0.12f;
            p.size = dp(2.0f + depth * 6.2f);
            p.speedY = 0.028f + depth * 0.082f;
            p.speedX = 0.004f + depth * 0.012f;
            p.driftAmp = dp(7f + depth * 22f);
            p.driftFreq = 0.45f + random.nextFloat() * 0.95f;
            p.alpha = (int) (65 + depth * 175);
        }
    }

    public void syncVisibility() {
        int nextMode = KiwigramFeaturesConfig.getWeatherEffect();
        boolean changed = nextMode != currentMode;
        currentMode = nextMode;
        boolean shouldRun = currentMode != KiwigramFeaturesConfig.WEATHER_OFF
                && !org.telegram.messenger.KiwigramPerformanceManager.shouldPauseHeavyEffects()
                && getWindowVisibility() == VISIBLE;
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
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        syncVisibility();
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
        recycleSprite(softSnowDarkBmp); softSnowDarkBmp = null;
        recycleSprite(softSnowLightBmp); softSnowLightBmp = null;
        recycleSprite(softStarWhiteBmp); softStarWhiteBmp = null;
        recycleSprite(softStarWarmBmp); softStarWarmBmp = null;
        recycleSprite(softStarBlueBmp); softStarBlueBmp = null;
    }

    private static void recycleSprite(Bitmap b) {
        if (b != null && !b.isRecycled()) {
            b.recycle();
        }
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

        ensureSprites();

        long now = SystemClock.uptimeMillis();
        float intensity = org.telegram.ui.ActionBar.KiwigramThemeConfig.getWeatherIntensity() / 100f;
        float speedScale = 0.65f + 0.35f * intensity;
        float dt = (lastFrameMs == 0 ? 0.016f : Math.min(0.045f, Math.max(0.001f, (now - lastFrameMs) / 1000f))) * speedScale;
        lastFrameMs = now;
        elapsedSec += dt;

        final boolean isDark = Theme.isCurrentThemeDark();
        // Smooth organic wind gust wave
        final float windGust = (float) (Math.sin(elapsedSec * 0.42f) * 0.65 + Math.sin(elapsedSec * 1.15f) * 0.35);

        if (currentMode == KiwigramFeaturesConfig.WEATHER_RAIN) {
            drawRain(canvas, w, h, dt, isDark, intensity);
        } else if (currentMode == KiwigramFeaturesConfig.WEATHER_SAKURA) {
            drawSakura(canvas, w, h, dt, windGust, isDark, intensity);
        } else if (currentMode == KiwigramFeaturesConfig.WEATHER_STARDUST) {
            drawStars(canvas, w, h, dt, isDark, intensity);
        } else {
            drawSnow(canvas, w, h, dt, windGust, isDark, intensity);
        }

        if (currentMode != KiwigramFeaturesConfig.WEATHER_OFF) {
            postInvalidateOnAnimation();
        }
    }

    private void drawSnow(Canvas canvas, int w, int h, float dt, float windGust, boolean isDark, float intensity) {
        Bitmap bmp = isDark ? softSnowDarkBmp : softSnowLightBmp;
        float alphaMult = isDark ? 0.92f : 0.85f;
        int count = Math.max(12, Math.min(MAX_PARTICLES, Math.round(SNOW_COUNT * intensity)));
        for (int i = 0; i < count; i++) {
            Particle p = particles[i];
            p.y += p.speedY * dt;
            p.x += (p.speedX + windGust * 0.018f * (0.4f + p.depth)) * dt;
            if (p.y > 1.04f) {
                resetParticle(p, false);
            }
            if (p.x > 1.05f) p.x -= 1.10f;
            else if (p.x < -0.05f) p.x += 1.10f;

            float cx = p.x * w + (float) Math.sin(elapsedSec * p.driftFreq + p.phase) * p.driftAmp;
            float cy = p.y * h;
            float r = p.size;
            int a = Math.max(22, Math.min(240, (int) (p.alpha * alphaMult)));
            paint.setAlpha(a);
            dstRect.set(cx - r, cy - r, cx + r, cy + r);
            canvas.drawBitmap(bmp, null, dstRect, paint);
        }
        paint.setAlpha(255);
    }

    private void drawSakura(Canvas canvas, int w, int h, float dt, float windGust, boolean isDark, float intensity) {
        // Soft natural cherry blossom palette (outer petal pink + delicate light highlight)
        final int[] outerCols = isDark
                ? new int[]{ 0x00FFBFD4, 0x00FFA6C4, 0x00FFD7E5, 0x00F694B8 }
                : new int[]{ 0x00F48FB1, 0x00F06292, 0x00FFACC7, 0x00EC7FA8 };
        paint.setStyle(Paint.Style.FILL);
        int count = Math.max(8, Math.min(MAX_PARTICLES, Math.round(SAKURA_COUNT * intensity)));
        for (int i = 0; i < count; i++) {
            Particle p = particles[i];
            float gustFactor = 0.55f + 0.45f * windGust;
            p.y += p.speedY * dt;
            p.x += (p.speedX * gustFactor + 0.012f) * dt;
            p.rot += p.rotSpeed * dt;
            p.tumble += p.tumbleSpeed * dt;
            if (p.y > 1.06f || p.x > 1.08f) {
                resetParticle(p, false);
                p.x = random.nextFloat() * 1.1f - 0.15f;
            }
            float cx = p.x * w + (float) Math.sin(elapsedSec * p.driftFreq + p.phase) * p.driftAmp;
            float cy = p.y * h;
            // Realistic 3D tumbling perspective: foreshorten Y as petal flips in the breeze
            float tiltScale = 0.34f + 0.66f * Math.abs((float) Math.cos(p.tumble));
            int baseRgb = outerCols[p.variant % outerCols.length];
            int a = Math.max(48, Math.min(230, (int) (p.alpha * (0.75f + 0.25f * tiltScale))));

            canvas.save();
            canvas.translate(cx, cy);
            canvas.rotate(p.rot);
            canvas.scale(p.size * 0.85f, p.size * 1.15f * tiltScale);
            paint.setColor((a << 24) | baseRgb);
            canvas.drawPath(petalPath, paint);
            // Subtle pale core highlight for depth
            paint.setColor(((a / 3) << 24) | 0x00FFF0F5);
            canvas.scale(0.55f, 0.55f);
            canvas.translate(0f, 0.15f);
            canvas.drawPath(petalPath, paint);
            canvas.restore();
        }
    }

    private void drawRain(Canvas canvas, int w, int h, float dt, boolean isDark, float intensity) {
        final int headRgb = isDark ? 0x00CBE4FF : 0x004E7EB8;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        int count = Math.max(16, Math.min(MAX_PARTICLES, Math.round(RAIN_COUNT * intensity)));
        for (int i = 0; i < count; i++) {
            Particle p = particles[i];
            p.y += p.speedY * dt;
            p.x += p.speedX * dt;
            if (p.y > 1.02f || p.x < -0.06f) {
                // Spawn a subtle splash near the bottom edge on occasional close drops
                if (p.depth > 0.55f && p.y > 0.96f && p.x > 0.04f && p.x < 0.96f) {
                    spawnSplash(p.x * w, h - dp(4 + random.nextInt(14)), p.depth);
                }
                resetParticle(p, false);
            }
            float x1 = p.x * w;
            float y1 = p.y * h;
            float len = dp(14f + p.depth * 26f);
            float x0 = x1 - p.speedX / p.speedY * len;
            float y0 = y1 - len;

            int headAlpha = Math.max(28, Math.min(185, (int) (p.alpha * (isDark ? 0.85f : 0.72f))));
            paint.setStrokeWidth(Math.max(dp(0.75f), dp(0.7f + p.depth * 1.05f)));
            // Draw tail-to-head tapered streak in 2 cheap segments (fast & smooth, no per-drop Shader alloc)
            float mx = (x0 + x1) * 0.5f;
            float my = (y0 + y1) * 0.5f;
            paint.setColor(((headAlpha / 4) << 24) | headRgb);
            canvas.drawLine(x0, y0, mx, my, paint);
            paint.setColor((headAlpha << 24) | headRgb);
            canvas.drawLine(mx, my, x1, y1, paint);
        }

        // Draw delicate micro-splashes along bottom edge
        paint.setStrokeWidth(dp(1.0f));
        for (int i = 0; i < SPLASH_COUNT; i++) {
            Splash s = splashes[i];
            if (s.life >= s.maxLife) continue;
            s.life += dt;
            float t = s.life / s.maxLife;
            if (t >= 1f) continue;
            int a = (int) ((1f - t) * (isDark ? 110 : 85));
            paint.setColor((a << 24) | headRgb);
            float rx = s.radius * (0.35f + 0.9f * t);
            float ry = rx * 0.35f;
            dstRect.set(s.x - rx, s.y - ry, s.x + rx, s.y + ry);
            canvas.drawOval(dstRect, paint);
        }
        paint.setStyle(Paint.Style.FILL);
    }

    private void spawnSplash(float x, float y, float depth) {
        for (int i = 0; i < SPLASH_COUNT; i++) {
            if (splashes[i].life >= splashes[i].maxLife) {
                splashes[i].x = x;
                splashes[i].y = y;
                splashes[i].life = 0f;
                splashes[i].maxLife = 0.24f + random.nextFloat() * 0.16f;
                splashes[i].radius = dp(4f + depth * 6f);
                return;
            }
        }
    }

    private void drawStars(Canvas canvas, int w, int h, float dt, boolean isDark, float intensity) {
        final float alphaScale = isDark ? 1.0f : 0.78f;
        flarePaint.setStyle(Paint.Style.STROKE);
        flarePaint.setStrokeCap(Paint.Cap.ROUND);
        int count = Math.max(12, Math.min(MAX_PARTICLES, Math.round(STAR_COUNT * intensity)));
        for (int i = 0; i < count; i++) {
            Particle p = particles[i];
            p.y += p.speedY * dt;
            p.x += p.speedX * dt;
            if (p.y < -0.04f) {
                p.y = 1.04f;
                p.x = random.nextFloat();
            }
            if (p.x < -0.03f) p.x = 1.03f;
            else if (p.x > 1.03f) p.x = -0.03f;

            float cx = p.x * w + (float) Math.sin(elapsedSec * p.driftFreq + p.phase) * p.driftAmp;
            float cy = p.y * h;

            // Natural atmospheric scintillation (two non-harmonic sines)
            float tw = 0.5f + 0.32f * (float) Math.sin(elapsedSec * 1.9f + p.phase)
                    + 0.18f * (float) Math.sin(elapsedSec * 4.3f + p.phase * 1.7f);
            tw = Math.max(0.12f, Math.min(1.0f, tw));

            Bitmap bmp;
            int flareRgb;
            if (p.variant == 0) {
                bmp = softStarWarmBmp;
                flareRgb = isDark ? 0x00FFE8A3 : 0x00D69E2E;
            } else if (p.variant == 1) {
                bmp = softStarBlueBmp;
                flareRgb = isDark ? 0x00B8E0FF : 0x003B82F6;
            } else {
                bmp = softStarWhiteBmp;
                flareRgb = isDark ? 0x00FFFFFF : 0x0064748B;
            }

            float glowR = p.size * (0.75f + 0.55f * tw);
            int a = Math.max(18, Math.min(245, (int) (p.alpha * tw * alphaScale)));
            paint.setAlpha(a);
            dstRect.set(cx - glowR, cy - glowR, cx + glowR, cy + glowR);
            canvas.drawBitmap(bmp, null, dstRect, paint);

            // Crisp 4-point optical diffraction cross on brighter foreground stars
            if (p.depth > 0.52f && tw > 0.55f) {
                float arm = glowR * (1.25f + 0.55f * tw);
                int fa = Math.max(16, Math.min(200, (int) (a * 0.72f)));
                flarePaint.setStrokeWidth(dp(0.85f));
                flarePaint.setColor((fa << 24) | flareRgb);
                canvas.drawLine(cx - arm, cy, cx + arm, cy, flarePaint);
                canvas.drawLine(cx, cy - arm, cx, cy + arm, flarePaint);
            }
        }
        paint.setAlpha(255);

        // Occasional delicate shooting star (meteor)
        if (!meteorActive) {
            nextMeteorTimer -= dt;
            if (nextMeteorTimer <= 0f) {
                meteorActive = true;
                meteorX = w * (0.15f + random.nextFloat() * 0.65f);
                meteorY = h * (0.06f + random.nextFloat() * 0.28f);
                float dir = random.nextBoolean() ? 1f : -1f;
                meteorVx = dir * dp(260 + random.nextInt(140));
                meteorVy = dp(130 + random.nextInt(90));
                meteorLife = 0f;
                meteorMaxLife = 0.55f + random.nextFloat() * 0.25f;
                nextMeteorTimer = 4.5f + random.nextFloat() * 6.0f;
            }
        } else {
            meteorLife += dt;
            meteorX += meteorVx * dt;
            meteorY += meteorVy * dt;
            float progress = meteorLife / meteorMaxLife;
            if (progress >= 1f) {
                meteorActive = false;
            } else {
                float env = (float) Math.sin(Math.PI * progress);
                float tailLen = 0.14f;
                float tx = meteorX - meteorVx * tailLen;
                float ty = meteorY - meteorVy * tailLen;
                int mAlpha = (int) (env * (isDark ? 225 : 165));
                int mRgb = isDark ? 0x00FFFFFF : 0x004F7CAC;
                flarePaint.setStrokeWidth(dp(1.6f));
                flarePaint.setShader(new LinearGradient(tx, ty, meteorX, meteorY,
                        0x00FFFFFF, (mAlpha << 24) | mRgb, Shader.TileMode.CLAMP));
                canvas.drawLine(tx, ty, meteorX, meteorY, flarePaint);
                flarePaint.setShader(null);
            }
        }
    }
}
