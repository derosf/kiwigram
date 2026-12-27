package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.MessagesController;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Dedicated "О Kiwigram" screen containing the brand card, creator (@derosf),
 * official fork channel (@kiwigramoffical), and "Поддержать проект".
 */
public class KiwigramAboutActivity extends BaseFragment {

    private static final int ID_CREATOR = 1;
    private static final int ID_CHANNEL = 2;
    private static final int ID_GITHUB = 4;
    private static final int ID_SUPPORT = 3;
    private static final int ID_CICADA_3033 = 5;
    private static final int ID_CHECK_OTA = 6;

    private UniversalRecyclerView listView;
    private FrameLayout headerCard;
    private int cicadaTapCount = 0;
    private long lastCicadaTapMs = 0L;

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

        headerCard = createBrandHeaderCard(context);
        View cardInner = headerCard.findViewWithTag("card");
        if (cardInner != null) {
            cardInner.setClickable(true);
            cardInner.setOnClickListener(v -> {
                long now = android.os.SystemClock.uptimeMillis();
                if (now - lastCicadaTapMs > 2500L) {
                    cicadaTapCount = 0;
                }
                lastCicadaTapMs = now;
                cicadaTapCount++;
                if (cicadaTapCount == 5) {
                    android.widget.Toast.makeText(context, "...", android.widget.Toast.LENGTH_SHORT).show();
                } else if (cicadaTapCount == 6) {
                    android.widget.Toast.makeText(context, "3033...", android.widget.Toast.LENGTH_SHORT).show();
                } else if (cicadaTapCount >= 7) {
                    cicadaTapCount = 0;
                    presentFragment(new KiwigramCicada3033Activity());
                }
            });
        }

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
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(false);
        }
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (headerCard != null) {
            items.add(UItem.asCustomShadow(headerCard, 102));
        }

        items.add(UItem.asHeader("Обновления"));
        items.add(UItem.asButton(ID_CHECK_OTA, "Проверить обновления (OTA)", "v" + org.telegram.messenger.KiwigramOtaUpdater.CURRENT_VERSION_NAME));
        items.add(UItem.asShadow("Kiwigram автоматически уведомляет пользователей старых версий при выходе нового обновления или объявления от создателя."));

        items.add(UItem.asHeader("Сообщество и поддержка"));
        items.add(UItem.asButton(ID_CREATOR, "Создатель", "@derosf"));
        items.add(UItem.asButton(ID_CHANNEL, "Канал Kiwigram", "@kiwigramoffical"));
        items.add(UItem.asButton(ID_GITHUB, "Исходный код на GitHub", "derosf/kiwigram"));
        items.add(UItem.asButton(ID_SUPPORT, "Поддержать проект"));
        if (KiwigramCicada3033Activity.isSolved()) {
            items.add(UItem.asButton(ID_CICADA_3033, "🦗 Посвящённый Цикады 3033", "Сертификат"));
        }
        items.add(UItem.asShadow("Спасибо, что пользуетесь Kiwigram 💚"));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_CREATOR:
                MessagesController.getInstance(currentAccount).openByUserName("derosf", this, 0);
                break;
            case ID_CHANNEL:
                MessagesController.getInstance(currentAccount).openByUserName("kiwigramoffical", this, 0);
                break;
            case ID_GITHUB:
                if (getParentActivity() != null) {
                    org.telegram.messenger.browser.Browser.openUrl(getParentActivity(), "https://github.com/derosf/kiwigram");
                }
                break;
            case ID_SUPPORT:
                org.telegram.messenger.KiwigramBadges.showSupportProjectDialog(this);
                break;
            case ID_CICADA_3033:
                presentFragment(new KiwigramCicada3033Activity());
                break;
            case ID_CHECK_OTA:
                if (getParentActivity() != null) {
                    org.telegram.messenger.KiwigramOtaUpdater.checkForUpdates(getParentActivity(), true);
                }
                break;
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
        return org.telegram.messenger.R.mipmap.ic_launcher_round;
    }

    /**
     * Reusable Material 3 Expressive brand banner with circular app icon on the left,
     * "Kiwigram" title, and live version/build label.
     */
    public static FrameLayout createBrandHeaderCard(Context context) {
        FrameLayout wrapper = new FrameLayout(context);
        wrapper.setPadding(dp(16), dp(10), dp(16), dp(6));

        LinearLayout card = new LinearLayout(context);
        card.setTag("card");
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(16), dp(14), dp(18), dp(14));

        FrameLayout iconRing = new FrameLayout(context);
        iconRing.setTag("iconRing");
        iconRing.setPadding(dp(2.5f), dp(2.5f), dp(2.5f), dp(2.5f));
        iconRing.setClickable(true);
        iconRing.setOnClickListener(v -> showKiwiBirdEasterEgg(context));

        ImageView iconView = new ImageView(context);
        iconView.setTag("iconView");
        iconView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iconView.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(13));
            }
        });
        iconView.setClipToOutline(true);
        iconRing.addView(iconView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        card.addView(iconRing, LayoutHelper.createLinear(58, 58, Gravity.CENTER_VERTICAL, 0, 0, 16, 0));

        LinearLayout textCol = new LinearLayout(context);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setGravity(Gravity.CENTER_VERTICAL);

        TextView nameTv = new TextView(context);
        nameTv.setTag("nameTv");
        nameTv.setText("Kiwigram");
        nameTv.setTypeface(AndroidUtilities.bold());
        nameTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        textCol.addView(nameTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        TextView verTv = new TextView(context);
        verTv.setTag("verTv");
        verTv.setText("Версия " + BuildVars.BUILD_VERSION_STRING);
        verTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        textCol.addView(verTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

        card.addView(textCol, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        org.telegram.ui.Components.ScaleStateListAnimator.apply(card, 0.02f, 1.2f);
        wrapper.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        updateBrandHeaderCard(wrapper);
        return wrapper;
    }

    public static void updateBrandHeaderCard(FrameLayout wrapper) {
        if (wrapper == null) return;
        boolean isDark = Theme.isCurrentThemeDark();
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        int surface = Theme.getColor(Theme.key_windowBackgroundWhite);

        View card = wrapper.findViewWithTag("card");
        if (card != null) {
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(24));
            bg.setColor(ColorUtils.blendARGB(surface, accent, isDark ? 0.12f : 0.08f));
            bg.setStroke(dp(1), ColorUtils.setAlphaComponent(accent, isDark ? 48 : 34));
            card.setBackground(bg);
        }

        View iconRing = wrapper.findViewWithTag("iconRing");
        if (iconRing != null) {
            GradientDrawable ring = new GradientDrawable();
            ring.setCornerRadius(dp(15));
            ring.setColor(ColorUtils.setAlphaComponent(accent, isDark ? 70 : 45));
            iconRing.setBackground(ring);
        }

        View iconView = wrapper.findViewWithTag("iconView");
        if (iconView instanceof ImageView) {
            ((ImageView) iconView).setImageResource(getCurrentAppIconRes());
        }

        View nameTv = wrapper.findViewWithTag("nameTv");
        if (nameTv instanceof TextView) {
            TextView ntv = (TextView) nameTv;
            ntv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            org.telegram.messenger.KiwigramFeaturesConfig.applyGlobalUiFont(ntv, true);
            ntv.setText("Kiwigram");
        }

        View verTv = wrapper.findViewWithTag("verTv");
        if (verTv instanceof TextView) {
            TextView vtv = (TextView) verTv;
            vtv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            org.telegram.messenger.KiwigramFeaturesConfig.applyGlobalUiFont(vtv, false);
            vtv.setText("Версия " + BuildVars.BUILD_VERSION_STRING);
        }
    }

    public static void showKiwiBirdEasterEgg(Context context) {
        if (context == null) return;
        try {
            LinearLayout box = new LinearLayout(context);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER_HORIZONTAL);
            box.setPadding(dp(20), dp(18), dp(20), dp(12));

            ImageView bird = new ImageView(context);
            bird.setImageResource(org.telegram.messenger.R.drawable.kiwigram_bird_easter_egg);
            bird.setScaleType(ImageView.ScaleType.CENTER_CROP);
            bird.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override
                public void getOutline(View view, android.graphics.Outline outline) {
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

            new org.telegram.ui.ActionBar.AlertDialog.Builder(context)
                    .setView(box)
                    .setPositiveButton("🥝", null)
                    .show();
        } catch (Throwable ignored) {}
    }
}
