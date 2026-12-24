package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

import org.telegram.ui.ActionBar.KiwigramAvatarShape;

import java.util.Random;

/** Views of the New Year mode of the Kiwigram profile. */
public final class KiwigramNewYear {

    private KiwigramNewYear() {
    }

    public interface ActiveCheck {
        boolean isActive();
    }

    /** Shape of the cookie avatar, shared by the avatar and by the hat that sits on its outline. */
    public static final int COOKIE_LOBES = 9;
    public static final float COOKIE_AMPLITUDE = 0.04f;

    public static float cookieRadius(float radius, double angle) {
        return radius * (1f - COOKIE_AMPLITUDE + COOKIE_AMPLITUDE * (float) Math.cos(COOKIE_LOBES * angle));
    }

    // ---------------------------------------------------------------------------------------------------------------

    /** Falling snow over the whole screen. Does not take touches. */
    public static class SnowView extends View {
        private static final int COUNT = 70;
        private final float[] x = new float[COUNT];
        private final float[] y = new float[COUNT];
        private final float[] radius = new float[COUNT];
        private final float[] speed = new float[COUNT];
        private final float[] phase = new float[COUNT];
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Random random = new Random();
        private final ActiveCheck active;
        private long last;
        private boolean ready;

        public SnowView(Context context, ActiveCheck active) {
            super(context);
            this.active = active;
        }

