package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.text.TextPaint;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;

import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;

/**
 * Elegant Material 3 live preview of incoming & outgoing chat bubbles.
 * Reflects bubble colors, text colors, incoming/outgoing fonts, bubble shadows,
 * corner radius, and tail toggle in real time.
 */
public class KiwigramMessagesPreviewView extends View {

    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint inBubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outBubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint inTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint outTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint timePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF cardRect = new RectF();
    private final RectF bubbleRect = new RectF();
    private final Path tailPath = new Path();

    public KiwigramMessagesPreviewView(Context context) {
        super(context);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dp(1));
        inTextPaint.setTextSize(dp(14.5f));
        outTextPaint.setTextSize(dp(14.5f));
        timePaint.setTextSize(dp(10.5f));
    }

    public void refresh() {
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(
                MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(dp(190), MeasureSpec.EXACTLY)
        );
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        final int w = getMeasuredWidth();
        final int h = getMeasuredHeight();
        if (w <= 0 || h <= 0) return;

        final boolean isDark = Theme.isCurrentThemeDark();
        final int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        final int surfaceBg = Theme.getColor(Theme.key_windowBackgroundGray);
        final boolean hideTail = KiwigramThemeConfig.isHideMessageTail();
        final boolean shadowsOn = KiwigramThemeConfig.isMessageShadowEnabled();
        final float shadowStrength = KiwigramThemeConfig.getMessageShadowStrength() / 100f;
        final int radiusDp = KiwigramThemeConfig.getMessageBubbleRadiusDp();

        // Outer sleek Material 3 card container
        cardRect.set(dp(16), dp(8), w - dp(16), h - dp(8));
        cardPaint.setColor(ColorUtils.blendARGB(surfaceBg, accent, isDark ? 0.08f : 0.07f));
        canvas.drawRoundRect(cardRect, dp(24), dp(24), cardPaint);

        borderPaint.setColor(isDark ? 0x1FFFFFFF : 0x16000000);
        canvas.drawRoundRect(cardRect, dp(24), dp(24), borderPaint);

        final int inBg = Theme.getColor(Theme.key_chat_inBubble);
        final int outBg = Theme.getColor(Theme.key_chat_outBubble);
        final int inText = Theme.getColor(Theme.key_chat_messageTextIn);
        final int outText = Theme.getColor(Theme.key_chat_messageTextOut);

        inBubblePaint.setColor(inBg);
        outBubblePaint.setColor(outBg);
        if (shadowsOn) {
            int shadowAlpha = Math.max(20, Math.min(180, (int) (145f * shadowStrength)));
            int shadowCol = isDark ? Color.argb(shadowAlpha, 0, 0, 0) : Color.argb(shadowAlpha, 18, 24, 32);
            float blurR = dp(2f + 5f * shadowStrength);
            float dyOff = dp(1f + 2f * shadowStrength);
            inBubblePaint.setShadowLayer(blurR, 0, dyOff, shadowCol);
            outBubblePaint.setShadowLayer(blurR, 0, dyOff, shadowCol);
        } else {
            inBubblePaint.clearShadowLayer();
            outBubblePaint.clearShadowLayer();
        }

        inTextPaint.setColor(inText);
        outTextPaint.setColor(outText);
        inTextPaint.setTypeface(KiwigramThemeConfig.getMessageTypeface(false));
        outTextPaint.setTypeface(KiwigramThemeConfig.getMessageTypeface(true));

        final float bubbleR = dp(Math.min(22, radiusDp));

        // 1. Incoming bubble (left)
        String inMsg = "Привет! Как новый Kiwigram? 🥝";
        String inTime = "12:40";
        float inMsgW = inTextPaint.measureText(inMsg);
        float inTimeW = timePaint.measureText(inTime);
        float inBubbleW = Math.min(cardRect.width() - dp(44), inMsgW + inTimeW + dp(34));
        float inBubbleH = dp(44);
        float inLeft = cardRect.left + dp(18);
        float inTop = cardRect.top + dp(20);

        bubbleRect.set(inLeft, inTop, inLeft + inBubbleW, inTop + inBubbleH);
        canvas.drawRoundRect(bubbleRect, bubbleR, bubbleR, inBubblePaint);
        if (!hideTail) {
            inBubblePaint.clearShadowLayer();
            tailPath.reset();
            tailPath.moveTo(bubbleRect.left + dp(4), bubbleRect.bottom - dp(12));
            tailPath.lineTo(bubbleRect.left - dp(6), bubbleRect.bottom);
            tailPath.lineTo(bubbleRect.left + dp(14), bubbleRect.bottom);
            tailPath.close();
            canvas.drawPath(tailPath, inBubblePaint);
        }
        float inBaseline = bubbleRect.centerY() - (inTextPaint.ascent() + inTextPaint.descent()) / 2f;
        canvas.drawText(inMsg, bubbleRect.left + dp(14), inBaseline, inTextPaint);
        timePaint.setColor(ColorUtils.setAlphaComponent(inText, 150));
        canvas.drawText(inTime, bubbleRect.right - inTimeW - dp(12), bubbleRect.bottom - dp(9), timePaint);

        // 2. Outgoing bubble (right)
        String outMsg = "Выглядит просто идеально ✨";
        String outTime = "12:41 ✓✓";
        float outMsgW = outTextPaint.measureText(outMsg);
        float outTimeW = timePaint.measureText(outTime);
        float outBubbleW = Math.min(cardRect.width() - dp(44), outMsgW + outTimeW + dp(34));
        float outBubbleH = dp(44);
        float outRight = cardRect.right - dp(18);
        float outTop = inTop + inBubbleH + dp(14);

        bubbleRect.set(outRight - outBubbleW, outTop, outRight, outTop + outBubbleH);
        canvas.drawRoundRect(bubbleRect, bubbleR, bubbleR, outBubblePaint);
        if (!hideTail) {
            outBubblePaint.clearShadowLayer();
            tailPath.reset();
            tailPath.moveTo(bubbleRect.right - dp(4), bubbleRect.bottom - dp(12));
            tailPath.lineTo(bubbleRect.right + dp(6), bubbleRect.bottom);
            tailPath.lineTo(bubbleRect.right - dp(14), bubbleRect.bottom);
            tailPath.close();
            canvas.drawPath(tailPath, outBubblePaint);
        }
        float outBaseline = bubbleRect.centerY() - (outTextPaint.ascent() + outTextPaint.descent()) / 2f;
        canvas.drawText(outMsg, bubbleRect.left + dp(14), outBaseline, outTextPaint);
        timePaint.setColor(ColorUtils.setAlphaComponent(outText, 165));
        canvas.drawText(outTime, bubbleRect.right - outTimeW - dp(12), bubbleRect.bottom - dp(9), timePaint);

        // Subtle M3 summary pill at bottom center
        String tag = (shadowsOn ? "Тени " + KiwigramThemeConfig.getMessageShadowStrength() + "%" : "Без теней")
                + " • " + radiusDp + "dp"
                + (hideTail ? " • Без хвостика" : "");
        timePaint.setColor(ColorUtils.setAlphaComponent(isDark ? 0xFFFFFFFF : 0xFF000000, 125));
        float tagW = timePaint.measureText(tag);
        canvas.drawText(tag, cardRect.centerX() - tagW / 2f, cardRect.bottom - dp(12), timePaint);
    }
}
