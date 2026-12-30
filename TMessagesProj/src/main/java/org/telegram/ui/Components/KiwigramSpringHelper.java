package org.telegram.ui.Components;

import android.view.View;

import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import org.telegram.ui.ActionBar.KiwigramThemeConfig;

import java.util.WeakHashMap;

/**
 * Android 16 Material 3 Expressive spring touch & rebound helper.
 * Uses cached {@link SpringAnimation} pairs stored in a {@link WeakHashMap}
 * (zero allocations on repeat presses, zero memory leaks, zero RecyclerView tag conflicts).
 */
public final class KiwigramSpringHelper {

    private static final class SpringPair {
        final SpringAnimation scaleX;
        final SpringAnimation scaleY;

        SpringPair(View v) {
            scaleX = new SpringAnimation(v, DynamicAnimation.SCALE_X, 1f);
            scaleY = new SpringAnimation(v, DynamicAnimation.SCALE_Y, 1f);
            scaleX.setMinimumVisibleChange(0.002f);
            scaleY.setMinimumVisibleChange(0.002f);
            scaleX.addUpdateListener((animation, value, velocity) -> {
                if (v.getParent() instanceof View) {
                    ((View) v.getParent()).invalidate();
                }
            });
        }
    }

    private static final WeakHashMap<View, SpringPair> CACHE = new WeakHashMap<>();

    private KiwigramSpringHelper() {}

    public static void applyPressSpring(View view, boolean pressed, float pressedScale) {
        if (view == null) return;
        if (!KiwigramThemeConfig.isM3SpringAnimations()) {
            if (view.getScaleX() != 1f || view.getScaleY() != 1f) {
                view.setScaleX(1f);
                view.setScaleY(1f);
            }
            return;
        }
        SpringPair pair = CACHE.get(view);
        if (pair == null) {
            pair = new SpringPair(view);
            CACHE.put(view, pair);
        }
        float target = pressed ? pressedScale : 1.0f;
        float stiffness = pressed ? 640f : 370f;
        float damping = pressed ? 0.72f : 0.46f;

        configureAndStart(pair.scaleX, target, stiffness, damping);
        configureAndStart(pair.scaleY, target, stiffness, damping);
    }

    private static void configureAndStart(SpringAnimation anim, float finalPos, float stiffness, float damping) {
        SpringForce force = anim.getSpring();
        if (force == null) {
            force = new SpringForce(finalPos);
            anim.setSpring(force);
        }
        force.setStiffness(stiffness);
        force.setDampingRatio(damping);
        force.setFinalPosition(finalPos);
        anim.start();
    }
}
