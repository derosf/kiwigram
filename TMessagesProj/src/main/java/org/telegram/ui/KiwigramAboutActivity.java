package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.KiwigramBadges;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;
import java.util.Random;

/**
 * Dedicated "О Kiwigram" screen containing the centered Material 3 brand card (Kiwigram 1.7 +
 * motivational session quote), development team (@derosf, @kyyrick), official client resources,
 * and project support / supporter thank-you card.
 */
public class KiwigramAboutActivity extends BaseFragment {

    public static final String KIWIGRAM_VERSION = "1.8";

    private static final String[] MOTIVATIONAL_QUOTES = new String[]{
            "«Маленькие шаги каждый день приводят к большим победам.»",
            "«Не жди идеального момента — сделай этот момент идеальным.»",
            "«Всё, что ты можешь представить, реально — нужно лишь начать.»",
            "«Смелость — это не отсутствие страха, а движение вперёд вопреки ему.»",
            "«Делай сегодня то, за что завтра скажешь себе спасибо.»",
            "«Дорогу осилит идущий — главное не останавливаться.»",
            "«Твои границы существуют только там, где ты сам их поставил.»",
            "«Лучший способ предсказать будущее — создать его самому.»",
            "«Успех — это сумма небольших усилий, повторяемых день за днём.»",
            "«Верь в себя так же сильно, как в свои самые смелые идеи.»"
    };

    /** Picked once per app launch so a fresh motivating quote appears on every restart. */
    private static final int SESSION_QUOTE_INDEX = new Random().nextInt(MOTIVATIONAL_QUOTES.length);

    public static String getSessionQuote() {
        return MOTIVATIONAL_QUOTES[SESSION_QUOTE_INDEX];
    }

    private static final int ID_CREATOR = 1;
    private static final int ID_COAUTHOR = 6;
    private static final int ID_CHANNEL = 2;
    private static final int ID_CHAT = 7;
    private static final int ID_GITHUB = 4;
    private static final int ID_SUPPORT = 3;
    private static final int ID_CICADA_3033 = 5;

    private UniversalRecyclerView listView;
    private FrameLayout headerCard;
    private FrameLayout supporterThanksCard;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("О Kiwigram");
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
        org.telegram.ui.ActionBar.ThemeBind.backgroundColor(root, Theme.key_windowBackgroundGray);

        headerCard = createBrandHeaderCard(context, this);
        supporterThanksCard = createSupporterThanksCard(context);

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    @Override
    public void onThemeColorsChanged() {
        super.onThemeColorsChanged();
        if (headerCard != null) {
            updateBrandHeaderCard(headerCard);
        }
        if (supporterThanksCard != null) {
            updateSupporterThanksCard(supporterThanksCard);
        }
        if (listView != null) {
            if (listView.adapter != null) listView.adapter.update(false);
            listView.invalidateItemDecorations();
            listView.invalidate();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (headerCard != null) {
            updateBrandHeaderCard(headerCard);
            org.telegram.messenger.KiwigramUpdater.checkForUpdatesAsync(false, () -> updateBrandHeaderCard(headerCard));
        }
        if (supporterThanksCard != null) {
            updateSupporterThanksCard(supporterThanksCard);
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(false);
        }
    }

    private boolean currentUserHasSupporterBadge() {
        TLRPC.User me = UserConfig.getInstance(currentAccount).getCurrentUser();
        return KiwigramBadges.hasBadge(me);
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (headerCard != null) {
            items.add(UItem.asCustomShadow(headerCard, LayoutHelper.WRAP_CONTENT));
        }

        items.add(UItem.asHeader("Команда разработки"));
        items.add(UItem.asButton(ID_CREATOR, "Создатель", "@derosf"));
        items.add(UItem.asButton(ID_COAUTHOR, "Соавтор", "@kyyrick"));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Официальные ресурсы клиента"));
        items.add(UItem.asButton(ID_CHANNEL, "Канал Kiwigram", "@kiwigramoffical"));
        items.add(UItem.asButton(ID_CHAT, "Чат Kiwigram", "@kiwigramchat"));
        items.add(UItem.asButton(ID_GITHUB, "Исходный код на GitHub", "derosf/kiwigram"));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Поддержка проекта"));
        if (currentUserHasSupporterBadge()) {
            if (supporterThanksCard != null) {
                updateSupporterThanksCard(supporterThanksCard);
                items.add(UItem.asCustomShadow(supporterThanksCard, LayoutHelper.WRAP_CONTENT));
            }
        } else {
            items.add(UItem.asButton(ID_SUPPORT, "Поддержать проект"));
            items.add(UItem.asShadow("Поддержите развитие Kiwigram и получите фирменный значок рядом с ником 💚"));
        }

        if (KiwigramCicada3033Activity.isSolved()) {
            items.add(UItem.asHeader("Достижения"));
            items.add(UItem.asButton(ID_CICADA_3033, "🦗 Посвящённый Цикады 3033", "Сертификат"));
            items.add(UItem.asShadow(null));
        }
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_CREATOR:
                MessagesController.getInstance(currentAccount).openByUserName("derosf", this, 0);
                break;
            case ID_COAUTHOR:
                MessagesController.getInstance(currentAccount).openByUserName("kyyrick", this, 0);
                break;
            case ID_CHANNEL:
                MessagesController.getInstance(currentAccount).openByUserName("kiwigramoffical", this, 0);
                break;
            case ID_CHAT:
                MessagesController.getInstance(currentAccount).openByUserName("kiwigramchat", this, 0);
                break;
            case ID_GITHUB:
                if (getParentActivity() != null) {
                    org.telegram.messenger.browser.Browser.openUrl(getParentActivity(), "https://github.com/derosf/kiwigram");
                }
                break;
            case ID_SUPPORT:
                KiwigramBadges.showSupportProjectDialog(this);
                break;
            case ID_CICADA_3033:
                presentFragment(new KiwigramCicada3033Activity());
                break;
        }
    }

