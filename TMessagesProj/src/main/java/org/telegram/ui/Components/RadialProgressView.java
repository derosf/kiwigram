/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Keep;
import androidx.core.content.ContextCompat;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;

import java.util.HashSet;

public class RadialProgressView extends View implements Theme.Colorable {

    private static Bitmap kiwigramLogoBitmap;
    private static boolean kiwigramLogoLoaded;
    private static final int MORPH_STEPS = 144;
    private static float[] morphCos;
    private static float[] morphSin;
    private static float[][] morphShapeRadii; // 4 Material 3 Expressive shapes

    private final Path unitMorphPath = new Path();
    private final Path drawFlowerPath = new Path();
    private final Matrix flowerMatrix = new Matrix();
    private final Paint flowerBitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint flowerRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF flowerLogoRect = new RectF();
    private float flowerAngle;
    private float morphPhase;

    private long lastUpdateTime;
    private float radOffset;
    private float currentCircleLength;
    private boolean risingCircleLength;
    private float currentProgressTime;
    private RectF cicleRect = new RectF();
    private boolean useSelfAlpha;
    private float drawingCircleLenght;

    private int progressColor;

    private DecelerateInterpolator decelerateInterpolator;
    private AccelerateInterpolator accelerateInterpolator;
    private Paint progressPaint;
    private static final float rotationTime = 2000;
    private static final float risingTime = 500;
    private int size;

    private float currentProgress;
    private float progressAnimationStart;
    private int progressTime;
    private float animatedProgress;
    private boolean toCircle;
    private float toCircleProgress;

    private boolean noProgress = true;
    private final Theme.ResourcesProvider resourcesProvider;

    public RadialProgressView(Context context) {
        this(context, null);
    }

    public RadialProgressView(Context context, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        this.resourcesProvider = resourcesProvider;

        size = AndroidUtilities.dp(40);

        progressColor = getThemedColor(Theme.key_progressCircle);
        decelerateInterpolator = new DecelerateInterpolator();
        accelerateInterpolator = new AccelerateInterpolator();
        progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setStrokeWidth(AndroidUtilities.dp(3));
        progressPaint.setColor(progressColor);
        themedProgressColor = progressColor;

        flowerRimPaint.setStyle(Paint.Style.STROKE);
        flowerRimPaint.setStrokeWidth(AndroidUtilities.dpf2(1f));
        flowerRimPaint.setColor(0x28FFFFFF);
    }

