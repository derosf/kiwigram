package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.KiwigramFeaturesConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.KiwigramAvatarFrames;
import org.telegram.ui.ActionBar.KiwigramAvatarShape;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.Switch;

/** Карточка «Рамка аватарки» на экране «Внешний вид». */
class KiwigramAvatarFrameCard extends FrameLayout {

    private final LinearLayout card;
    private final Switch toggle;
    private final LinearLayout tiles;
    private final TextCheckCell onProfilesCell;
    private final TextCheckCell publishCell;
    private final TextCheckCell othersCell;
    private final Runnable onChanged;

    KiwigramAvatarFrameCard(Context context, Runnable onChanged) {
        super(context);
        this.onChanged = onChanged;
        setPadding(dp(16), dp(4), dp(16), dp(10));

        card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClipToPadding(false);
        addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(21), 0, dp(19), 0);
        TextView title = text(context, "Рамка аватарки", 16);
        header.addView(title, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
        TextView beta = text(context, "БЕТА", 11);
        beta.setTag("beta");
        beta.setTypeface(AndroidUtilities.bold());
        beta.setPadding(dp(8), dp(2), dp(8), dp(2));
        header.addView(beta, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 8, 0, 0, 0));
        header.addView(new View(context), LayoutHelper.createLinear(0, 1, 1f));
        toggle = new Switch(context);
        toggle.setColors(Theme.key_switchTrack, Theme.key_switchTrackChecked, Theme.key_windowBackgroundWhite, Theme.key_windowBackgroundWhite);
        header.addView(toggle, LayoutHelper.createLinear(37, 20));
        header.setOnClickListener(v -> {
            KiwigramAvatarFrames.setEnabled(!KiwigramAvatarFrames.isEnabled());
            toggle.setChecked(KiwigramAvatarFrames.isEnabled(), true);
            syncIfPublished();
            refresh();
            onChanged.run();
        });
        card.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 52));

        tiles = new LinearLayout(context);
        tiles.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 1; i <= KiwigramAvatarFrames.COUNT; i++) {
            final int id = i;
            LinearLayout item = new LinearLayout(context);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setPadding(0, dp(4), 0, dp(6));
            item.addView(new Preview(context, id), LayoutHelper.createLinear(88, 88));
            TextView name = text(context, KiwigramAvatarFrames.NAMES[i - 1], 12.5f);
            name.setSingleLine(true);
            item.addView(name, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
            item.setOnClickListener(v -> {
                KiwigramAvatarFrames.setSelected(id);
                syncIfPublished();
                refresh();
            });
            tiles.addView(item, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 4, 0, 4, 0));
        }
        card.addView(tiles, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 6, 0, 6, 4));

        onProfilesCell = new TextCheckCell(context);
        onProfilesCell.setTextAndCheck("Показывать в других профилях", KiwigramAvatarFrames.isShowOnOthers(), true);
        onProfilesCell.setOnClickListener(v -> {
            KiwigramAvatarFrames.setShowOnOthers(!KiwigramAvatarFrames.isShowOnOthers());
            onProfilesCell.setChecked(KiwigramAvatarFrames.isShowOnOthers());
        });
        card.addView(onProfilesCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        publishCell = new TextCheckCell(context);
        publishCell.setTextAndCheck("Другие видят мою рамку", KiwigramAvatarFrames.isPublish(), true);
        publishCell.setOnClickListener(v -> {
            KiwigramAvatarFrames.setPublish(!KiwigramAvatarFrames.isPublish());
            publishCell.setChecked(KiwigramAvatarFrames.isPublish());
            if (KiwigramAvatarFrames.isPublish()) {
                toast("Добавляю невидимую метку в «О себе»");
            }
            sync();
        });
        card.addView(publishCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        othersCell = new TextCheckCell(context);
        othersCell.setTextAndCheck("Видеть чужие рамки", KiwigramAvatarFrames.isShowOthers(), false);
        othersCell.setOnClickListener(v -> {
            KiwigramAvatarFrames.setShowOthers(!KiwigramAvatarFrames.isShowOthers());
            othersCell.setChecked(KiwigramAvatarFrames.isShowOthers());
        });
        card.addView(othersCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        refresh();
    }

    private TextView text(Context context, String value, float size) {
        TextView tv = new TextView(context);
        tv.setText(value);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
        return tv;
    }

    private void toast(String message) {
        Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
    }

    private void syncIfPublished() {
        if (KiwigramAvatarFrames.isPublish()) sync();
    }

    private void sync() {
        KiwigramAvatarFrames.sync(UserConfig.selectedAccount, error -> {
            if (error != null) toast(error);
        });
    }

    void refresh() {
        boolean enabled = KiwigramAvatarFrames.isEnabled();
        toggle.setChecked(enabled, false);
        int textColor = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(Math.min(28, KiwigramFeaturesConfig.getGlobalCornerRadiusDp())));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        card.setBackground(bg);

        tint(card, textColor);
        TextView beta = card.findViewWithTag("beta");
        GradientDrawable badge = new GradientDrawable();
        badge.setCornerRadius(dp(10));
        badge.setColor(ColorUtils.setAlphaComponent(accent, 48));
        beta.setBackground(badge);
        beta.setTextColor(accent);

        tiles.setVisibility(enabled ? VISIBLE : GONE);
        onProfilesCell.setVisibility(enabled ? VISIBLE : GONE);
        publishCell.setVisibility(enabled ? VISIBLE : GONE);
        for (int i = 0; i < tiles.getChildCount(); i++) {
            View item = tiles.getChildAt(i);
            GradientDrawable itemBg = new GradientDrawable();
            itemBg.setCornerRadius(dp(18));
            itemBg.setColor(i + 1 == KiwigramAvatarFrames.getSelected() ? ColorUtils.setAlphaComponent(accent, 40) : 0);
            item.setBackground(itemBg);
            ((LinearLayout) item).getChildAt(0).invalidate();
        }
    }

    private void tint(LinearLayout group, int color) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof TextView) {
                ((TextView) child).setTextColor(color);
            } else if (child instanceof LinearLayout) {
                tint((LinearLayout) child, color);
            }
        }
    }

    private static class Preview extends View {
        private final int frame;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rect = new RectF();

        Preview(Context context, int frame) {
            super(context);
            this.frame = frame;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float r = Math.min(getWidth(), getHeight()) / 2f / 1.45f;
            rect.set(cx - r, cy - r, cx + r, cy + r);
            KiwigramAvatarShape.buildPath(path, rect, KiwigramAvatarShape.current);
            fill.setColor(ColorUtils.setAlphaComponent(Theme.getColor(Theme.key_featuredStickers_addButton), 110));
            canvas.drawPath(path, fill);
            KiwigramAvatarFrames.draw(canvas, cx, cy, r, frame, 1f);
        }
    }
}