        public void setSnowColor(int color) {
            paint.setColor(color);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            for (int i = 0; i < COUNT; i++) {
                x[i] = random.nextFloat() * w;
                y[i] = random.nextFloat() * h;
                radius[i] = dp(1.2f + random.nextFloat() * 2.2f);
                speed[i] = dp(24 + random.nextFloat() * 46);
                phase[i] = random.nextFloat() * 6.28f;
            }
            ready = w > 0 && h > 0;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (!ready) {
                return;
            }
            final long now = SystemClock.uptimeMillis();
            final float dt = last == 0 ? 0f : Math.min(0.05f, (now - last) / 1000f);
            last = now;
            final int w = getWidth();
            final int h = getHeight();
            final float time = now / 1000f;
            final int baseAlpha = paint.getAlpha();
            for (int i = 0; i < COUNT; i++) {
                y[i] += speed[i] * dt;
                x[i] += (float) Math.sin(time * 0.9f + phase[i]) * dp(9) * dt;
                if (y[i] - radius[i] > h) {
                    y[i] = -radius[i];
                    x[i] = random.nextFloat() * w;
                }
                if (x[i] < -radius[i]) {
                    x[i] = w + radius[i];
                } else if (x[i] > w + radius[i]) {
                    x[i] = -radius[i];
                }
                paint.setAlpha((int) (baseAlpha * (0.45f + 0.55f * Math.min(1f, radius[i] / dp(3.2f)))));
                canvas.drawCircle(x[i], y[i], radius[i], paint);
            }
            paint.setAlpha(baseAlpha);
            if (active.isActive()) {
                postInvalidateOnAnimation();
            } else {
                last = 0;
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------

    /** A string of lights hanging along the top edge. */
    public static class GarlandView extends View {
        private static final int[] COLORS = {0xFFE53935, 0xFFFFB300, 0xFF00C853, 0xFF2979FF, 0xFFAB47BC};
        private final Paint wirePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bulbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint capPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path wire = new Path();
        private final RectF rect = new RectF();
        private final RadialGradient[] glows = new RadialGradient[COLORS.length];
        private final ActiveCheck active;

        public GarlandView(Context context, ActiveCheck active) {
            super(context);
            this.active = active;
            wirePaint.setStyle(Paint.Style.STROKE);
            wirePaint.setStrokeWidth(dp(1.5f));
            wirePaint.setColor(0xFF555A63);
            capPaint.setColor(0xFF8A8F98);
            final float glowRadius = dp(15);
            for (int i = 0; i < COLORS.length; i++) {
                glows[i] = new RadialGradient(0, 0, glowRadius, (COLORS[i] & 0x00FFFFFF) | 0x80000000, COLORS[i] & 0x00FFFFFF, Shader.TileMode.CLAMP);
            }
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), dp(58));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final int w = getWidth();
            final int segments = Math.max(5, Math.round(w / (float) dp(56)));
            final float step = w / (float) segments;
            final float y0 = dp(4);
            final float sag = dp(11);
            final float time = SystemClock.uptimeMillis() / 420f;

            wire.reset();
            wire.moveTo(0, y0);
            for (int k = 0; k < segments; k++) {
                wire.quadTo((k + 0.5f) * step, y0 + sag * 2f, (k + 1) * step, y0);
            }
            canvas.drawPath(wire, wirePaint);

            for (int i = 0; i < segments; i++) {
                final float cx = (i + 0.5f) * step;
                final float wireY = y0 + sag;
                final int colorIndex = i % COLORS.length;
                final float twinkle = 0.72f + 0.28f * (float) Math.sin(time + i * 1.3f);

                canvas.save();
                canvas.translate(cx, wireY + dp(13));
                glowPaint.setShader(glows[colorIndex]);
                glowPaint.setAlpha((int) (255 * twinkle));
                canvas.drawCircle(0, 0, dp(15), glowPaint);
                canvas.restore();

                rect.set(cx - dp(2.6f), wireY - dp(1), cx + dp(2.6f), wireY + dp(5));
                canvas.drawRoundRect(rect, dp(1.2f), dp(1.2f), capPaint);

                bulbPaint.setColor(COLORS[colorIndex]);
                bulbPaint.setAlpha((int) (255 * (0.55f + 0.45f * twinkle)));
                rect.set(cx - dp(4.8f), wireY + dp(4), cx + dp(4.8f), wireY + dp(19));
                canvas.drawOval(rect, bulbPaint);
                bulbPaint.setColor(0x66FFFFFF);
                canvas.drawCircle(cx - dp(1.6f), wireY + dp(9), dp(1.3f), bulbPaint);
            }
            if (active.isActive()) {
                postInvalidateOnAnimation();
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------

    /**
     * A Santa hat that sits on the outline of the avatar: the point on the edge is taken from the very shape of the
     * avatar (circle, squircle, cookie or star) and the hat is turned to lie along the tangent there.
     */
    public static class HatView extends View {
        private final float avatarSize;
        private final float angleDegrees;
        private final int shape;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path body = new Path();
        private final Path outline = new Path();
        private final RectF rect = new RectF();
        private final float[] pos = new float[2];
        private final float[] tan = new float[2];

        /** @param avatarSize diameter of the avatar in px; the view itself must be centered on the avatar. */
        public HatView(Context context, float avatarSize, float angleDegrees, int shape) {
            super(context);
            this.avatarSize = avatarSize;
            this.angleDegrees = angleDegrees;
            this.shape = KiwigramAvatarShape.sanitize(shape);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final float cx = getWidth() / 2f;
            final float cy = getHeight() / 2f;
            final float r = avatarSize / 2f;
            final double phi = Math.toRadians(angleDegrees);

            rect.set(cx - r, cy - r, cx + r, cy + r);
            KiwigramAvatarShape.buildPath(outline, rect, shape);
            final PathMeasure measure = new PathMeasure(outline, true);
            final float length = measure.getLength();
            if (length <= 0f) {
                return;
            }
            // the point of the outline that lies closest to the ray going from the center at the given angle
            final int steps = 720;
            float bestDistance = 0f;
            double bestDiff = Double.MAX_VALUE;
            for (int i = 0; i < steps; i++) {
                final float d = length * i / steps;
                measure.getPosTan(d, pos, null);
                final double a = Math.atan2(pos[1] - cy, pos[0] - cx);
                double diff = Math.abs(a - phi);
                diff = Math.min(diff, Math.PI * 2 - diff);
                if (diff < bestDiff) {
                    bestDiff = diff;
                    bestDistance = d;
                }
            }
            measure.getPosTan(bestDistance, pos, tan);
            final float rotation = (float) Math.toDegrees(Math.atan2(tan[1], tan[0]));

            canvas.save();
            canvas.translate(pos[0], pos[1]);
            canvas.rotate(rotation);
            drawHat(canvas, avatarSize);
            canvas.restore();
        }

        private void drawHat(Canvas canvas, float s) {
            final float w = 0.62f * s;
            final float hb = 0.17f * s;
            final float h = 0.55f * s;
            final float base = -hb * 0.3f;

            body.reset();
            body.moveTo(-0.46f * w, base);
            body.cubicTo(-0.46f * w, base - 0.6f * h, -0.2f * w, base - 1.0f * h, 0.12f * w, base - 1.0f * h);
            body.cubicTo(0.45f * w, base - 1.0f * h, 0.72f * w, base - 0.78f * h, 0.78f * w, base - 0.45f * h);
            body.cubicTo(0.70f * w, base - 0.40f * h, 0.56f * w, base - 0.22f * h, 0.46f * w, base);
            body.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, base - h, 0, base, 0xFFE53935, 0xFFB71C1C, Shader.TileMode.CLAMP));
            canvas.drawPath(body, paint);
            paint.setShader(null);

            // pompom
            paint.setColor(0xFFF2F2F2);
            canvas.drawCircle(0.80f * w, base - 0.40f * h, 0.085f * s, paint);

            // brim
            rect.set(-0.54f * w, base, 0.54f * w, base + hb);
            paint.setColor(0x33000000);
            canvas.drawRoundRect(rect.left, rect.top + dp(1.5f), rect.right, rect.bottom + dp(1.5f), hb / 2f, hb / 2f, paint);
            paint.setColor(0xFFF7F7F7);
            canvas.drawRoundRect(rect, hb / 2f, hb / 2f, paint);
        }
    }
}