    public static Bitmap getKiwigramLogoBitmap(Context context) {
        if (!kiwigramLogoLoaded) {
            kiwigramLogoLoaded = true;
            try {
                Context ctx = context != null ? context.getApplicationContext() : ApplicationLoader.applicationContext;
                if (ctx != null) {
                    int s = Math.max(320, AndroidUtilities.dp(156));
                    Bitmap bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
                    Canvas c = new Canvas(bmp);
                    Drawable d = ContextCompat.getDrawable(ctx, R.mipmap.ic_launcher);
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O
                            && d instanceof android.graphics.drawable.AdaptiveIconDrawable) {
                        // Draw background & foreground UNCLIPPED (bypassing system circle/square mask)
                        // so the kiwi logo fills every Material You flower petal 100% edge-to-edge!
                        android.graphics.drawable.AdaptiveIconDrawable aid = (android.graphics.drawable.AdaptiveIconDrawable) d;
                        int pad = (int) (s * 0.18f);
                        Drawable bg = aid.getBackground();
                        if (bg != null) {
                            bg.setBounds(-pad, -pad, s + pad, s + pad);
                            bg.draw(c);
                        }
                        Drawable fg = aid.getForeground();
                        if (fg != null) {
                            fg.setBounds(-pad, -pad, s + pad, s + pad);
                            fg.draw(c);
                        }
                        kiwigramLogoBitmap = bmp;
                    } else if (d != null) {
                        d.setBounds(0, 0, s, s);
                        d.draw(c);
                        kiwigramLogoBitmap = bmp;
                    }
                }
            } catch (Throwable e) {
                FileLog.e(e);
            }
        }
        return kiwigramLogoBitmap;
    }

    private static final Path sharedUnitMorphPath = new Path();
    private static final Path sharedDrawFlowerPath = new Path();
    private static final Matrix sharedFlowerMatrix = new Matrix();
    private static final Paint sharedFlowerBitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Paint sharedFlowerRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF sharedFlowerLogoRect = new RectF();
    static {
        sharedFlowerRimPaint.setStyle(Paint.Style.STROKE);
        sharedFlowerRimPaint.setStrokeWidth(AndroidUtilities.dpf2(1f));
        sharedFlowerRimPaint.setColor(0x28FFFFFF);
    }

    /**
     * Shared global Kiwigram rotating Material You flower loader (used by CircularProgressDrawable,
     * ContextProgressView, and indeterminate MediaActionDrawable spinners across the entire app).
     */
    public static boolean drawKiwigramFlower(Canvas canvas, float cx, float cy, float radius, int alpha) {
        if (alpha <= 0 || radius < AndroidUtilities.dp(6)) {
            return false;
        }
        Bitmap logo = getKiwigramLogoBitmap(ApplicationLoader.applicationContext);
        if (logo == null || logo.isRecycled()) {
            return false;
        }
        ensureMorphTables();
        long now = android.os.SystemClock.uptimeMillis();
        float angle = (now * 0.065f) % 360f;
        float phase = ((now / 1750f) % 4f);
        buildUnitMorphPathInto(sharedUnitMorphPath, phase);

        sharedFlowerMatrix.reset();
        sharedFlowerMatrix.postScale(radius, radius);
        sharedFlowerMatrix.postRotate(angle);
        sharedFlowerMatrix.postTranslate(cx, cy);
        sharedUnitMorphPath.transform(sharedFlowerMatrix, sharedDrawFlowerPath);

        sharedFlowerBitmapPaint.setAlpha(alpha);
        final float drawHalf = radius * 1.04f;
        sharedFlowerLogoRect.set(cx - drawHalf, cy - drawHalf, cx + drawHalf, cy + drawHalf);

        canvas.save();
        canvas.clipPath(sharedDrawFlowerPath);
        canvas.drawBitmap(logo, null, sharedFlowerLogoRect, sharedFlowerBitmapPaint);
        canvas.restore();

        sharedFlowerRimPaint.setAlpha((alpha * 40) / 255);
        canvas.drawPath(sharedDrawFlowerPath, sharedFlowerRimPaint);
        return true;
    }

    private static void buildUnitMorphPathInto(Path outPath, float phaseRaw) {
        ensureMorphTables();
        outPath.rewind();
        final boolean morphEnabled = org.telegram.ui.ActionBar.KiwigramThemeConfig.isM3ExpressiveMorph();
        if (!morphEnabled) {
            final float[] r0 = morphShapeRadii[0];
            for (int i = 0; i < MORPH_STEPS; i++) {
                float x = morphCos[i] * r0[i];
                float y = morphSin[i] * r0[i];
                if (i == 0) outPath.moveTo(x, y);
                else outPath.lineTo(x, y);
            }
            outPath.close();
            return;
        }
        float phase = phaseRaw % 4f;
        if (phase < 0f) phase += 4f;
        int idxA = (int) phase;
        int idxB = (idxA + 1) & 3;
        float local = phase - idxA;
        float u = local <= 0.38f ? 0f : (local - 0.38f) / 0.62f;
        float blend = u * u * (3f - 2f * u);
        float invBlend = 1f - blend;
        final float[] rA = morphShapeRadii[idxA];
        final float[] rB = morphShapeRadii[idxB];
        for (int i = 0; i < MORPH_STEPS; i++) {
            float r = rA[i] * invBlend + rB[i] * blend;
            float x = morphCos[i] * r;
            float y = morphSin[i] * r;
            if (i == 0) outPath.moveTo(x, y);
            else outPath.lineTo(x, y);
        }
        outPath.close();
    }

    private static void ensureMorphTables() {
        if (morphShapeRadii != null) {
            return;
        }
        morphCos = new float[MORPH_STEPS];
        morphSin = new float[MORPH_STEPS];
        float[][] shapes = new float[4][MORPH_STEPS];
        for (int i = 0; i < MORPH_STEPS; i++) {
            double t = Math.PI * 2.0 * i / MORPH_STEPS;
            double c = Math.cos(t);
            double s = Math.sin(t);
            morphCos[i] = (float) c;
            morphSin[i] = (float) s;
            // Shape 0: 10-petal Material You Flower
            shapes[0][i] = 1.0f - 0.095f + 0.095f * (float) Math.cos(10.0 * t);
            // Shape 1: 4-leaf Material 3 Expressive Clover
            shapes[1][i] = 1.0f - 0.135f + 0.135f * (float) Math.cos(4.0 * t);
            // Shape 2: 8-lobe Soft Scallop Cookie
            shapes[2][i] = 1.0f - 0.105f + 0.105f * (float) Math.cos(8.0 * t);
            // Shape 3: Soft Squircle / Rounded Diamond
            double superEllipse = Math.pow(Math.abs(c), 3.6) + Math.pow(Math.abs(s), 3.6);
            float sq = (float) Math.pow(Math.max(0.25, superEllipse), -0.22);
            shapes[3][i] = Math.min(1.0f, sq * 0.90f);
        }
        morphShapeRadii = shapes;
    }

    private void buildMorphedUnitPath() {
        ensureMorphTables();
        unitMorphPath.rewind();
        final boolean morphEnabled = org.telegram.ui.ActionBar.KiwigramThemeConfig.isM3ExpressiveMorph();
        if (!morphEnabled) {
            final float[] r0 = morphShapeRadii[0];
            for (int i = 0; i < MORPH_STEPS; i++) {
                float x = morphCos[i] * r0[i];
                float y = morphSin[i] * r0[i];
                if (i == 0) unitMorphPath.moveTo(x, y);
                else unitMorphPath.lineTo(x, y);
            }
            unitMorphPath.close();
            return;
        }
        // Hold briefly on each recognizable shape, then smoothly morph with cubic smoothstep
        float phase = morphPhase % 4f;
        if (phase < 0f) phase += 4f;
        int idxA = (int) phase;
        int idxB = (idxA + 1) & 3;
        float local = phase - idxA;
        // 0.00..0.38 hold shape A, 0.38..1.00 fluidly morph to shape B
        float u = local <= 0.38f ? 0f : (local - 0.38f) / 0.62f;
        float blend = u * u * (3f - 2f * u);
        float invBlend = 1f - blend;
        final float[] rA = morphShapeRadii[idxA];
        final float[] rB = morphShapeRadii[idxB];
        for (int i = 0; i < MORPH_STEPS; i++) {
            float r = rA[i] * invBlend + rB[i] * blend;
            float x = morphCos[i] * r;
            float y = morphSin[i] * r;
            if (i == 0) unitMorphPath.moveTo(x, y);
            else unitMorphPath.lineTo(x, y);
        }
        unitMorphPath.close();
    }

    private boolean drawKiwigramFlowerLoader(Canvas canvas, float cx, float cy) {
        if (!noProgress || toCircle || toCircleProgress != 0f || size < AndroidUtilities.dp(14)) {
            return false;
        }
        Bitmap logo = getKiwigramLogoBitmap(getContext());
        if (logo == null || logo.isRecycled()) {
            return false;
        }

        final float minDim = Math.min(getMeasuredWidth(), getMeasuredHeight());
        final float maxFit = minDim > 0 ? (minDim * 0.48f) : (size * 0.72f);
        float targetRad = (minDim > size * 1.35f)
                ? Math.max(size * 0.78f, AndroidUtilities.dp(42))
                : size * 0.68f;
        final float rad = Math.min(maxFit, targetRad);
        final int alpha = useSelfAlpha ? progressPaint.getAlpha() : 255;
        if (alpha <= 0) {
            return true;
        }

        buildMorphedUnitPath();
        flowerMatrix.reset();
        flowerMatrix.postScale(rad, rad);
        flowerMatrix.postRotate(flowerAngle);
        flowerMatrix.postTranslate(cx, cy);
        unitMorphPath.transform(flowerMatrix, drawFlowerPath);

        flowerBitmapPaint.setAlpha(alpha);
        final float drawHalf = rad * 1.04f;
        flowerLogoRect.set(cx - drawHalf, cy - drawHalf, cx + drawHalf, cy + drawHalf);

        canvas.save();
        canvas.clipPath(drawFlowerPath);
        canvas.drawBitmap(logo, null, flowerLogoRect, flowerBitmapPaint);
        canvas.restore();

        flowerRimPaint.setAlpha((alpha * 40) / 255);
        canvas.drawPath(drawFlowerPath, flowerRimPaint);
        return true;
    }

    // the key progressColor came from (Theme.key_progressCircle by default, see setProgressColorKey), and the color it gave
    private int progressColorKey = Theme.key_progressCircle;
    private int themedProgressColor;

    /** same as setProgressColor(getThemedColor(key)), but follows theme changes */
    public void setProgressColorKey(int key) {
        progressColorKey = key;
        setProgressColor(getThemedColor(key));
        themedProgressColor = progressColor;
    }

    @Override
    public void updateColors() {
        try {
            if (progressPaint == null || progressColor != themedProgressColor) {
                return; // custom color set by the caller
            }
            final int color = getThemedColor(progressColorKey);
            themedProgressColor = color;
            if (color != progressColor) {
                final int alpha = progressPaint.getAlpha();
                setProgressColor(color);
                themedProgressColor = color;
                if (useSelfAlpha) {
                    progressPaint.setAlpha(alpha);
                }
                invalidate();
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    @Override
    public void addColorKeys(HashSet<Integer> colors) {
        colors.add(progressColorKey);
    }

    public void setUseSelfAlpha(boolean value) {
        useSelfAlpha = value;
    }

    @Keep
    @Override
    public void setAlpha(float alpha) {
        super.setAlpha(alpha);
        if (useSelfAlpha) {
            Drawable background = getBackground();
            int a = (int) (alpha * 255);
            if (background != null) {
                background.setAlpha(a);
            }
            progressPaint.setAlpha(a);
        }
    }

    public void setNoProgress(boolean value) {
        noProgress = value;
    }

    public void setProgress(float value) {
        currentProgress = value;
        if (animatedProgress > value) {
            animatedProgress = value;
        }
        progressAnimationStart = animatedProgress;
        progressTime = 0;
    }

    public void sync(RadialProgressView from) {
        flowerAngle = from.flowerAngle;
        morphPhase = from.morphPhase;
        lastUpdateTime = from.lastUpdateTime;
        radOffset = from.radOffset;
        toCircle = from.toCircle;
        toCircleProgress = from.toCircleProgress;
        noProgress = from.noProgress;
        currentCircleLength = from.currentCircleLength;
        drawingCircleLenght = from.drawingCircleLenght;
        currentProgressTime = from.currentProgressTime;
        currentProgress = from.currentProgress;
        progressTime = from.progressTime;
        animatedProgress = from.animatedProgress;
        risingCircleLength = from.risingCircleLength;
        progressAnimationStart = from.progressAnimationStart;
        updateAnimation(17 * 5);
    }

    private void updateAnimation() {
        long newTime = System.currentTimeMillis();
        long dt = newTime - lastUpdateTime;
        if (dt > 17) {
            dt = 17;
        }
        lastUpdateTime = newTime;
        updateAnimation(dt);
    }

    private void updateAnimation(long dt) {
        flowerAngle += dt * 0.065f;
        if (flowerAngle >= 360f) {
            flowerAngle -= 360f;
        }
        morphPhase += dt / 1750f;
        if (morphPhase >= 4f) {
            morphPhase -= 4f;
        }
        radOffset += 360 * dt / rotationTime;
        int count = (int) (radOffset / 360);
        radOffset -= count * 360;

        if (toCircle && toCircleProgress != 1f) {
            toCircleProgress += 16 / 220f;
            if (toCircleProgress > 1f) {
                toCircleProgress = 1f;
            }
        } else if (!toCircle && toCircleProgress != 0f) {
            toCircleProgress -= 16 / 400f;
            if (toCircleProgress < 0) {
                toCircleProgress = 0f;
            }
        }

        if (noProgress) {
            if (toCircleProgress == 0) {
                currentProgressTime += dt;
                if (currentProgressTime >= risingTime) {
                    currentProgressTime = risingTime;
                }
                if (risingCircleLength) {
                    currentCircleLength = 4 + 266 * accelerateInterpolator.getInterpolation(currentProgressTime / risingTime);
                } else {
                    currentCircleLength = 4 - 270 * (1.0f - decelerateInterpolator.getInterpolation(currentProgressTime / risingTime));
                }

                if (currentProgressTime == risingTime) {
                    if (risingCircleLength) {
                        radOffset += 270;
                        currentCircleLength = -266;
                    }
                    risingCircleLength = !risingCircleLength;
                    currentProgressTime = 0;
                }
            } else {
                if (risingCircleLength) {
                    float old = currentCircleLength;
                    currentCircleLength = 4 + 266 * accelerateInterpolator.getInterpolation(currentProgressTime / risingTime);
                    currentCircleLength += 360 * toCircleProgress;
                    float dx = old - currentCircleLength;
                    if (dx > 0) {
                        radOffset += old - currentCircleLength;
                    }
                } else {
                    float old = currentCircleLength;
                    currentCircleLength = 4 - 270 * (1.0f - decelerateInterpolator.getInterpolation(currentProgressTime / risingTime));
                    currentCircleLength -= 364 * toCircleProgress;
                    float dx = old - currentCircleLength;
                    if (dx > 0) {
                        radOffset += old - currentCircleLength;
                    }
                }
            }
        } else {
            float progressDiff = currentProgress - progressAnimationStart;
            if (progressDiff > 0) {
                progressTime += dt;
                if (progressTime >= 200.0f) {
                    animatedProgress = progressAnimationStart = currentProgress;
                    progressTime = 0;
                } else {
                    animatedProgress = progressAnimationStart + progressDiff * AndroidUtilities.decelerateInterpolator.getInterpolation(progressTime / 200.0f);
                }
            }
            currentCircleLength = Math.max(4, 360 * animatedProgress);
        }
        invalidate();
    }

    public void setSize(int value) {
        size = value;
        invalidate();
    }

    public void setStrokeWidth(float value) {
        progressPaint.setStrokeWidth(AndroidUtilities.dp(value));
    }

    public void setProgressColor(int color) {
        progressColor = color;
        progressPaint.setColor(progressColor);
    }

    public void toCircle(boolean toCircle, boolean animated) {
        this.toCircle = toCircle;
        if (!animated) {
            toCircleProgress = toCircle ? 1f : 0f;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int x = (getMeasuredWidth() - size) / 2;
        int y = (getMeasuredHeight() - size) / 2;
        cicleRect.set(x, y, x + size, y + size);
        if (!drawKiwigramFlowerLoader(canvas, getMeasuredWidth() / 2f, getMeasuredHeight() / 2f)) {
            canvas.drawArc(cicleRect, radOffset, drawingCircleLenght = currentCircleLength, false, progressPaint);
        }
        updateAnimation();
    }

    public void draw(Canvas canvas, float cx, float cy) {
        cicleRect.set(cx - size / 2f, cy - size / 2f, cx + size / 2f, cy +  size / 2f);
        if (!drawKiwigramFlowerLoader(canvas, cx, cy)) {
            canvas.drawArc(cicleRect, radOffset, drawingCircleLenght = currentCircleLength, false, progressPaint);
        }
        updateAnimation();
    }

    public boolean isCircle() {
        return Math.abs(drawingCircleLenght) >= 360;
    }

    private int getThemedColor(int key) {
        return Theme.getColor(key, resourcesProvider);
    }
}
