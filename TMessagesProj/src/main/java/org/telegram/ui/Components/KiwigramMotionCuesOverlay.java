package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;

import java.lang.ref.WeakReference;

/**
 * Vehicle Motion Cues ("Антиукачивание в транспорте") overlay mounted in LaunchActivity.
 * Draws subtle peripheral motion-tracking dots along the left and right screen edges that glide
 * opposite to vehicle acceleration, braking and turns (iOS 18 / Android Motion Cues technique)
 * to reduce sensory conflict while reading chats in a car, bus or train.
 *
 * Non-interactive (never intercepts touches) and registers sensors ONLY when enabled and visible.
 */
public class KiwigramMotionCuesOverlay extends View implements SensorEventListener {

    private static WeakReference<KiwigramMotionCuesOverlay> activeInstanceRef;

    public static void syncActiveInstance() {
        WeakReference<KiwigramMotionCuesOverlay> ref = activeInstanceRef;
        if (ref != null) {
            KiwigramMotionCuesOverlay v = ref.get();
            if (v != null) {
                v.post(v::syncState);
            }
        }
    }

    private static final int ROWS_PER_SIDE = 4;

    private final Paint dotFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private SensorManager sensorManager;
    private Sensor linearAccelSensor;
    private Sensor accelSensor;
    private Sensor gyroSensor;
    private boolean sensorsRegistered;
    private boolean active;

    // Fallback high-pass filter when linear acceleration sensor is absent
    private final float[] gravity = new float[]{0f, 0f, 9.81f};
    private boolean gravityInit = false;

    // Filtered vehicle acceleration & turn yaw
    private float targetShiftX = 0f;
    private float targetShiftY = 0f;
    private float curShiftX = 0f;
    private float curShiftY = 0f;
    private float motionActivity = 0f; // 0 = still, 1 = moving in vehicle
    private float currentAlpha = 0.30f;
    private long lastFrameMs = 0L;

    public KiwigramMotionCuesOverlay(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);

        dotFillPaint.setStyle(Paint.Style.FILL);
        dotStrokePaint.setStyle(Paint.Style.STROKE);
        dotStrokePaint.setStrokeWidth(dpf2(1.1f));

