package org.telegram.ui.ActionBar;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;

/**
 * Dynamic Material You / Google Messages-style chat wallpaper drawable.
 * Adapts automatically to the active Kiwigram accent (or chosen Google Messages palette)
 * and Dark/Light theme, supporting Gradient, Solid, Orbs, and Waves styles.
 */
public class KiwigramMaterialWallpaperDrawable extends Drawable {

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint decorPaint1 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint decorPaint2 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint decorPaint3 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wavePath1 = new Path();
    private final Path wavePath2 = new Path();

    private int cachedW = -1;
    private int cachedH = -1;
    private int cachedSeed = 0;
    private int cachedStyle = -1;
    private boolean cachedDark = false;
    private int currentAlpha = 255;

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
            // Soft Pixel-OS ambient organic waves (like Google Pixel Wallpaper dark/light mint waves)
            decorPaint1.setShader(new RadialGradient(w * 0.22f, h * 0.56f, Math.max(1f, Math.max(w, h) * 0.62f),
                    ColorUtils.setAlphaComponent(analogous1, dark ? 58 : 74),
                    ColorUtils.setAlphaComponent(seed, 0),
                    Shader.TileMode.CLAMP));
            decorPaint2.setShader(new RadialGradient(w * 0.84f, h * 0.64f, Math.max(1f, Math.max(w, h) * 0.54f),
                    ColorUtils.setAlphaComponent(analogous2, dark ? 54 : 70),
                    ColorUtils.setAlphaComponent(analogous2, 0),
                    Shader.TileMode.CLAMP));
            decorPaint3.setShader(new LinearGradient(0f, h * 0.36f, w, h * 0.88f,
                    ColorUtils.setAlphaComponent(seed, dark ? 34 : 44),
                    ColorUtils.setAlphaComponent(analogous1, dark ? 10 : 14),
                    Shader.TileMode.CLAMP));

            wavePath1.reset();
            wavePath1.moveTo(0f, h * 0.44f);
            wavePath1.cubicTo(w * 0.32f, h * 0.32f, w * 0.66f, h * 0.64f, w, h * 0.48f);
            wavePath1.lineTo(w, h);
            wavePath1.lineTo(0f, h);
            wavePath1.close();

            wavePath2.reset();
            wavePath2.moveTo(0f, h * 0.66f);
            wavePath2.cubicTo(w * 0.36f, h * 0.54f, w * 0.68f, h * 0.80f, w, h * 0.62f);
            wavePath2.lineTo(w, h);
            wavePath2.lineTo(0f, h);
            wavePath2.close();
        }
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
            decorPaint3.setAlpha(currentAlpha);
            canvas.drawRect(0f, 0f, w, h, decorPaint1);
            canvas.drawRect(0f, 0f, w, h, decorPaint2);
            canvas.drawPath(wavePath1, decorPaint3);
            canvas.drawPath(wavePath2, decorPaint1);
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
