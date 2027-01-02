package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.ColorUtils;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Appearance -> "Иконка приложения".
 * Displays all 9 launcher icons in a clean 3x3 Pixel card grid.
 */
public class KiwigramAppIconsActivity extends BaseFragment {

    private static final String[] ICON_LABELS = new String[]{
            "Material You", "Зелёная", "Синяя",
            "Тёмная", "Птичка киви", "Неон Киви",
            "Сапфир", "Рубин", "Аметист",
            "Янтарь"
    };
    private static final int[] ICON_DRAWABLES = new int[]{
            org.telegram.messenger.R.mipmap.icon_12_launcher_round,
            org.telegram.messenger.R.mipmap.ic_launcher_round,
            org.telegram.messenger.R.mipmap.icon_4_launcher_round,
            org.telegram.messenger.R.mipmap.icon_2_launcher_round,
            org.telegram.messenger.R.mipmap.icon_6_launcher_round,
            org.telegram.messenger.R.mipmap.icon_7_launcher_round,
            org.telegram.messenger.R.mipmap.icon_8_launcher_round,
            org.telegram.messenger.R.mipmap.icon_9_launcher_round,
            org.telegram.messenger.R.mipmap.icon_10_launcher_round,
            org.telegram.messenger.R.mipmap.icon_11_launcher_round
    };
    private static final LauncherIconController.LauncherIcon[] LAUNCHER_ICONS = new LauncherIconController.LauncherIcon[]{
            LauncherIconController.LauncherIcon.KIWI_MONET,
            LauncherIconController.LauncherIcon.DEFAULT,
            LauncherIconController.LauncherIcon.AQUA,
            LauncherIconController.LauncherIcon.NOX,
            LauncherIconController.LauncherIcon.VINTAGE,
            LauncherIconController.LauncherIcon.KIWI_GREEN,
            LauncherIconController.LauncherIcon.KIWI_BLUE,
            LauncherIconController.LauncherIcon.KIWI_RED,
            LauncherIconController.LauncherIcon.KIWI_PURPLE,
            LauncherIconController.LauncherIcon.KIWI_GOLD
    };

    private UniversalRecyclerView listView;
    private FrameLayout gridCard;

    public static String getCurrentIconName() {
        for (int i = 0; i < LAUNCHER_ICONS.length; i++) {
            if (LauncherIconController.isEnabled(LAUNCHER_ICONS[i])) {
                return ICON_LABELS[i];
            }
        }
        return ICON_LABELS[1];
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Иконка приложения");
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

        gridCard = buildIconGridCard(context);

        listView = new UniversalRecyclerView(this, this::fillItems, null, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader("Выберите иконку на рабочем столе"));
        if (gridCard != null) {
            items.add(UItem.asCustomShadow(gridCard, LayoutHelper.WRAP_CONTENT));
        }
        items.add(UItem.asShadow("Иконка обновится на рабочем столе автоматически. На некоторых лаунчерах обновление занимает 1–2 секунды."));
    }

    private FrameLayout buildIconGridCard(Context context) {
        FrameLayout outer = new FrameLayout(context);
        outer.setPadding(dp(16), dp(4), dp(16), dp(4));

        LinearLayout card = new LinearLayout(context);
        card.setTag("card");
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(10), dp(12), dp(10), dp(12));

