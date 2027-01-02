package org.telegram.ui.ActionBar;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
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

import java.util.Random;

/**
 * Dynamic Material You / Designer Procedural chat wallpaper drawable.
 * Adapts automatically to the active Kiwigram accent, Google Messages palette, Dark/Light & Pure AMOLED,
 * supporting Gradient, Solid, Orbs, Waves, M3 Shapes, Topographic Contours, Mesh + Film Grain,
 * Architectural Dot Grid, and Silk Ribbons with subtle scroll parallax.
 */
public class KiwigramMaterialWallpaperDrawable extends Drawable {

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint decorPaint1 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint decorPaint2 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint decorPaint3 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint decorPaint4 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint patternPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wavePath1 = new Path();
    private final Path wavePath2 = new Path();
    private final Path wavePath3 = new Path();

    // Precomputed unit shapes for M3 Shapes & Topographic Contours
    private static Path unitFlower10;
    private static Path unitClover4;
    private static Path unitScallop8;
    private static Path unitTopoBlobA;
    private static Path unitTopoBlobB;
    private static BitmapShader cachedGrainShader;
    private BitmapShader cachedDotShader;
    private int cachedDotColor = 0;

    private final Path drawShapePath = new Path();
    private final Matrix shapeMatrix = new Matrix();
    private final RectF pillRect = new RectF();
    private float scrollAccum = 0f;

    private int cachedW = -1;
    private int cachedH = -1;
    private int cachedSeed = 0;
    private int cachedStyle = -1;
    private boolean cachedDark = false;
    private boolean cachedAmoled = false;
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

    private static Path buildOrganicTopoBlob(double phase1, double phase2) {
        Path p = new Path();
        final int steps = 160;
        for (int i = 0; i <= steps; i++) {
            double t = Math.PI * 2.0 * i / steps;
            float r = 1.0f
                    + 0.16f * (float) Math.sin(2.0 * t + phase1)
                    + 0.10f * (float) Math.cos(3.0 * t + phase2)
                    + 0.05f * (float) Math.sin(5.0 * t - phase1);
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
            unitTopoBlobA = buildOrganicTopoBlob(0.4, 1.1);
            unitTopoBlobB = buildOrganicTopoBlob(2.1, -0.7);
        }
    }

    private static BitmapShader getGrainShader() {
        if (cachedGrainShader == null) {
            final int sz = 128;
            Bitmap bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
            int[] pixels = new int[sz * sz];
            Random rnd = new Random(1337L);
            for (int i = 0; i < pixels.length; i++) {
                int v = rnd.nextInt(256);
                pixels[i] = (0xFF << 24) | (v << 16) | (v << 8) | v;
            }
            bmp.setPixels(pixels, 0, sz, 0, 0, sz, sz);
            cachedGrainShader = new BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        }
        return cachedGrainShader;
    }

