package org.telegram.ui.Components;

import android.graphics.Canvas;
import android.os.Build;
import android.widget.EdgeEffect;

import androidx.annotation.NonNull;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;

import java.util.ArrayList;

public final class EdgeEffectTrackerFactory extends RecyclerView.EdgeEffectFactory {
    private final TrackingEdgeEffect[] edgeEffects = new TrackingEdgeEffect[4];
    private final ArrayList<OnEdgeEffectListener> listeners = new ArrayList<>();

    public void addEdgeEffectListener(OnEdgeEffectListener listener) {
        listeners.add(listener);
    }

    public void removeEdgeEffectListener(OnEdgeEffectListener listener) {
        listeners.remove(listener);
    }

    /** Current normalized stretch/bounce distance. */
    public float getDistance(@EdgeDirection int direction) {
        final TrackingEdgeEffect edge = edgeEffects[direction];
        return edge != null && !edge.isFinished() ? edge.getNormalizedDistance() : 0.0f;
    }

    public boolean hasVisibleEdges() {
        for (TrackingEdgeEffect edgeEffect : edgeEffects) {
            if (edgeEffect != null && edgeEffect.isVisible()) {
                return true;
            }
        }
        return false;
    }

    @NonNull
    @Override
    protected EdgeEffect createEdgeEffect(
            @NonNull RecyclerView view,
            @RecyclerView.EdgeEffectFactory.EdgeDirection int direction
    ) {
        final TrackingEdgeEffect previous = edgeEffects[direction];
        if (previous != null) {
            // the list drops its effects on a size change: a visible one ends here, no later call reports it
            previous.detach();
        }
        final TrackingEdgeEffect edgeEffect = new TrackingEdgeEffect(view, direction, this::onEdgeEffectVisibilityChange);
        edgeEffects[direction] = edgeEffect;
        return edgeEffect;
    }

    private void onEdgeEffectVisibilityChange(int direction, boolean isVisible) {
        for (OnEdgeEffectListener listener : listeners) {
            listener.onEdgeEffectVisibilityChange(direction, isVisible);
        }
    }

    public interface OnEdgeEffectListener {
        void onEdgeEffectVisibilityChange(@EdgeDirection int direction, boolean isVisible);
    }

    private static final class TrackingEdgeEffect extends EdgeEffect {

        private final @RecyclerView.EdgeEffectFactory.EdgeDirection int direction;
        private final OnEdgeEffectListener listener;
        private final RecyclerView view;
        private final boolean springEnabled;
        private final boolean isVertical;
        private final float sign;
        private final Runnable mCheckEdgeVisibility = this::checkEdgeVisibility;

        // Expressive iOS/Pixel-style spring overscroll state
        private float rawPullDistance = 0f;
        private float currentOffsetPx = 0f;
        private SpringAnimation springAnim;
        private boolean springRunning;
        private boolean lastVisibility;
        private boolean detached;

        TrackingEdgeEffect(
                @NonNull RecyclerView view,
                @RecyclerView.EdgeEffectFactory.EdgeDirection int direction,
                OnEdgeEffectListener listener
        ) {
            super(view.getContext());
            this.view = view;
            this.direction = direction;
            this.listener = listener;
            this.springEnabled = (view instanceof RecyclerListView)
                    && !(direction == DIRECTION_TOP && view instanceof org.telegram.ui.DialogsActivity.DialogsRecyclerView);
            this.isVertical = (direction == DIRECTION_TOP || direction == DIRECTION_BOTTOM);
            this.sign = (direction == DIRECTION_TOP || direction == DIRECTION_LEFT) ? 1f : -1f;
        }

        private float getMaxBouncePx() {
            int dim = isVertical ? view.getHeight() : view.getWidth();
            if (dim <= 0) {
                dim = AndroidUtilities.dp(500);
            }
            return Math.min(dim * 0.25f, AndroidUtilities.dp(132));
        }

        private float rawToVisualPx(float raw) {
            if (raw <= 0f) return 0f;
            float maxBounce = getMaxBouncePx();
            // Smooth hyperbolic rubber-band curve (silky response with progressive cushion)
            return maxBounce * (1.0f - 1.0f / (1.0f + raw * 2.15f));
        }

        private float visualPxToRaw(float absVisualPx) {
            if (absVisualPx <= 0.01f) return 0f;
            float maxBounce = getMaxBouncePx();
            float ratio = Math.min(0.92f, absVisualPx / Math.max(1f, maxBounce));
            return (ratio / (1.0f - ratio)) / 2.15f;
        }

        private void applyOffset(float signedPx) {
            currentOffsetPx = signedPx;
            if (view instanceof RecyclerListView) {
                RecyclerListView rlv = (RecyclerListView) view;
                if (isVertical) {
                    rlv.setKiwigramSpringOffsetY(signedPx);
                } else {
                    rlv.setKiwigramSpringOffsetX(signedPx);
                }
            }
        }

        private void cancelSpring() {
            if (springAnim != null) {
                springAnim.cancel();
                springAnim = null;
            }
            springRunning = false;
        }

