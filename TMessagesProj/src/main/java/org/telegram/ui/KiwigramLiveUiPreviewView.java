package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.ui.ActionBar.KiwigramAvatarShape;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;

/**
 * Live mini-preview of the entire Kiwigram UI inside "Внешний вид" (#24).
 * Instantly reflects Nothing OS mode, accent color, global corner radius,
 * avatar shape, avatar glow ring, global UI font, and bottom bar pill style.
 */
public class KiwigramLiveUiPreviewView extends View {

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF avatarRect = new RectF();
    private final Path avatarPath = new Path();

    public KiwigramLiveUiPreviewView(Context context) {
        super(context);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dp(1));
    }

    public void refresh() {
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(
                MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(dp(186), MeasureSpec.EXACTLY)
        );
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        final int w = getMeasuredWidth();
        final int h = getMeasuredHeight();
        if (w <= 0 || h <= 0) return;

        final boolean isDark = Theme.isCurrentThemeDark();
        final boolean nothing = KiwigramThemeConfig.isNothingDesign();
        final int canvasBg = Theme.getColor(Theme.key_windowBackgroundGray);
        final int surface = Theme.getColor(Theme.key_windowBackgroundWhite);
        final int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        final int textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        final int textSecondary = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);
        final float cardR = dp(Math.max(6, Math.min(26, KiwigramFeaturesConfig.getGlobalCornerRadiusDp())));
        final int shape = KiwigramThemeConfig.getAvatarShape();
        final boolean glowRing = KiwigramFeaturesConfig.isAvatarGlowRing();

        // Outer frame
        rect.set(dp(16), dp(6), w - dp(16), h - dp(8));
        bgPaint.setColor(ColorUtils.blendARGB(canvasBg, accent, nothing ? 0f : (isDark ? 0.08f : 0.06f)));
        canvas.drawRoundRect(rect, dp(24), dp(24), bgPaint);
        borderPaint.setColor(nothing ? (isDark ? 0x44FFFFFF : 0x28000000) : (isDark ? 0x22FFFFFF : 0x16000000));
        canvas.drawRoundRect(rect, dp(24), dp(24), borderPaint);

        float innerLeft = rect.left + dp(14);
        float innerRight = rect.right - dp(14);

        // Mini Header title
        Typeface headerTf = nothing ? KiwigramThemeConfig.getNothingTypeface()
                : (KiwigramFeaturesConfig.getGlobalUiTypefaceOverride() != null
                ? KiwigramFeaturesConfig.getGlobalUiTypefaceOverride()
                : AndroidUtilities.bold());
        textPaint.setTypeface(headerTf);
        textPaint.setTextSize(dp(14));
        textPaint.setColor(textPrimary);
        canvas.drawText(nothing ? "KIWIGRAM" : "Kiwigram", innerLeft + dp(2), rect.top + dp(24), textPaint);

        // Mini chat tile 1
        float tile1Top = rect.top + dp(34);
        float tileH = dp(44);
        drawMiniChatRow(canvas, innerLeft, tile1Top, innerRight, tile1Top + tileH, cardR, surface, accent, textPrimary, textSecondary, shape, glowRing, nothing, isDark, "Kiwigram News", "Новый дизайн уже здесь!", "3");

        // Mini chat tile 2
        float tile2Top = tile1Top + tileH + dp(6);
        drawMiniChatRow(canvas, innerLeft, tile2Top, innerRight, tile2Top + tileH, cardR, surface, ColorUtils.blendARGB(accent, 0xFF1A73E8, 0.45f), textPrimary, textSecondary, shape, glowRing, nothing, isDark, "Избранное", "Быстрый предпросмотр UI", null);

        // Mini bottom bar pill
        float barTop = tile2Top + tileH + dp(10);
        float barH = dp(28);
        float barR = Math.min(barH / 2f, dp(KiwigramThemeConfig.getBottomBarRadiusDp() * 0.6f));
        RectF barRect = new RectF(innerLeft + dp(10), barTop, innerRight - dp(10), barTop + barH);
        cardPaint.setColor(Theme.getColor(Theme.key_glass_targetMainTabs));
        canvas.drawRoundRect(barRect, barR, barR, cardPaint);
        if (nothing) {
            canvas.drawRoundRect(barRect, barR, barR, borderPaint);
        }
        // Active pill inside mini bottom bar
        float segW = barRect.width() / 4f;
        RectF activePill = new RectF(barRect.left + dp(4), barRect.top + dp(4), barRect.left + segW - dp(2), barRect.bottom - dp(4));
        accentPaint.setColor(ColorUtils.setAlphaComponent(accent, isDark ? 88 : 56));
        canvas.drawRoundRect(activePill, barR, barR, accentPaint);
        accentPaint.setColor(accent);
        canvas.drawCircle(activePill.centerX(), activePill.centerY(), dp(4.5f), accentPaint);
        // Inactive dots
        subTextPaint.setColor(ColorUtils.setAlphaComponent(textSecondary, 140));
        for (int i = 1; i < 4; i++) {
            float cx = barRect.left + segW * i + segW / 2f;
            canvas.drawCircle(cx, barRect.centerY(), dp(3.5f), subTextPaint);
        }
    }

    private void drawMiniChatRow(Canvas canvas, float l, float t, float r, float b, float radius,
                                 int surface, int avatarColor, int textPrimary, int textSecondary,
                                 int shape, boolean glowRing, boolean nothing, boolean isDark,
                                 String title, String msg, String badge) {
        RectF tile = new RectF(l, t, r, b);
        cardPaint.setColor(surface);
        canvas.drawRoundRect(tile, Math.min(radius, (b - t) / 2f), Math.min(radius, (b - t) / 2f), cardPaint);
        if (nothing) {
            canvas.drawRoundRect(tile, Math.min(radius, (b - t) / 2f), Math.min(radius, (b - t) / 2f), borderPaint);
        }

        float avSize = dp(28);
        float avLeft = l + dp(10);
        float avTop = (t + b - avSize) / 2f;
        avatarRect.set(avLeft, avTop, avLeft + avSize, avTop + avSize);
        accentPaint.setColor(avatarColor);
        KiwigramAvatarShape.buildPath(avatarPath, avatarRect, shape);
        canvas.drawPath(avatarPath, accentPaint);
        if (glowRing) {
            borderPaint.setStrokeWidth(dp(1.8f));
            borderPaint.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
            avatarRect.inset(-dp(2), -dp(2));
            KiwigramAvatarShape.buildPath(avatarPath, avatarRect, shape);
            canvas.drawPath(avatarPath, borderPaint);
            borderPaint.setStrokeWidth(dp(1));
            borderPaint.setColor(nothing ? (isDark ? 0x44FFFFFF : 0x28000000) : (isDark ? 0x22FFFFFF : 0x16000000));
        }

        Typeface uiTf = KiwigramFeaturesConfig.getGlobalUiTypefaceOverride();
        textPaint.setTypeface(uiTf != null ? uiTf : AndroidUtilities.bold());
        textPaint.setTextSize(dp(12.5f));
        textPaint.setColor(textPrimary);
        canvas.drawText(title, avLeft + avSize + dp(10), t + dp(18), textPaint);

        subTextPaint.setTypeface(uiTf);
        subTextPaint.setTextSize(dp(11f));
        subTextPaint.setColor(textSecondary);
        canvas.drawText(msg, avLeft + avSize + dp(10), t + dp(33), subTextPaint);

        if (badge != null) {
            float br = dp(9);
            float bcx = r - dp(18);
            float bcy = (t + b) / 2f;
            accentPaint.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
            canvas.drawCircle(bcx, bcy, br, accentPaint);
            textPaint.setTypeface(AndroidUtilities.bold());
            textPaint.setTextSize(dp(10.5f));
            textPaint.setColor(0xFFFFFFFF);
            float tw = textPaint.measureText(badge);
            canvas.drawText(badge, bcx - tw / 2f, bcy + dp(3.5f), textPaint);
        }
    }
}
