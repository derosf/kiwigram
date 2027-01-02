package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Kiwigram Arcade Hub ("Игровой уголок Kiwigram"):
 * Clean Material You card showcase of all 6 built-in offline mini-games with live personal bests.
 */
public class KiwigramArcadeHubActivity extends BaseFragment {

    private LinearLayout cardsContainer;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Игровой уголок");
        actionBar.setAllowOverlayTitle(true);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout root = new FrameLayout(context);
        ThemeBind.backgroundColor(root, Theme.key_windowBackgroundGray);

        ScrollView scrollView = new ScrollView(context);
        scrollView.setVerticalScrollBarEnabled(false);

        cardsContainer = new LinearLayout(context);
        cardsContainer.setOrientation(LinearLayout.VERTICAL);
        cardsContainer.setPadding(dp(16), dp(14), dp(16), dp(28));
        scrollView.addView(cardsContainer, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        root.addView(scrollView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        rebuildCards(context);
        fragmentView = root;
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getContext() != null && cardsContainer != null) {
            rebuildCards(getContext());
        }
    }

    @Override
    public void onThemeColorsChanged() {
        super.onThemeColorsChanged();
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        if (getContext() != null && cardsContainer != null) {
            rebuildCards(getContext());
        }
    }

    private void rebuildCards(Context context) {
        cardsContainer.removeAllViews();

        boolean isDark = Theme.isCurrentThemeDark();
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        int textPri = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int textSec = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);

        // Clean top intro line
        TextView header = new TextView(context);
        header.setText("Мини-игры Kiwigram • работают офлайн");
        header.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        header.setTextColor(textSec);
        KiwigramFeaturesConfig.applyGlobalUiFont(header, true);
        header.setPadding(dp(6), dp(2), dp(6), dp(12));
        cardsContainer.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        int bestMine0 = KiwigramMinesweeperActivity.getBestTimeSec(0);
        int mineWins = KiwigramMinesweeperActivity.getTotalWins();
        String mineBadge = bestMine0 > 0
                ? ("Побед: " + mineWins + " • Новичок: " + bestMine0 + "с")
                : ("Побед: " + mineWins);

        addGameCard(context, "🥝", "Не урони киви",
                "Мультитач-жонглирование падающими киви до 5 штук сразу",
                "Рекорд: " + KiwigramKiwiGameActivity.getBestScore(),
                0xFF43A047, isDark, textPri, textSec,
                () -> presentFragment(new KiwigramKiwiGameActivity()));

        addGameCard(context, "🚀", "Kiwi Jump",
                "Прыгай всё выше по платформам — пальцем или гироскопом",
                "Рекорд: " + KiwigramKiwiJumpActivity.getBestScore(),
                0xFF0288D1, isDark, textPri, textSec,
                () -> presentFragment(new KiwigramKiwiJumpActivity()));

        addGameCard(context, "🔢", "2048 Material You",
                "Классика и режим «Эволюция киви» с автосохранением партии",
                "Рекорд: " + Kiwigram2048Activity.getBestScore(),
                0xFFF57C00, isDark, textPri, textSec,
                () -> presentFragment(new Kiwigram2048Activity()));

        addGameCard(context, "🐍", "Змейка M3",
                "Плавная змейка с бонусными ягодами и режимом без стен",
                "Рекорд: " + KiwigramSnakeActivity.getBestScore(),
                0xFF2E7D32, isDark, textPri, textSec,
                () -> presentFragment(new KiwigramSnakeActivity()));

        addGameCard(context, "🏒", "Аэрохоккей",
                "Мультитач на 2 игрока на одном экране или матч против бота",
                "Побед над ботом: " + KiwigramHockeyActivity.getWins(),
                0xFFE53935, isDark, textPri, textSec,
                () -> presentFragment(new KiwigramHockeyActivity()));

        addGameCard(context, "💣", "Сапёр",
                "Безопасный первый ход, 3 сложности и быстрые флажки",
                mineBadge,
                accent, isDark, textPri, textSec,
                () -> presentFragment(new KiwigramMinesweeperActivity()));
    }

    private void addGameCard(Context context, String emoji, String title, String subtitle, String recordText,
                             int tintColor, boolean isDark, int textPri, int textSec, Runnable onClick) {
        int cardBgColor = Theme.getColor(Theme.key_windowBackgroundWhite);
        float radius = dp(Math.min(26, Math.max(16, KiwigramFeaturesConfig.getGlobalCornerRadiusDp())));

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));

        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setCornerRadius(radius);
        cardBg.setColor(cardBgColor);
        card.setBackground(cardBg);
        card.setOnClickListener(v -> {
            v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
            onClick.run();
        });

        // Soft tonal icon container
        TextView iconTv = new TextView(context);
        iconTv.setText(emoji);
        iconTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 24);
        iconTv.setGravity(Gravity.CENTER);
        GradientDrawable iconBg = new GradientDrawable();
        iconBg.setShape(GradientDrawable.OVAL);
        iconBg.setColor(ColorUtils.setAlphaComponent(tintColor, isDark ? 56 : 34));
        iconTv.setBackground(iconBg);
        card.addView(iconTv, LayoutHelper.createLinear(52, 52, 0, 0, 14, 0));

        // Text stack
        LinearLayout info = new LinearLayout(context);
        info.setOrientation(LinearLayout.VERTICAL);

        TextView titleTv = new TextView(context);
        titleTv.setText(title);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16.5f);
        titleTv.setTextColor(textPri);
        KiwigramAboutActivity.fitTextViewToFont(titleTv, true, 0, dp(1));
        info.addView(titleTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextView subTv = new TextView(context);
        subTv.setText(subtitle);
        subTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
        subTv.setTextColor(textSec);
        KiwigramAboutActivity.fitTextViewToFont(subTv, false, 0, dp(1));
        info.addView(subTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 6));

        // Record pill
        TextView pillTv = new TextView(context);
        pillTv.setText(recordText);
        pillTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        pillTv.setTextColor(isDark ? ColorUtils.blendARGB(tintColor, Color.WHITE, 0.35f) : tintColor);
        KiwigramAboutActivity.fitTextViewToFont(pillTv, true, dp(10), dp(2));
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setCornerRadius(dp(12));
        pillBg.setColor(ColorUtils.setAlphaComponent(tintColor, isDark ? 42 : 24));
        pillTv.setBackground(pillBg);
        info.addView(pillTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        card.addView(info, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        cardsContainer.addView(card, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));
    }
}
