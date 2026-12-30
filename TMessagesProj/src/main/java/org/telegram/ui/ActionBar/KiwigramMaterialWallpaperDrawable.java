package org.telegram.ui.ActionBar;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;

/**
 * Dynamic Material You / Google Messages-style chat wallpaper drawable.
 * Adapts automatically to the active Kiwigram accent (or chosen Google Messages palette,
 * or Chat Chameleon peer avatar accent) and Dark/Light theme, supporting Gradient, Solid,
 * Orbs, Waves, and Material 3 Expressive Shapes with subtle scroll parallax.
 */
public class KiwigramMaterialWallpaperDrawable extends Drawable {

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint decorPaint1 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint decorPaint2 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint decorPaint3 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint decorPaint4 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wavePath1 = new Path();
    private final Path wavePath2 = new Path();

    // Precomputed unit Material 3 Expressive shapes for CHAT_WP_STYLE_M3_SHAPES
    private static Path unitFlower10;
    private static Path unitClover4;
    private static Path unitScallop8;
    private final Path drawShapePath = new Path();
    private final Matrix shapeMatrix = new Matrix();
    private final RectF pillRect = new RectF();
    private float scrollAccum = 0f;

    private int cachedW = -1;
    private int cachedH = -1;
    private int cachedSeed = 0;
    private int cachedStyle = -1;
    private boolean cachedDark = false;
    private int currentAlpha = 255;

    private static Path buildPolarPath(int lobes, float amp) {
        Path p = new Path();
        final int steps = 144;
        for (int i = 0; i <= steps; i++) {
            double t = Math.PI * 2.0 * i / steps;
            float r = 1.0f - amp + amp * (float) Math.cos(lobes * t);
            float x = (float) Math.cos(t) * r;
            float y = (float) Math.sin(t) * r;
            if (i == 0) p.moveTo(x, y);
            else p.lineTo(x, y);
        }
        p.close();
        return p;
    }

    private static void ensureUnitShapes() {
        if (unitFlower10 == null) {
            unitFlower10 = buildPolarPath(10, 0.095f);
            unitClover4 = buildPolarPath(4, 0.155f);
            unitScallop8 = buildPolarPath(8, 0.115f);
        }
    }

    /** Called gently from ChatActivity list scroll for silky 3D parallax depth on M3 Shapes wallpaper. */
    public void onChatScrolled(int dy) {
        if (dy == 0) return;
        scrollAccum += dy * 0.055f;
        // Keep bounded numerically over huge scroll sessions without any visual jump
        if (scrollAccum > 100000f || scrollAccum < -100000f) {
            scrollAccum %= (float) (Math.PI * 2.0 * 240.0);
        }
    }