    private BitmapShader getDotGridShader(int dotColor) {
        if (cachedDotShader != null && cachedDotColor == dotColor) {
            return cachedDotShader;
        }
        cachedDotColor = dotColor;
        int tile = Math.max(12, AndroidUtilities.dp(18));
        Bitmap bmp = Bitmap.createBitmap(tile, tile, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(dotColor);
        c.drawCircle(tile * 0.5f, tile * 0.5f, AndroidUtilities.dpf2(1.25f), p);
        cachedDotShader = new BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        return cachedDotShader;
    }

    /** Called gently from ChatActivity list scroll for silky 3D parallax depth on dynamic wallpapers. */
    public void onChatScrolled(int dy) {
        if (dy == 0) return;
        scrollAccum += dy * 0.055f;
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
        final boolean amoled = dark && KiwigramThemeConfig.isAmoledDark();
        if (cachedW == w && cachedH == h && cachedSeed == seed && cachedStyle == style && cachedDark == dark && cachedAmoled == amoled) {
            return;
        }
        cachedW = w;
        cachedH = h;
        cachedSeed = seed;
        cachedStyle = style;
        cachedDark = dark;
        cachedAmoled = amoled;

        final int analogous1 = shiftHue(seed, 22f, 0.95f, 1.0f);
        final int analogous2 = shiftHue(seed, -24f, 0.90f, 1.0f);
        final int analogous3 = shiftHue(seed, 48f, 0.88f, 1.0f);

        final int baseLow = amoled ? 0xFF000000 : (dark ? 0xFF0C0F14 : 0xFFF5F7FC);
        final int baseMid = amoled ? 0xFF030405 : (dark ? 0xFF10141C : 0xFFEDF2FA);

        if (amoled) {
            bgPaint.setShader(null);
            bgPaint.setColor(0xFF000000);
        } else if (style == KiwigramThemeConfig.CHAT_WP_STYLE_SOLID || style == KiwigramThemeConfig.CHAT_WP_STYLE_DOT_GRID) {
            bgPaint.setShader(null);
            bgPaint.setColor(ColorUtils.blendARGB(baseLow, seed, dark ? 0.16f : 0.14f));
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
        } else if (style == KiwigramThemeConfig.CHAT_WP_STYLE_TOPO) {
            ensureUnitShapes();
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.15f));
            strokePaint.setColor(seed);
            // Subtle ambient glow under elevation peaks
            float rad = Math.max(w, h) * 0.55f;
            decorPaint1.setShader(new RadialGradient(w * 0.12f, h * 0.20f, Math.max(1f, rad),
                    ColorUtils.setAlphaComponent(analogous1, amoled ? 36 : (dark ? 44 : 46)),
                    ColorUtils.setAlphaComponent(analogous1, 0), Shader.TileMode.CLAMP));
            decorPaint2.setShader(new RadialGradient(w * 0.88f, h * 0.80f, Math.max(1f, rad),
                    ColorUtils.setAlphaComponent(analogous2, amoled ? 32 : (dark ? 40 : 42)),
                    ColorUtils.setAlphaComponent(analogous2, 0), Shader.TileMode.CLAMP));
        } else if (style == KiwigramThemeConfig.CHAT_WP_STYLE_MESH_GRAIN) {
            float rad = Math.max(w, h) * 0.62f;
            decorPaint1.setShader(new RadialGradient(w * 0.12f, h * 0.14f, Math.max(1f, rad),
                    ColorUtils.setAlphaComponent(analogous1, amoled ? 58 : (dark ? 96 : 104)),
                    ColorUtils.setAlphaComponent(analogous1, 0), Shader.TileMode.CLAMP));
            decorPaint2.setShader(new RadialGradient(w * 0.90f, h * 0.28f, Math.max(1f, rad * 0.85f),
                    ColorUtils.setAlphaComponent(analogous3, amoled ? 44 : (dark ? 78 : 88)),
                    ColorUtils.setAlphaComponent(analogous3, 0), Shader.TileMode.CLAMP));
            decorPaint3.setShader(new RadialGradient(w * 0.82f, h * 0.86f, Math.max(1f, rad),
                    ColorUtils.setAlphaComponent(analogous2, amoled ? 54 : (dark ? 92 : 98)),
                    ColorUtils.setAlphaComponent(analogous2, 0), Shader.TileMode.CLAMP));
            decorPaint4.setShader(new RadialGradient(w * 0.18f, h * 0.78f, Math.max(1f, rad * 0.75f),
                    ColorUtils.setAlphaComponent(seed, amoled ? 40 : (dark ? 68 : 74)),
                    ColorUtils.setAlphaComponent(seed, 0), Shader.TileMode.CLAMP));
            patternPaint.setShader(getGrainShader());
        } else if (style == KiwigramThemeConfig.CHAT_WP_STYLE_DOT_GRID) {
            int dotCol = ColorUtils.setAlphaComponent(seed, amoled ? 54 : (dark ? 62 : 52));
            patternPaint.setShader(getDotGridShader(dotCol));
            float rad = Math.max(w, h) * 0.65f;
            decorPaint1.setShader(new RadialGradient(w * 0.5f, h * 0.35f, Math.max(1f, rad),
                    ColorUtils.setAlphaComponent(seed, amoled ? 26 : (dark ? 36 : 30)),
                    ColorUtils.setAlphaComponent(seed, 0), Shader.TileMode.CLAMP));
        } else if (style == KiwigramThemeConfig.CHAT_WP_STYLE_SILK) {
            decorPaint1.setShader(new LinearGradient(0f, h * 0.12f, w, h * 0.52f,
                    ColorUtils.setAlphaComponent(analogous1, amoled ? 48 : (dark ? 64 : 72)),
                    ColorUtils.setAlphaComponent(seed, amoled ? 10 : 18),
                    Shader.TileMode.CLAMP));
            decorPaint2.setShader(new LinearGradient(0f, h * 0.38f, w, h * 0.78f,
                    ColorUtils.setAlphaComponent(seed, amoled ? 12 : 16),
                    ColorUtils.setAlphaComponent(analogous2, amoled ? 46 : (dark ? 60 : 68)),
                    Shader.TileMode.CLAMP));
            decorPaint3.setShader(new LinearGradient(0f, h * 0.65f, w, h,
                    ColorUtils.setAlphaComponent(analogous3, amoled ? 36 : (dark ? 48 : 54)),
                    ColorUtils.setAlphaComponent(analogous1, amoled ? 8 : 14),
                    Shader.TileMode.CLAMP));
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1.0f));
            strokePaint.setColor(ColorUtils.setAlphaComponent(seed, dark ? 56 : 48));

            wavePath1.reset();
            wavePath1.moveTo(-w * 0.08f, h * 0.22f);
            wavePath1.cubicTo(w * 0.30f, h * 0.10f, w * 0.66f, h * 0.38f, w * 1.08f, h * 0.24f);
            wavePath1.lineTo(w * 1.08f, h * 0.44f);
            wavePath1.cubicTo(w * 0.62f, h * 0.56f, w * 0.28f, h * 0.28f, -w * 0.08f, h * 0.40f);
            wavePath1.close();

            wavePath2.reset();
            wavePath2.moveTo(-w * 0.08f, h * 0.52f);
            wavePath2.cubicTo(w * 0.34f, h * 0.68f, w * 0.70f, h * 0.40f, w * 1.08f, h * 0.56f);
            wavePath2.lineTo(w * 1.08f, h * 0.74f);
            wavePath2.cubicTo(w * 0.66f, h * 0.58f, w * 0.32f, h * 0.84f, -w * 0.08f, h * 0.68f);
            wavePath2.close();

            wavePath3.reset();
            wavePath3.moveTo(-w * 0.08f, h * 0.80f);
            wavePath3.cubicTo(w * 0.36f, h * 0.70f, w * 0.68f, h * 0.94f, w * 1.08f, h * 0.82f);
            wavePath3.lineTo(w * 1.08f, h * 1.05f);
            wavePath3.lineTo(-w * 0.08f, h * 1.05f);
            wavePath3.close();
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
            decorPaint1.setAlpha(((dark ? 92 : 112) * aScale) / 255);
            decorPaint2.setAlpha(((dark ? 86 : 104) * aScale) / 255);
            decorPaint3.setAlpha(((dark ? 76 : 92) * aScale) / 255);
            decorPaint4.setAlpha(((dark ? 72 : 88) * aScale) / 255);

            drawTransformedShape(canvas, unitFlower10,
                    w * 0.14f + p2 * 0.25f, h * 0.20f - p1 * 0.65f,
                    minDim * 0.36f, 12f + rotDrift * 0.45f, decorPaint1);
            drawTransformedShape(canvas, unitClover4,
                    w * 0.88f - p1 * 0.22f, h * 0.78f + p2 * 0.75f,
                    minDim * 0.39f, 24f - rotDrift * 0.38f, decorPaint2);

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

            drawTransformedShape(canvas, unitScallop8,
                    w * 0.18f - p3 * 0.2f, h * 0.68f + p1 * 0.55f,
                    minDim * 0.24f, -18f + rotDrift * 0.60f, decorPaint4);
        } else if (style == KiwigramThemeConfig.CHAT_WP_STYLE_TOPO) {
            ensureUnitShapes();
            decorPaint1.setAlpha(currentAlpha);
            decorPaint2.setAlpha(currentAlpha);
            canvas.drawRect(0f, 0f, w, h, decorPaint1);
            canvas.drawRect(0f, 0f, w, h, decorPaint2);

            final float minDim = Math.min(w, h);
            final float parallax = (float) Math.sin(scrollAccum / 190f) * AndroidUtilities.dp(18);
            final int baseAlpha = dark ? 54 : 46;
            for (int ring = 1; ring <= 7; ring++) {
                float frac = ring / 7f;
                int a = (int) ((baseAlpha * (1.15f - frac * 0.55f)) * currentAlpha / 255f);
                strokePaint.setAlpha(Math.max(10, Math.min(255, a)));
                drawTransformedShape(canvas, unitTopoBlobA,
                        w * 0.10f, h * 0.18f - parallax,
                        minDim * (0.14f + ring * 0.095f), 14f + ring * 2.5f, strokePaint);
                drawTransformedShape(canvas, unitTopoBlobB,
                        w * 0.90f, h * 0.80f + parallax,
                        minDim * (0.13f + ring * 0.098f), -18f - ring * 2.2f, strokePaint);
            }
        } else if (style == KiwigramThemeConfig.CHAT_WP_STYLE_MESH_GRAIN) {
            decorPaint1.setAlpha(currentAlpha);
            decorPaint2.setAlpha(currentAlpha);
            decorPaint3.setAlpha(currentAlpha);
            decorPaint4.setAlpha(currentAlpha);
            canvas.drawRect(0f, 0f, w, h, decorPaint1);
            canvas.drawRect(0f, 0f, w, h, decorPaint2);
            canvas.drawRect(0f, 0f, w, h, decorPaint3);
            canvas.drawRect(0f, 0f, w, h, decorPaint4);
            // Subtle tactile film grain overlay
            patternPaint.setAlpha(((dark ? 16 : 11) * currentAlpha) / 255);
            canvas.drawRect(0f, 0f, w, h, patternPaint);
        } else if (style == KiwigramThemeConfig.CHAT_WP_STYLE_DOT_GRID) {
            decorPaint1.setAlpha(currentAlpha);
            canvas.drawRect(0f, 0f, w, h, decorPaint1);
            patternPaint.setAlpha(currentAlpha);
            canvas.drawRect(0f, 0f, w, h, patternPaint);
        } else if (style == KiwigramThemeConfig.CHAT_WP_STYLE_SILK) {
            final float p = (float) Math.sin(scrollAccum / 170f) * AndroidUtilities.dp(16);
            decorPaint1.setAlpha(currentAlpha);
            decorPaint2.setAlpha(currentAlpha);
            decorPaint3.setAlpha(currentAlpha);
            strokePaint.setAlpha(((dark ? 52 : 44) * currentAlpha) / 255);

            canvas.save();
            canvas.translate(0f, -p * 0.6f);
            canvas.drawPath(wavePath1, decorPaint1);
            canvas.drawPath(wavePath1, strokePaint);
            canvas.restore();

            canvas.save();
            canvas.translate(0f, p * 0.8f);
            canvas.drawPath(wavePath2, decorPaint2);
            canvas.drawPath(wavePath2, strokePaint);
            canvas.restore();

            canvas.save();
            canvas.translate(0f, -p * 0.45f);
            canvas.drawPath(wavePath3, decorPaint3);
            canvas.restore();
        }
        canvas.restore();
    }

    public int getPrimarySolidColor() {
        boolean dark = Theme.isCurrentThemeDark();
        if (dark && KiwigramThemeConfig.isAmoledDark()) {
            return 0xFF000000;
        }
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
        decorPaint1.setColorFilter(colorFilter);
        decorPaint2.setColorFilter(colorFilter);
        decorPaint3.setColorFilter(colorFilter);
        decorPaint4.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}