        try {
            sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
            if (sensorManager != null) {
                linearAccelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION);
                accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
                gyroSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
            }
        } catch (Throwable ignored) {}

        syncState();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        activeInstanceRef = new WeakReference<>(this);
        syncState();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        unregisterSensors();
        if (activeInstanceRef != null && activeInstanceRef.get() == this) {
            activeInstanceRef = null;
        }
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == VISIBLE) {
            syncState();
        } else {
            unregisterSensors();
        }
    }

    private void syncState() {
        boolean shouldRun = KiwigramThemeConfig.isMotionCuesEnabled()
                && isAttachedToWindow()
                && getWindowVisibility() == VISIBLE;
        if (shouldRun == active) {
            if (shouldRun && !sensorsRegistered) {
                registerSensors();
            }
            return;
        }
        active = shouldRun;
        if (active) {
            setVisibility(VISIBLE);
            lastFrameMs = 0L;
            gravityInit = false;
            registerSensors();
            postInvalidateOnAnimation();
        } else {
            unregisterSensors();
            curShiftX = 0f;
            curShiftY = 0f;
            targetShiftX = 0f;
            targetShiftY = 0f;
            motionActivity = 0f;
            setVisibility(GONE);
        }
    }

    private void registerSensors() {
        if (sensorsRegistered || sensorManager == null) return;
        try {
            if (linearAccelSensor != null) {
                sensorManager.registerListener(this, linearAccelSensor, SensorManager.SENSOR_DELAY_GAME);
                sensorsRegistered = true;
            } else if (accelSensor != null) {
                sensorManager.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_GAME);
                sensorsRegistered = true;
            }
            if (gyroSensor != null) {
                sensorManager.registerListener(this, gyroSensor, SensorManager.SENSOR_DELAY_GAME);
            }
        } catch (Throwable ignored) {}
    }

    private void unregisterSensors() {
        if (!sensorsRegistered || sensorManager == null) return;
        try {
            sensorManager.unregisterListener(this);
        } catch (Throwable ignored) {}
        sensorsRegistered = false;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!active || event == null || event.values == null || event.values.length < 3) return;
        int type = event.sensor.getType();
        if (type == Sensor.TYPE_LINEAR_ACCELERATION || type == Sensor.TYPE_ACCELEROMETER) {
            float ax, ay;
            if (type == Sensor.TYPE_LINEAR_ACCELERATION) {
                ax = event.values[0];
                ay = event.values[1];
            } else {
                if (!gravityInit) {
                    gravity[0] = event.values[0];
                    gravity[1] = event.values[1];
                    gravity[2] = event.values[2];
                    gravityInit = true;
                } else {
                    final float alpha = 0.88f;
                    gravity[0] = alpha * gravity[0] + (1f - alpha) * event.values[0];
                    gravity[1] = alpha * gravity[1] + (1f - alpha) * event.values[1];
                    gravity[2] = alpha * gravity[2] + (1f - alpha) * event.values[2];
                }
                ax = event.values[0] - gravity[0];
                ay = event.values[1] - gravity[1];
            }

            // Deadzone tiny hand tremor (< 0.16 m/s^2)
            if (Math.abs(ax) < 0.16f) ax = 0f;
            if (Math.abs(ay) < 0.16f) ay = 0f;

            float maxShiftX = dp(11);
            float maxShiftY = dp(30);

            // Dots shift opposite to lateral acceleration and forward/braking inertia
            float desiredX = clamp(-ax * dp(6.5f), -maxShiftX, maxShiftX);
            float desiredY = clamp(ay * dp(11.0f), -maxShiftY, maxShiftY);

            targetShiftX = targetShiftX * 0.72f + desiredX * 0.28f;
            targetShiftY = targetShiftY * 0.72f + desiredY * 0.28f;

            float mag = (float) Math.hypot(ax, ay);
            if (mag > 0.22f) {
                motionActivity = Math.min(1f, motionActivity + Math.min(0.25f, mag * 0.08f));
            }
        } else if (type == Sensor.TYPE_GYROSCOPE) {
            float yawZ = event.values[2]; // turning left/right
            if (Math.abs(yawZ) > 0.08f) {
                float maxShiftX = dp(11);
                targetShiftX = clamp(targetShiftX + yawZ * dp(4.5f), -maxShiftX, maxShiftX);
                motionActivity = Math.min(1f, motionActivity + 0.08f);
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return false;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        if (!active) return;
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        long now = SystemClock.uptimeMillis();
        float dt = lastFrameMs == 0L ? 0.016f : Math.min(0.05f, Math.max(0.001f, (now - lastFrameMs) / 1000f));
        lastFrameMs = now;

        // Smooth critically-damped glide toward sensor target & gentle decay back to neutral
        float follow = 1f - (float) Math.exp(-8.5f * dt);
        curShiftX += (targetShiftX - curShiftX) * follow;
        curShiftY += (targetShiftY - curShiftY) * follow;

        float decay = (float) Math.exp(-1.6f * dt);
        targetShiftX *= decay;
        targetShiftY *= decay;
        motionActivity = Math.max(0f, motionActivity - dt * 0.22f);

        float targetAlpha = 0.28f + 0.56f * motionActivity;
        currentAlpha += (targetAlpha - currentAlpha) * Math.min(1f, dt * 5f);

        boolean dark = Theme.isCurrentThemeDark();
        int accent = KiwigramThemeConfig.getAccentColor();
        int fillBase = dark
                ? ColorUtils.blendARGB(0xFFEAEFF5, accent, 0.28f)
                : ColorUtils.blendARGB(0xFF1F242C, accent, 0.24f);
        int strokeBase = dark ? 0xFF0A0D10 : 0xFFFFFFFF;

        dotFillPaint.setColor(ColorUtils.setAlphaComponent(fillBase, Math.round(255 * currentAlpha)));
        dotStrokePaint.setColor(ColorUtils.setAlphaComponent(strokeBase, Math.round(150 * currentAlpha)));

        float edgePad = dp(11);
        float radius = dpf2(4.2f);
        float topY = Math.max(AndroidUtilities.statusBarHeight + dp(48), h * 0.19f);
        float botY = Math.min(h - AndroidUtilities.navigationBarHeight - dp(68), h * 0.81f);
        float spanY = Math.max(dp(120), botY - topY);

        for (int i = 0; i < ROWS_PER_SIDE; i++) {
            float frac = (ROWS_PER_SIDE > 1) ? (i / (float) (ROWS_PER_SIDE - 1)) : 0.5f;
            float baseY = topY + spanY * frac;
            // Subtle phase depth: middle dots react slightly stronger than outer ones
            float depth = (i == 1 || i == 2) ? 1.12f : 0.88f;
            float dy = curShiftY * depth;
            float dx = curShiftX * depth;

            // Left edge dot
            float lx = clamp(edgePad + dx, dp(4), dp(26));
            float ly = baseY + dy;
            canvas.drawCircle(lx, ly, radius, dotFillPaint);
            canvas.drawCircle(lx, ly, radius, dotStrokePaint);

            // Right edge dot
            float rx = clamp(w - edgePad + dx, w - dp(26), w - dp(4));
            float ry = baseY + dy;
            canvas.drawCircle(rx, ry, radius, dotFillPaint);
            canvas.drawCircle(rx, ry, radius, dotStrokePaint);
        }

        postInvalidateOnAnimation();
    }

    private static float clamp(float v, float min, float max) {
        return v < min ? min : (v > max ? max : v);
    }
}
