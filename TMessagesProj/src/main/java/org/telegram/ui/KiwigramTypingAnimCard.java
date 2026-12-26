package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.EditTextCaption;
import org.telegram.ui.Components.KiwigramTypingAnim;
import org.telegram.ui.Components.LayoutHelper;

/** Карточка «Анимация текста» на экране «Внешний вид». */
class KiwigramTypingAnimCard extends FrameLayout {

    KiwigramTypingAnimCard(Context context) {
        super(context);
        setPadding(dp(16), dp(4), dp(16), dp(10));
        build();
    }

    /** Пересобирает карточку под текущие настройки и тему. */
    void build() {
        Context context = getContext();
        CharSequence typed = null;
        EditTextCaption old = findViewWithTag("field");
        if (old != null) typed = old.getText().toString();
        removeAllViews();

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(Math.min(28, KiwigramFeaturesConfig.getGlobalCornerRadiusDp())));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        card.setBackground(bg);
        addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        boolean enabled = KiwigramTypingAnim.is(KiwigramTypingAnim.ENABLED);
        check(card, "Анимация текста", KiwigramTypingAnim.ENABLED);
        if (!enabled) return;

        int textColor = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        EditTextCaption field = new EditTextCaption(context, null);
        field.setTag("field");
        field.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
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
        card.addView(field, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 14, 2, 14, 8));

        check(card, "Размытие букв", KiwigramTypingAnim.BLUR);
        check(card, "Въезд снизу", KiwigramTypingAnim.SLIDE);
        check(card, "Увеличение", KiwigramTypingAnim.SCALE);
        check(card, "Поворот", KiwigramTypingAnim.ROTATE);
        check(card, "Стёртые буквы улетают", KiwigramTypingAnim.GHOST);
        check(card, "Плавный курсор", KiwigramTypingAnim.CURSOR);
        pills(card, "Скорость", KiwigramTypingAnim.SPEEDS, KiwigramTypingAnim.speed(), KiwigramTypingAnim.SPEED);
        pills(card, "Кривая движения", KiwigramTypingAnim.CURVES, KiwigramTypingAnim.curve(), KiwigramTypingAnim.CURVE);
    }

    private void check(LinearLayout card, String title, String key) {
        TextCheckCell cell = new TextCheckCell(getContext());
        cell.setTextAndCheck(title, KiwigramTypingAnim.is(key), false);
        cell.setOnClickListener(v -> {
            KiwigramTypingAnim.toggle(key);
            cell.setChecked(KiwigramTypingAnim.is(key));
            if (KiwigramTypingAnim.ENABLED.equals(key)) build();
        });
        card.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    private void pills(LinearLayout card, String title, String[] names, int selected, String key) {
        int textColor = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        TextView header = new TextView(getContext());
        header.setText(title);
        header.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        header.setTextColor(accent);
        card.addView(header, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 21, 10, 21, 6));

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
                build();
            });
            row.addView(pill, LayoutHelper.createLinear(0, 36, 1f, 3, 0, 3, 0));
        }
        card.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 11, 0, 11, 10));
    }
}
