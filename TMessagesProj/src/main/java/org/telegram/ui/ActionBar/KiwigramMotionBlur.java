package org.telegram.ui.ActionBar;

import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;

import java.util.WeakHashMap;

/**
 * Directional "motion blur" for moving views (scrolling lists, screen transitions).
 * The blur follows the movement direction and fades out smoothly once the view stops.
 * Uses RenderEffect, so it is available on Android 12+ only and is a no-op elsewhere.
 */
public final class KiwigramMotionBlur {

    private static volatile boolean enabled = false;
    private static volatile int strength = 50; // 0..100

    private static final WeakHashMap<View, State> states = new WeakHashMap<>();

    private static final class State implements Runnable {
        final View view;
        float sx, sy;
        boolean movedThisFrame;
        boolean scheduled;

        State(View view) {
            this.view = view;
        }

        @Override
        public void run() {
            scheduled = false;
            if (movedThisFrame) {
                movedThisFrame = false;
            } else {
                sx *= 0.72f;
                sy *= 0.72f;
            }
            apply(this);
            if (sx > 0.4f || sy > 0.4f) {
                schedule();
            } else {
                sx = sy = 0;
                clear(view);
            }
        }

        void schedule() {
            if (!scheduled) {
                scheduled = true;
                view.postOnAnimation(this);
            }
        }
    }

    private KiwigramMotionBlur() {}

    public static boolean isSupported() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;
    }

    public static void configure(boolean enable, int percent) {
        enabled = enable;
        strength = Math.max(0, Math.min(100, percent));
        if (!enable || strength == 0) {
            clearAll();
        }
    }

    /**
     * Reports how far the view moved during the last frame, in pixels.
     */
    public static void onMove(View view, float dx, float dy) {
        if (!enabled || strength == 0 || !isSupported() || view == null
                || org.telegram.messenger.KiwigramPerformanceManager.shouldPauseHeavyEffects()) {
            return;
        }
        if (view.getWidth() == 0 || view.getHeight() == 0) {
            return;
        }
        State st = states.get(view);
        if (st == null) {
            st = new State(view);
            states.put(view, st);
        }
        float k = strength / 50f;
        // Sigma grows with speed and is capped so text stays readable.
        float max = AndroidUtilities.dp(14) * k;
        float tx = Math.min(max, Math.abs(dx) * 0.22f * k);
        float ty = Math.min(max, Math.abs(dy) * 0.22f * k);
        st.sx = st.sx + (tx - st.sx) * 0.6f;
        st.sy = st.sy + (ty - st.sy) * 0.6f;
        st.movedThisFrame = true;
        apply(st);
        st.schedule();
    }

    private static void apply(State st) {
        if (!isSupported()) {
            return;
        }
        if (st.sx < 0.4f && st.sy < 0.4f) {
            clear(st.view);
            return;
        }
        // A zero radius on one axis is invalid for some drivers, so keep a tiny minimum.
        float rx = Math.max(st.sx, 0.01f);
        float ry = Math.max(st.sy, 0.01f);
        st.view.setRenderEffect(RenderEffect.createBlurEffect(rx, ry, Shader.TileMode.CLAMP));
    }

    private static void clear(View view) {
        if (isSupported()) {
            view.setRenderEffect(null);
        }
    }

    public static void clearAll() {
        if (!isSupported()) {
            return;
        }
        for (View v : states.keySet().toArray(new View[0])) {
            if (v != null) {
                v.setRenderEffect(null);
            }
        }
        states.clear();
    }
}