    private FrameLayout createSupporterThanksCard(Context context) {
        FrameLayout wrapper = new FrameLayout(context);
        wrapper.setClipChildren(false);
        wrapper.setClipToPadding(false);
        wrapper.setPadding(dp(16), dp(8), dp(16), dp(12));

        LinearLayout card = new LinearLayout(context);
        card.setTag("thanksCard");
        card.setClipChildren(false);
        card.setClipToPadding(false);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setClickable(true);
        card.setOnClickListener(v -> {
            TLRPC.User me = UserConfig.getInstance(currentAccount).getCurrentUser();
            if (me != null) {
                KiwigramBadges.showBadgeDialog(this, me, null);
            }
        });
        ScaleStateListAnimator.apply(card, 0.02f, 1.2f);

        FrameLayout badgeHolder = new FrameLayout(context);
        badgeHolder.setTag("thanksBadgeHolder");
        ImageView badgeIv = new ImageView(context);
        badgeIv.setTag("thanksBadgeIv");
        badgeIv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        badgeHolder.addView(badgeIv, LayoutHelper.createFrame(32, 32, Gravity.CENTER));
        card.addView(badgeHolder, LayoutHelper.createLinear(48, 48, Gravity.CENTER_VERTICAL, 0, 0, 14, 0));

        LinearLayout textCol = new LinearLayout(context);
        textCol.setClipChildren(false);
        textCol.setClipToPadding(false);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView titleTv = new TextView(context);
        titleTv.setTag("thanksTitle");
        titleTv.setText("Значок Kiwigram активен");
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f);
        fitTextViewToFont(titleTv, true, 0, 0);
        textCol.addView(titleTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextView bodyTv = new TextView(context);
        bodyTv.setTag("thanksBody");
        bodyTv.setText("Спасибо за поддержку проекта для дальнейшего развития");
        bodyTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        bodyTv.setLineSpacing(dp(3), 1.05f);
        fitTextViewToFont(bodyTv, false, 0, 0);
        textCol.addView(bodyTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

        card.addView(textCol, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        wrapper.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        updateSupporterThanksCard(wrapper);
        return wrapper;
    }

    private void updateSupporterThanksCard(FrameLayout wrapper) {
        if (wrapper == null) return;
        boolean isDark = Theme.isCurrentThemeDark();
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        int surface = Theme.getColor(Theme.key_windowBackgroundWhite);

        View card = wrapper.findViewWithTag("thanksCard");
        if (card != null) {
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(22));
            bg.setColor(ColorUtils.blendARGB(surface, accent, isDark ? 0.16f : 0.10f));
            bg.setStroke(dp(1), ColorUtils.setAlphaComponent(accent, isDark ? 64 : 44));
            card.setBackground(bg);
        }
        View holder = wrapper.findViewWithTag("thanksBadgeHolder");
        if (holder != null) {
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(ColorUtils.setAlphaComponent(accent, isDark ? 56 : 36));
            holder.setBackground(circle);
        }
        View badgeIv = wrapper.findViewWithTag("thanksBadgeIv");
        if (badgeIv instanceof ImageView) {
            TLRPC.User me = UserConfig.getInstance(currentAccount).getCurrentUser();
            KiwigramBadges.BadgeType type = KiwigramBadges.getBadgeType(me);
            if (type == KiwigramBadges.BadgeType.NONE) type = KiwigramBadges.BadgeType.REGULAR;
            ((ImageView) badgeIv).setImageDrawable(KiwigramBadges.createBadgeDrawable(wrapper.getContext(), getResourceProvider(), type, 32));
        }
        View titleTv = wrapper.findViewWithTag("thanksTitle");
        if (titleTv instanceof TextView) {
            TextView t = (TextView) titleTv;
            t.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            fitTextViewToFont(t, true, 0, 0);
        }
        View bodyTv = wrapper.findViewWithTag("thanksBody");
        if (bodyTv instanceof TextView) {
            TextView b = (TextView) bodyTv;
            b.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            fitTextViewToFont(b, false, 0, 0);
        }
    }

    public static int getCurrentAppIconRes() {
        if (LauncherIconController.isEnabled(LauncherIconController.LauncherIcon.AQUA)) {
            return org.telegram.messenger.R.mipmap.icon_4_launcher_round;
        }
        if (LauncherIconController.isEnabled(LauncherIconController.LauncherIcon.NOX)) {
            return org.telegram.messenger.R.mipmap.icon_2_launcher_round;
        }
        if (LauncherIconController.isEnabled(LauncherIconController.LauncherIcon.VINTAGE)) {
            return org.telegram.messenger.R.mipmap.icon_6_launcher_round;
        }
        if (LauncherIconController.isEnabled(LauncherIconController.LauncherIcon.KIWI_GREEN)) {
            return org.telegram.messenger.R.mipmap.icon_7_launcher_round;
        }
        if (LauncherIconController.isEnabled(LauncherIconController.LauncherIcon.KIWI_BLUE)) {
            return org.telegram.messenger.R.mipmap.icon_8_launcher_round;
        }
        if (LauncherIconController.isEnabled(LauncherIconController.LauncherIcon.KIWI_RED)) {
            return org.telegram.messenger.R.mipmap.icon_9_launcher_round;
        }
        if (LauncherIconController.isEnabled(LauncherIconController.LauncherIcon.KIWI_PURPLE)) {
            return org.telegram.messenger.R.mipmap.icon_10_launcher_round;
        }
        if (LauncherIconController.isEnabled(LauncherIconController.LauncherIcon.KIWI_GOLD)) {
            return org.telegram.messenger.R.mipmap.icon_11_launcher_round;
        }
        if (LauncherIconController.isEnabled(LauncherIconController.LauncherIcon.KIWI_MONET)) {
            return org.telegram.messenger.R.mipmap.icon_12_launcher_round;
        }
        return org.telegram.messenger.R.mipmap.ic_launcher_round;
    }

    public static FrameLayout createBrandHeaderCard(Context context) {
        return createBrandHeaderCard(context, null);
    }

    /**
     * Reusable Material 3 Expressive brand banner:
     * - Centered round Kiwigram logo (tap -> Kiwi Easter egg, long-press -> Kiwi mini-game)
     * - Centered "Kiwigram 1.7" title (7 taps -> Cicada 3033 Easter egg)
     * - Centered random motivational quote (1 of 10, refreshed on every app restart)
     */
    public static FrameLayout createBrandHeaderCard(Context context, BaseFragment fragment) {
        FrameLayout wrapper = new FrameLayout(context);
        wrapper.setClipChildren(false);
        wrapper.setClipToPadding(false);
        wrapper.setPadding(dp(20), dp(14), dp(20), dp(12));

        LinearLayout card = new LinearLayout(context);
        card.setTag("card");
        card.setClipChildren(false);
        card.setClipToPadding(false);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(8), dp(6), dp(8), dp(8));

        // Centered clean round Kiwigram logo (exteraGram-style, floating directly on page background)
        FrameLayout iconRing = new FrameLayout(context);
        iconRing.setTag("iconRing");
        iconRing.setClickable(true);
        ScaleStateListAnimator.apply(iconRing, 0.08f, 1.4f);
        iconRing.setOnClickListener(v -> showKiwiBirdEasterEgg(context, fragment));
        if (fragment != null) {
            iconRing.setOnLongClickListener(v -> {
                fragment.presentFragment(new KiwigramKiwiGameActivity());
                return true;
            });
        }

        ImageView iconView = new ImageView(context);
        iconView.setTag("iconView");
        iconView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iconView.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setOval(0, 0, view.getWidth(), view.getHeight());
            }
        });
        iconView.setClipToOutline(true);
        iconRing.addView(iconView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        card.addView(iconRing, LayoutHelper.createLinear(86, 86, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 12));

        // Centered title row: "Kiwigram 1.7" + optional OTA "Обновить" / "Установить" pill right beside it
        LinearLayout titleRow = new LinearLayout(context);
        titleRow.setClipChildren(false);
        titleRow.setClipToPadding(false);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL | Gravity.CENTER_HORIZONTAL);

        // Centered "Kiwigram 1.7" title (tapping title unlocks Cicada 3033)
        TextView nameTv = new TextView(context);
        nameTv.setTag("nameTv");
        nameTv.setText("Kiwigram " + KIWIGRAM_VERSION);
        nameTv.setTypeface(AndroidUtilities.bold());
        nameTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22);
        nameTv.setGravity(Gravity.CENTER);
        nameTv.setPadding(dp(8), dp(2), dp(8), dp(2));
        nameTv.setClickable(true);
        ScaleStateListAnimator.apply(nameTv, 0.04f, 1.2f);
        final int[] cicadaTaps = new int[]{0};
        final long[] lastCicadaTap = new long[]{0L};
        nameTv.setOnClickListener(v -> {
            if (fragment == null) return;
            long now = SystemClock.uptimeMillis();
            if (now - lastCicadaTap[0] > 2500L) {
                cicadaTaps[0] = 0;
            }
            lastCicadaTap[0] = now;
            cicadaTaps[0]++;
            if (cicadaTaps[0] == 5) {
                Toast.makeText(context, "...", Toast.LENGTH_SHORT).show();
            } else if (cicadaTaps[0] == 6) {
                Toast.makeText(context, "3033...", Toast.LENGTH_SHORT).show();
            } else if (cicadaTaps[0] >= 7) {
                cicadaTaps[0] = 0;
                fragment.presentFragment(new KiwigramCicada3033Activity());
            }
        });
        titleRow.addView(nameTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));

        // OTA Update pill ("Обновить" / "Установить") right beside the title when a newer GitHub release exists
        TextView updatePill = new TextView(context);
        updatePill.setTag("updatePill");
        updatePill.setText("Обновить");
        updatePill.setTypeface(AndroidUtilities.bold());
        updatePill.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        updatePill.setGravity(Gravity.CENTER);
        updatePill.setPadding(dp(12), dp(5), dp(12), dp(5));
        updatePill.setVisibility(View.GONE);
        ScaleStateListAnimator.apply(updatePill, 0.06f, 1.3f);
        updatePill.setOnClickListener(v -> {
            if (fragment != null) {
                org.telegram.messenger.KiwigramUpdater.showUpdateDialog(fragment);
            } else if (org.telegram.messenger.KiwigramUpdater.isDownloadedForLatest()) {
                org.telegram.messenger.KiwigramUpdater.installDownloadedApk(context);
            }
        });
        titleRow.addView(updatePill, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL, 6, 0, 0, 0));

        card.addView(titleRow, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));

        // Centered motivational quote (1 of 10 random per app launch)
        TextView quoteTv = new TextView(context);
        quoteTv.setTag("verTv");
        quoteTv.setText(getSessionQuote());
        quoteTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        quoteTv.setGravity(Gravity.CENTER);
        quoteTv.setLineSpacing(dp(3), 1.05f);
        quoteTv.setMaxLines(4);
        card.addView(quoteTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 6, 4, 6, 0));

        wrapper.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        updateBrandHeaderCard(wrapper);
        return wrapper;
    }

    /**
     * Auto-adjusts TextView top/bottom padding & font padding from the live FontMetrics
     * so descenders (р, у, д, ц, щ, g, y, p) never clip under any custom or system font.
     */
    public static void fitTextViewToFont(TextView tv, boolean bold, int hPadPx, int baseVPadPx) {
        if (tv == null) return;
        org.telegram.messenger.KiwigramFeaturesConfig.applyGlobalUiFont(tv, bold);
        tv.setIncludeFontPadding(true);
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            tv.setFallbackLineSpacing(true);
        }
        android.graphics.Paint.FontMetrics fm = tv.getPaint().getFontMetrics();
        int extraTop = fm != null ? (int) Math.ceil(Math.max(0f, fm.ascent - fm.top)) + dp(1) : dp(2);
        int extraBot = fm != null ? (int) Math.ceil(Math.max(0f, fm.bottom - fm.descent)) + dp(4) : dp(4);
        tv.setPadding(hPadPx, baseVPadPx + extraTop, hPadPx, baseVPadPx + extraBot);
    }

    public static void updateBrandHeaderCard(FrameLayout wrapper) {
        if (wrapper == null) return;
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);

        // Clean exteraGram-style floating header: no card background, no border, no heavy ring
        View card = wrapper.findViewWithTag("card");
        if (card != null) {
            card.setBackground(null);
        }

        View iconRing = wrapper.findViewWithTag("iconRing");
        if (iconRing != null) {
            iconRing.setBackground(null);
        }

        View iconView = wrapper.findViewWithTag("iconView");
        if (iconView instanceof ImageView) {
            ((ImageView) iconView).setImageResource(getCurrentAppIconRes());
        }

        View nameTv = wrapper.findViewWithTag("nameTv");
        if (nameTv instanceof TextView) {
            TextView ntv = (TextView) nameTv;
            ntv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            fitTextViewToFont(ntv, true, dp(8), dp(2));
            ntv.setText("Kiwigram " + KIWIGRAM_VERSION);
        }

        View verTv = wrapper.findViewWithTag("verTv");
        if (verTv instanceof TextView) {
            TextView vtv = (TextView) verTv;
            vtv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            fitTextViewToFont(vtv, false, dp(4), dp(1));
            vtv.setText(getSessionQuote());
        }

        View updatePill = wrapper.findViewWithTag("updatePill");
        if (updatePill instanceof TextView) {
            TextView pill = (TextView) updatePill;
            if (org.telegram.messenger.KiwigramUpdater.isUpdateAvailable()) {
                pill.setVisibility(View.VISIBLE);
                pill.setText(org.telegram.messenger.KiwigramUpdater.isDownloadedForLatest() ? "Установить" : "Обновить");
                fitTextViewToFont(pill, true, dp(12), dp(3));
                GradientDrawable pillBg = new GradientDrawable();
                pillBg.setCornerRadius(dp(16));
                pillBg.setColor(accent);
                pill.setBackground(pillBg);
                pill.setTextColor(org.telegram.ui.ActionBar.KiwigramThemeConfig.getOnAccentColor(accent));
            } else {
                pill.setVisibility(View.GONE);
            }
        }
    }

    public static void showKiwiBirdEasterEgg(Context context) {
        showKiwiBirdEasterEgg(context, null);
    }

    public static void showKiwiBirdEasterEgg(Context context, BaseFragment fragment) {
        if (context == null) return;
        try {
            LinearLayout box = new LinearLayout(context);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER_HORIZONTAL);
            box.setPadding(dp(20), dp(18), dp(20), dp(12));

            ImageView bird = new ImageView(context);
            bird.setImageResource(org.telegram.messenger.R.drawable.kiwigram_bird_easter_egg);
            bird.setScaleType(ImageView.ScaleType.CENTER_CROP);
            bird.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(22));
                }
            });
            bird.setClipToOutline(true);
            box.addView(bird, LayoutHelper.createLinear(210, 210, Gravity.CENTER_HORIZONTAL));

            TextView caption = new TextView(context);
            caption.setText("🥝🥝🥝🥝🥝");
            caption.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 26);
            caption.setGravity(Gravity.CENTER);
            box.addView(caption, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 14, 0, 2));

            org.telegram.ui.ActionBar.AlertDialog.Builder builder = new org.telegram.ui.ActionBar.AlertDialog.Builder(context)
                    .setView(box)
                    .setPositiveButton("🥝", null);
            if (fragment != null) {
                builder.setNeutralButton("🎮 Игровой уголок", (d, w) -> fragment.presentFragment(new KiwigramArcadeHubActivity()));
            }
            builder.show();
        } catch (Throwable ignored) {}
    }
}
