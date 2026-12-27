package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.MessageDrawable;
import org.telegram.ui.ActionBar.Theme;

/**
 * Real-engine chat preview for Kiwigram message customization.
 * Uses Telegram's actual {@link MessageDrawable} (real Bézier tails, real bubble radius,
 * real shadows) and {@link StaticLayout} so the preview matches real chats pixel-for-pixel.
 */
public class KiwigramMessagesPreviewView extends View {

    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint datePillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint dateTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint inTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint outTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint timePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);

    private final RectF cardRect = new RectF();
    private final RectF dateRect = new RectF();
    private final Path cardClipPath = new Path();

    private final MessageDrawable inDrawable;
    private final MessageDrawable outDrawable;
    private Drawable checkDrawable;
    private Drawable halfCheckDrawable;
    private int lastBubbleRadiusDp = -1;

    private int lastGradTopColor;
    private int lastGradBottomColor;
    private float lastGradHeight;

    public KiwigramMessagesPreviewView(Context context) {
        super(context);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dp(1));

        dateTextPaint.setTextSize(dp(11.5f));
        dateTextPaint.setTypeface(AndroidUtilities.bold());

        inTextPaint.setTextSize(dp(15f));
        outTextPaint.setTextSize(dp(15f));
        timePaint.setTextSize(dp(11f));

        // Use TYPE_TEXT so live SharedConfig.bubbleRadius / Kiwigram bubble corner radius applies accurately
        inDrawable = new MessageDrawable(MessageDrawable.TYPE_TEXT, false, false);
        outDrawable = new MessageDrawable(MessageDrawable.TYPE_TEXT, true, false);

        try {
            Drawable c1 = ContextCompat.getDrawable(context, R.drawable.msg_check_s);
            Drawable c2 = ContextCompat.getDrawable(context, R.drawable.msg_halfcheck);
            if (c1 != null) checkDrawable = c1.mutate();
            if (c2 != null) halfCheckDrawable = c2.mutate();
        } catch (Throwable ignored) {
        }
    }

    public void refresh() {
        lastBubbleRadiusDp = -1;
        inDrawable.forceInvalidatePath = true;
        outDrawable.forceInvalidatePath = true;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(
                MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(dp(212), MeasureSpec.EXACTLY)
        );
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        final int w = getMeasuredWidth();
        final int h = getMeasuredHeight();
        if (w <= 0 || h <= 0) return;

        final boolean isDark = Theme.isCurrentThemeDark();
        final int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        final int windowBg = Theme.getColor(Theme.key_windowBackgroundGray);

        // 1. Rounded Material 3 chat canvas card
        cardRect.set(dp(16), dp(8), w - dp(16), h - dp(8));
        final float cardR = dp(24);

        canvas.save();
        cardClipPath.rewind();
        cardClipPath.addRoundRect(cardRect, cardR, cardR, Path.Direction.CW);
        canvas.clipPath(cardClipPath);

        Drawable wallpaper = Theme.getCachedWallpaper();
        if (wallpaper != null && !(wallpaper instanceof android.graphics.drawable.ColorDrawable)) {
            int cw = (int) cardRect.width();
            int ch = (int) cardRect.height();
            wallpaper.setBounds((int) cardRect.left, (int) cardRect.top, (int) cardRect.left + cw, (int) cardRect.top + ch);
            wallpaper.draw(canvas);
            if (!(wallpaper instanceof org.telegram.ui.ActionBar.KiwigramMaterialWallpaperDrawable)) {
                // Subtle dim/tint overlay only for non-Material-You photo wallpapers
                cardPaint.setShader(null);
                cardPaint.setColor(isDark ? 0x33000000 : 0x1AFFFFFF);
                canvas.drawRect(cardRect, cardPaint);
            }
        } else {
            int topCol = ColorUtils.blendARGB(windowBg, accent, isDark ? 0.14f : 0.11f);
            int botCol = ColorUtils.blendARGB(windowBg, accent, isDark ? 0.06f : 0.05f);
            if (cardPaint.getShader() == null || lastGradTopColor != topCol || lastGradBottomColor != botCol || lastGradHeight != cardRect.height()) {
                lastGradTopColor = topCol;
                lastGradBottomColor = botCol;
                lastGradHeight = cardRect.height();
                cardPaint.setShader(new LinearGradient(
                        cardRect.left, cardRect.top,
                        cardRect.right, cardRect.bottom,
                        topCol, botCol, Shader.TileMode.CLAMP
                ));
            }
            canvas.drawRect(cardRect, cardPaint);
        }

        // 2. Date pill ("Сегодня") at top center
        String dateStr = "Сегодня";
        float dateW = dateTextPaint.measureText(dateStr);
        float pillW = dateW + dp(20);
        float pillH = dp(22);
        float pillTop = cardRect.top + dp(12);
        dateRect.set(cardRect.centerX() - pillW / 2f, pillTop, cardRect.centerX() + pillW / 2f, pillTop + pillH);
        datePillPaint.setColor(isDark ? 0x66000000 : 0x30000000);
        canvas.drawRoundRect(dateRect, pillH / 2f, pillH / 2f, datePillPaint);
        dateTextPaint.setColor(0xFFFFFFFF);
        float dateBase = dateRect.centerY() - (dateTextPaint.ascent() + dateTextPaint.descent()) / 2f;
        canvas.drawText(dateStr, dateRect.centerX() - dateW / 2f, dateBase, dateTextPaint);

        // Configure paints with live colors & incoming/outgoing fonts
        final int inTextColor = Theme.getColor(Theme.key_chat_messageTextIn);
        final int outTextColor = Theme.getColor(Theme.key_chat_messageTextOut);
        inTextPaint.setColor(inTextColor);
        outTextPaint.setColor(outTextColor);
        inTextPaint.setTypeface(KiwigramThemeConfig.getMessageTypeface(false));
        outTextPaint.setTypeface(KiwigramThemeConfig.getMessageTypeface(true));

        final int maxTextWidth = Math.max(dp(120), (int) cardRect.width() - dp(86));

        // Sync bubble corner radius with live setting before drawing
        final int curRadiusDp = KiwigramThemeConfig.getMessageBubbleRadiusDp();
        if (lastBubbleRadiusDp != curRadiusDp) {
            lastBubbleRadiusDp = curRadiusDp;
            inDrawable.forceInvalidatePath = true;
            outDrawable.forceInvalidatePath = true;
        }

        // 3. Incoming bubble (real MessageDrawable)
        String inMsg = "Я ем киви\uD83E\uDD5D";
        String inTime = "12:40";
        StaticLayout inLayout = buildLayout(inMsg, inTextPaint, maxTextWidth);
        float inTextW = maxLineWidth(inLayout);
        float inTimeW = timePaint.measureText(inTime);
        float inLastLineW = inLayout.getLineCount() > 0 ? inLayout.getLineWidth(inLayout.getLineCount() - 1) : inTextW;
        boolean inTimeSameLine = (inLastLineW + dp(10) + inTimeW) <= maxTextWidth;
        float inContentW = inTimeSameLine
                ? Math.max(inTextW, inLastLineW + dp(10) + inTimeW)
                : Math.max(inTextW, inTimeW);
        int inContentH = inLayout.getHeight() + (inTimeSameLine ? 0 : dp(15));

        // MessageDrawable reserves 8dp on tail side (left) and 2dp on opposite side (right)
        int inLeft = (int) cardRect.left + dp(10);
        int inTop = (int) dateRect.bottom + dp(12);
        int inBubbleW = (int) Math.ceil(inContentW) + dp(8 + 2 + 24);
        int inBubbleH = inContentH + dp(18);
        inBubbleW = Math.min(inBubbleW, (int) cardRect.width() - dp(28));

        inDrawable.setTop(inTop, (int) cardRect.width(), (int) cardRect.height(), false, false);
        inDrawable.setBounds(inLeft, inTop, inLeft + inBubbleW, inTop + inBubbleH);
        inDrawable.draw(canvas);

        canvas.save();
        canvas.translate(inLeft + dp(8 + 12), inTop + dp(9));
        inLayout.draw(canvas);
        canvas.restore();

        timePaint.setColor(ColorUtils.setAlphaComponent(inTextColor, 165));
        float inTimeX = inLeft + inBubbleW - dp(2 + 11) - inTimeW;
        float inTimeY = inTop + inBubbleH - dp(8);
        canvas.drawText(inTime, inTimeX, inTimeY, timePaint);

        // 4. Outgoing bubble (real MessageDrawable + real double checkmarks)
        String outMsg = "Круто, это мой любимый фрукт!";
        String outTime = "12:41";
        StaticLayout outLayout = buildLayout(outMsg, outTextPaint, maxTextWidth);
        float outTextW = maxLineWidth(outLayout);
        float outTimeW = timePaint.measureText(outTime);
        float checksW = (checkDrawable != null ? dp(17) : 0);
        float outMetaW = outTimeW + checksW;
        float outLastLineW = outLayout.getLineCount() > 0 ? outLayout.getLineWidth(outLayout.getLineCount() - 1) : outTextW;
        boolean outTimeSameLine = (outLastLineW + dp(10) + outMetaW) <= maxTextWidth;
        float outContentW = outTimeSameLine
                ? Math.max(outTextW, outLastLineW + dp(10) + outMetaW)
                : Math.max(outTextW, outMetaW);
        int outContentH = outLayout.getHeight() + (outTimeSameLine ? 0 : dp(15));

        // MessageDrawable reserves 2dp on left and 8dp on tail side (right)
        int outBubbleW = (int) Math.ceil(outContentW) + dp(8 + 2 + 24);
        outBubbleW = Math.min(outBubbleW, (int) cardRect.width() - dp(28));
        int outBubbleH = outContentH + dp(18);
        int outRight = (int) cardRect.right - dp(10);
        int outLeft = outRight - outBubbleW;
        int outTop = inTop + inBubbleH + dp(8);

        outDrawable.setTop(outTop, (int) cardRect.width(), (int) cardRect.height(), false, false);
        outDrawable.setBounds(outLeft, outTop, outRight, outTop + outBubbleH);
        outDrawable.draw(canvas);

        canvas.save();
        canvas.translate(outLeft + dp(2 + 12), outTop + dp(9));
        outLayout.draw(canvas);
        canvas.restore();

        int outMetaColor = ColorUtils.setAlphaComponent(outTextColor, 180);
        timePaint.setColor(outMetaColor);
        float outTimeX = outRight - dp(8 + 10) - outMetaW;
        float outTimeY = outTop + outBubbleH - dp(8);
        canvas.drawText(outTime, outTimeX, outTimeY, timePaint);

        if (checkDrawable != null) {
            PorterDuffColorFilter cf = new PorterDuffColorFilter(outMetaColor, PorterDuff.Mode.SRC_IN);
            int cx = (int) (outTimeX + outTimeW + dp(2));
            int cy = (int) (outTimeY - dp(10.5f));
            int cw = dp(13);
            int ch = dp(13);
            checkDrawable.setColorFilter(cf);
            checkDrawable.setBounds(cx, cy, cx + cw, cy + ch);
            checkDrawable.draw(canvas);
            if (halfCheckDrawable != null) {
                halfCheckDrawable.setColorFilter(cf);
                halfCheckDrawable.setBounds(cx + dp(4), cy, cx + dp(4) + cw, cy + ch);
                halfCheckDrawable.draw(canvas);
            }
        }

        canvas.restore();

        // Crisp Material 3 card outline
        borderPaint.setColor(isDark ? 0x22FFFFFF : 0x18000000);
        canvas.drawRoundRect(cardRect, cardR, cardR, borderPaint);
    }

    private static StaticLayout buildLayout(String text, TextPaint paint, int maxWidth) {
        float measured = paint.measureText(text);
        int width = Math.max(dp(24), Math.min(maxWidth, (int) Math.ceil(measured) + dp(2)));
        return StaticLayout.Builder.obtain(text, 0, text.length(), paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.0f)
                .setIncludePad(false)
                .build();
    }

    private static float maxLineWidth(StaticLayout layout) {
        float max = 0f;
        for (int i = 0; i < layout.getLineCount(); i++) {
            float lw = layout.getLineWidth(i);
            if (lw > max) max = lw;
        }
        return max;
    }
}
