package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.EditTextCaption;
import org.telegram.ui.Components.KiwigramTypingAnim;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Карточка «Анимация текста» на экране «Внешний вид»
 * с плавной анимацией выпрыгивания при включении и плавного сворачивания при выключении.
 */
class KiwigramTypingAnimCard extends FrameLayout {

    private LinearLayout card;
    private TextCheckCell masterCheck;
    private LinearLayout detailsBox;
    private ValueAnimator expandAnimator;
    private boolean expanded;

    KiwigramTypingAnimCard(Context context) {
        super(context);
        setPadding(dp(16), dp(4), dp(16), dp(10));
        setClipChildren(false);
        build();
    }

    /** Пересобирает карточку под текущие настройки и тему. */
    void build() {
        if (expandAnimator != null) {
            expandAnimator.cancel();
            expandAnimator = null;
        }
        Context context = getContext();
        CharSequence typed = null;
        EditTextCaption old = findViewWithTag("field");
        if (old != null) typed = old.getText().toString();
        removeAllViews();

        card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(Math.min(28, KiwigramFeaturesConfig.getGlobalCornerRadiusDp())));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        card.setBackground(bg);
        card.setClipChildren(true);
        addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        expanded = KiwigramTypingAnim.is(KiwigramTypingAnim.ENABLED);
        masterCheck = new TextCheckCell(context);
        masterCheck.setTextAndCheck("Анимация текста", expanded, false);
        masterCheck.setOnClickListener(v -> {
            KiwigramTypingAnim.toggle(KiwigramTypingAnim.ENABLED);
            boolean next = KiwigramTypingAnim.is(KiwigramTypingAnim.ENABLED);
            masterCheck.setChecked(next);
            animateExpand(next);
        });
        card.addView(masterCheck, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        detailsBox = new LinearLayout(context);
        detailsBox.setOrientation(LinearLayout.VERTICAL);
        populateDetails(context, detailsBox, typed);
        card.addView(detailsBox, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, expanded ? LayoutHelper.WRAP_CONTENT : 0));
        detailsBox.setVisibility(expanded ? VISIBLE : GONE);
        detailsBox.setAlpha(expanded ? 1f : 0f);
        detailsBox.setTranslationY(0f);
    }

    private void populateDetails(Context context, LinearLayout box, CharSequence typed) {
        box.removeAllViews();
        int textColor = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        EditTextCaption field = new EditTextCaption(context, null);
        field.setTag("field");
        field.setHint("Попробуйте напечатать здесь...");
        field.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        field.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
        field.setTextColor(textColor);
        field.setCursorColor(textColor);
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setPadding(dp(14), dp(10), dp(14), dp(10));
        GradientDrawable fieldBg = new GradientDrawable();
        fieldBg.setCornerRadius(dp(18));
        fieldBg.setColor(ColorUtils.setAlphaComponent(textColor, 16));
        field.setBackground(fieldBg);
        if (typed != null) field.setText(typed);
        box.addView(field, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 14, 2, 14, 8));

        check(box, "Размытие букв", KiwigramTypingAnim.BLUR);
        check(box, "Въезд снизу", KiwigramTypingAnim.SLIDE);
        check(box, "Увеличение", KiwigramTypingAnim.SCALE);
        check(box, "Поворот", KiwigramTypingAnim.ROTATE);
        check(box, "Стёртые буквы улетают", KiwigramTypingAnim.GHOST);
        check(box, "Плавный курсор", KiwigramTypingAnim.CURSOR);
        pills(box, "Скорость", KiwigramTypingAnim.SPEEDS, KiwigramTypingAnim.speed(), KiwigramTypingAnim.SPEED);
        pills(box, "Кривая движения", KiwigramTypingAnim.CURVES, KiwigramTypingAnim.curve(), KiwigramTypingAnim.CURVE);
    }

    private void animateExpand(boolean show) {
        if (detailsBox == null) return;
        expanded = show;
        if (expandAnimator != null) {
            expandAnimator.cancel();
        }
        int widthSpec = MeasureSpec.makeMeasureSpec(card.getWidth() > 0 ? card.getWidth() : dp(340), MeasureSpec.EXACTLY);
        int heightSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        detailsBox.measure(widthSpec, heightSpec);
        final int targetH = detailsBox.getMeasuredHeight();

        final int startH = detailsBox.getVisibility() == VISIBLE ? detailsBox.getHeight() : 0;
        final int endH = show ? targetH : 0;

        if (show) {
            detailsBox.setVisibility(VISIBLE);
            detailsBox.setAlpha(0f);
            detailsBox.setTranslationY(-dp(14));
        }

        expandAnimator = ValueAnimator.ofFloat(0f, 1f);
        expandAnimator.setDuration(show ? 360 : 280);
        expandAnimator.setInterpolator(show ? CubicBezierInterpolator.EASE_OUT_BACK : CubicBezierInterpolator.EASE_OUT_QUINT);
        expandAnimator.addUpdateListener(anim -> {
            float f = (float) anim.getAnimatedValue();
            float clamped = Math.max(0f, Math.min(1f, f));
            int h = Math.max(0, Math.round(startH + (endH - startH) * clamped));
            ViewGroup.LayoutParams lp = detailsBox.getLayoutParams();
            lp.height = h;
            detailsBox.setLayoutParams(lp);
            detailsBox.setAlpha(show ? clamped : (1f - clamped));
            detailsBox.setTranslationY(show ? (-dp(12) * (1f - f)) : (-dp(10) * clamped));
        });
        expandAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                expandAnimator = null;
                if (detailsBox == null) return;
                ViewGroup.LayoutParams lp = detailsBox.getLayoutParams();
                if (show) {
                    lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                    detailsBox.setLayoutParams(lp);
                    detailsBox.setAlpha(1f);
                    detailsBox.setTranslationY(0f);
                } else {
                    lp.height = 0;
                    detailsBox.setLayoutParams(lp);
                    detailsBox.setVisibility(GONE);
                    detailsBox.setAlpha(0f);
                    detailsBox.setTranslationY(0f);
                }
            }
        });
        expandAnimator.start();
    }

    private void check(LinearLayout parent, String title, String key) {
        TextCheckCell cell = new TextCheckCell(getContext());
        cell.setTextAndCheck(title, KiwigramTypingAnim.is(key), false);
        cell.setOnClickListener(v -> {
            KiwigramTypingAnim.toggle(key);
            cell.setChecked(KiwigramTypingAnim.is(key));
        });
        parent.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    private void pills(LinearLayout parent, String title, String[] names, int selected, String key) {
        int textColor = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        TextView header = new TextView(getContext());
        header.setText(title);
        header.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        header.setTextColor(accent);
        parent.addView(header, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 21, 10, 21, 6));

        LinearLayout row = new LinearLayout(getContext());
        for (int i = 0; i < names.length; i++) {
            final int value = i;
            TextView pill = new TextView(getContext());
            pill.setText(names[i]);
            pill.setGravity(Gravity.CENTER);
            pill.setSingleLine(true);
            pill.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            pill.setTextColor(i == selected ? 0xFFFFFFFF : textColor);
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(dp(18));
            gd.setColor(i == selected ? accent : ColorUtils.setAlphaComponent(textColor, 18));
            pill.setBackground(gd);
            pill.setOnClickListener(v -> {
                KiwigramTypingAnim.setNumber(key, value);
                CharSequence curTyped = null;
                EditTextCaption f = findViewWithTag("field");
                if (f != null) curTyped = f.getText().toString();
                populateDetails(getContext(), detailsBox, curTyped);
            });
            row.addView(pill, LayoutHelper.createLinear(0, 36, 1f, 3, 0, 3, 0));
        }
        parent.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 11, 0, 11, 10));
    }
}
