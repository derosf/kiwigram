package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;

import java.lang.ref.WeakReference;
import java.util.Random;

/**
 * Full-screen non-interactive roaming kiwis physics overlay mounted in {@link org.telegram.ui.LaunchActivity}.
 * Supports 1–10 kiwis, customizable gravity (0% Zero-G space .. 250% heavy), bounciness,
 * running speed, size, soft kiwi-to-kiwi collisions, and optional real accelerometer tilt gravity.
 * Never intercepts touch events and consumes zero CPU/sensor power when disabled.
 */
public class KiwigramRoamingKiwisOverlay extends View
        implements NotificationCenter.NotificationCenterDelegate, SensorEventListener {

    private static WeakReference<KiwigramRoamingKiwisOverlay> activeInstanceRef;

    public static void syncActiveInstance() {
        WeakReference<KiwigramRoamingKiwisOverlay> ref = activeInstanceRef;
        if (ref != null) {
            KiwigramRoamingKiwisOverlay v = ref.get();
            if (v != null) {
                v.post(v::syncState);
            }
        }
    }

    private static final class Bird2D {
        boolean initialized;
        float x, y;         // center position
        float vx, vy;       // velocity px/s
        float facing = 1f;  // +1 right, -1 left
        float angle = 0f;   // degrees (used in zero-G or tilt tumbling)
        float angVel = 0f;  // deg/s
        float squashY = 1f;
        float restTimer = 0f;
        float speedMul = 1f;
        boolean onFloor = false;
    }

    private final Bird2D[] birds = new Bird2D[KiwigramJumpingKiwis.MAX_BIRDS];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF dst = new RectF();
    private final Random random = new Random();

    private boolean active;
    private long lastFrameMs;
    private int bottomInsetPx;

    // Optional accelerometer tilt gravity & shake-to-launch boost
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private boolean sensorRegistered;
    private float tiltGx = 0f; // normalized [-1..1]
    private float tiltGy = 1f; // normalized [-1..1]
    private long lastShakeMs = 0L;

    public KiwigramRoamingKiwisOverlay(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        for (int i = 0; i < birds.length; i++) {
            birds[i] = new Bird2D();
            birds[i].speedMul = 0.80f + (i % 5) * 0.10f;
        }
        try {
            sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
            if (sensorManager != null) {
                accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            }
        } catch (Throwable ignored) {}
        syncState();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return false;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        activeInstanceRef = new WeakReference<>(this);
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.didSetNewTheme);
        syncState();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        unregisterSensor();
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.didSetNewTheme);
        if (activeInstanceRef != null && activeInstanceRef.get() == this) {
            activeInstanceRef = null;
        }
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.didSetNewTheme) {
            syncState();
        }
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == VISIBLE) {
            syncState();
        } else {
            unregisterSensor();
            lastFrameMs = 0;
        }
    }

    private void syncState() {
        boolean shouldRun = KiwigramJumpingKiwis.isActive()
                && KiwigramJumpingKiwis.isRoamEverywhere()
                && !org.telegram.messenger.KiwigramPerformanceManager.shouldPauseHeavyEffects()
                && getWindowVisibility() == VISIBLE;
        active = shouldRun;
        setVisibility(shouldRun ? VISIBLE : GONE);
        if (shouldRun) {
            updateSensorRegistration();
            lastFrameMs = 0;
            invalidate();
        } else {
            unregisterSensor();
            lastFrameMs = 0;
        }
    }

    private void updateSensorRegistration() {
        boolean needSensor = active
                && isAttachedToWindow()
                && (KiwigramJumpingKiwis.isShakeBoost()
                    || (KiwigramJumpingKiwis.isTiltGravity() && KiwigramJumpingKiwis.getGravityPercent() > 0))
                && sensorManager != null
                && accelerometer != null;
        if (needSensor && !sensorRegistered) {
            try {
                sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
                sensorRegistered = true;
            } catch (Throwable ignored) {}
        } else if (!needSensor && sensorRegistered) {
            unregisterSensor();
        }
    }

    private void unregisterSensor() {
        if (sensorRegistered && sensorManager != null) {
            try {
                sensorManager.unregisterListener(this);
            } catch (Throwable ignored) {}
            sensorRegistered = false;
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.values == null || event.values.length < 3) return;
        float ax = event.values[0];
        float ay = event.values[1];
        float az = event.values[2];
        // Standard Android portrait accelerometer: +x tilts left, +y is upright gravity (~9.81)
        float nx = Math.max(-1.35f, Math.min(1.35f, -ax / 9.81f));
        float ny = Math.max(-1.35f, Math.min(1.35f, ay / 9.81f));
        tiltGx += (nx - tiltGx) * 0.16f;
        tiltGy += (ny - tiltGy) * 0.16f;

        if (KiwigramJumpingKiwis.isShakeBoost()) {
            double mag = Math.sqrt(ax * ax + ay * ay + az * az);
            if (mag > 21.5) {
                long now = SystemClock.uptimeMillis();
                if (now - lastShakeMs > 650L) {
                    lastShakeMs = now;
                    triggerShakeLaunch();
                }
            }
        }
    }

    private void triggerShakeLaunch() {
        int count = KiwigramJumpingKiwis.count();
        for (int i = 0; i < count; i++) {
            Bird2D b = birds[i];
            if (!b.initialized) continue;
            b.vx = (-dp(360) + random.nextFloat() * dp(720));
            b.vy = -dp(560 + random.nextInt(320));
            b.angVel = (-340f + random.nextFloat() * 680f);
            b.onFloor = false;
            b.squashY = 1.22f;
        }
        postInvalidateOnAnimation();
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && insets != null) {
            bottomInsetPx = insets.getInsets(WindowInsets.Type.navigationBars() | WindowInsets.Type.ime()).bottom;
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && insets != null) {
            bottomInsetPx = insets.getSystemWindowInsetBottom();
        }
        return super.onApplyWindowInsets(insets);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        if (!active) return;

        int vw = getWidth();
        int vh = getHeight();
        if (vw <= 0 || vh <= 0) return;

        Bitmap bmp = KiwigramJumpingKiwis.picture();
        if (bmp == null || bmp.isRecycled()) return;

        updateSensorRegistration();

        long now = SystemClock.uptimeMillis();
        float dt = lastFrameMs == 0 ? 0.016f : Math.min(0.045f, Math.max(0.001f, (now - lastFrameMs) / 1000f));
        lastFrameMs = now;

        final int count = KiwigramJumpingKiwis.count();
        final int sizeDp = KiwigramJumpingKiwis.getSizeDp();
        final float gravityScale = KiwigramJumpingKiwis.getGravityPercent() / 100f;
        final float bounce = (KiwigramJumpingKiwis.getBouncinessPercent() / 100f) * 0.82f;
        final float speedScale = KiwigramJumpingKiwis.getSpeedPercent() / 100f;
        final boolean useTilt = KiwigramJumpingKiwis.isTiltGravity() && sensorRegistered && gravityScale > 0.01f;

        float scale = dp(sizeDp) / (float) Math.max(bmp.getWidth(), bmp.getHeight());
        float w = bmp.getWidth() * scale;
        float h = bmp.getHeight() * scale;
        float halfW = w * 0.5f;
        float halfH = h * 0.5f;

        float minX = dp(4) + halfW;
        float maxX = Math.max(minX + 1f, vw - dp(4) - halfW);
        float minY = AndroidUtilities.statusBarHeight + dp(4) + halfH;
        float navBottom = Math.max(bottomInsetPx, AndroidUtilities.navigationBarHeight);
        float maxY = Math.max(minY + 1f, vh - navBottom - dp(4) - halfH);

        float baseGravity = dp(1120) * gravityScale;
        float gx = useTilt ? baseGravity * tiltGx : 0f;
        float gy = useTilt ? baseGravity * tiltGy : baseGravity;
        boolean zeroG = gravityScale <= 0.01f;

        // 1. Update each kiwi's physics
        for (int i = 0; i < count; i++) {
            Bird2D b = birds[i];
            if (!b.initialized) {
                b.initialized = true;
                float frac = count == 1 ? 0.5f : (0.10f + 0.80f * (i / (float) (count - 1)));
                b.x = minX + (maxX - minX) * frac;
                b.y = zeroG ? (minY + (maxY - minY) * (0.25f + random.nextFloat() * 0.5f))
                        : (maxY - dp(20 + random.nextInt(140)));
                b.facing = (i % 2 == 0) ? 1f : -1f;
                b.vx = b.facing * dp(70 + random.nextInt(60)) * speedScale * b.speedMul;
                b.vy = zeroG ? dp(-55 + random.nextInt(110)) * speedScale : -dp(120 + random.nextInt(160));
                b.angVel = zeroG ? (-45f + random.nextFloat() * 90f) : 0f;
                b.restTimer = random.nextFloat() * 0.8f;
            }

            if (zeroG) {
                // Zero-G space floating: drift freely, bounce off all 4 walls, slow playful spin
                float minSpeed = dp(48) * speedScale * b.speedMul;
                float maxSpeed = dp(190) * speedScale * b.speedMul;
                if (Math.abs(b.vy) < dp(18) && b.y >= maxY - dp(6)) {
                    // Instant gentle liftoff when switching to Zero-G from the floor
                    b.vy = -dp(55 + random.nextInt(55)) * speedScale;
                    if (Math.abs(b.angVel) < 10f) {
                        b.angVel = (random.nextBoolean() ? 1f : -1f) * (28f + random.nextFloat() * 48f);
                    }
                }
                if (random.nextFloat() < dt * 0.35f) {
                    b.vx += (-dp(40) + random.nextFloat() * dp(80)) * speedScale;
                    b.vy += (-dp(40) + random.nextFloat() * dp(80)) * speedScale;
                }
                float spd = (float) Math.hypot(b.vx, b.vy);
                if (spd < minSpeed) {
                    float a = random.nextFloat() * (float) (Math.PI * 2.0);
                    b.vx = (float) Math.cos(a) * minSpeed;
                    b.vy = (float) Math.sin(a) * minSpeed;
                } else if (spd > maxSpeed) {
                    float k = maxSpeed / spd;
                    b.vx *= k;
                    b.vy *= k;
                }
                b.x += b.vx * dt;
                b.y += b.vy * dt;
                b.angle = (b.angle + b.angVel * dt) % 360f;
                b.squashY += (1f - b.squashY) * Math.min(1f, dt * 10f);
                if (Math.abs(b.vx) > dp(8)) {
                    b.facing = b.vx > 0 ? 1f : -1f;
                }
            } else {
                // Gravity active (normal or tilt-controlled)
                b.vx += gx * dt;
                b.vy += gy * dt;

                // Air drag keeps extreme gravities smooth & controllable
                float drag = Math.max(0.92f, 1f - 0.18f * dt);
                b.vx *= drag;
                b.vy *= drag;

                // Autonomous playful running & hopping when resting near bottom floor (standard gravity)
                if (!useTilt && b.onFloor) {
                    float targetRun = b.facing * dp(88) * speedScale * b.speedMul;
                    b.vx += (targetRun - b.vx) * Math.min(1f, dt * 6f);
                    b.restTimer -= dt;
                    if (b.restTimer <= 0f) {
                        // Spontaneous hop or occasional high super-jump!
                        float gBoost = (float) Math.sqrt(Math.max(0.30f, gravityScale));
                        boolean superJump = random.nextInt(5) == 0;
                        float jumpSpeed = (superJump ? dp(460 + random.nextInt(220)) : dp(210 + random.nextInt(190))) * gBoost;
                        b.vy = -jumpSpeed;
                        b.onFloor = false;
                        b.squashY = 1.16f;
                        if (random.nextInt(4) == 0) {
                            b.facing = -b.facing;
                            b.vx = b.facing * dp(110) * speedScale * b.speedMul;
                        }
                        b.restTimer = (0.35f + random.nextFloat() * 1.15f) / Math.max(0.5f, speedScale);
                    }
                } else if (useTilt && b.onFloor) {
                    // Little spontaneous hops even in tilt mode so kiwis feel alive!
                    b.restTimer -= dt;
                    if (b.restTimer <= 0f) {
                        float gBoost = (float) Math.sqrt(Math.max(0.30f, gravityScale));
                        b.vy -= tiltGy * dp(240) * gBoost;
                        b.vx -= tiltGx * dp(240) * gBoost;
                        b.onFloor = false;
                        b.restTimer = 0.8f + random.nextFloat() * 1.4f;
                    }
                }

                b.x += b.vx * dt;
                b.y += b.vy * dt;

                // Smoothly straighten angle toward gravity or gentle motion lean
                float targetAngle;
                if (useTilt) {
                    float gravAngle = (float) Math.toDegrees(Math.atan2(tiltGx, tiltGy));
                    targetAngle = -gravAngle;
                } else {
                    targetAngle = b.onFloor
                            ? (float) Math.sin(now * 0.014 + i) * 4.5f
                            : Math.max(-18f, Math.min(18f, (b.vy / dp(520)) * 12f * b.facing));
                }
                float diff = ((targetAngle - b.angle + 540f) % 360f) - 180f;
                b.angle += diff * Math.min(1f, dt * 10f);
                b.squashY += (1f - b.squashY) * Math.min(1f, dt * 11f);
                if (Math.abs(b.vx) > dp(12)) {
                    b.facing = b.vx > 0 ? 1f : -1f;
                }
            }

            // Wall collisions with configurable bounciness
            float wallBounce = zeroG ? Math.max(0.86f, bounce) : Math.max(0.20f, bounce);
            b.onFloor = false;

            if (b.x < minX) {
                b.x = minX;
                b.vx = Math.abs(b.vx) * wallBounce;
                b.facing = 1f;
                if (zeroG) b.angVel = -b.angVel * 0.85f + (-25f + random.nextFloat() * 50f);
            } else if (b.x > maxX) {
                b.x = maxX;
                b.vx = -Math.abs(b.vx) * wallBounce;
                b.facing = -1f;
                if (zeroG) b.angVel = -b.angVel * 0.85f + (-25f + random.nextFloat() * 50f);
            }

            if (b.y < minY) {
                b.y = minY;
                if (Math.abs(b.vy) * wallBounce > dp(45)) {
                    b.vy = Math.abs(b.vy) * wallBounce;
                    b.squashY = 0.86f;
                } else {
                    b.vy = 0f;
                    if (useTilt && tiltGy < -0.2f) b.onFloor = true;
                }
                if (zeroG) b.angVel = -b.angVel * 0.85f + (-25f + random.nextFloat() * 50f);
            } else if (b.y > maxY) {
                b.y = maxY;
                float impact = Math.abs(b.vy);
                if (!zeroG && impact * bounce > dp(110)) {
                    b.vy = -impact * bounce;
                    b.squashY = 0.78f;
                } else if (zeroG) {
                    b.vy = -Math.abs(b.vy) * wallBounce;
                    b.angVel = -b.angVel * 0.85f + (-25f + random.nextFloat() * 50f);
                } else {
                    b.vy = 0f;
                    b.onFloor = true;
                    if (impact > dp(70)) {
                        b.squashY = 0.84f;
                    }
                }
            }
        }

        // 2. Soft pairwise kiwi-to-kiwi separation so multiple kiwis bounce off each other instead of overlapping
        float minDist = Math.min(w, h) * 0.72f;
        float minDistSq = minDist * minDist;
        for (int i = 0; i < count; i++) {
            Bird2D a = birds[i];
            for (int j = i + 1; j < count; j++) {
                Bird2D b = birds[j];
                float dx = b.x - a.x;
                float dy = b.y - a.y;
                float dSq = dx * dx + dy * dy;
                if (dSq > 0.01f && dSq < minDistSq) {
                    float d = (float) Math.sqrt(dSq);
                    float nx = dx / d;
                    float ny = dy / d;
                    float overlap = (minDist - d) * 0.5f;
                    a.x = Math.max(minX, Math.min(maxX, a.x - nx * overlap));
                    a.y = Math.max(minY, Math.min(maxY, a.y - ny * overlap));
                    b.x = Math.max(minX, Math.min(maxX, b.x + nx * overlap));
                    b.y = Math.max(minY, Math.min(maxY, b.y + ny * overlap));

                    float relVn = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny;
                    if (relVn < 0f) {
                        float impulse = -(1f + Math.max(0.35f, bounce * 0.7f)) * relVn * 0.5f;
                        a.vx -= impulse * nx;
                        a.vy -= impulse * ny;
                        b.vx += impulse * nx;
                        b.vy += impulse * ny;
                    }
                }
            }
        }

        // 3. Draw all kiwis cleanly
        for (int i = 0; i < count; i++) {
            Bird2D b = birds[i];
            float sy = Math.max(0.74f, Math.min(1.22f, b.squashY));
            float sx = 1f / sy;

            canvas.save();
            canvas.translate(b.x, b.y);
            if (Math.abs(b.angle) > 0.2f) {
                canvas.rotate(b.angle);
            }
            // Built-in kiwi_jumper sprite faces left
            canvas.scale(b.facing > 0 ? -sx : sx, sy);
            dst.set(-halfW, -halfH, halfW, halfH);
            canvas.drawBitmap(bmp, null, dst, paint);
            canvas.restore();
        }

        postInvalidateOnAnimation();
    }
}
