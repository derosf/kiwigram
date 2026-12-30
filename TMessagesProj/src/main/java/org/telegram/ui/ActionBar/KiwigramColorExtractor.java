package org.telegram.ui.ActionBar;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;

import androidx.core.graphics.ColorUtils;

/**
 * Fast, allocation-light Material You color & palette extractor.
 * Shared by:
 * 1) "Палитра из фото" (Photo-to-Theme 4 Material 3 palettes from any gallery image)
 * 2) "Хамелеон чата" (Chat Chameleon dynamic Material You accent from peer/channel avatar)
 */
public final class KiwigramColorExtractor {

    public static final class ExtractedPalette {
        public final String title;
        public final String subtitle;
        public final int accentColor;
        public final int paletteStyle;
        public final int[] swatches; // [accent, container, lightSurface, darkSurface]

        public ExtractedPalette(String title, String subtitle, int accentColor, int paletteStyle) {
            this.title = title;
            this.subtitle = subtitle;
            this.accentColor = accentColor | 0xFF000000;
            this.paletteStyle = paletteStyle;
            int effLight = adjustForPreview(this.accentColor, paletteStyle, false);
            int effDark = adjustForPreview(this.accentColor, paletteStyle, true);
            int container = ColorUtils.blendARGB(0xFFFFFFFF, effLight, 0.24f);
            int surfaceLight = ColorUtils.blendARGB(0xFFEEF2FA, effLight, 0.16f);
            int surfaceDark = ColorUtils.blendARGB(0xFF12161E, effDark, 0.24f);
            this.swatches = new int[]{effLight, container, surfaceLight, surfaceDark};
        }

        private static int adjustForPreview(int base, int style, boolean dark) {
            float[] hsv = new float[3];
            Color.colorToHSV(base, hsv);
            if (style == KiwigramThemeConfig.PALETTE_VIBRANT) {
                hsv[1] = Math.min(1f, hsv[1] * 1.18f);
            } else if (style == KiwigramThemeConfig.PALETTE_EXPRESSIVE) {
                hsv[1] = Math.min(1f, hsv[1] * 1.30f);
            }
            if (dark && hsv[2] < 0.72f) {
                hsv[2] = 0.76f;
            }
            return Color.HSVToColor(0xFF, hsv);
        }
    }

    private static final int HUE_BINS = 24;

    private KiwigramColorExtractor() {}

    /**
     * Extracts the single best Material You accent color from a bitmap (safe for HARDWARE bitmaps too).
     */
    public static Integer extractDominantVibrantColor(Bitmap src) {
        int[] candidates = extractTopHues(src);
        if (candidates == null || candidates.length == 0) {
            return null;
        }
        return candidates[0];
    }

    /**
     * Extracts 4 distinct Material 3 palettes (Tonal, Vibrant, Expressive, Pastel) from any photo.
     */
    public static ExtractedPalette[] extractFourPalettes(Bitmap src) {
        int[] top = extractTopHues(src);
        int primary = (top != null && top.length > 0) ? top[0] : KiwigramThemeConfig.DEFAULT_ACCENT;
        int secondary = (top != null && top.length > 1) ? top[1] : shiftColor(primary, 34f, 1.05f, 1.0f);

        int tonal = normalizeAccent(primary, 0.42f, 0.72f, 0.50f, 0.74f);
        int vibrant = normalizeAccent(primary, 0.68f, 0.92f, 0.56f, 0.82f);
        int expressive = normalizeAccent(secondary, 0.58f, 0.88f, 0.52f, 0.78f);
        int calm = normalizeAccent(shiftColor(primary, -14f, 0.72f, 1.05f), 0.30f, 0.54f, 0.56f, 0.76f);

        return new ExtractedPalette[]{
                new ExtractedPalette("Тональная (Pixel)", "Сбалансированный акцент фото", tonal, KiwigramThemeConfig.PALETTE_TONAL),
                new ExtractedPalette("Сочная (Vibrant)", "Насыщенные живые акценты", vibrant, KiwigramThemeConfig.PALETTE_VIBRANT),
                new ExtractedPalette("Экспрессивная", "Вторичный контрастный оттенок", expressive, KiwigramThemeConfig.PALETTE_EXPRESSIVE),
                new ExtractedPalette("Мягкая пастель", "Спокойные приглушённые тона", calm, KiwigramThemeConfig.PALETTE_TONAL)
        };
    }