        final int cols = 3;
        final int rows = (LAUNCHER_ICONS.length + cols - 1) / cols;

        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);

            for (int c = 0; c < cols; c++) {
                final int idx = r * cols + c;
                if (idx >= LAUNCHER_ICONS.length) {
                    row.addView(new View(context), new LinearLayout.LayoutParams(0, 1, 1f));
                    continue;
                }

                LinearLayout tile = new LinearLayout(context);
                tile.setTag("icon_item_" + idx);
                tile.setOrientation(LinearLayout.VERTICAL);
                tile.setGravity(Gravity.CENTER_HORIZONTAL);
                tile.setPadding(dp(6), dp(10), dp(6), dp(10));

                FrameLayout ring = new FrameLayout(context);
                ring.setTag("ring");
                ring.setPadding(dp(3), dp(3), dp(3), dp(3));

                ImageView iv = new ImageView(context);
                iv.setImageResource(ICON_DRAWABLES[idx]);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setOutlineProvider(org.telegram.messenger.utils.ViewOutlineProviderImpl.BOUNDS_OVAL);
                iv.setClipToOutline(true);
                ring.addView(iv, LayoutHelper.createFrame(54, 54, Gravity.CENTER));
                tile.addView(ring, LayoutHelper.createLinear(60, 60, Gravity.CENTER_HORIZONTAL));

                TextView label = new TextView(context);
                label.setTag("label");
                label.setText(ICON_LABELS[idx]);
                label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
                label.setSingleLine(true);
                label.setMaxLines(1);
                label.setEllipsize(TextUtils.TruncateAt.END);
                label.setGravity(Gravity.CENTER);
                tile.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 7, 0, 0));

                tile.setOnClickListener(v -> {
                    playSpringPop(v);
                    LauncherIconController.setIcon(LAUNCHER_ICONS[idx]);
                    updateGridCard();
                    if (getParentActivity() != null) {
                        Toast.makeText(getParentActivity(), "Иконка изменена: " + ICON_LABELS[idx], Toast.LENGTH_SHORT).show();
                    }
                });

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f);
                lp.setMargins(dp(3), dp(3), dp(3), dp(3));
                row.addView(tile, lp);
            }

            card.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }

        outer.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        updateGridCard(outer);
        return outer;
    }

    private void updateGridCard() {
        updateGridCard(gridCard);
    }

    private void updateGridCard(FrameLayout outer) {
        if (outer == null) return;
        boolean isDark = Theme.isCurrentThemeDark();
        boolean nothing = KiwigramThemeConfig.isNothingDesign();
        int surface = Theme.getColor(Theme.key_windowBackgroundWhite);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        int textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int textSecondary = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);

        View card = outer.findViewWithTag("card");
        if (card != null) {
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(Math.min(28, KiwigramFeaturesConfig.getGlobalCornerRadiusDp())));
            bg.setColor(surface);
            if (nothing) bg.setStroke(dp(1), isDark ? 0x3AFFFFFF : 0x24000000);
            card.setBackground(bg);
        }

        for (int i = 0; i < LAUNCHER_ICONS.length; i++) {
            View item = outer.findViewWithTag("icon_item_" + i);
            if (item == null) continue;
            boolean selected = LauncherIconController.isEnabled(LAUNCHER_ICONS[i]);

            GradientDrawable itemBg = new GradientDrawable();
            itemBg.setCornerRadius(dp(18));
            itemBg.setColor(selected ? ColorUtils.setAlphaComponent(accent, isDark ? 44 : 28) : Color.TRANSPARENT);
            item.setBackground(itemBg);

            View ring = item.findViewWithTag("ring");
            if (ring != null) {
                GradientDrawable ringBg = new GradientDrawable();
                ringBg.setShape(GradientDrawable.OVAL);
                ringBg.setColor(Color.TRANSPARENT);
                ringBg.setStroke(selected ? dp(2.5f) : dp(1), selected ? accent : ColorUtils.setAlphaComponent(textSecondary, 45));
                ring.setBackground(ringBg);
            }

            View label = item.findViewWithTag("label");
            if (label instanceof TextView) {
                TextView tv = (TextView) label;
                tv.setText(selected ? ICON_LABELS[i] + " ✓" : ICON_LABELS[i]);
                tv.setTextColor(selected ? accent : textPrimary);
                tv.setTypeface(selected ? AndroidUtilities.bold() : null);
            }
        }
    }

    private static void playSpringPop(View v) {
        if (v == null) return;
        v.setScaleX(0.9f);
        v.setScaleY(0.9f);
        SpringAnimation sx = new SpringAnimation(v, DynamicAnimation.SCALE_X, 1.0f);
        SpringAnimation sy = new SpringAnimation(v, DynamicAnimation.SCALE_Y, 1.0f);
        sx.setSpring(new SpringForce(1.0f).setStiffness(420f).setDampingRatio(0.55f));
        sy.setSpring(new SpringForce(1.0f).setStiffness(420f).setDampingRatio(0.55f));
        sx.start();
        sy.start();
    }

    @Override
    public void onThemeColorsChanged() {
        super.onThemeColorsChanged();
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        updateGridCard();
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(false);
        }
        if (actionBar != null) {
            actionBar.updateColors();
        }
    }
}
