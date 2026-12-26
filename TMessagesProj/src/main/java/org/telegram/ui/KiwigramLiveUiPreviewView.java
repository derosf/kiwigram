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
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.KiwigramAvatarShape;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.MessageDrawable;
import org.telegram.ui.ActionBar.Theme;

/**
 * Real-engine Kiwigram UI live preview using Telegram's genuine drawables & renderer:
 * - Real cached chat wallpaper ({@link Theme#getCachedWallpaper()})
 * - Real {@link MessageDrawable} bubbles (authentic Bézier tails, radius, shadows)
 * - Real system vector icons (back arrow, overflow, checkmarks, tab bar icons)
 * - Real avatar shape ({@link KiwigramAvatarShape}) and Material 3 bottom navigation bar
 */
public class KiwigramLiveUiPreviewView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint titlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint subPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint inTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint outTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint timePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint tabTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);

    private final RectF cardRect = new RectF();
    private final RectF tmpRect = new RectF();
    private final RectF avatarRect = new RectF();
    private final Path cardClipPath = new Path();
    private final Path avatarPath = new Path();

    private final MessageDrawable inDrawable;
    private final MessageDrawable outDrawable;

    private Drawable backDrawable;
    private Drawable moreDrawable;
    private Drawable checkDrawable;
    private Drawable halfCheckDrawable;
    private Drawable tabChatsIcon;
    private Drawable tabContactsIcon;
    private Drawable tabSettingsIcon;

    private int lastBubbleRadiusDp = -1;

    public KiwigramLiveUiPreviewView(Context context) {
        super(context);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dp(1));

        titlePaint.setTextSize(dp(14f));
        subPaint.setTextSize(dp(11f));
        inTextPaint.setTextSize(dp(14f));
        outTextPaint.setTextSize(dp(14f));
        timePaint.setTextSize(dp(10.5f));
        tabTextPaint.setTextSize(dp(10.5f));

        inDrawable = new MessageDrawable(MessageDrawable.TYPE_TEXT, false, false);
        outDrawable = new MessageDrawable(MessageDrawable.TYPE_TEXT, true, false);

        backDrawable = loadMutated(context, R.drawable.ic_ab_back);
        moreDrawable = loadMutated(context, R.drawable.ic_ab_other);
        checkDrawable = loadMutated(context, R.drawable.msg_check_s);
        halfCheckDrawable = loadMutated(context, R.drawable.msg_halfcheck);
        tabChatsIcon = loadMutated(context, R.drawable.gchat_tab_chat_outline);
        tabContactsIcon = loadMutated(context, R.drawable.gchat_tab_contacts_outline);
        tabSettingsIcon = loadMutated(context, R.drawable.gchat_tab_settings_filled);
    }

    private static Drawable loadMutated(Context ctx, int resId) {
        try {
            Drawable d = ContextCompat.getDrawable(ctx, resId);
            return d != null ? d.mutate() : null;
        } catch (Throwable ignored) {
            return null;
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
                MeasureSpec.makeMeasureSpec(dp(258), MeasureSpec.EXACTLY)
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
        final int windowBg = Theme.getColor(Theme.key_windowBackgroundGray);
        final int textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        final int textSecondary = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);
        final int inTextColor = Theme.getColor(Theme.key_chat_messageTextIn);
        final int outTextColor = Theme.getColor(Theme.key_chat_messageTextOut);

        final float cardR = dp(Math.max(10, Math.min(28, KiwigramFeaturesConfig.getGlobalCornerRadiusDp())));
        final int shape = KiwigramThemeConfig.getAvatarShape();
        final boolean centerTitle = KiwigramThemeConfig.isCenterTitle();
        final Typeface boldTf = KiwigramFeaturesConfig.getGlobalUiTypeface(true);
        final Typeface regTf = KiwigramFeaturesConfig.getGlobalUiTypeface(false);

        cardRect.set(dp(16), dp(6), w - dp(16), h - dp(8));

        canvas.save();
        cardClipPath.rewind();
        cardClipPath.addRoundRect(cardRect, cardR, cardR, Path.Direction.CW);
        canvas.clipPath(cardClipPath);

        // 1. Real Telegram chat wallpaper
        Drawable wallpaper = Theme.getCachedWallpaper();
        if (wallpaper != null && !(wallpaper instanceof android.graphics.drawable.ColorDrawable)) {
            wallpaper.setBounds((int) cardRect.left, (int) cardRect.top, (int) cardRect.right, (int) cardRect.bottom);
            wallpaper.draw(canvas);
            paint.setShader(null);
            paint.setColor(isDark ? 0x30000000 : 0x16FFFFFF);
            canvas.drawRect(cardRect, paint);
        } else {
            int topCol = ColorUtils.blendARGB(windowBg, accent, isDark ? 0.14f : 0.10f);
            int botCol = ColorUtils.blendARGB(windowBg, accent, isDark ? 0.06f : 0.04f);
            paint.setShader(new LinearGradient(cardRect.left, cardRect.top, cardRect.right, cardRect.bottom, topCol, botCol, Shader.TileMode.CLAMP));
            canvas.drawRect(cardRect, paint);
            paint.setShader(null);
        }

        // 2. Real Telegram ActionBar header
        final float headerH = dp(48);
        final float headerBot = cardRect.top + headerH;
        paint.setColor(surface);
        canvas.drawRect(cardRect.left, cardRect.top, cardRect.right, headerBot, paint);
        if (!KiwigramThemeConfig.isHideDividers()) {
            paint.setColor(Theme.getColor(Theme.key_divider));
            canvas.drawRect(cardRect.left, headerBot - 1, cardRect.right, headerBot, paint);
        }

        final float headerCy = cardRect.top + headerH / 2f;
        if (backDrawable != null) {
            backDrawable.setColorFilter(new PorterDuffColorFilter(textPrimary, PorterDuff.Mode.SRC_IN));
            int sz = dp(20);
            int bx = (int) (cardRect.left + dp(12));
            int by = (int) (headerCy - sz / 2f);
            backDrawable.setBounds(bx, by, bx + sz, by + sz);
            backDrawable.draw(canvas);
        }
        if (moreDrawable != null) {
            moreDrawable.setColorFilter(new PorterDuffColorFilter(textSecondary, PorterDuff.Mode.SRC_IN));
            int sz = dp(20);
            int mx = (int) (cardRect.right - dp(12) - sz);
            int my = (int) (headerCy - sz / 2f);
            moreDrawable.setBounds(mx, my, mx + sz, my + sz);
            moreDrawable.draw(canvas);
        }

        // Avatar with live shape
        float avSize = dp(32);
        float avLeft = cardRect.left + dp(40);
        float avTop = headerCy - avSize / 2f;
        avatarRect.set(avLeft, avTop, avLeft + avSize, avTop + avSize);
        paint.setShader(new LinearGradient(avatarRect.left, avatarRect.top, avatarRect.right, avatarRect.bottom,
                ColorUtils.blendARGB(accent, 0xFFFFFFFF, 0.22f), accent, Shader.TileMode.CLAMP));
        KiwigramAvatarShape.buildPath(avatarPath, avatarRect, shape);
        canvas.drawPath(avatarPath, paint);
        paint.setShader(null);

        titlePaint.setTypeface(boldTf != null ? boldTf : AndroidUtilities.bold());
        titlePaint.setColor(0xFFFFFFFF);
        titlePaint.setTextSize(dp(13));
        float kw = titlePaint.measureText("K");
        canvas.drawText("K", avatarRect.centerX() - kw / 2f, avatarRect.centerY() + dp(4.5f), titlePaint);

        titlePaint.setColor(textPrimary);
        titlePaint.setTextSize(dp(14));
        subPaint.setTypeface(regTf);
        subPaint.setColor(accent);
        if (centerTitle) {
            float nw = titlePaint.measureText("Kiwigram");
            float sw = subPaint.measureText("в сети");
            canvas.drawText("Kiwigram", cardRect.centerX() - nw / 2f, cardRect.top + dp(21), titlePaint);
            canvas.drawText("в сети", cardRect.centerX() - sw / 2f, cardRect.top + dp(36), subPaint);
        } else {
            float tx = avLeft + avSize + dp(10);
            canvas.drawText("Kiwigram", tx, cardRect.top + dp(21), titlePaint);
            canvas.drawText("в сети", tx, cardRect.top + dp(36), subPaint);
        }

        // 3. Real Telegram MessageDrawable bubbles
        final int curRadiusDp = KiwigramThemeConfig.getMessageBubbleRadiusDp();
        if (lastBubbleRadiusDp != curRadiusDp) {
            lastBubbleRadiusDp = curRadiusDp;
            inDrawable.forceInvalidatePath = true;
            outDrawable.forceInvalidatePath = true;
        }
        inTextPaint.setColor(inTextColor);
        outTextPaint.setColor(outTextColor);
        inTextPaint.setTypeface(KiwigramThemeConfig.getMessageTypeface(false));
        outTextPaint.setTypeface(KiwigramThemeConfig.getMessageTypeface(true));
        timePaint.setTypeface(regTf);

        final int maxTextW = Math.max(dp(110), (int) cardRect.width() - dp(96));

        // Incoming bubble
        String inMsg = "Привет! Как тебе Kiwigram?";
        String inTime = "12:40";
        StaticLayout inLayout = buildLayout(inMsg, inTextPaint, maxTextW);
        float inTextW = maxLineWidth(inLayout);
        float inTimeW = timePaint.measureText(inTime);
        float inLastW = inLayout.getLineCount() > 0 ? inLayout.getLineWidth(inLayout.getLineCount() - 1) : inTextW;
        boolean inSameLine = (inLastW + dp(8) + inTimeW) <= maxTextW;
        float inContentW = inSameLine ? Math.max(inTextW, inLastW + dp(8) + inTimeW) : Math.max(inTextW, inTimeW);
        int inContentH = inLayout.getHeight() + (inSameLine ? 0 : dp(13));

        int inLeft = (int) cardRect.left + dp(10);
        int inTop = (int) headerBot + dp(12);
        int inBubbleW = Math.min((int) Math.ceil(inContentW) + dp(8 + 2 + 22), (int) cardRect.width() - dp(32));
        int inBubbleH = inContentH + dp(16);

        inDrawable.setTop(inTop, (int) cardRect.width(), (int) cardRect.height(), false, false);
        inDrawable.setBounds(inLeft, inTop, inLeft + inBubbleW, inTop + inBubbleH);
        inDrawable.draw(canvas);

        canvas.save();
        canvas.translate(inLeft + dp(8 + 11), inTop + dp(8));
        inLayout.draw(canvas);
        canvas.restore();

        timePaint.setColor(ColorUtils.setAlphaComponent(inTextColor, 165));
        canvas.drawText(inTime, inLeft + inBubbleW - dp(2 + 10) - inTimeW, inTop + inBubbleH - dp(7), timePaint);

        // Outgoing bubble
        String outMsg = "Нативный дизайн Telegram!";
        String outTime = "12:41";
        StaticLayout outLayout = buildLayout(outMsg, outTextPaint, maxTextW);
        float outTextW = maxLineWidth(outLayout);
        float outTimeW = timePaint.measureText(outTime);
        float checksW = checkDrawable != null ? dp(16) : 0;
        float outMetaW = outTimeW + checksW;
        float outLastW = outLayout.getLineCount() > 0 ? outLayout.getLineWidth(outLayout.getLineCount() - 1) : outTextW;
        boolean outSameLine = (outLastW + dp(8) + outMetaW) <= maxTextW;
        float outContentW = outSameLine ? Math.max(outTextW, outLastW + dp(8) + outMetaW) : Math.max(outTextW, outMetaW);
        int outContentH = outLayout.getHeight() + (outSameLine ? 0 : dp(13));

        int outBubbleW = Math.min((int) Math.ceil(outContentW) + dp(8 + 2 + 22), (int) cardRect.width() - dp(32));
        int outBubbleH = outContentH + dp(16);
        int outRight = (int) cardRect.right - dp(10);
        int outLeft = outRight - outBubbleW;
        int outTop = inTop + inBubbleH + dp(8);

        outDrawable.setTop(outTop, (int) cardRect.width(), (int) cardRect.height(), false, false);
        outDrawable.setBounds(outLeft, outTop, outRight, outTop + outBubbleH);
        outDrawable.draw(canvas);

        canvas.save();
        canvas.translate(outLeft + dp(2 + 11), outTop + dp(8));
        outLayout.draw(canvas);
        canvas.restore();

        int outMetaColor = ColorUtils.setAlphaComponent(outTextColor, 180);
        timePaint.setColor(outMetaColor);
        float outTimeX = outRight - dp(8 + 9) - outMetaW;
        float outTimeY = outTop + outBubbleH - dp(7);
        canvas.drawText(outTime, outTimeX, outTimeY, timePaint);

        if (checkDrawable != null) {
            PorterDuffColorFilter cf = new PorterDuffColorFilter(outMetaColor, PorterDuff.Mode.SRC_IN);
            int cx = (int) (outTimeX + outTimeW + dp(2));
            int cy = (int) (outTimeY - dp(10));
            int csz = dp(12);
            checkDrawable.setColorFilter(cf);
            checkDrawable.setBounds(cx, cy, cx + csz, cy + csz);
            checkDrawable.draw(canvas);
            if (halfCheckDrawable != null) {
                halfCheckDrawable.setColorFilter(cf);
                halfCheckDrawable.setBounds(cx + dp(3.8f), cy, cx + dp(3.8f) + csz, cy + csz);
                halfCheckDrawable.draw(canvas);
            }
        }

        // 4. Real Material 3 Bottom Navigation Bar (matching sample #3: pill around active icon + label below)
        float barH = dp(52);
        float barTop = cardRect.bottom - barH;
        paint.setColor(Theme.getColor(Theme.key_glass_targetMainTabs));
        canvas.drawRect(cardRect.left, barTop, cardRect.right, cardRect.bottom, paint);

        final int tabSelected = Theme.getColor(Theme.key_glass_tabSelected);
        final int tabUnselected = Theme.getColor(Theme.key_glass_tabUnselected);
        final float segW = cardRect.width() / 3f;
        final String[] tabLabels = new String[]{"Чаты", "Контакты", "Настройки"};
        final Drawable[] tabIcons = new Drawable[]{tabChatsIcon, tabContactsIcon, tabSettingsIcon};

        for (int i = 0; i < 3; i++) {
            float cx = cardRect.left + segW * i + segW / 2f;
            boolean active = (i == 2);
            float pillTop = barTop + dp(5);
            float pillH = dp(26);
            if (active) {
                float pillW = dp(52);
                tmpRect.set(cx - pillW / 2f, pillTop, cx + pillW / 2f, pillTop + pillH);
                paint.setColor(Theme.multAlpha(tabSelected, isDark ? 0.26f : 0.18f));
                canvas.drawRoundRect(tmpRect, pillH / 2f, pillH / 2f, paint);
            }
            Drawable icon = tabIcons[i];
            if (icon != null) {
                int isz = dp(19);
                int ix = (int) (cx - isz / 2f);
                int iy = (int) (pillTop + (pillH - isz) / 2f);
                icon.setColorFilter(new PorterDuffColorFilter(active ? tabSelected : tabUnselected, PorterDuff.Mode.SRC_IN));
                icon.setBounds(ix, iy, ix + isz, iy + isz);
                icon.draw(canvas);
            }
            tabTextPaint.setTypeface(active ? (boldTf != null ? boldTf : AndroidUtilities.bold()) : regTf);
            tabTextPaint.setColor(active ? tabSelected : tabUnselected);
            float tw = tabTextPaint.measureText(tabLabels[i]);
            canvas.drawText(tabLabels[i], cx - tw / 2f, cardRect.bottom - dp(7), tabTextPaint);
        }

        canvas.restore();

        borderPaint.setColor(isDark ? 0x24FFFFFF : 0x16000000);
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