    private int shiftHue(int color, float deltaDeg, float satMul, float valMul) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[0] = (hsv[0] + deltaDeg + 360f) % 360f;
        hsv[1] = Math.max(0f, Math.min(1f, hsv[1] * satMul));
        hsv[2] = Math.max(0f, Math.min(1f, hsv[2] * valMul));
        return Color.HSVToColor(0xFF, hsv);
    }

    private void ensureShaders(int w, int h, int seed, int style, boolean dark) {
        if (cachedW == w && cachedH == h && cachedSeed == seed && cachedStyle == style && cachedDark == dark) {
            return;
        }
        cachedW = w;
        cachedH = h;
        cachedSeed = seed;
        cachedStyle = style;
        cachedDark = dark;

        final int analogous1 = shiftHue(seed, 22f, 0.95f, 1.0f);
        final int analogous2 = shiftHue(seed, -24f, 0.90f, 1.0f);

        final int baseLow = dark ? 0xFF0C0F14 : 0xFFF5F7FC;
        final int baseMid = dark ? 0xFF10141C : 0xFFEDF2FA;

        if (style == KiwigramThemeConfig.CHAT_WP_STYLE_SOLID) {
            bgPaint.setShader(null);
            bgPaint.setColor(ColorUtils.blendARGB(baseLow, seed, dark ? 0.17f : 0.16f));
        } else {
            int cTop = ColorUtils.blendARGB(baseLow, analogous1, dark ? 0.24f : 0.24f);
            int cMid = ColorUtils.blendARGB(baseMid, seed, dark ? 0.17f : 0.15f);
            int cBot = ColorUtils.blendARGB(baseLow, analogous2, dark ? 0.22f : 0.22f);
            bgPaint.setShader(new LinearGradient(
                    0f, 0f, w * 0.72f, h,
                    new int[]{cTop, cMid, cBot},
                    new float[]{0f, 0.52f, 1f},
                    Shader.TileMode.CLAMP
            ));
        }

        if (style == KiwigramThemeConfig.CHAT_WP_STYLE_ORBS) {
            float r1 = Math.max(w, h) * 0.52f;
            float r2 = Math.max(w, h) * 0.46f;
            float r3 = Math.max(w, h) * 0.36f;
            int orb1 = ColorUtils.setAlphaComponent(analogous1, dark ? 62 : 76);
            int orb2 = ColorUtils.setAlphaComponent(analogous2, dark ? 52 : 68);
            int orb3 = ColorUtils.setAlphaComponent(seed, dark ? 44 : 58);

            decorPaint1.setShader(new RadialGradient(w * 0.16f, h * 0.18f, Math.max(1f, r1),
                    orb1, ColorUtils.setAlphaComponent(analogous1, 0), Shader.TileMode.CLAMP));
            decorPaint2.setShader(new RadialGradient(w * 0.88f, h * 0.74f, Math.max(1f, r2),
                    orb2, ColorUtils.setAlphaComponent(analogous2, 0), Shader.TileMode.CLAMP));
            decorPaint3.setShader(new RadialGradient(w * 0.54f, h * 0.46f, Math.max(1f, r3),
                    orb3, ColorUtils.setAlphaComponent(seed, 0), Shader.TileMode.CLAMP));
        } else if (style == KiwigramThemeConfig.CHAT_WP_STYLE_WAVES) {
            decorPaint1.setShader(new LinearGradient(0f, 0f, w, h * 0.6f,
                    ColorUtils.setAlphaComponent(analogous1, dark ? 46 : 64),
                    ColorUtils.setAlphaComponent(seed, dark ? 14 : 20),
                    Shader.TileMode.CLAMP));
            decorPaint2.setShader(new LinearGradient(0f, h * 0.4f, w, h,
                    ColorUtils.setAlphaComponent(analogous2, dark ? 16 : 22),
                    ColorUtils.setAlphaComponent(analogous2, dark ? 52 : 68),
                    Shader.TileMode.CLAMP));
            decorPaint3.setShader(null);

            wavePath1.reset();
            wavePath1.moveTo(0f, 0f);
            wavePath1.lineTo(w, 0f);
            wavePath1.lineTo(w, h * 0.34f);
            wavePath1.cubicTo(w * 0.72f, h * 0.46f, w * 0.34f, h * 0.18f, 0f, h * 0.38f);
            wavePath1.close();

            wavePath2.reset();
            wavePath2.moveTo(0f, h);
            wavePath2.lineTo(0f, h * 0.68f);
            wavePath2.cubicTo(w * 0.30f, h * 0.56f, w * 0.66f, h * 0.82f, w, h * 0.62f);
            wavePath2.lineTo(w, h);
            wavePath2.close();
        } else if (style == KiwigramThemeConfig.CHAT_WP_STYLE_M3_SHAPES) {
            ensureUnitShapes();
            int s1 = ColorUtils.blendARGB(baseMid, analogous1, dark ? 0.44f : 0.34f);
            int s2 = ColorUtils.blendARGB(baseMid, analogous2, dark ? 0.40f : 0.30f);
            int s3 = ColorUtils.blendARGB(baseMid, seed, dark ? 0.36f : 0.28f);
            int s4 = ColorUtils.blendARGB(baseMid, shiftHue(seed, 42f, 0.88f, 1.0f), dark ? 0.34f : 0.26f);

            decorPaint1.setShader(null);
            decorPaint1.setColor(ColorUtils.setAlphaComponent(s1, dark ? 92 : 112));
            decorPaint2.setShader(null);
            decorPaint2.setColor(ColorUtils.setAlphaComponent(s2, dark ? 86 : 104));
            decorPaint3.setShader(null);
            decorPaint3.setColor(ColorUtils.setAlphaComponent(s3, dark ? 76 : 92));
            decorPaint4.setShader(null);
            decorPaint4.setColor(ColorUtils.setAlphaComponent(s4, dark ? 72 : 88));
        }
    }

    private void drawTransformedShape(Canvas canvas, Path unit, float cx, float cy, float radius, float angleDeg, Paint paint) {
        shapeMatrix.reset();
        shapeMatrix.postScale(radius, radius);
        shapeMatrix.postRotate(angleDeg);
        shapeMatrix.postTranslate(cx, cy);
        unit.transform(shapeMatrix, drawShapePath);
        canvas.drawPath(drawShapePath, paint);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        Rect bounds = getBounds();
        int w = bounds.width();
        int h = bounds.height();
        if (w <= 0 || h <= 0) return;

        boolean dark = Theme.isCurrentThemeDark();
        int seed = KiwigramThemeConfig.getActiveChatAccentColor(dark);
        int style = KiwigramThemeConfig.getChatWallpaperStyle();

        ensureShaders(w, h, seed, style, dark);

        canvas.save();
        canvas.translate(bounds.left, bounds.top);
        bgPaint.setAlpha(currentAlpha);
        canvas.drawRect(0f, 0f, w, h, bgPaint);

        if (style == KiwigramThemeConfig.CHAT_WP_STYLE_ORBS) {
            decorPaint1.setAlpha(currentAlpha);
            decorPaint2.setAlpha(currentAlpha);
            decorPaint3.setAlpha(currentAlpha);
            canvas.drawRect(0f, 0f, w, h, decorPaint1);
            canvas.drawRect(0f, 0f, w, h, decorPaint2);
            canvas.drawRect(0f, 0f, w, h, decorPaint3);
        } else if (style == KiwigramThemeConfig.CHAT_WP_STYLE_WAVES) {
            decorPaint1.setAlpha(currentAlpha);
            decorPaint2.setAlpha(currentAlpha);
            canvas.drawPath(wavePath1, decorPaint1);
            canvas.drawPath(wavePath2, decorPaint2);
        } else if (style == KiwigramThemeConfig.CHAT_WP_STYLE_M3_SHAPES) {
            ensureUnitShapes();
            final float minDim = Math.min(w, h);
            final float maxShift = AndroidUtilities.dp(34);
            final float phase = scrollAccum / 160f;
            final float p1 = (float) Math.sin(phase * 0.7f) * maxShift;
            final float p2 = (float) Math.cos(phase * 0.55f) * maxShift * 0.9f;
            final float p3 = (float) Math.sin(phase * 0.95f + 1.2f) * maxShift * 0.75f;
            final float rotDrift = (scrollAccum * 0.08f) % 360f;

            final int aScale = currentAlpha;
            final int a1 = ((dark ? 92 : 112) * aScale) / 255;
            final int a2 = ((dark ? 86 : 104) * aScale) / 255;
            final int a3 = ((dark ? 76 : 92) * aScale) / 255;
            final int a4 = ((dark ? 72 : 88) * aScale) / 255;
            decorPaint1.setAlpha(a1);
            decorPaint2.setAlpha(a2);
            decorPaint3.setAlpha(a3);
            decorPaint4.setAlpha(a4);

            // 1. Giant 10-petal Material You Flower (top-left)
            drawTransformedShape(canvas, unitFlower10,
                    w * 0.14f + p2 * 0.25f,
                    h * 0.20f - p1 * 0.65f,
                    minDim * 0.36f,
                    12f + rotDrift * 0.45f,
                    decorPaint1);

            // 2. Giant 4-leaf Clover (bottom-right)
            drawTransformedShape(canvas, unitClover4,
                    w * 0.88f - p1 * 0.22f,
                    h * 0.78f + p2 * 0.75f,
                    minDim * 0.39f,
                    24f - rotDrift * 0.38f,
                    decorPaint2);

            // 3. Soft tilted M3 Capsule / Pill (mid-right)
            canvas.save();
            float pillCx = w * 0.82f + p3 * 0.3f;
            float pillCy = h * 0.34f - p3 * 0.85f;
            canvas.translate(pillCx, pillCy);
            canvas.rotate(-28f + (float) Math.sin(phase * 0.5f) * 6f);
            float pw = minDim * 0.26f;
            float ph = minDim * 0.125f;
            pillRect.set(-pw, -ph, pw, ph);
            canvas.drawRoundRect(pillRect, ph, ph, decorPaint3);
            canvas.restore();

            // 4. Soft 8-petal Scallop (lower-left)
            drawTransformedShape(canvas, unitScallop8,
                    w * 0.18f - p3 * 0.2f,
                    h * 0.68f + p1 * 0.55f,
                    minDim * 0.24f,
                    -18f + rotDrift * 0.60f,
                    decorPaint4);
        }
        canvas.restore();
    }

    public int getPrimarySolidColor() {
        boolean dark = Theme.isCurrentThemeDark();
        int seed = KiwigramThemeConfig.getActiveChatAccentColor(dark);
        return ColorUtils.blendARGB(dark ? 0xFF0C0F14 : 0xFFF5F7FC, seed, dark ? 0.18f : 0.17f);
    }

    @Override
    public void setAlpha(int alpha) {
        currentAlpha = alpha;
        invalidateSelf();
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        bgPaint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}