    private static int[] extractTopHues(Bitmap src) {
        if (src == null || src.isRecycled() || src.getWidth() <= 0 || src.getHeight() <= 0) {
            return null;
        }
        final int sampleSize = 40;
        Bitmap small = null;
        try {
            // Drawing onto a tiny software ARGB_8888 bitmap safely handles HARDWARE bitmaps & downscaling at once
            small = Bitmap.createBitmap(sampleSize, sampleSize, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(small);
            Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
            c.drawBitmap(src, new Rect(0, 0, src.getWidth(), src.getHeight()), new Rect(0, 0, sampleSize, sampleSize), p);

            int[] pixels = new int[sampleSize * sampleSize];
            small.getPixels(pixels, 0, sampleSize, 0, 0, sampleSize, sampleSize);

            double[] scoreSum = new double[HUE_BINS];
            double[] rSum = new double[HUE_BINS];
            double[] gSum = new double[HUE_BINS];
            double[] bSum = new double[HUE_BINS];
            float[] hsv = new float[3];

            double avgR = 0, avgG = 0, avgB = 0;
            int validCount = 0;

            for (int px : pixels) {
                int a = Color.alpha(px);
                if (a < 110) continue;
                int r = Color.red(px);
                int g = Color.green(px);
                int b = Color.blue(px);
                avgR += r;
                avgG += g;
                avgB += b;
                validCount++;

                Color.RGBToHSV(r, g, b, hsv);
                float sat = hsv[1];
                float val = hsv[2];
                // Skip near-black, near-white, or washed-out neutral gray
                if (val < 0.14f || (val > 0.94f && sat < 0.14f) || sat < 0.11f) {
                    continue;
                }
                int bin = (int) ((hsv[0] / 360f) * HUE_BINS) % HUE_BINS;
                if (bin < 0) bin += HUE_BINS;

                // Favor pleasing mid-brightness vibrant pixels
                double valWeight = Math.max(0.15, 1.0 - Math.abs(val - 0.56) * 0.95);
                double satWeight = 0.20 + Math.pow(sat, 1.35);
                double w = satWeight * valWeight;

                scoreSum[bin] += w;
                rSum[bin] += r * w;
                gSum[bin] += g * w;
                bSum[bin] += b * w;
            }

            if (validCount == 0) {
                return null;
            }

            int bestBin = -1;
            double bestScore = 0;
            for (int i = 0; i < HUE_BINS; i++) {
                if (scoreSum[i] > bestScore) {
                    bestScore = scoreSum[i];
                    bestBin = i;
                }
            }

            if (bestBin < 0 || bestScore <= 0.001) {
                // Monochrome/grayscale fallback -> subtle slate-blue tinted from average brightness
                int r = Math.min(255, Math.max(0, (int) (avgR / validCount)));
                int g = Math.min(255, Math.max(0, (int) (avgG / validCount)));
                int b = Math.min(255, Math.max(0, (int) (avgB / validCount)));
                int neutral = Color.rgb(r, g, b);
                return new int[]{
                        normalizeAccent(ColorUtils.blendARGB(neutral, 0xFF5C738A, 0.45f), 0.24f, 0.45f, 0.48f, 0.72f),
                        0xFF5E7C60
                };
            }

            int primaryColor = binToColor(bestBin, scoreSum, rSum, gSum, bSum);
            primaryColor = normalizeAccent(primaryColor, 0.34f, 0.86f, 0.46f, 0.78f);

            // Find a second distinct hue at least ~45 degrees (3 bins) away
            int secondBin = -1;
            double secondScore = 0;
            for (int i = 0; i < HUE_BINS; i++) {
                int dist = Math.min(Math.abs(i - bestBin), HUE_BINS - Math.abs(i - bestBin));
                if (dist >= 3 && scoreSum[i] > secondScore) {
                    secondScore = scoreSum[i];
                    secondBin = i;
                }
            }

            int secondaryColor;
            if (secondBin >= 0 && secondScore > bestScore * 0.12) {
                secondaryColor = normalizeAccent(binToColor(secondBin, scoreSum, rSum, gSum, bSum), 0.36f, 0.88f, 0.48f, 0.80f);
            } else {
                secondaryColor = shiftColor(primaryColor, 36f, 1.06f, 1.0f);
            }
            return new int[]{primaryColor, secondaryColor};
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (small != null && !small.isRecycled()) {
                small.recycle();
            }
        }
    }

    private static int binToColor(int bin, double[] scoreSum, double[] rSum, double[] gSum, double[] bSum) {
        double w = Math.max(0.0001, scoreSum[bin]);
        int r = Math.min(255, Math.max(0, (int) Math.round(rSum[bin] / w)));
        int g = Math.min(255, Math.max(0, (int) Math.round(gSum[bin] / w)));
        int b = Math.min(255, Math.max(0, (int) Math.round(bSum[bin] / w)));
        return Color.rgb(r, g, b);
    }

    private static int normalizeAccent(int color, float minSat, float maxSat, float minVal, float maxVal) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[1] = Math.max(minSat, Math.min(maxSat, hsv[1]));
        hsv[2] = Math.max(minVal, Math.min(maxVal, hsv[2]));
        return Color.HSVToColor(0xFF, hsv);
    }

    private static int shiftColor(int color, float hueDelta, float satMul, float valMul) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[0] = (hsv[0] + hueDelta + 360f) % 360f;
        hsv[1] = Math.max(0.25f, Math.min(0.95f, hsv[1] * satMul));
        hsv[2] = Math.max(0.45f, Math.min(0.84f, hsv[2] * valMul));
        return Color.HSVToColor(0xFF, hsv);
    }
}
