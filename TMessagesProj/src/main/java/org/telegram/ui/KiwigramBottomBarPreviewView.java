package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;

import java.util.ArrayList;

/**
 * Elegant Material 3 live interactive preview of Kiwigram's bottom navigation bar.
 * Reflects custom colors, corner radius, transparency, hidden labels, and visible tabs in real time.
 */
public class KiwigramBottomBarPreviewView extends View {

    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint decorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint avatarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint labelPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF cardRect = new RectF();
    private final RectF barRect = new RectF();
    private final RectF pillRect = new RectF();
    private final RectF tmpRect = new RectF();

    private int selectedIndex = 0;

    private static class TabItem {
        final String label;
        final int outlineRes;
        final int filledRes;
        final boolean isProfile;

        TabItem(String label, int outlineRes, int filledRes, boolean isProfile) {
            this.label = label;
            this.outlineRes = outlineRes;
            this.filledRes = filledRes;
            this.isProfile = isProfile;
        }
    }

    private final ArrayList<TabItem> visibleTabs = new ArrayList<>();

    public KiwigramBottomBarPreviewView(Context context) {
        super(context);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dp(1));
        barStrokePaint.setStyle(Paint.Style.STROKE);
        barStrokePaint.setStrokeWidth(dp(0.7f));
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTypeface(AndroidUtilities.bold());
        labelPaint.setTextSize(dp(11));
        refresh();
    }

    public void refresh() {
        visibleTabs.clear();
        visibleTabs.add(new TabItem("Чаты", R.drawable.gchat_tab_chat_outline, R.drawable.gchat_tab_chat_filled, false));
        if (KiwigramThemeConfig.isBottomBarShowContacts()) {
            visibleTabs.add(new TabItem("Контакты", R.drawable.gchat_tab_contacts_outline, R.drawable.gchat_tab_contacts_filled, false));
        }
        if (KiwigramThemeConfig.isBottomBarShowCallsSettings()) {
            visibleTabs.add(new TabItem("Настройки", R.drawable.gchat_tab_settings_outline, R.drawable.gchat_tab_settings_filled, false));
        }
        if (KiwigramThemeConfig.isBottomBarShowProfile()) {
            visibleTabs.add(new TabItem("Профиль", 0, 0, true));
        }
        if (selectedIndex >= visibleTabs.size()) {
            selectedIndex = 0;
        }
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(
                MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(dp(150), MeasureSpec.EXACTLY)
        );
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP && !visibleTabs.isEmpty() && barRect.contains(event.getX(), event.getY())) {
            float relX = event.getX() - barRect.left;
            int idx = (int) (relX / (barRect.width() / visibleTabs.size()));
            idx = Math.max(0, Math.min(visibleTabs.size() - 1, idx));
            if (idx != selectedIndex) {
                selectedIndex = idx;
                invalidate();
            }
            return true;
        }
        return event.getAction() == MotionEvent.ACTION_DOWN || super.onTouchEvent(event);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        final int w = getMeasuredWidth();
        final int h = getMeasuredHeight();
        if (w <= 0 || h <= 0) return;

        final boolean isDark = Theme.isCurrentThemeDark();
        final int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        final int surfaceBg = Theme.getColor(Theme.key_windowBackgroundGray);
        final int cardBg = Theme.getColor(Theme.key_windowBackgroundWhite);

        // Outer sleek Material 3 preview container
        cardRect.set(dp(16), dp(8), w - dp(16), h - dp(8));
        cardPaint.setColor(ColorUtils.blendARGB(surfaceBg, accent, isDark ? 0.08f : 0.06f));
        canvas.drawRoundRect(cardRect, dp(24), dp(24), cardPaint);

        borderPaint.setColor(isDark ? 0x1FFFFFFF : 0x16000000);
        canvas.drawRoundRect(cardRect, dp(24), dp(24), borderPaint);

        // Subtle mock chat tiles behind the bar so transparency/blur look authentic
        decorPaint.setColor(ColorUtils.setAlphaComponent(cardBg, isDark ? 190 : 210));
        tmpRect.set(cardRect.left + dp(14), cardRect.top + dp(14), cardRect.right - dp(14), cardRect.top + dp(46));
        canvas.drawRoundRect(tmpRect, dp(16), dp(16), decorPaint);

        decorPaint.setColor(ColorUtils.setAlphaComponent(accent, isDark ? 95 : 70));
        canvas.drawCircle(tmpRect.left + dp(18), tmpRect.centerY(), dp(10), decorPaint);
        decorPaint.setColor(isDark ? 0x30FFFFFF : 0x22000000);
        canvas.drawRoundRect(tmpRect.left + dp(36), tmpRect.top + dp(9), tmpRect.left + dp(130), tmpRect.top + dp(16), dp(4), dp(4), decorPaint);
        canvas.drawRoundRect(tmpRect.left + dp(36), tmpRect.top + dp(21), tmpRect.left + dp(190), tmpRect.top + dp(26), dp(3), dp(3), decorPaint);

        // Bottom Bar preview: Material You (docked to bottom edge like YouTube) OR Floating pill
        final boolean materialYou = KiwigramThemeConfig.isBottomBarMaterialYou();
        final float barH = dp(58);
        if (materialYou) {
            barRect.set(cardRect.left, cardRect.bottom - barH, cardRect.right, cardRect.bottom);
        } else {
            final float barPadX = dp(14);
            final float barBottom = cardRect.bottom - dp(12);
            barRect.set(cardRect.left + barPadX, barBottom - barH, cardRect.right - barPadX, barBottom);
        }

        int barColor = Theme.getColor(Theme.key_glass_targetMainTabs);
        int barAlpha = KiwigramThemeConfig.getSurfaceAlpha();
        if (KiwigramThemeConfig.getBlurMode() != KiwigramThemeConfig.BLUR_MODE_NONE && KiwigramThemeConfig.getSurfaceTransparency() == 0) {
            barAlpha = 225;
        }
        barPaint.setColor(ColorUtils.setAlphaComponent(barColor, barAlpha));
        if (materialYou) {
            canvas.save();
            android.graphics.Path clip = new android.graphics.Path();
            clip.addRoundRect(cardRect, dp(24), dp(24), android.graphics.Path.Direction.CW);
            canvas.clipPath(clip);
            canvas.drawRect(barRect, barPaint);
            barStrokePaint.setColor(isDark ? 0x22FFFFFF : 0x16000000);
            canvas.drawLine(barRect.left, barRect.top, barRect.right, barRect.top, barStrokePaint);
            canvas.restore();
        } else {
            float radius = dp(Math.min(29, KiwigramThemeConfig.getBottomBarRadiusDp()));
            canvas.drawRoundRect(barRect, radius, radius, barPaint);
            barStrokePaint.setColor(isDark ? 0x22FFFFFF : 0x18000000);
            canvas.drawRoundRect(barRect, radius, radius, barStrokePaint);
        }

        // Draw tabs inside preview bar
        final int count = Math.max(1, visibleTabs.size());
        final float tabW = barRect.width() / count;
        final boolean hideLabels = KiwigramThemeConfig.isBottomBarHideLabels();
        final int activeColor = Theme.getColor(Theme.key_glass_tabSelected);
        final int inactiveColor = Theme.getColor(Theme.key_glass_tabUnselected);

        for (int i = 0; i < visibleTabs.size(); i++) {
            TabItem item = visibleTabs.get(i);
            boolean selected = (i == selectedIndex);
            float cx = barRect.left + tabW * i + tabW / 2f;

            float pillW = Math.min(tabW - dp(8), dp(58));
            float pillH = dp(28);
            float pillCy = hideLabels ? barRect.centerY() : (barRect.top + dp(20));

            if (selected) {
                pillPaint.setColor(Theme.multAlpha(activeColor, isDark ? 0.28f : 0.20f));
                pillRect.set(cx - pillW / 2f, pillCy - pillH / 2f, cx + pillW / 2f, pillCy + pillH / 2f);
                canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillPaint);
            }

            int tint = selected ? activeColor : inactiveColor;
            if (item.isProfile) {
                avatarPaint.setColor(selected ? activeColor : ColorUtils.setAlphaComponent(inactiveColor, 180));
                canvas.drawCircle(cx, pillCy, dp(10.5f), avatarPaint);
                avatarPaint.setColor(isDark ? 0xFF1A1C1E : 0xFFFFFFFF);
                canvas.drawCircle(cx, pillCy - dp(2.2f), dp(3.4f), avatarPaint);
                tmpRect.set(cx - dp(5.5f), pillCy + dp(2.2f), cx + dp(5.5f), pillCy + dp(9.5f));
                canvas.drawArc(tmpRect, 180, 180, true, avatarPaint);
            } else {
                Drawable d = ContextCompat.getDrawable(getContext(), selected ? item.filledRes : item.outlineRes);
                if (d != null) {
                    d = d.mutate();
                    d.setColorFilter(new PorterDuffColorFilter(tint, PorterDuff.Mode.SRC_IN));
                    int half = dp(11);
                    d.setBounds((int) (cx - half), (int) (pillCy - half), (int) (cx + half), (int) (pillCy + half));
                    d.draw(canvas);
                }
            }

            if (!hideLabels) {
                labelPaint.setColor(tint);
                canvas.drawText(item.label, cx, barRect.bottom - dp(8), labelPaint);
            }
        }
    }
}
