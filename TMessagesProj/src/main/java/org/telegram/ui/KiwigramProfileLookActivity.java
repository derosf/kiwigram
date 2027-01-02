package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.KiwigramAvatarShape;
import org.telegram.ui.ActionBar.KiwigramThemeConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/**
 * Appearance -> "Профиль, аватарки и ник".
 * Groups profile banner, blurred avatar background, nick style, avatar shapes and avatar frames.
 */
public class KiwigramProfileLookActivity extends BaseFragment {

    private static final int ID_TAB_PROFILE_BANNER = 1;
    private static final int ID_NICK_STYLE = 2;

    private static final String[] SHAPE_LABELS = new String[]{"Круг", "Квадрат", "Печенье", "Звезда"};

    private UniversalRecyclerView listView;
    private FrameLayout avatarShapePickerCard;
    private KiwigramAvatarFrameCard avatarFrameCard;

    public static String getSummary() {
        int s = KiwigramThemeConfig.getAvatarShape();
        if (s >= 0 && s < SHAPE_LABELS.length) {
            return SHAPE_LABELS[s];
        }
        return "Круг";
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Профиль, аватарки и ник");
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

        avatarShapePickerCard = buildAvatarShapePickerCard(context);
        avatarFrameCard = new KiwigramAvatarFrameCard(context, () -> {
            if (listView != null && listView.adapter != null) listView.adapter.update(true);
        });

        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        androidx.recyclerview.widget.DefaultItemAnimator anim = new androidx.recyclerview.widget.DefaultItemAnimator();
        anim.setSupportsChangeAnimations(false);
        listView.setItemAnimator(anim);
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = root;
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshUi();
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader("Профиль и имя"));
        items.add(UItem.asButton(ID_TAB_PROFILE_BANNER, "Баннер и фон профиля", KiwigramThemeConfig.getProfileBannerSummary()));
        items.add(UItem.asButton(ID_NICK_STYLE, "Стиль имени", org.telegram.ui.ActionBar.KiwigramNickStyle.getSummary()));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader("Форма аватарок"));
        if (avatarShapePickerCard != null) {
            items.add(UItem.asCustomShadow(avatarShapePickerCard, 134));
        }

        items.add(UItem.asHeader("Рамки аватарок"));
        if (avatarFrameCard != null) {
            items.add(UItem.asCustomShadow(avatarFrameCard, LayoutHelper.WRAP_CONTENT));
        }
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item == null) return;
        switch (item.id) {
            case ID_TAB_PROFILE_BANNER:
                presentFragment(new KiwigramProfileBannerSettingsActivity());
                break;
            case ID_NICK_STYLE:
                presentFragment(new KiwigramNickStyleActivity());
                break;
        }
    }

    private FrameLayout buildAvatarShapePickerCard(Context context) {
        FrameLayout outer = new FrameLayout(context);
        outer.setPadding(dp(16), dp(2), dp(16), dp(10));

        LinearLayout card = new LinearLayout(context);
        card.setTag("card");
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(8), dp(10), dp(8), dp(10));

        for (int i = 0; i < KiwigramAvatarShape.COUNT; i++) {
            final int shape = i;
            LinearLayout item = new LinearLayout(context);
            item.setTag("shape_item_" + i);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setPadding(dp(4), dp(8), dp(4), dp(8));

            ShapeTile tile = new ShapeTile(context, shape);
            tile.setTag("tile");
            item.addView(tile, LayoutHelper.createLinear(52, 52, Gravity.CENTER_HORIZONTAL));

            TextView label = new TextView(context);
            label.setTag("label");
            label.setText(SHAPE_LABELS[i]);
            label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
            label.setSingleLine(true);
            label.setMaxLines(1);
            label.setEllipsize(TextUtils.TruncateAt.END);
            label.setGravity(Gravity.CENTER);
            item.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 6, 0, 0));

            item.setOnClickListener(v -> {
                playSpringPop(v);
                KiwigramThemeConfig.setAvatarShape(shape);
                updateAvatarShapePickerCard();
                if (avatarFrameCard != null) avatarFrameCard.refresh();
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f);
            lp.setMargins(dp(2), 0, dp(2), 0);
            card.addView(item, lp);
        }

        outer.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        updateAvatarShapePickerCard(outer);
        return outer;
    }

    private void updateAvatarShapePickerCard() {
        updateAvatarShapePickerCard(avatarShapePickerCard);
    }

    private void updateAvatarShapePickerCard(FrameLayout outer) {
        if (outer == null) return;
        boolean isDark = Theme.isCurrentThemeDark();
        boolean nothing = KiwigramThemeConfig.isNothingDesign();
        int surface = Theme.getColor(Theme.key_windowBackgroundWhite);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        int textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int currentShape = KiwigramThemeConfig.getAvatarShape();

        View card = outer.findViewWithTag("card");
        if (card != null) {
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(Math.min(28, KiwigramFeaturesConfig.getGlobalCornerRadiusDp())));
            bg.setColor(surface);
            if (nothing) bg.setStroke(dp(1), isDark ? 0x3AFFFFFF : 0x24000000);
            card.setBackground(bg);
        }

        for (int i = 0; i < KiwigramAvatarShape.COUNT; i++) {
            View item = outer.findViewWithTag("shape_item_" + i);
            if (item == null) continue;
            boolean selected = (i == currentShape);

            GradientDrawable itemBg = new GradientDrawable();
            itemBg.setCornerRadius(dp(16));
            itemBg.setColor(selected ? ColorUtils.setAlphaComponent(accent, isDark ? 44 : 28) : Color.TRANSPARENT);
            item.setBackground(itemBg);

            View tile = item.findViewWithTag("tile");
            if (tile instanceof ShapeTile) ((ShapeTile) tile).setChecked(selected);

            View label = item.findViewWithTag("label");
            if (label instanceof TextView) {
                TextView tv = (TextView) label;
                tv.setText(SHAPE_LABELS[i]);
                tv.setTextColor(selected ? accent : textPrimary);
                tv.setTypeface(selected ? AndroidUtilities.bold() : null);
            }
        }
    }

    private static void playSpringPop(View v) {
        if (v == null) return;
        v.setScaleX(0.88f);
        v.setScaleY(0.88f);
        SpringAnimation sx = new SpringAnimation(v, DynamicAnimation.SCALE_X, 1.0f);
        SpringAnimation sy = new SpringAnimation(v, DynamicAnimation.SCALE_Y, 1.0f);
        sx.setSpring(new SpringForce(1.0f).setStiffness(420f).setDampingRatio(0.55f));
        sy.setSpring(new SpringForce(1.0f).setStiffness(420f).setDampingRatio(0.55f));
        sx.start();
        sy.start();
    }

    private static class ShapeTile extends View {
        final int shape;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rect = new RectF();
        private boolean checked;

        ShapeTile(Context context, int shape) {
            super(context);
            this.shape = shape;
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(dp(2.4f));
        }

        void setChecked(boolean value) {
            checked = value;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
            fill.setColor(checked ? accent : ColorUtils.setAlphaComponent(accent, 96));
            ring.setColor(accent);
            float pad = dp(6);
            rect.set(pad, pad, getWidth() - pad, getHeight() - pad);
            KiwigramAvatarShape.buildPath(path, rect, shape);
            canvas.drawPath(path, fill);
            if (checked) {
                rect.set(dp(2), dp(2), getWidth() - dp(2), getHeight() - dp(2));
                KiwigramAvatarShape.buildPath(path, rect, shape);
                canvas.drawPath(path, ring);
            }
        }
    }

    @Override
    public void onThemeColorsChanged() {
        super.onThemeColorsChanged();
        refreshUi();
    }

    private void refreshUi() {
        if (fragmentView != null) {
            fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        }
        updateAvatarShapePickerCard();
        if (avatarFrameCard != null) avatarFrameCard.refresh();
        if (listView != null && listView.adapter != null) {
            listView.setSections();
            listView.adapter.update(true);
            listView.invalidateItemDecorations();
            listView.invalidate();
        }
        if (actionBar != null) {
            actionBar.updateColors();
        }
    }
}
