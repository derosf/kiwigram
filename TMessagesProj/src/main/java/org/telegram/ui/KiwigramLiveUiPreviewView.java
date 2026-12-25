package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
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
 * Authentic live Telegram/Kiwigram mini-screen preview inside "Внешний вид" (#24).
 * Renders a realistic Telegram chat header, chat bubbles with tails/time/read checks,
 * input capsule, and bottom navigation pill that update live with theme settings.
 */
public class KiwigramLiveUiPreviewView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint timePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF frameRect = new RectF();
    private final RectF tmpRect = new RectF();
    private final RectF avatarRect = new RectF();
    private final Path clipPath = new Path();
    private final Path avatarPath = new Path();
    private final Path tailPath = new Path();

    public KiwigramLiveUiPreviewView(Context context) {
        super(context);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void refresh() {
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(
                MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(dp(236), MeasureSpec.EXACTLY)
        );
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        final int w = getMeasuredWidth();
        final int h = getMeasuredHeight();
        if (w <= 0 || h <= 0) return;

        final boolean isDark = Theme.isCurrentThemeDark();
        final int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        final int surface = Theme.getColor(Theme.key_windowBackgroundWhite);
        final int textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        final int textSecondary = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);
        final int inBubble = Theme.getColor(Theme.key_chat_inBubble);
        final int outBubble = Theme.getColor(Theme.key_chat_outBubble);
        final int inText = Theme.getColor(Theme.key_chat_messageTextIn);
        final int outText = Theme.getColor(Theme.key_chat_messageTextOut);
        final int outTime = Theme.getColor(Theme.key_chat_outTimeText);
        final int inTime = Theme.getColor(Theme.key_chat_inTimeText);
        final int checkColor = Theme.getColor(Theme.key_chat_outSentCheck);

        final float frameR = dp(Math.max(12, Math.min(28, KiwigramFeaturesConfig.getGlobalCornerRadiusDp())));
        final float bubbleR = dp(Math.max(6, Math.min(18, org.telegram.messenger.SharedConfig.bubbleRadius)));
        final boolean hideTail = KiwigramThemeConfig.isHideMessageTail();
        final int shape = KiwigramThemeConfig.getAvatarShape();
        final boolean centerTitle = KiwigramThemeConfig.isCenterTitle();
        final Typeface boldTf = KiwigramFeaturesConfig.getGlobalUiTypeface(true);
        final Typeface regularTf = KiwigramFeaturesConfig.getGlobalUiTypeface(false);

        frameRect.set(dp(16), dp(6), w - dp(16), h - dp(8));

        // Subtle outer elevation border
        clipPath.rewind();
        clipPath.addRoundRect(frameRect, frameR, frameR, Path.Direction.CW);

        canvas.save();
        canvas.clipPath(clipPath);

        // 1. Realistic Telegram chat wallpaper gradient
        int wpTop = isDark
                ? ColorUtils.blendARGB(0xFF0E1621, accent, 0.14f)
                : ColorUtils.blendARGB(0xFFD5E6D3, accent, 0.18f);
        int wpBot = isDark
                ? ColorUtils.blendARGB(0xFF15202E, accent, 0.08f)
                : ColorUtils.blendARGB(0xFFE5EFDF, accent, 0.10f);
        paint.setShader(new LinearGradient(frameRect.left, frameRect.top, frameRect.right, frameRect.bottom, wpTop, wpBot, Shader.TileMode.CLAMP));
        canvas.drawRect(frameRect, paint);
        paint.setShader(null);

        // 2. Authentic Telegram Top ActionBar
        float headerH = dp(46);
        float headerBot = frameRect.top + headerH;
        paint.setColor(surface);
        canvas.drawRect(frameRect.left, frameRect.top, frameRect.right, headerBot, paint);

        // Subtle header divider (respects "Убрать разделители")
        if (!KiwigramThemeConfig.isHideDividers()) {
            paint.setColor(isDark ? 0x1FFFFFFF : 0x14000000);
            canvas.drawRect(frameRect.left, headerBot - dp(0.75f), frameRect.right, headerBot, paint);
        }

        // Back arrow (←)
        float backCx = frameRect.left + dp(18);
        float headerCy = frameRect.top + headerH / 2f;
        strokePaint.setColor(textPrimary);
        strokePaint.setStrokeWidth(dp(1.8f));
        canvas.drawLine(backCx - dp(4), headerCy, backCx + dp(5), headerCy, strokePaint);
        canvas.drawLine(backCx - dp(4), headerCy, backCx + dp(0.5f), headerCy - dp(4.5f), strokePaint);
        canvas.drawLine(backCx - dp(4), headerCy, backCx + dp(0.5f), headerCy + dp(4.5f), strokePaint);

        // Avatar with user's selected shape
        float avSize = dp(30);
        float avLeft = frameRect.left + dp(34);
        float avTop = headerCy - avSize / 2f;
        avatarRect.set(avLeft, avTop, avLeft + avSize, avTop + avSize);
        paint.setShader(new LinearGradient(avatarRect.left, avatarRect.top, avatarRect.right, avatarRect.bottom,
                ColorUtils.blendARGB(accent, 0xFFFFFFFF, 0.18f), accent, Shader.TileMode.CLAMP));
        KiwigramAvatarShape.buildPath(avatarPath, avatarRect, shape);
        canvas.drawPath(avatarPath, paint);
        paint.setShader(null);

        textPaint.setTypeface(boldTf != null ? boldTf : AndroidUtilities.bold());
        textPaint.setTextSize(dp(11.5f));
        textPaint.setColor(0xFFFFFFFF);
        float initW = textPaint.measureText("K");
        canvas.drawText("K", avatarRect.centerX() - initW / 2f, avatarRect.centerY() + dp(4), textPaint);

        // Contact Name + Online status
        textPaint.setTextSize(dp(13.5f));
        textPaint.setColor(textPrimary);
        subPaint.setTypeface(regularTf);
        subPaint.setTextSize(dp(10.5f));
        subPaint.setColor(accent);
        if (centerTitle) {
            float nw = textPaint.measureText("Kiwigram");
            float sw = subPaint.measureText("в сети");
            canvas.drawText("Kiwigram", frameRect.centerX() - nw / 2f, frameRect.top + dp(20), textPaint);
            canvas.drawText("в сети", frameRect.centerX() - sw / 2f, frameRect.top + dp(34), subPaint);
        } else {
            float tx = avLeft + avSize + dp(9);
            canvas.drawText("Kiwigram", tx, frameRect.top + dp(20), textPaint);
            canvas.drawText("в сети", tx, frameRect.top + dp(34), subPaint);
        }

        // 3-dot overflow menu icon on right
        float dotX = frameRect.right - dp(16);
        paint.setColor(textSecondary);
        canvas.drawCircle(dotX, headerCy - dp(4.5f), dp(1.3f), paint);
        canvas.drawCircle(dotX, headerCy, dp(1.3f), paint);
        canvas.drawCircle(dotX, headerCy + dp(4.5f), dp(1.3f), paint);

        // 3. Incoming Telegram Message Bubble
        float msgAreaLeft = frameRect.left + dp(12);
        float msgAreaRight = frameRect.right - dp(12);
        float inTop = headerBot + dp(12);
        String inStr = "Привет! Как тебе новый дизайн?";
        textPaint.setTypeface(regularTf);
        textPaint.setTextSize(dp(12.5f));
        timePaint.setTypeface(regularTf);
        timePaint.setTextSize(dp(9.5f));

        float inTextW = textPaint.measureText(inStr);
        float inTimeW = timePaint.measureText("21:41");
        float inW = Math.min(msgAreaRight - msgAreaLeft - dp(24), inTextW + inTimeW + dp(26));
        float inH = dp(33);
        tmpRect.set(msgAreaLeft + dp(4), inTop, msgAreaLeft + dp(4) + inW, inTop + inH);
        paint.setColor(inBubble);
        canvas.drawRoundRect(tmpRect, bubbleR, bubbleR, paint);
        if (!hideTail) {
            tailPath.rewind();
            tailPath.moveTo(tmpRect.left + dp(3), tmpRect.bottom - dp(9));
            tailPath.quadTo(tmpRect.left + dp(1), tmpRect.bottom, tmpRect.left - dp(5), tmpRect.bottom);
            tailPath.quadTo(tmpRect.left + dp(5), tmpRect.bottom, tmpRect.left + dp(12), tmpRect.bottom - dp(2));
            tailPath.close();
            canvas.drawPath(tailPath, paint);
        }
        textPaint.setColor(inText);
        canvas.drawText(inStr, tmpRect.left + dp(10), tmpRect.top + dp(20.5f), textPaint);
        timePaint.setColor(inTime);
        canvas.drawText("21:41", tmpRect.right - inTimeW - dp(8), tmpRect.bottom - dp(7), timePaint);

        // 4. Outgoing Telegram Message Bubble (with real double checkmarks)
        float outTop = tmpRect.bottom + dp(8);
        String outStr = "Выглядит как настоящий Telegram!";
        float outTextW = textPaint.measureText(outStr);
        float outTimeW = timePaint.measureText("21:42");
        float outW = Math.min(msgAreaRight - msgAreaLeft - dp(20), outTextW + outTimeW + dp(38));
        float outH = dp(33);
        tmpRect.set(msgAreaRight - dp(4) - outW, outTop, msgAreaRight - dp(4), outTop + outH);
        paint.setColor(outBubble);
        canvas.drawRoundRect(tmpRect, bubbleR, bubbleR, paint);
        if (!hideTail) {
            tailPath.rewind();
            tailPath.moveTo(tmpRect.right - dp(3), tmpRect.bottom - dp(9));
            tailPath.quadTo(tmpRect.right - dp(1), tmpRect.bottom, tmpRect.right + dp(5), tmpRect.bottom);
            tailPath.quadTo(tmpRect.right - dp(5), tmpRect.bottom, tmpRect.right - dp(12), tmpRect.bottom - dp(2));
            tailPath.close();
            canvas.drawPath(tailPath, paint);
        }
        textPaint.setColor(outText);
        canvas.drawText(outStr, tmpRect.left + dp(10), tmpRect.top + dp(20.5f), textPaint);
        timePaint.setColor(outTime);
        canvas.drawText("21:42", tmpRect.right - outTimeW - dp(20), tmpRect.bottom - dp(7), timePaint);

        // Double checkmarks (✓✓)
        float ckX = tmpRect.right - dp(15);
        float ckY = tmpRect.bottom - dp(10.5f);
        strokePaint.setColor(checkColor);
        strokePaint.setStrokeWidth(dp(1.25f));
        canvas.drawLine(ckX, ckY, ckX + dp(2.3f), ckY + dp(2.4f), strokePaint);
        canvas.drawLine(ckX + dp(2.3f), ckY + dp(2.4f), ckX + dp(6.2f), ckY - dp(2.2f), strokePaint);
        canvas.drawLine(ckX + dp(3.6f), ckY + dp(0.6f), ckX + dp(5.2f), ckY + dp(2.4f), strokePaint);
        canvas.drawLine(ckX + dp(5.2f), ckY + dp(2.4f), ckX + dp(9.1f), ckY - dp(2.2f), strokePaint);

        // 5. Realistic Bottom Navigation Bar Pill (Chats / Contacts / Settings)
        float barH = dp(40);
        float barBot = frameRect.bottom - dp(10);
        float barTop = barBot - barH;
        float barR = Math.min(barH / 2f, dp(KiwigramThemeConfig.getBottomBarRadiusDp() * 0.72f));
        tmpRect.set(frameRect.left + dp(14), barTop, frameRect.right - dp(14), barBot);
        paint.setColor(Theme.getColor(Theme.key_glass_targetMainTabs));
        canvas.drawRoundRect(tmpRect, barR, barR, paint);
        strokePaint.setStrokeWidth(dp(0.8f));
        strokePaint.setColor(isDark ? 0x24FFFFFF : 0x16000000);
        canvas.drawRoundRect(tmpRect, barR, barR, strokePaint);

        float segW = tmpRect.width() / 3f;
        // Active pill under "Чаты"
        RectF pill = new RectF(tmpRect.left + dp(4), tmpRect.top + dp(4), tmpRect.left + segW - dp(2), tmpRect.bottom - dp(4));
        paint.setColor(ColorUtils.setAlphaComponent(accent, isDark ? 82 : 48));
        canvas.drawRoundRect(pill, barR, barR, paint);

        String[] tabNames = new String[]{"Чаты", "Контакты", "Настройки"};
        subPaint.setTextSize(dp(9.5f));
        for (int i = 0; i < 3; i++) {
            float cx = tmpRect.left + segW * i + segW / 2f;
            float iconCy = tmpRect.top + dp(14.5f);
            boolean active = (i == 0);
            int col = active ? accent : textSecondary;
            drawMiniTabIcon(canvas, i, cx, iconCy, col);
            subPaint.setTypeface(active ? (boldTf != null ? boldTf : AndroidUtilities.bold()) : regularTf);
            subPaint.setColor(col);
            float tw = subPaint.measureText(tabNames[i]);
            canvas.drawText(tabNames[i], cx - tw / 2f, tmpRect.bottom - dp(7.5f), subPaint);
        }

        canvas.restore();

        // Crisp outer card stroke
        strokePaint.setStrokeWidth(dp(1f));
        strokePaint.setColor(isDark ? 0x26FFFFFF : 0x18000000);
        canvas.drawRoundRect(frameRect, frameR, frameR, strokePaint);
    }

    private void drawMiniTabIcon(Canvas canvas, int idx, float cx, float cy, int color) {
        paint.setColor(color);
        strokePaint.setColor(color);
        strokePaint.setStrokeWidth(dp(1.4f));
        if (idx == 0) {
            // Chat bubble icon
            RectF b = new RectF(cx - dp(6.5f), cy - dp(4.8f), cx + dp(6.5f), cy + dp(3.8f));
            canvas.drawRoundRect(b, dp(3.2f), dp(3.2f), paint);
            canvas.drawCircle(cx - dp(4f), cy + dp(4.4f), dp(1.5f), paint);
        } else if (idx == 1) {
            // Contacts person icon
            canvas.drawCircle(cx, cy - dp(2.6f), dp(2.6f), strokePaint);
            RectF arc = new RectF(cx - dp(5.5f), cy + dp(0.6f), cx + dp(5.5f), cy + dp(7.5f));
            canvas.drawArc(arc, 185, 170, false, strokePaint);
        } else {
            // Settings gear circle
            canvas.drawCircle(cx, cy, dp(4.2f), strokePaint);
            canvas.drawCircle(cx, cy, dp(1.5f), paint);
        }
    }
}