        private void startSpringToZero(float startPos, float startVelocity, float stiffness, float dampingRatio) {
            cancelSpring();
            if (Math.abs(startPos) < 0.4f && Math.abs(startVelocity) < 15f) {
                applyOffset(0f);
                checkEdgeVisibility();
                return;
            }
            springRunning = true;
            FloatValueHolder holder = new FloatValueHolder(startPos);
            springAnim = new SpringAnimation(holder);
            SpringForce force = new SpringForce(0f)
                    .setStiffness(stiffness)
                    .setDampingRatio(dampingRatio);
            springAnim.setSpring(force);
            springAnim.setMinimumVisibleChange(0.4f);
            if (startVelocity != 0f) {
                springAnim.setStartVelocity(startVelocity);
            }
            springAnim.addUpdateListener((animation, value, velocity) -> {
                if (detached) {
                    animation.cancel();
                    return;
                }
                applyOffset(value);
                checkEdgeVisibility();
            });
            springAnim.addEndListener((animation, canceled, value, velocity) -> {
                springRunning = false;
                if (!canceled && !detached) {
                    rawPullDistance = 0f;
                    applyOffset(0f);
                    checkEdgeVisibility();
                }
            });
            springAnim.start();
            checkEdgeVisibility();
        }

        float getNormalizedDistance() {
            if (springEnabled) {
                return rawPullDistance > 0.0005f ? Math.min(1f, rawPullDistance) : 0f;
            }
            return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? super.getDistance() : 0f;
        }

        public boolean isVisible() {
            if (springEnabled) {
                return !detached && (springRunning || rawPullDistance > 0.0005f || Math.abs(currentOffsetPx) > 0.5f);
            }
            return !isFinished() && (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || getDistance() != 0f);
        }

        /** Replaced by a new effect: reported as gone if it was shown, and silent from now on. */
        void detach() {
            view.removeCallbacks(mCheckEdgeVisibility);
            if (springEnabled) {
                cancelSpring();
                rawPullDistance = 0f;
                applyOffset(0f);
            }
            if (lastVisibility) {
                lastVisibility = false;
                if (listener != null) {
                    listener.onEdgeEffectVisibilityChange(direction, false);
                }
            }
            detached = true;
        }

        private void checkEdgeVisibility() {
            if (detached) {
                return;
            }
            final boolean isVisible = isVisible();
            if (lastVisibility != isVisible) {
                lastVisibility = isVisible;
                if (listener != null) {
                    listener.onEdgeEffectVisibilityChange(direction, isVisible);
                }
            }
        }

        @Override
        public boolean isFinished() {
            if (springEnabled) {
                return !springRunning && rawPullDistance <= 0.0005f && Math.abs(currentOffsetPx) <= 0.5f;
            }
            return super.isFinished();
        }

        @Override
        public float getDistance() {
            if (springEnabled) {
                return getNormalizedDistance();
            }
            return super.getDistance();
        }

        @Override
        public void setSize(int width, int height) {
            super.setSize(width, height);
            checkEdgeVisibility();
        }

        @Override
        public void finish() {
            if (springEnabled) {
                cancelSpring();
                rawPullDistance = 0f;
                applyOffset(0f);
            }
            super.finish();
            checkEdgeVisibility();
        }

        @Override
        public void onPull(float deltaDistance) {
            onPull(deltaDistance, 0.5f);
        }

        @Override
        public void onPull(float deltaDistance, float displacement) {
            if (springEnabled) {
                handleSpringPull(deltaDistance);
                return;
            }
            super.onPull(deltaDistance, displacement);
            checkEdgeVisibility();
        }

        @Override
        public float onPullDistance(float deltaDistance, float displacement) {
            if (springEnabled) {
                return handleSpringPull(deltaDistance);
            }
            final float result = super.onPullDistance(deltaDistance, displacement);
            checkEdgeVisibility();
            return result;
        }

        private float handleSpringPull(float deltaDistance) {
            if (detached) return 0f;
            if (springRunning) {
                // Smoothly catch mid-flight spring bounce with the user's finger
                float sameDirPx = currentOffsetPx * sign;
                rawPullDistance = sameDirPx > 0f ? visualPxToRaw(sameDirPx) : 0f;
                cancelSpring();
            }
            float prev = rawPullDistance;
            float next = Math.max(0f, Math.min(2.2f, prev + deltaDistance));
            float consumed = next - prev;
            rawPullDistance = next;
            applyOffset(sign * rawToVisualPx(rawPullDistance));
            checkEdgeVisibility();
            return consumed;
        }

        @Override
        public void onRelease() {
            if (springEnabled) {
                float startPx = currentOffsetPx;
                rawPullDistance = 0f;
                if (Math.abs(startPx) > 0.5f) {
                    // Snappy, silky spring snap-back with subtle expressive settle
                    startSpringToZero(startPx, 0f, 270f, 0.72f);
                } else {
                    applyOffset(0f);
                    checkEdgeVisibility();
                }
                return;
            }
            super.onRelease();
            checkEdgeVisibility();
        }

        @Override
        public void onAbsorb(int velocity) {
            if (springEnabled) {
                if (detached) return;
                rawPullDistance = 0f;
                float clampedVel = Math.min(Math.abs(velocity), 9500);
                // Juicy physical bounce when flinging fast into the top or bottom edge
                float impulseVel = sign * clampedVel * 0.28f;
                startSpringToZero(currentOffsetPx, impulseVel, 220f, 0.64f);
                return;
            }
            super.onAbsorb(velocity);
            checkEdgeVisibility();
        }

        @Override
        public boolean draw(Canvas canvas) {
            if (springEnabled) {
                // Spring translation handles overscroll visually; suppress legacy stretch/glow
                return false;
            }
            final boolean result = super.draw(canvas);
            view.postOnAnimation(mCheckEdgeVisibility);
            return result;
        }
    }
}
